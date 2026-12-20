package maison.core.tuya

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals

class TuyaSignerTest {
    private fun refHmac(secret: String, msg: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(), "HmacSHA256"))
        return mac.doFinal(msg.toByteArray()).joinToString("") { "%02X".format(it) }
    }

    @Test
    fun `string to sign for empty body`() {
        assertEquals(
            "GET\ne3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855\n\n/v1.0/token?grant_type=1",
            TuyaSigner.stringToSign("GET", "", "/v1.0/token?grant_type=1"),
        )
    }

    @Test
    fun `string to sign hashes body and sorts query`() {
        val body = """{"commands":[]}"""
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest(body.toByteArray())
            .joinToString("") { "%02x".format(it) }
        assertEquals(
            "POST\n$sha\n\n/v1.0/x?a=1&b=2",
            TuyaSigner.stringToSign("POST", body, "/v1.0/x?b=2&a=1"),
        )
    }

    @Test
    fun `sign token request`() {
        val sts = TuyaSigner.stringToSign("GET", "", "/v1.0/token?grant_type=1")
        assertEquals(
            refHmac("secret", "client" + "1700000000000" + "n" + sts),
            TuyaSigner.sign("client", "secret", null, 1700000000000, "n", sts),
        )
    }

    @Test
    fun `sign business request includes token`() {
        val sts = TuyaSigner.stringToSign("GET", "", "/v1.0/devices/abc/status")
        assertEquals(
            refHmac("secret", "client" + "tok" + "1700000000000" + "" + sts),
            TuyaSigner.sign("client", "secret", "tok", 1700000000000, "", sts),
        )
    }
}
