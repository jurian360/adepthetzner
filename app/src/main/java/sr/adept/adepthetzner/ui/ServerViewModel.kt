package sr.adept.adepthetzner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import sr.adept.adepthetzner.data.HetznerRepository
import sr.adept.adepthetzner.data.Server
import sr.adept.adepthetzner.data.TokenStore

/** The power action a user can trigger on a server. */
enum class ServerAction(val label: String) {
    START("Start"),
    SHUTDOWN("Shutdown"),
    REBOOT("Restart")
}

/** A transient message to show the user (success or error). */
data class UserMessage(
    val text: String,
    val isError: Boolean
)

data class ServersUiState(
    val isLoading: Boolean = false,
    val servers: List<Server> = emptyList(),
    val loadError: String? = null,
    /** Ids of servers that currently have an action in progress. */
    val actionInProgress: Set<Long> = emptySet(),
    val message: UserMessage? = null
)

class ServerViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenStore = TokenStore(application)
    private val repository = HetznerRepository(tokenProvider = tokenStore::getToken)

    private val _hasToken = MutableStateFlow(tokenStore.hasToken())
    val hasToken: StateFlow<Boolean> = _hasToken.asStateFlow()

    private val _uiState = MutableStateFlow(ServersUiState())
    val uiState: StateFlow<ServersUiState> = _uiState.asStateFlow()

    fun currentToken(): String = tokenStore.getToken().orEmpty()

    fun saveToken(token: String) {
        tokenStore.saveToken(token)
        _hasToken.value = true
        refreshServers()
    }

    fun clearToken() {
        tokenStore.clearToken()
        _hasToken.value = false
        _uiState.value = ServersUiState()
    }

    fun refreshServers() {
        if (!tokenStore.hasToken()) return
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            repository.getServers()
                .onSuccess { servers ->
                    _uiState.update {
                        it.copy(isLoading = false, servers = servers, loadError = null)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, loadError = error.message ?: "Failed to load servers.")
                    }
                }
        }
    }

    fun performAction(server: Server, action: ServerAction) {
        if (_uiState.value.actionInProgress.contains(server.id)) return

        _uiState.update { it.copy(actionInProgress = it.actionInProgress + server.id) }
        viewModelScope.launch {
            val result = when (action) {
                ServerAction.START -> repository.powerOn(server.id)
                ServerAction.SHUTDOWN -> repository.shutdown(server.id)
                ServerAction.REBOOT -> repository.reboot(server.id)
            }

            result
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            actionInProgress = it.actionInProgress - server.id,
                            message = UserMessage(
                                "${action.label} requested for \"${server.name}\".",
                                isError = false
                            )
                        )
                    }
                    // Reflect the new state after the action completes.
                    refreshServers()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            actionInProgress = it.actionInProgress - server.id,
                            message = UserMessage(
                                "${action.label} failed: ${error.message ?: "unknown error"}",
                                isError = true
                            )
                        )
                    }
                }
        }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }
}
