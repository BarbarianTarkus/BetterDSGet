package dev.betterdsget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalLinkTest {

    @Test
    fun acceptsOpenedDownloadLinks() {
        assertEquals(
            "magnet:?xt=urn:btih:abc",
            externalLink("android.intent.action.VIEW", "magnet:?xt=urn:btih:abc", null),
        )
        assertEquals(
            "ed2k://|file|a|1|abc|/",
            externalLink("android.intent.action.VIEW", "ed2k://|file|a|1|abc|/", null),
        )
        assertEquals(
            "https://example.com/a.torrent",
            externalLink("android.intent.action.VIEW", "https://example.com/a.torrent", null),
        )
    }

    @Test
    fun leavesFileUrisToTheUploadReader() {
        assertNull(externalLink("android.intent.action.VIEW", "content://media/a.torrent", null))
        assertNull(externalLink("android.intent.action.VIEW", "file:///sdcard/a.torrent", null))
    }

    @Test
    fun trimsSharedText() {
        assertEquals(
            "magnet:?xt=urn:btih:abc",
            externalLink("android.intent.action.SEND", null, "  magnet:?xt=urn:btih:abc \n"),
        )
        assertNull(externalLink("android.intent.action.SEND", null, "   "))
    }
}
