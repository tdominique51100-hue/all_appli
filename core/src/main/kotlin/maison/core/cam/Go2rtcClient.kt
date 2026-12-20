package maison.core.cam

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** Une caméra servie par go2rtc : flux HD pour le plein écran, flux léger pour la mosaïque. */
data class Camera(val name: String, val hdUrl: String, val sdUrl: String)

class Go2rtcException(message: String) : Exception(message)

/** Client de l'API de go2rtc (https://github.com/AlexxIT/go2rtc) installé sur le NAS. */
class Go2rtcClient(
    host: String,
    private val apiPort: Int = 1984,
    private val rtspPort: Int = 8554,
    private val user: String,
    private val password: String,
    private val http: OkHttpClient = OkHttpClient.Builder().connectTimeout(5, TimeUnit.SECONDS).build(),
) {
    private val host = cleanHost(host)

    suspend fun cameras(): List<Camera> = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("http://$host:$apiPort/api/streams")
        if (user.isNotEmpty()) req.header("Authorization", Credentials.basic(user, password, Charsets.UTF_8))
        val text = try {
            http.newCall(req.build()).execute().use { resp ->
                when {
                    resp.code == 401 -> throw Go2rtcException("go2rtc refuse l'identifiant ou le mot de passe")
                    !resp.isSuccessful -> throw Go2rtcException("go2rtc a répondu HTTP ${resp.code}")
                    else -> resp.body?.string().orEmpty()
                }
            }
        } catch (e: IOException) {
            throw Go2rtcException("NAS injoignable ($host). Tailscale est-il activé ? ${e.message ?: ""}".trim())
        }
        val names = try { Json.parseToJsonElement(text).jsonObject.keys } catch (e: Exception) {
            throw Go2rtcException("Réponse illisible de go2rtc")
        }
        names.filterNot { it.endsWith(SD_SUFFIX) }.sorted().map { name ->
            val sd = name + SD_SUFFIX
            Camera(name, rtspUrl(name), rtspUrl(if (sd in names) sd else name))
        }
    }

    private fun rtspUrl(stream: String): String {
        val auth = if (user.isEmpty()) "" else "${enc(user)}:${enc(password)}@"
        return "rtsp://$auth$host:$rtspPort/${enc(stream)}"
    }

    companion object {
        const val SD_SUFFIX = "_sd"

        private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        fun cleanHost(raw: String): String =
            raw.trim().substringAfter("://").substringBefore('/').substringBefore(':')
    }
}
