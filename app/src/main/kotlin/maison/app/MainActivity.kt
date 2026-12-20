package maison.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import maison.app.ui.CamerasScreen
import maison.app.ui.PlugsScreen
import maison.app.ui.SettingsScreen
import maison.app.ui.ShuttersScreen

enum class Tab(val label: String, val icon: ImageVector) {
    Plugs("Prises", Icons.Filled.Power),
    Shutters("Volets", Icons.Filled.Reorder),
    Cameras("Caméras", Icons.Filled.Videocam),
    Settings("Réglages", Icons.Filled.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaisonTheme { MaisonApp() } }
    }
}

@Composable
fun MaisonTheme(content: @Composable () -> Unit) {
    val green = Color(0xFF2E6B5E)
    val scheme = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF8BD3C0))
    else lightColorScheme(primary = green)
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun MaisonApp(vm: HomeViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val firstTab = if (state.settings.tuyaReady || state.settings.camerasReady) Tab.Plugs else Tab.Settings
    var tab by rememberSaveable { mutableStateOf(firstTab) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        val m = Modifier.padding(padding)
        when (tab) {
            Tab.Plugs -> PlugsScreen(state, vm, m)
            Tab.Shutters -> ShuttersScreen(state, vm, m)
            Tab.Cameras -> CamerasScreen(state, vm, m)
            Tab.Settings -> SettingsScreen(state.settings, onSave = { vm.saveSettings(it); tab = Tab.Plugs }, modifier = m)
        }
    }
}
