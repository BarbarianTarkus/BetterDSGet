package dev.betterdsget.dsm

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress

class DsmClientTest {

    private lateinit var server: HttpServer
    private lateinit var client: DsmClient
    private var authResponse = """{"success":true,"data":{"sid":"sid-1","did":"did-1"}}"""
    private val requestBodies = mutableListOf<String>()

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/webapi/") { exchange -> exchange.respond(route(exchange)) }
        server.start()
        client = DsmClient(
            address = SynoAddress(secure = false, host = "127.0.0.1", port = server.address.port, path = ""),
            http = OkHttpClient(),
        )
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun route(exchange: HttpExchange): String {
        val body = exchange.requestBody.readBytes().decodeToString()
        requestBodies += body
        return when (exchange.requestURI.path) {
            "/webapi/query.cgi" -> ApiInfoJson
            "/webapi/auth.cgi" -> {
                exchange.responseHeaders.add("Set-Cookie", "id=sid-1; Path=/")
                authResponse
            }
            else -> """{"success":true,"data":{}}"""
        }
    }

    @Test
    fun `probe then login returns the device token`() = runTest {
        client.loadApiInfo()
        val did = client.login(
            account = "nas",
            password = "secret",
            otp = null,
            trustDevice = true,
            deviceId = null,
            deviceName = "Pixel - BetterDSGet",
        )

        assertEquals("did-1", did)
        assertEquals("sid-1", client.sessionId)
        assertTrue(client.hasDownloadStation)
        assertEquals(6, client.authMaxVersion)
        assertTrue(requestBodies.last().contains("enable_device_token=yes"))
    }

    @Test
    fun `login errors surface their dsm code`() = runTest {
        authResponse = """{"success":false,"error":{"code":400}}"""

        val failure = runCatching {
            client.login("nas", "secret", null, true, null, "Pixel - BetterDSGet")
        }.exceptionOrNull()

        assertEquals(DsmException.AUTH_INVALID_CREDENTIALS, (failure as DsmException).code)
    }

    @Test
    fun `address without download station is reported`() = runTest {
        withoutDownloadStation = true

        val failure = runCatching { client.loadApiInfo() }.exceptionOrNull()

        assertTrue(failure is DownloadStationMissingException)
    }

    private fun HttpExchange.respond(text: String) {
        val bytes = text.toByteArray()
        sendResponseHeaders(200, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    }

    private var withoutDownloadStation = false

    private val ApiInfoJson: String
        get() = if (withoutDownloadStation) {
            """{"success":true,"data":{"SYNO.API.Auth":{"path":"auth.cgi","minVersion":1,"maxVersion":6}}}"""
        } else {
            """{"success":true,"data":{
                "SYNO.API.Auth":{"path":"auth.cgi","minVersion":1,"maxVersion":6},
                "SYNO.DownloadStation.Info":{"path":"entry.cgi","minVersion":1,"maxVersion":8},
                "SYNO.Core.Desktop.Timeout":{"path":"entry.cgi","minVersion":1,"maxVersion":1}
            }}"""
        }
}
