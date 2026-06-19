package sr.adept.adepthetzner.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data models mirroring the subset of the Hetzner Cloud API
 * (https://docs.hetzner.cloud/) that this app needs. Only the fields
 * required for listing servers and performing power actions are modelled.
 */

@Serializable
data class ServersResponse(
    val servers: List<Server> = emptyList()
)

@Serializable
data class Server(
    val id: Long,
    val name: String,
    val status: String,
    @SerialName("public_net") val publicNet: PublicNet? = null,
    @SerialName("server_type") val serverType: ServerType? = null
) {
    /** Primary public IPv4 address, or null if the server has none. */
    val ipv4: String?
        get() = publicNet?.ipv4?.ip

    val serverTypeName: String?
        get() = serverType?.name
}

@Serializable
data class PublicNet(
    val ipv4: Ipv4? = null
)

@Serializable
data class Ipv4(
    val ip: String? = null
)

@Serializable
data class ServerType(
    val name: String? = null,
    val description: String? = null
)

/** Wrapper returned by the action endpoints (poweron, shutdown, reboot). */
@Serializable
data class ActionResponse(
    val action: Action? = null
)

@Serializable
data class Action(
    val id: Long,
    val command: String? = null,
    val status: String? = null
)

/** Error envelope returned by the Hetzner API on non-2xx responses. */
@Serializable
data class ApiErrorResponse(
    val error: ApiError? = null
)

@Serializable
data class ApiError(
    val code: String? = null,
    val message: String? = null
)
