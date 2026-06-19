package sr.adept.adepthetzner.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Thin client around the official Hetzner Cloud API
 * (https://docs.hetzner.cloud/). Supports only the read + power actions this
 * app needs: listing servers, powering on, shutting down and rebooting.
 *
 * It deliberately exposes no way to create, delete, resize, rebuild or
 * otherwise modify servers, nor to manage SSH keys, firewalls, volumes,
 * images, networks or snapshots.
 */
class HetznerRepository(
    private val tokenProvider: () -> String?
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /** Fetches all servers on the account. */
    suspend fun getServers(): Result<List<Server>> = execute {
        val request = authedRequest("$BASE_URL/servers").get().build()
        val body = call(request)
        json.decodeFromString<ServersResponse>(body).servers
    }

    /** Powers a server on. */
    suspend fun powerOn(serverId: Long): Result<Unit> = postAction(serverId, "poweron")

    /** Performs a graceful (ACPI) shutdown of a server. */
    suspend fun shutdown(serverId: Long): Result<Unit> = postAction(serverId, "shutdown")

    /** Performs a soft reboot of a server. */
    suspend fun reboot(serverId: Long): Result<Unit> = postAction(serverId, "reboot")

    private suspend fun postAction(serverId: Long, action: String): Result<Unit> = execute {
        val emptyBody = ByteArray(0).toRequestBody(null)
        val request = authedRequest("$BASE_URL/servers/$serverId/actions/$action")
            .post(emptyBody)
            .build()
        call(request)
        Unit
    }

    private fun authedRequest(url: String): Request.Builder {
        val token = tokenProvider()
            ?: throw HetznerException("No API token configured.")
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
    }

    /** Executes the call and returns the response body, mapping errors. */
    private fun call(request: Request): String {
        client.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (response.isSuccessful) {
                return bodyString
            }
            throw HetznerException(parseError(response.code, bodyString))
        }
    }

    private fun parseError(code: Int, body: String): String {
        val apiMessage = runCatching {
            json.decodeFromString<ApiErrorResponse>(body).error?.message
        }.getOrNull()
        return when {
            !apiMessage.isNullOrBlank() -> apiMessage
            code == 401 -> "Unauthorized. Please check your API token."
            code == 403 -> "Forbidden. The token may lack the required permissions."
            code == 429 -> "Rate limited by Hetzner. Please try again shortly."
            else -> "Request failed (HTTP $code)."
        }
    }

    private suspend fun <T> execute(block: () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (e: HetznerException) {
                Result.failure(e)
            } catch (e: IOException) {
                Result.failure(HetznerException("Network error: ${e.message ?: "unable to reach Hetzner"}"))
            } catch (e: Exception) {
                Result.failure(HetznerException("Unexpected error: ${e.message ?: e.javaClass.simpleName}"))
            }
        }

    companion object {
        private const val BASE_URL = "https://api.hetzner.cloud/v1"
    }
}

/** Exception carrying a user-presentable message. */
class HetznerException(message: String) : Exception(message)
