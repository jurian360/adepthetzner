package sr.adept.adepthetzner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import sr.adept.adepthetzner.ui.ServerListScreen
import sr.adept.adepthetzner.ui.ServerViewModel
import sr.adept.adepthetzner.ui.TokenScreen
import sr.adept.adepthetzner.ui.theme.AdeptHetznerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdeptHetznerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HetznerApp()
                }
            }
        }
    }
}

@Composable
fun HetznerApp(viewModel: ServerViewModel = viewModel()) {
    val hasToken by viewModel.hasToken.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    // When the user wants to view/replace the token while already configured.
    var editingToken by remember { mutableStateOf(false) }

    // Load servers the first time we have a token.
    LaunchedEffect(hasToken) {
        if (hasToken) viewModel.refreshServers()
    }

    if (!hasToken || editingToken) {
        TokenScreen(
            initialToken = viewModel.currentToken(),
            onSave = { token ->
                viewModel.saveToken(token)
                editingToken = false
            }
        )
    } else {
        ServerListScreen(
            state = uiState,
            onRefresh = viewModel::refreshServers,
            onAction = viewModel::performAction,
            onMessageShown = viewModel::messageShown,
            onChangeToken = { editingToken = true }
        )
    }
}
