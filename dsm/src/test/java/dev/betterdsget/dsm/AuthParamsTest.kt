package dev.betterdsget.dsm

import dev.betterdsget.dsm.api.AuthParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthParamsTest {

    private fun params(version: Int, otp: String? = null, trustDevice: Boolean = true, deviceId: String? = null) =
        AuthParams.build(
            account = "nas",
            password = "secret",
            otp = otp,
            trustDevice = trustDevice,
            deviceId = deviceId,
            deviceName = "Pixel - BetterDSGet",
            version = version,
            clientTimeSeconds = 1_700_000_000,
        ).toMap()

    @Test
    fun `auth version 6 sends device token parameters`() {
        val params = params(version = 6, otp = "123456", deviceId = "did-1")

        assertEquals("SYNO.API.Auth", params["api"])
        assertEquals("login", params["method"])
        assertEquals("DownloadStation", params["session"])
        assertEquals("sid", params["format"])
        assertEquals("123456", params["otp_code"])
        assertEquals("yes", params["enable_device_token"])
        assertEquals("did-1", params["device_id"])
        assertEquals("Pixel - BetterDSGet", params["device_name"])
    }

    @Test
    fun `older auth versions send no device parameters`() {
        val params = params(version = 5, deviceId = "did-1")

        assertFalse("enable_device_token" in params)
        assertFalse("device_id" in params)
        assertFalse("device_name" in params)
    }

    @Test
    fun `trust device can be declined`() {
        val params = params(version = 6, trustDevice = false)

        assertFalse("enable_device_token" in params)
        assertTrue("device_name" in params)
    }

    @Test
    fun `no otp parameter without a code`() {
        assertFalse("otp_code" in params(version = 6, otp = "  "))
    }
}
