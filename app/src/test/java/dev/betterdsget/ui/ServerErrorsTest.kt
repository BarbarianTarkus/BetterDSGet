package dev.betterdsget.ui

import dev.betterdsget.R
import dev.betterdsget.dsm.DsmException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerErrorsTest {

    @Test
    fun `download station error codes use the original DS get messages`() {
        assertEquals(R.string.error_operation_failed, dsmErrorRes(400))
        assertEquals(R.string.error_dest_denied, dsmErrorRes(402))
        assertEquals(R.string.error_dest_not_exist, dsmErrorRes(403))
        assertEquals(R.string.error_no_default_destination, dsmErrorRes(406))
        assertEquals(R.string.error_duplicate_task, dsmErrorRes(409))
        assertEquals(R.string.error_invalid_url, dsmErrorRes(501))
        assertEquals(R.string.error_operation_failed, dsmErrorRes(1915))
    }

    @Test
    fun `unknown code keeps the number as a clue`() {
        val message = dsmErrorMessage(9999)
        assertEquals(R.string.login_error_server_code, message.res)
        assertEquals(9999, message.code)

        val known = dsmErrorMessage(402)
        assertEquals(R.string.error_dest_denied, known.res)
        assertNull(known.code)
    }

    @Test
    fun `auth errors use auth meanings for the shared 400-411 range`() {
        assertEquals(R.string.login_error_credentials, authErrorRes(400))
        assertEquals(R.string.login_error_no_permission, authErrorRes(402))
        assertEquals(R.string.login_error_port_invalid, authErrorRes(405))
        assertEquals(R.string.login_error_password_expired, authErrorRes(408))
        assertEquals(R.string.login_error_password_expired, authErrorRes(409))
        assertEquals(R.string.login_error_account_locked, authErrorRes(411))
    }

    @Test
    fun `task error detail matches DS get task error constants`() {
        assertEquals(R.string.task_error_broken_link, taskErrorRes("broken_link"))
        assertEquals(R.string.task_error_private_video, taskErrorRes("private_video"))
        assertEquals(R.string.task_error_ftp_encryption, taskErrorRes("ftp_encryption_not_supported_type"))
        assertEquals(R.string.task_error_extract_failed, taskErrorRes("extract_failed_wrong_password"))
        assertEquals(
            R.string.task_error_extract_failed_folder_not_exist,
            taskErrorRes("extract_failed_folder_not_exist"),
        )
        assertEquals(R.string.task_error_nzb_missing_article, taskErrorRes("nzb_missing_article"))
        assertNull(taskErrorRes("some_new_server_error"))
        assertNull(taskErrorRes(null))
    }

    @Test
    fun `throwable mapping keeps network failures recognizable`() {
        assertEquals(R.string.login_error_network, java.io.IOException().toErrorMessage().res)
        assertEquals(R.string.error_dest_not_exist, DsmException(403).toErrorMessage().res)
    }
}
