package maison.core.tuya

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TuyaClientTest {
    private lateinit var server: MockWebServer
    private var now = 1_700_000_000_000L

    private fun client() = TuyaClient(
        baseUrl = server.url("/").toString().trimEnd('/'),
        clientId = "cid",
        secret = "sec",
        uid = "u1",
        clock = { now },
    )

    private fun token(tok: String, expire: Int = 7200) = MockResponse().setBody(
        """{"success":true,"t":1,"result":{"access_token":"$tok","expire_time":$expire,"refresh_token":"r","uid":"x"}}""",
    )

    private val devicesBody = """{"success":true,"t":1,"result":[
        {"id":"p1","name":"Prise salon","category":"cz","online":true,
         "status":[{"code":"switch_1","value":true},{"code":"countdown_1","value":0}]},
        {"id":"v1","name":"Volet chambre","category":"cl","online":true,
         "status":[{"code":"control","value":"stop"},{"code":"percent_state","value":40}]},
        {"id":"o1","name":"Capteur","category":"wsdcg","online":false,"status":[]}
    ]}"""

    @BeforeTest fun setUp() { server = MockWebServer(); server.start() }
    @AfterTest fun tearDown() { server.shutdown() }

    @Test
    fun `lists devices and reuses token`() = runTest {
        server.enqueue(token("t1"))
        server.enqueue(MockResponse().setBody(devicesBody))
        server.enqueue(MockResponse().setBody(devicesBody))
        val c = client()
        val devices = c.devices()
        c.devices()

        assertEquals(3, server.requestCount)
        val tokenReq = server.takeRequest()
        assertEquals("/v1.0/token?grant_type=1", tokenReq.path)
        assertEquals("cid", tokenReq.getHeader("client_id"))
        assertEquals("HMAC-SHA256", tokenReq.getHeader("sign_method"))
        val listReq = server.takeRequest()
        assertEquals("/v1.0/users/u1/devices", listReq.path)
        assertEquals("t1", listReq.getHeader("access_token"))
        val sts = TuyaSigner.stringToSign("GET", "", "/v1.0/users/u1/devices")
        assertEquals(TuyaSigner.sign("cid", "sec", "t1", now, "", sts), listReq.getHeader("sign"))

        assertEquals(listOf("p1", "v1", "o1"), devices.map { it.id })
        assertEquals(DeviceKind.Plug("switch_1", true), devices[0].kind())
        assertEquals(DeviceKind.Shutter(40), devices[1].kind())
        assertEquals(DeviceKind.Other, devices[2].kind())
    }

    @Test
    fun `refreshes token when expired`() = runTest {
        server.enqueue(token("t1", expire = 7200))
        server.enqueue(MockResponse().setBody(devicesBody))
        server.enqueue(token("t2"))
        server.enqueue(MockResponse().setBody(devicesBody))
        val c = client()
        c.devices()
        now += 7200_000L
        c.devices()
        server.takeRequest(); server.takeRequest()
        assertTrue(server.takeRequest().path!!.startsWith("/v1.0/token"))
        assertEquals("t2", server.takeRequest().getHeader("access_token"))
    }

    @Test
    fun `retries once when token is rejected`() = runTest {
        server.enqueue(token("t1"))
        server.enqueue(MockResponse().setBody("""{"success":false,"code":1010,"msg":"token invalid"}"""))
        server.enqueue(token("t2"))
        server.enqueue(MockResponse().setBody(devicesBody))
        assertEquals(3, client().devices().size)
    }

    @Test
    fun `surfaces api error message`() = runTest {
        server.enqueue(MockResponse().setBody("""{"success":false,"code":1004,"msg":"sign invalid"}"""))
        val e = assertFailsWith<TuyaException> { client().devices() }
        assertTrue(e.message!!.contains("sign invalid"))
    }

    @Test
    fun `sends commands`() = runTest {
        server.enqueue(token("t1"))
        server.enqueue(MockResponse().setBody("""{"success":true,"t":1,"result":true}"""))
        client().sendCommands("p1", listOf(TuyaCommand("switch_1", true)))
        server.takeRequest()
        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/v1.0/devices/p1/commands", req.path)
        val body = req.body.readUtf8()
        val cmd = Json.parseToJsonElement(body).jsonObject["commands"]!!.let { (it as kotlinx.serialization.json.JsonArray)[0].jsonObject }
        assertEquals("switch_1", cmd["code"]!!.jsonPrimitive.content)
        assertEquals("true", cmd["value"]!!.jsonPrimitive.content)
        val sts = TuyaSigner.stringToSign("POST", body, "/v1.0/devices/p1/commands")
        assertEquals(TuyaSigner.sign("cid", "sec", "t1", now, "", sts), req.getHeader("sign"))
    }

    @Test
    fun `classifies plug variants and shutter without position`() {
        fun dev(cat: String, vararg st: Pair<String, Any>) = TuyaDevice(
            "i", "n", cat, true,
            st.associate { (k, v) -> k to Json.parseToJsonElement(if (v is String) "\"$v\"" else v.toString()) },
        )
        assertEquals(DeviceKind.Plug("switch", false), dev("cz", "switch" to false).kind())
        assertEquals(DeviceKind.Plug("switch_1", false), dev("pc", "switch_1" to false).kind())
        assertEquals(DeviceKind.Shutter(null), dev("cl", "control" to "open").kind())
        assertEquals(DeviceKind.Shutter(70), dev("cl", "percent_control" to 70).kind())
    }
}
