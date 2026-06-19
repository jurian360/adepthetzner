package sr.adept.adepthetzner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import sr.adept.adepthetzner.data.Server

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerListScreen(
    state: ServersUiState,
    onRefresh: () -> Unit,
    onAction: (Server, ServerAction) -> Unit,
    onMessageShown: () -> Unit,
    onChangeToken: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Surface success/error messages via the snackbar.
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        scope.launch {
            snackbarHostState.showSnackbar(
                message = message.text,
                duration = SnackbarDuration.Short
            )
            onMessageShown()
        }
    }

    // Confirmation dialog state.
    var pendingConfirmation by remember { mutableStateOf<Pair<Server, ServerAction>?>(null) }

    pendingConfirmation?.let { (server, action) ->
        ConfirmActionDialog(
            server = server,
            action = action,
            onConfirm = {
                onAction(server, action)
                pendingConfirmation = null
            },
            onDismiss = { pendingConfirmation = null }
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("My Servers") },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !state.isLoading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                    TextButton(onClick = onChangeToken) {
                        Text("Token")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                state.isLoading && state.servers.isEmpty() -> {
                    CenteredContent {
                        CircularProgressIndicator()
                        Text("Loading servers…", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                state.loadError != null && state.servers.isEmpty() -> {
                    CenteredContent {
                        Text(
                            text = state.loadError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Button(onClick = onRefresh) { Text("Retry") }
                    }
                }

                state.servers.isEmpty() -> {
                    CenteredContent {
                        Text("No servers found on this account.")
                        Button(onClick = onRefresh) { Text("Refresh") }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.servers, key = { it.id }) { server ->
                            ServerCard(
                                server = server,
                                isActionInProgress = state.actionInProgress.contains(server.id),
                                onActionRequested = { action ->
                                    pendingConfirmation = server to action
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerCard(
    server: Server,
    isActionInProgress: Boolean,
    onActionRequested: (ServerAction) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = server.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusChip(server.status)
            }

            InfoRow("IPv4", server.ipv4 ?: "—")
            InfoRow("Type", server.serverTypeName ?: "—")

            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionButton(
                        label = "Start",
                        enabled = !isActionInProgress,
                        modifier = Modifier.weight(1f),
                        onClick = { onActionRequested(ServerAction.START) }
                    )
                    ActionButton(
                        label = "Shutdown",
                        enabled = !isActionInProgress,
                        modifier = Modifier.weight(1f),
                        onClick = { onActionRequested(ServerAction.SHUTDOWN) }
                    )
                    ActionButton(
                        label = "Restart",
                        enabled = !isActionInProgress,
                        modifier = Modifier.weight(1f),
                        onClick = { onActionRequested(ServerAction.REBOOT) }
                    )
                }
            }

            if (isActionInProgress) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Working…",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
    ) {
        Text(label, maxLines = 1)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 4.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun StatusChip(status: String) {
    val color = when (status.lowercase()) {
        "running" -> Color(0xFF2E7D32)
        "off", "stopped" -> Color(0xFFC62828)
        "starting", "stopping", "rebuilding", "migrating" -> Color(0xFFF9A825)
        else -> MaterialTheme.colorScheme.outline
    }
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(status) },
        colors = AssistChipDefaults.assistChipColors(
            disabledLabelColor = color
        )
    )
}

@Composable
private fun ConfirmActionDialog(
    server: Server,
    action: ServerAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val verb = when (action) {
        ServerAction.START -> "start"
        ServerAction.SHUTDOWN -> "shut down"
        ServerAction.REBOOT -> "restart"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${action.label} server?") },
        text = {
            Text("Are you sure you want to $verb \"${server.name}\"?")
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(action.label) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CenteredContent(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}
