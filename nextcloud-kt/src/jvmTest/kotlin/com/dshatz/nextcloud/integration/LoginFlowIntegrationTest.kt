package com.dshatz.nextcloud.integration

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.testing.DockerNextcloud
import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.http.createHttpClient
import com.dshatz.nextcloud.login.DefaultLoginFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class LoginFlowIntegrationTest {
    private val nextcloud = DockerNextcloud.shared

    private fun loginFlow(timeout: kotlin.time.Duration = 30.seconds): DefaultLoginFlow =
        DefaultLoginFlow(createHttpClient("nextcloud-kt integration test"), 100.milliseconds, timeout)

    @Test
    fun approvedLoginYieldsWorkingCredentials() = runBlocking<Unit> {
        loginFlow().use { flow ->
            val challenge = flow.start(nextcloud.server)
            assertTrue(challenge.loginUrl.startsWith(nextcloud.server.value), challenge.loginUrl)

            val pending = async { challenge.awaitCredentials() }
            delay(500.milliseconds)
            val appPassword = nextcloud.createAppPassword()
            nextcloud.approveLogin(challenge.loginUrl, appPassword)
            val credentials = pending.await()

            assertEquals(Credentials(nextcloud.server, nextcloud.adminLogin, appPassword), credentials)
            NextcloudClient.create(credentials).use { it.notes.list() }
        }
    }

    @Test
    fun unapprovedLoginTimesOut() = runBlocking<Unit> {
        loginFlow(timeout = 1.seconds).use { flow ->
            val challenge = flow.start(nextcloud.server)
            assertFailsWith<NextcloudException.LoginTimeout> { challenge.awaitCredentials() }
        }
    }
}
