package com.dshatz.nextcloud.user

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.json
import com.dshatz.nextcloud.testCredentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class UserServiceTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        NextcloudClient.create(testCredentials, MockEngine { request ->
            requests += request
            handler(request)
        })

    private fun userJson(data: String) = """{"ocs":{"meta":{"status":"ok","statuscode":200},"data":$data}}"""

    @Test
    fun currentCallsOcsWithApiHeader() = runTest {
        client { json(userJson("""{"id":"alice","display-name":"Alice Liddell","email":"alice@example.com"}""")) }
            .user.current()

        val request = requests.single()
        assertEquals("https://cloud.example.com/ocs/v2.php/cloud/user?format=json", request.url.toString())
        assertEquals("true", request.headers["OCS-APIRequest"])
        assertEquals("Basic YWxpY2U6YXBwLXNlY3JldA==", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun mapsProfile() = runTest {
        val user = client {
            json(userJson("""{"id":"alice","display-name":"Alice Liddell","email":"alice@example.com","quota":{"used":1}}"""))
        }.user.current()

        assertEquals(UserProfile("alice", "Alice Liddell", "alice@example.com"), user)
    }

    @Test
    fun fallsBackToIdWithoutDisplayNameAndDropsBlankEmail() = runTest {
        val user = client { json(userJson("""{"id":"alice","display-name":"","email":""}""")) }.user.current()

        assertEquals("alice", user.displayName)
        assertNull(user.email)
    }

    @Test
    fun avatarReturnsImageBytes() = runTest {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
        val bytes = client {
            respond(png, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "image/png"))
        }.user.avatar("john doe", 64)

        assertContentEquals(png, bytes)
        assertEquals("https://cloud.example.com/index.php/avatar/john%20doe/64", requests.single().url.toString())
    }

    @Test
    fun revokedCredentialsAreReported() = runTest {
        assertFailsWith<NextcloudException.Unauthorized> {
            client { respond("", HttpStatusCode.Unauthorized) }.user.current()
        }
    }
}
