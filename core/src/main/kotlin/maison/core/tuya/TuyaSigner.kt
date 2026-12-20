package maison.core.tuya

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Signature des requêtes de l'API cloud Tuya (méthode « HMAC-SHA256 », version 2). */
object TuyaSigner {
    fun stringToSign(method: String, body: String, pathWithQuery: String): String {
        val contentSha = sha256Hex(body)
        return "${method.uppercase()}\n$contentSha\n\n${sortQuery(pathWithQuery)}"
    }

    fun sign(
        clientId: String,
        secret: String,
        accessToken: String?,
        t: Long,
        nonce: String,
        stringToSign: String,
    ): String {
        val msg = clientId + (accessToken ?: "") + t + nonce + stringToSign
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(msg.toByteArray(Charsets.UTF_8)).joinToString("") { "%02X".format(it) }
    }

    private fun sha256Hex(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun sortQuery(pathWithQuery: String): String {
        val idx = pathWithQuery.indexOf('?')
        if (idx < 0) return pathWithQuery
        val params = pathWithQuery.substring(idx + 1).split('&').filter { it.isNotEmpty() }.sorted()
        return pathWithQuery.substring(0, idx) + "?" + params.joinToString("&")
    }
}
