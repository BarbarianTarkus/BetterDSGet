package dev.betterdsget.dsm

import org.junit.Assert.assertEquals
import org.junit.Test

class SynoAddressParserTest {

    @Test
    fun bareHostUsesDsmDefaults() {
        assertEquals("https://nas.local:5001", SynoAddressParser.parse("nas.local").baseUrl)
        assertEquals("http://nas.local:5000", SynoAddressParser.parse("nas.local", secure = false).baseUrl)
    }

    @Test
    fun explicitPortAndPathAreKept() {
        val address = SynoAddressParser.parse("https://nas.local:4443/dsm/")
        assertEquals("nas.local", address.host)
        assertEquals(4443, address.port)
        assertEquals("dsm", address.path)
        assertEquals("https://nas.local:4443/dsm", address.baseUrl)
    }

    @Test
    fun schemeInTextWinsOverFlag() {
        assertEquals("http://nas.local:5000", SynoAddressParser.parse("http://nas.local", secure = true).baseUrl)
    }

    @Test
    fun ipv6IsBracketed() {
        assertEquals("https://[fe80::1]:5001", SynoAddressParser.parse("fe80::1").baseUrl)
        assertEquals("https://[fe80::1]:5000", SynoAddressParser.parse("[fe80::1]:5000").baseUrl)
    }

    @Test
    fun invalidPortFallsBackToDefault() {
        assertEquals("https://nas.local:5001", SynoAddressParser.parse("nas.local:abc").baseUrl)
        assertEquals("https://nas.local:5001", SynoAddressParser.parse("nas.local:99999").baseUrl)
    }

    @Test
    fun whitespaceIsIgnored() {
        assertEquals("https://nas.local:5001", SynoAddressParser.parse("  nas.local  ").baseUrl)
    }
}
