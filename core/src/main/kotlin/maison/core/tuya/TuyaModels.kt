package maison.core.tuya

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

data class TuyaDevice(
    val id: String,
    val name: String,
    val category: String,
    val online: Boolean,
    val status: Map<String, JsonElement>,
)

data class TuyaCommand(val code: String, val value: JsonElement) {
    constructor(code: String, value: Boolean) : this(code, JsonPrimitive(value))
    constructor(code: String, value: Int) : this(code, JsonPrimitive(value))
    constructor(code: String, value: String) : this(code, JsonPrimitive(value))
}

sealed interface DeviceKind {
    /** Prise : [switchCode] est le code à envoyer pour l'allumer / l'éteindre. */
    data class Plug(val switchCode: String, val on: Boolean) : DeviceKind
    /** Volet roulant : [position] en % (0 = fermé, 100 = ouvert), null si non fournie. */
    data class Shutter(val position: Int?) : DeviceKind
    data object Other : DeviceKind
}

class TuyaException(message: String) : Exception(message)

private val PLUG_CATEGORIES = setOf("cz", "pc", "kg")
private val SHUTTER_CATEGORIES = setOf("cl", "clkg")

fun TuyaDevice.kind(): DeviceKind {
    if (category in PLUG_CATEGORIES) {
        val code = listOf("switch_1", "switch").firstOrNull { it in status }
            ?: return DeviceKind.Other
        val on = (status[code] as? JsonPrimitive)?.booleanOrNull ?: false
        return DeviceKind.Plug(code, on)
    }
    if (category in SHUTTER_CATEGORIES) {
        val pos = listOf("percent_state", "percent_control")
            .firstNotNullOfOrNull { (status[it] as? JsonPrimitive)?.intOrNull }
        return DeviceKind.Shutter(pos)
    }
    return DeviceKind.Other
}

object ShutterCommands {
    fun open() = listOf(TuyaCommand("control", "open"))
    fun stop() = listOf(TuyaCommand("control", "stop"))
    fun close() = listOf(TuyaCommand("control", "close"))
    fun position(percent: Int) = listOf(TuyaCommand("percent_control", percent.coerceIn(0, 100)))
}
