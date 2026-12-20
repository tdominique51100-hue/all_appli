package maison.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import maison.app.AppSettings
import maison.app.TuyaRegion

@Composable
fun SettingsScreen(settings: AppSettings, onSave: (AppSettings) -> Unit, modifier: Modifier) {
    var s by remember(settings) { mutableStateOf(settings) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Smart Life (Tuya)", style = MaterialTheme.typography.titleLarge)
        Text(
            "Identifiants du projet créé sur iot.tuya.com (voir le guide d'installation).",
            style = MaterialTheme.typography.bodySmall,
        )
        Text("Data center du projet", style = MaterialTheme.typography.labelLarge)
        TuyaRegion.entries.forEach { r ->
            Row(
                Modifier.fillMaxWidth().selectable(selected = s.tuyaRegion == r, onClick = { s = s.copy(tuyaRegion = r) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = s.tuyaRegion == r, onClick = { s = s.copy(tuyaRegion = r) })
                Text(r.label)
            }
        }
        Field("Access ID / Client ID", s.tuyaClientId) { s = s.copy(tuyaClientId = it) }
        Field("Access Secret / Client Secret", s.tuyaSecret, secret = true) { s = s.copy(tuyaSecret = it) }
        Field("UID du compte Smart Life lié", s.tuyaUid) { s = s.copy(tuyaUid = it) }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        Text("Caméras (go2rtc sur le Synology)", style = MaterialTheme.typography.titleLarge)
        Text(
            "Adresse Tailscale du NAS, par ex. 100.101.102.103 ou ds723.tail1234.ts.net. " +
                "Elle marche aussi à la maison si Tailscale est actif sur le téléphone.",
            style = MaterialTheme.typography.bodySmall,
        )
        Field("Adresse du NAS", s.nasHost, keyboard = KeyboardType.Uri) { s = s.copy(nasHost = it) }
        Field("Utilisateur go2rtc", s.go2rtcUser) { s = s.copy(go2rtcUser = it) }
        Field("Mot de passe go2rtc", s.go2rtcPassword, secret = true) { s = s.copy(go2rtcPassword = it) }

        Button(onClick = { onSave(s) }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer") }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    secret: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else keyboard),
        modifier = Modifier.fillMaxWidth(),
    )
}
