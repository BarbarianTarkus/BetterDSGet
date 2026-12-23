package dev.betterdsget.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTimeoutTest {

    @Test
    fun `no background timestamp never relocks`() {
        assertFalse(shouldRelock(null, 10_000, LockTimeout.IMMEDIATELY))
        assertFalse(shouldRelock(null, 10_000, LockTimeout.FIVE_MINUTES))
    }

    @Test
    fun `elapsed background time is compared to the selected timeout`() {
        assertTrue(shouldRelock(1_000, 1_000, LockTimeout.IMMEDIATELY))
        assertFalse(shouldRelock(1_000, 60_999, LockTimeout.ONE_MINUTE))
        assertTrue(shouldRelock(1_000, 61_000, LockTimeout.ONE_MINUTE))
        assertFalse(shouldRelock(1_000, 300_999, LockTimeout.FIVE_MINUTES))
        assertTrue(shouldRelock(1_000, 301_000, LockTimeout.FIVE_MINUTES))
    }
}
