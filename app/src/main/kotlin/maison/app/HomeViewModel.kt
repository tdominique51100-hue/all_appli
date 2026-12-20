package maison.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import maison.core.cam.Camera
import maison.core.cam.Go2rtcClient
import maison.core.tuya.DeviceKind
import maison.core.tuya.ShutterCommands
import maison.core.tuya.TuyaClient
import maison.core.tuya.TuyaCommand
import maison.core.tuya.TuyaDevice
import maison.core.tuya.kind

data class PlugUi(val id: String, val name: String, val online: Boolean, val switchCode: String, val on: Boolean)
data class ShutterUi(val id: String, val name: String, val online: Boolean, val position: Int?)

data class HomeState(
    val settings: AppSettings = AppSettings(),
    val plugs: List<PlugUi> = emptyList(),
    val shutters: List<ShutterUi> = emptyList(),
    val cameras: List<Camera> = emptyList(),
    val loadingDevices: Boolean = false,
    val loadingCameras: Boolean = false,
    val devicesError: String? = null,
    val camerasError: String? = null,
    val message: String? = null,
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val _state = MutableStateFlow(HomeState(settings = store.load()))
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private var tuya: TuyaClient? = null
    private var go2rtc: Go2rtcClient? = null

    init {
        rebuildClients()
        refreshAll()
    }

    fun saveSettings(s: AppSettings) {
        store.save(s)
        _state.update { it.copy(settings = store.load(), message = "Réglages enregistrés") }
        rebuildClients()
        refreshAll()
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    fun refreshAll() {
        refreshDevices()
        refreshCameras()
    }

    fun refreshDevices() {
        val client = tuya ?: run {
            _state.update { it.copy(devicesError = "Renseigne tes identifiants Tuya dans Réglages.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loadingDevices = true) }
            runCatching { client.devices() }
                .onSuccess { devices -> _state.update { it.withDevices(devices).copy(devicesError = null) } }
                .onFailure { e -> _state.update { it.copy(devicesError = e.message ?: "Erreur Tuya") } }
            _state.update { it.copy(loadingDevices = false) }
        }
    }

    fun refreshCameras() {
        val client = go2rtc ?: run {
            _state.update { it.copy(camerasError = "Renseigne l'adresse du NAS dans Réglages.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loadingCameras = true) }
            runCatching { client.cameras() }
                .onSuccess { cams -> _state.update { it.copy(cameras = cams, camerasError = null) } }
                .onFailure { e -> _state.update { it.copy(camerasError = e.message ?: "Erreur go2rtc") } }
            _state.update { it.copy(loadingCameras = false) }
        }
    }

    fun setPlug(plug: PlugUi, on: Boolean) {
        _state.update { s -> s.copy(plugs = s.plugs.map { if (it.id == plug.id) it.copy(on = on) else it }) }
        command(plug.id, listOf(TuyaCommand(plug.switchCode, on)))
    }

    fun shutterOpen(id: String) = command(id, ShutterCommands.open())
    fun shutterStop(id: String) = command(id, ShutterCommands.stop())
    fun shutterClose(id: String) = command(id, ShutterCommands.close())
    fun shutterPosition(id: String, percent: Int) {
        _state.update { s -> s.copy(shutters = s.shutters.map { if (it.id == id) it.copy(position = percent) else it }) }
        command(id, ShutterCommands.position(percent))
    }

    private fun command(deviceId: String, commands: List<TuyaCommand>) {
        val client = tuya ?: return
        viewModelScope.launch {
            runCatching { client.sendCommands(deviceId, commands) }
                .onFailure { e ->
                    _state.update { it.copy(message = e.message ?: "Commande refusée") }
                    refreshDevices()
                }
        }
    }

    private fun rebuildClients() {
        val s = _state.value.settings
        tuya = if (s.tuyaReady) TuyaClient(s.tuyaRegion.url, s.tuyaClientId, s.tuyaSecret, s.tuyaUid) else null
        go2rtc = if (s.camerasReady) Go2rtcClient(host = s.nasHost, user = s.go2rtcUser, password = s.go2rtcPassword) else null
    }

    private fun HomeState.withDevices(devices: List<TuyaDevice>): HomeState {
        val plugs = mutableListOf<PlugUi>()
        val shutters = mutableListOf<ShutterUi>()
        for (d in devices.sortedBy { it.name.lowercase() }) {
            when (val k = d.kind()) {
                is DeviceKind.Plug -> plugs += PlugUi(d.id, d.name, d.online, k.switchCode, k.on)
                is DeviceKind.Shutter -> shutters += ShutterUi(d.id, d.name, d.online, k.position)
                DeviceKind.Other -> {}
            }
        }
        return copy(plugs = plugs, shutters = shutters)
    }
}
