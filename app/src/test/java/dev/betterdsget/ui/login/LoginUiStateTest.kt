package dev.betterdsget.ui.login

import dev.betterdsget.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginUiStateTest {

    private fun failed() = LoginUiState(
        address = "nas.local",
        check = ServerCheck.Failed(R.string.login_error_network),
    )

    @Test
    fun `server edit drops a failed check`() {
        val next = failed().withServerEdit { it.copy(address = "other.local") }
        assertEquals(ServerCheck.Idle, next.check)
    }

    @Test
    fun `protocol change drops a failed check`() {
        val next = failed().withServerEdit { it.copy(secure = false) }
        assertEquals(ServerCheck.Idle, next.check)
    }

    @Test
    fun `account edit keeps a failed check`() {
        assertTrue(failed().withServerEdit { it.copy(account = "admin") }.check is ServerCheck.Failed)
    }

    @Test
    fun `typed scheme updates secure and toggling rewrites the address`() {
        val typed = LoginUiState().withAddress("http://10.0.2.2:5000")
        assertFalse(typed.secure)
        assertEquals("https://10.0.2.2:5001", typed.withProtocol(true).address)
        assertTrue(typed.withProtocol(true).secure)
    }

    @Test
    fun `public domain endpoint uses standard https port`() {
        assertEquals(
            "https://dsm.verduguez.com",
            LoginUiState(address = "dsm.verduguez.com", secure = true).endpoint,
        )
        val typed = LoginUiState().withAddress("http://dsm.verduguez.com")
        assertFalse(typed.secure)
        assertEquals("https://dsm.verduguez.com", typed.withProtocol(true).address)
    }

    @Test
    fun `checking blocks another test`() {
        assertFalse(LoginUiState(address = "nas.local", check = ServerCheck.Checking).canTest)
        assertTrue(LoginUiState(address = "nas.local").canTest)
        assertFalse(LoginUiState().canTest)
    }
}
