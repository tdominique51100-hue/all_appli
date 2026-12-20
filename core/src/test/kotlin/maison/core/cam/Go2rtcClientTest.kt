package maison.core.cam

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class Go2rtcClientTest {
    private lateinit var server: MockWebServer
    @BeforeTest fun setUp() { server = MockWebServer(); server.start() }
    @AfterTest fun tearDown() { server.shutdown() }

    private fun client(user: String = "admin", pass: String = "pw") =
        Go2rtcClient(host = server.hostName, apiPort = server.port, rtspPort = 8554, user = user, password = pass)

    @Test
    fun `lists cameras sorted and pairs sd streams`() = runTest {
        server.enqueue(MockResponse().setBody("""{"salon":{},"salon_sd":{},"entree":{"producers":[]}}"""))
        val cams = client().cameras()
        val req = server.takeRequest()
        assertEquals("/api/streams", req.path)
        assertTrue(req.getHeader("Authorization")!!.startsWith("Basic "))
        assertEquals(listOf("entree", "salon"), cams.map { it.name })
        val host = server.hostName
        assertEquals("rtsp://admin:pw@$host:8554/salon", cams[1].hdUrl)
        assertEquals("rtsp://admin:pw@$host:8554/salon_sd", cams[1].sdUrl)
    }

    @Test
    fun `falls back to hd when no sd`() = runTest {
        server.enqueue(MockResponse().setBody("""{"jardin":{}}"""))
        val cam = client().cameras().single()
        assertEquals(cam.hdUrl, cam.sdUrl)
    }

    @Test
    fun `encodes credentials in rtsp url`() = runTest {
        server.enqueue(MockResponse().setBody("""{"cam 1":{}}"""))
        val cam = client(user = "moi", pass = "p@ss:w/rd é").cameras().single()
        assertEquals("rtsp://moi:p%40ss%3Aw%2Frd%20%C3%A9@${server.hostName}:8554/cam%201", cam.hdUrl)
    }

    @Test
    fun `no credentials gives plain url`() = runTest {
        server.enqueue(MockResponse().setBody("""{"a":{}}"""))
        val cam = client(user = "", pass = "").cameras().single()
        assertEquals("rtsp://${server.hostName}:8554/a", cam.hdUrl)
        assertEquals(null, server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `unauthorized gives readable error`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))
        val e = assertFailsWith<Go2rtcException> { client().cameras() }
        assertTrue(e.message!!.contains("identifiant"))
    }

    @Test
    fun `strips scheme and port from host`() {
        assertEquals("nas.tail1234.ts.net", Go2rtcClient.cleanHost("http://nas.tail1234.ts.net:1984/"))
        assertEquals("100.64.1.2", Go2rtcClient.cleanHost(" 100.64.1.2 "))
    }
}
