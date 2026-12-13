package dev.betterdsget.ui.rss

import dev.betterdsget.dsm.api.RssFeed
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedStatsRequestsTest {

    private val feed = RssFeed(id = 7, last_update = 100)

    @Test
    fun `a feed is fetched once per update`() {
        val requests = FeedStatsRequests()

        assertTrue(requests.claim(feed))
        assertFalse(requests.claim(feed))
        requests.finish(feed)
        assertFalse(requests.claim(feed))
    }

    @Test
    fun `a feed is fetched again after it was updated`() {
        val requests = FeedStatsRequests()
        requests.claim(feed)
        requests.finish(feed)

        assertTrue(requests.claim(feed.copy(last_update = 200)))
    }

    @Test
    fun `a feed that was never updated is cached too`() {
        val fresh = RssFeed(id = 3)
        val requests = FeedStatsRequests()

        assertTrue(requests.claim(fresh))
        requests.finish(fresh)
        assertFalse(requests.claim(fresh))
    }

    @Test
    fun `a failed fetch frees the feed for a later attempt`() {
        val requests = FeedStatsRequests()

        assertTrue(requests.claim(feed))
        requests.fail(feed.id)
        assertTrue(requests.claim(feed))
    }
}