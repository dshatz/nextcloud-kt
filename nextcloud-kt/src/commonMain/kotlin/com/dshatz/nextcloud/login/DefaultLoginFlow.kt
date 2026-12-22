package com.dshatz.nextcloud.login

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.http.NextcloudException
import de.jensklingenberg.ktorfit.Ktorfit
import io.ktor.client.HttpClient
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class DefaultLoginFlow(
    private val httpClient: HttpClient,
    private val pollInterval: Duration = 1.seconds,
    private val timeout: Duration = 20.minutes,
) : LoginFlow {

    override suspend fun start(server: ServerUrl): LoginChallenge {
        val api = Ktorfit.Builder()
            .baseUrl("$server/index.php/")
            .httpClient(httpClient)
            .build()
            .createLoginFlowApi()
        val init = api.start()
        return PollingLoginChallenge(
            loginUrl = init.login,
            pollOnce = { api.pollOnce(init.poll.endpoint, init.poll.token) },
            pollInterval = pollInterval,
            timeout = timeout,
        )
    }

    override fun close(): Unit = httpClient.close()

    private suspend fun LoginFlowApi.pollOnce(endpoint: String, token: String): Credentials? =
        try {
            val result = poll(endpoint, token)
            Credentials(ServerUrl.parse(result.server), result.loginName, result.appPassword)
        } catch (_: NextcloudException.NotFound) {
            null
        }
}
