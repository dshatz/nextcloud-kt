package com.dshatz.nextcloud.http

import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextcloud.json
import com.dshatz.nextcloud.testCredentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HttpLoggingTest {
    private val lines = mutableListOf<String>()
    private val logger = object : Logger {
        override fun log(message: String) {
            lines += message
        }
    }

    private suspend fun call(logging: HttpLogging) {
        val engine = MockEngine { json("""{"secret":"note body"}""") }
        createHttpClient("test", testCredentials, engine, logging, logger).use { client ->
            client.get("https://cloud.example.com/notes").bodyAsText()
        }
    }

    private val logged get() = lines.joinToString("\n")

    @Test
    fun noneLogsNothing() = runTest {
        call(HttpLogging.None)

        assertTrue(lines.isEmpty())
    }

    @Test
    fun basicLogsRequestLineOnly() = runTest {
        call(HttpLogging.Basic)

        assertTrue("https://cloud.example.com/notes" in logged)
        assertFalse("User-Agent" in logged)
        assertFalse("note body" in logged)
    }

    @Test
    fun headersAreLoggedButAuthorizationIsRedacted() = runTest {
        call(HttpLogging.Headers)

        assertTrue("User-Agent" in logged)
        assertTrue("Authorization: ***" in logged, logged)
        assertFalse("YWxpY2U6c2VjcmV0" in logged, logged)
        assertFalse("note body" in logged)
    }

    @Test
    fun bodyLevelIncludesBodyButStillRedactsAuthorization() = runTest {
        call(HttpLogging.Body)

        assertTrue("note body" in logged)
        assertFalse("YWxpY2U6c2VjcmV0" in logged)
    }

    @Test
    fun appPasswordNeverAppearsInHeaderLogs() = runTest {
        call(HttpLogging.Headers)

        assertEquals(0, lines.count { testCredentials.appPassword in it })
    }
}
