package dev.betterdsget.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizeUrlTest {

    @Test
    fun keepsExplicitSchemes() {
        assertEquals("https://example.com/a", normalizeUrl("https://example.com/a"))
        assertEquals("magnet:?xt=urn:btih:abc", normalizeUrl("magnet:?xt=urn:btih:abc"))
    }

    @Test
    fun localTargetsUsePlainHttp() {
        assertEquals("http://10.0.2.2:8123/", normalizeUrl("10.0.2.2:8123/"))
        assertEquals("http://localhost:5000", normalizeUrl("localhost:5000"))
        assertEquals("http://192.168.1.129", normalizeUrl("192.168.1.129"))
    }

    @Test
    fun publicHostsUseHttps() {
        assertEquals("https://example.com", normalizeUrl("example.com"))
        assertEquals("https://nas.example.com:5001/", normalizeUrl("nas.example.com:5001/"))
    }

    @Test
    fun blankStaysBlank() {
        assertEquals("", normalizeUrl("   "))
    }
}
