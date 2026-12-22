package com.dshatz.nextcloud.login

import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.testCredentials
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LoginChallengeTest {

    @Test
    fun pollsEveryIntervalUntilCredentialsArrive() = runTest {
        var calls = 0
        val challenge = PollingLoginChallenge("url", { if (++calls == 3) testCredentials else null }, 1.seconds, 20.minutes)

        assertEquals(testCredentials, challenge.awaitCredentials())

        assertEquals(3, calls)
        assertEquals(2_000L, testScheduler.currentTime)
    }

    @Test
    fun timesOutWhenNeverApproved() = runTest {
        val challenge = PollingLoginChallenge("url", { null }, 1.seconds, 20.minutes)

        assertFailsWith<NextcloudException.LoginTimeout> { challenge.awaitCredentials() }

        assertEquals(20 * 60 * 1_000L, testScheduler.currentTime)
    }
}
