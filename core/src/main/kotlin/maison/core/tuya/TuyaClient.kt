package maison.core.tuya

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Client minimal de l'API cloud officielle Tuya (Smart Life).
 *
 * [baseUrl] : data center du projet, ex. https://openapi.tuyaeu.com
 * [uid] : UID du compte Smart Life lié (console Tuya > projet > Devices > Link App Account).
 */
class TuyaClient(
    private val baseUrl: String,
    private val clientId: String,
    private val secret: String,
    private val uid: String,
    private val http: OkHttpClient = OkHttpClient(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private var token: String? = null
    private var tokenExpiresAt = 0L

    suspend fun devices(): List<TuyaDevice> {
        val result = call("GET", "/v1.0/users/$uid/devices", null)
        return result.jsonArray.map { el ->
            val o = el.jsonObject
            TuyaDevice(
                id = o.str("id"),
                name = o.str("name"),
                category = o.str("category"),
                online = o["online"]?.jsonPrimitive?.booleanOrNull ?: false,
                status = (o["status"] as? JsonArray).orEmpty().associate {
                    it.jsonObject.str("code") to it.jsonObject["value"]!!
                },
            )
        }
    }

    suspend fun sendCommands(deviceId: String, commands: List<TuyaCommand>) {
        val body = buildJsonObject {
            put("commands", buildJsonArray {
                commands.forEach { c -> add(buildJsonObject { put("code", c.code); put("value", c.value) }) }
            })
        }.toString()
        call("POST", "/v1.0/devices/$deviceId/commands", body)
    }

    private suspend fun call(method: String, path: String, body: String?): JsonElement {
        return try {
            request(method, path, body, ensureToken())
        } catch (e: TokenRejected) {
            mutex.withLock { token = null }
            request(method, path, body, ensureToken())
        }
    }

    private suspend fun ensureToken(): String = mutex.withLock {
        val current = token
        if (current != null && clock() < tokenExpiresAt) return current
        val result = request("GET", "/v1.0/token?grant_type=1", null, null).jsonObject
        val newToken = result.str("access_token")
        val expire = result["expire_time"]?.jsonPrimitive?.longOrNull ?: 3600
        token = newToken
        tokenExpiresAt = clock() + expire * 1000 - 60_000
        newToken
    }

    private suspend fun request(method: String, path: String, body: String?, accessToken: String?): JsonElement =
        withContext(Dispatchers.IO) {
            val t = clock()
            val sts = TuyaSigner.stringToSign(method, body ?: "", path)
            val sign = TuyaSigner.sign(clientId, secret, accessToken, t, "", sts)
            val builder = Request.Builder()
                .url(baseUrl + path)
                .header("client_id", clientId)
                .header("sign", sign)
                .header("t", t.toString())
                .header("sign_method", "HMAC-SHA256")
            if (accessToken != null) builder.header("access_token", accessToken)
            if (method == "POST") builder.post((body ?: "").toRequestBody(JSON_TYPE)) else builder.get()

            val text = try {
                http.newCall(builder.build()).execute().use { resp ->
                    resp.body?.string().orEmpty().ifEmpty { throw TuyaException("Réponse vide de Tuya (HTTP ${resp.code})") }
                }
            } catch (e: IOException) {
                throw TuyaException("Impossible de joindre Tuya : ${e.message}")
            }
            val json = try { Json.parseToJsonElement(text).jsonObject } catch (e: Exception) {
                throw TuyaException("Réponse illisible de Tuya")
            }
            if (json["success"]?.jsonPrimitive?.booleanOrNull != true) {
                val code = json["code"]?.jsonPrimitive?.intOrNull
                val msg = json["msg"]?.jsonPrimitive?.content ?: "erreur inconnue"
                if (accessToken != null && code in TOKEN_ERRORS) throw TokenRejected()
                throw TuyaException("Tuya : $msg" + (code?.let { " (code $it)" } ?: ""))
            }
            json["result"] ?: JsonObject(emptyMap())
        }

    private class TokenRejected : Exception()

    private fun JsonObject.str(key: String) = this[key]?.jsonPrimitive?.content.orEmpty()

    private companion object {
        val JSON_TYPE = "application/json".toMediaType()
        val TOKEN_ERRORS = setOf(1010, 1011, 1012)
    }
}
