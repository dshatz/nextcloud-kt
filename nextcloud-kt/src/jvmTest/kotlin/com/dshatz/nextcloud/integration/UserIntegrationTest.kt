package com.dshatz.nextcloud.integration

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.testing.DockerNextcloud
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UserIntegrationTest {
    private val nextcloud = DockerNextcloud.shared
    private val client = NextcloudClient.create(nextcloud.credentials())

    @AfterTest
    fun tearDown() = client.close()

    @Test
    fun loadsCurrentUser() = runBlocking {
        val user = client.user.current()

        assertEquals(nextcloud.adminLogin, user.id)
        assertTrue(user.displayName.isNotBlank())
    }

    @Test
    fun loadsGeneratedAvatarAsPng() = runBlocking {
        val bytes = client.user.avatar(nextcloud.adminLogin, 64)

        val pngSignature = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())
        assertTrue(bytes.size > pngSignature.size && bytes.copyOf(4).contentEquals(pngSignature), "Not a PNG: ${bytes.size} bytes")
    }
}
