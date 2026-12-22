package com.dshatz.nextcloud.login

import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.http.createHttpClient
import com.dshatz.nextcloud.json
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class LoginFlowTest {
    private val initBody = """{"poll":{"token":"tok","endpoint":"https://cloud.example.com/login/v2/poll"},"login":"https://cloud.example.com/login/v2/flow/abc"}"""
    private val resultBody = """{"server":"https://cloud.example.com","loginName":"alice","appPassword":"secret"}"""
    private val server = ServerUrl.parse("cloud.example.com")

    private fun flow(pollStatuses: List<HttpStatusCode>, pollCalls: MutableList<String> = mutableListOf()): DefaultLoginFlow {
        val remaining = pollStatuses.toMutableList()
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/index.php/login/v2" -> json(initBody)
                "/login/v2/poll" -> {
                    pollCalls += request.body.toByteArray().decodeToString()
                    val status = remaining.removeFirst()
                    if (status == HttpStatusCode.OK) json(resultBody) else respond("", status)
                }
                else -> respond("", HttpStatusCode.NotFound)
            }
        }
        return DefaultLoginFlow(createHttpClient("test", engine = engine), 1.milliseconds, 20.minutes)
    }

    @Test
    fun startReturnsLoginUrl() = runTest {
        val challenge = flow(emptyList()).start(server)
        assertEquals("https://cloud.example.com/login/v2/flow/abc", challenge.loginUrl)
    }

    @Test
    fun pollsPollEndpointWithTokenUntilApproved() = runTest {
        withContext(Dispatchers.Default) {
            val pollCalls = mutableListOf<String>()
            val challenge = flow(listOf(HttpStatusCode.NotFound, HttpStatusCode.NotFound, HttpStatusCode.OK), pollCalls)
                .start(server)

            val credentials = challenge.awaitCredentials()

            assertEquals("alice", credentials.loginName)
            assertEquals("secret", credentials.appPassword)
            assertEquals("https://cloud.example.com", credentials.server.value)
            assertEquals(listOf("token=tok", "token=tok", "token=tok"), pollCalls)
        }
    }

    @Test
    fun nonNotFoundPollErrorsPropagate() = runTest {
        withContext(Dispatchers.Default) {
            val challenge = flow(listOf(HttpStatusCode.InternalServerError)).start(server)

            val error = assertFailsWith<NextcloudException.ServerError> { challenge.awaitCredentials() }

            assertEquals(500, error.status)
        }
    }
}
