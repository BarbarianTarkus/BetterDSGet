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
        // A typed 5000 means plain HTTP, unless the scheme says otherwise.
        assertEquals("http://[fe80::1]:5000", SynoAddressParser.parse("[fe80::1]:5000").baseUrl)
        assertEquals("https://[fe80::1]:5000", SynoAddressParser.parse("https://[fe80::1]:5000").baseUrl)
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

    @Test
    fun publicDomainUsesStandardWebPorts() {
        assertEquals("https://dsm.verduguez.com", SynoAddressParser.parse("dsm.verduguez.com").baseUrl)
        assertEquals("http://dsm.verduguez.com", SynoAddressParser.parse("dsm.verduguez.com", secure = false).baseUrl)
        assertEquals("https://dsm.verduguez.com/dsm", SynoAddressParser.parse("https://dsm.verduguez.com/dsm/").baseUrl)
        assertEquals(443, SynoAddressParser.parse("dsm.verduguez.com").port)
        assertEquals(8443, SynoAddressParser.parse("dsm.verduguez.com:8443").port)
        assertEquals("https://dsm.verduguez.com:8443", SynoAddressParser.parse("dsm.verduguez.com:8443").baseUrl)
    }

    @Test
    fun localHostsKeepDsmPorts() {
        assertEquals("https://nas.local:5001", SynoAddressParser.parse("nas.local").baseUrl)
        assertEquals("http://nas.local:5000", SynoAddressParser.parse("nas.local", secure = false).baseUrl)
        assertEquals("https://192.168.1.10:5001", SynoAddressParser.parse("192.168.1.10").baseUrl)
        assertEquals("http://192.168.1.10:5000", SynoAddressParser.parse("192.168.1.10", secure = false).baseUrl)
        assertEquals("https://nas:5001", SynoAddressParser.parse("nas").baseUrl)
    }

    @Test
    fun typedStandardPortDecidesScheme() {
        assertEquals("https://dsm.verduguez.com", SynoAddressParser.parse("dsm.verduguez.com:443", secure = false).baseUrl)
        assertEquals("http://dsm.verduguez.com", SynoAddressParser.parse("dsm.verduguez.com:80", secure = true).baseUrl)
        assertEquals("dsm.verduguez.com:80", SynoAddressParser.withProtocol("dsm.verduguez.com:443", secure = false))
        assertEquals("dsm.verduguez.com:443", SynoAddressParser.withProtocol("dsm.verduguez.com:80", secure = true))
        assertEquals("https://dsm.verduguez.com", SynoAddressParser.withProtocol("http://dsm.verduguez.com", secure = true))
    }

    @Test
    fun withProtocolSwapsSchemeAndDsmPorts() {
        assertEquals("https://10.0.2.2:5001", SynoAddressParser.withProtocol("http://10.0.2.2:5000", secure = true))
        assertEquals("http://10.0.2.2:5000", SynoAddressParser.withProtocol("https://10.0.2.2:5001", secure = false))
        assertEquals("nas.local:8001/dsm", SynoAddressParser.withProtocol("nas.local:8000/dsm", secure = true))
        assertEquals("[fe80::1]:5001", SynoAddressParser.withProtocol("[fe80::1]:5000", secure = true))
        assertEquals("https://nas.local:4443", SynoAddressParser.withProtocol("http://nas.local:4443", secure = true))
        assertEquals("nas.local", SynoAddressParser.withProtocol("nas.local", secure = false))
    }

    @Test
    fun typedDsmPortDecidesScheme() {
        assertEquals("https://192.168.1.129:5001", SynoAddressParser.parse("192.168.1.129:5001", secure = false).baseUrl)
        assertEquals("http://nas.local:5000", SynoAddressParser.parse("nas.local:5000", secure = true).baseUrl)
        assertEquals("https://nas.local:8001", SynoAddressParser.parse("nas.local:8001", secure = false).baseUrl)
        // An explicit scheme still wins, and a non-standard port keeps the toggle.
        assertEquals("http://nas.local:5001", SynoAddressParser.parse("http://nas.local:5001").baseUrl)
        assertEquals("https://nas.local:4433", SynoAddressParser.parse("nas.local:4433").baseUrl)
        assertEquals("http://nas.local:4433", SynoAddressParser.parse("nas.local:4433", secure = false).baseUrl)
    }
}
