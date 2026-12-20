package maison.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Data centers Tuya : le projet de la console iot.tuya.com doit être dans le même. */
enum class TuyaRegion(val label: String, val url: String) {
    EU("Europe centrale", "https://openapi.tuyaeu.com"),
    EU_WEST("Europe de l'Ouest", "https://openapi-weaz.tuyaeu.com"),
    US("Amérique", "https://openapi.tuyaus.com"),
    CN("Chine", "https://openapi.tuyacn.com"),
    IN("Inde", "https://openapi.tuyain.com"),
}

data class AppSettings(
    val tuyaRegion: TuyaRegion = TuyaRegion.EU,
    val tuyaClientId: String = "",
    val tuyaSecret: String = "",
    val tuyaUid: String = "",
    val nasHost: String = "",
    val go2rtcUser: String = "",
    val go2rtcPassword: String = "",
) {
    val tuyaReady get() = tuyaClientId.isNotBlank() && tuyaSecret.isNotBlank() && tuyaUid.isNotBlank()
    val camerasReady get() = nasHost.isNotBlank()
}

/** Réglages stockés chiffrés (clé dans le Keystore Android). */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "maison_settings",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun load(): AppSettings = AppSettings(
        tuyaRegion = runCatching { TuyaRegion.valueOf(prefs.getString("region", null)!!) }.getOrDefault(TuyaRegion.EU),
        tuyaClientId = prefs.getString("client_id", "")!!,
        tuyaSecret = prefs.getString("secret", "")!!,
        tuyaUid = prefs.getString("uid", "")!!,
        nasHost = prefs.getString("nas_host", "")!!,
        go2rtcUser = prefs.getString("go2rtc_user", "")!!,
        go2rtcPassword = prefs.getString("go2rtc_password", "")!!,
    )

    fun save(s: AppSettings) {
        prefs.edit()
            .putString("region", s.tuyaRegion.name)
            .putString("client_id", s.tuyaClientId.trim())
            .putString("secret", s.tuyaSecret.trim())
            .putString("uid", s.tuyaUid.trim())
            .putString("nas_host", s.nasHost.trim())
            .putString("go2rtc_user", s.go2rtcUser.trim())
            .putString("go2rtc_password", s.go2rtcPassword)
            .apply()
    }
}
