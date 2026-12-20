package maison.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Power
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import maison.app.HomeState
import maison.app.HomeViewModel

@Composable
fun PlugsScreen(state: HomeState, vm: HomeViewModel, modifier: Modifier) {
    RefreshableScreen(state.loadingDevices, vm::refreshDevices, modifier) {
        when {
            state.plugs.isEmpty() && state.devicesError != null -> EmptyMessage(state.devicesError)
            state.plugs.isEmpty() && !state.loadingDevices -> EmptyMessage("Aucune prise trouvée sur ton compte Smart Life.")
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.plugs, key = { it.id }) { plug ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Power, contentDescription = null,
                                tint = if (plug.on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                            Spacer(Modifier.width(16.dp))
                            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                                Text(plug.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    when { !plug.online -> "Hors ligne"; plug.on -> "Allumée"; else -> "Éteinte" },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Switch(
                                checked = plug.on,
                                enabled = plug.online,
                                onCheckedChange = { vm.setPlug(plug, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}
