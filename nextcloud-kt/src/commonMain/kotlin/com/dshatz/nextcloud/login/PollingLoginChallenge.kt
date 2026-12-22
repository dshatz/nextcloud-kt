package com.dshatz.nextcloud.login

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.http.NextcloudException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

internal class PollingLoginChallenge(
    override val loginUrl: String,
    private val pollOnce: suspend () -> Credentials?,
    private val pollInterval: Duration,
    private val timeout: Duration,
) : LoginChallenge {
    override suspend fun awaitCredentials(): Credentials =
        withTimeoutOrNull(timeout) {
            var credentials = pollOnce()
            while (credentials == null) {
                delay(pollInterval)
                credentials = pollOnce()
            }
            credentials
        } ?: throw NextcloudException.LoginTimeout()
}
