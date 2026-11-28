package dev.betterdsget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscoveredNasTest {

    @Test
    fun `ipv4 host keeps a plain address`() {
        val nas = DiscoveredNas("DiskStation", "192.168.1.129", 5001)

        assertEquals("192.168.1.129:5001", nas.address)
        assertEquals(true, nas.secure)
    }

    @Test
    fun `ipv6 host is bracketed for the address field`() {
        val nas = DiscoveredNas("DiskStation", "fe80::1", 5000)

        assertEquals("[fe80::1]:5000", nas.address)
        assertEquals(false, nas.secure)
    }

    @Test
    fun `a custom port leaves the https switch alone`() {
        assertNull(DiscoveredNas("nas", "nas.local", 8443).secure)
    }
}
