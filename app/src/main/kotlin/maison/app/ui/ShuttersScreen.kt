package maison.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import maison.app.HomeState
import maison.app.HomeViewModel
import maison.app.ShutterUi
import kotlin.math.roundToInt

@Composable
fun ShuttersScreen(state: HomeState, vm: HomeViewModel, modifier: Modifier) {
    RefreshableScreen(state.loadingDevices, vm::refreshDevices, modifier) {
        when {
            state.shutters.isEmpty() && state.devicesError != null -> EmptyMessage(state.devicesError)
            state.shutters.isEmpty() && !state.loadingDevices -> EmptyMessage("Aucun volet trouvé sur ton compte Smart Life.")
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.shutters, key = { it.id }) { ShutterCard(it, vm) }
            }
        }
    }
}

@Composable
private fun ShutterCard(s: ShutterUi, vm: HomeViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(s.name, style = MaterialTheme.typography.titleMedium)
            Text(
                when {
                    !s.online -> "Hors ligne"
                    s.position != null -> "Ouvert à ${s.position} %"
                    else -> "Position inconnue"
                },
                style = MaterialTheme.typography.bodySmall,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { vm.shutterOpen(s.id) }, enabled = s.online, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null); Text("Monter")
                }
                FilledTonalButton(onClick = { vm.shutterStop(s.id) }, enabled = s.online, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Stop, contentDescription = null); Text("Stop")
                }
                FilledTonalButton(onClick = { vm.shutterClose(s.id) }, enabled = s.online, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null); Text("Baisser")
                }
            }
            if (s.position != null) {
                var slider by remember(s.id, s.position) { mutableFloatStateOf(s.position.toFloat()) }
                Slider(
                    value = slider,
                    onValueChange = { slider = it },
                    onValueChangeFinished = { vm.shutterPosition(s.id, slider.roundToInt()) },
                    valueRange = 0f..100f,
                    steps = 9,
                    enabled = s.online,
                )
            }
        }
    }
}
