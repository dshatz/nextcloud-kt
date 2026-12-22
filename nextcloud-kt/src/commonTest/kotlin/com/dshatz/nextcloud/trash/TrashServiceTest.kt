package com.dshatz.nextcloud.trash

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.TrashEntry
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.json
import com.dshatz.nextcloud.ocsUserJson
import com.dshatz.nextcloud.testCredentials
import com.dshatz.nextcloud.trashMultistatus
import com.dshatz.nextcloud.xml
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class TrashServiceTest {
    private val requests = mutableListOf<HttpRequestData>()

    /** Answers the user id lookup itself; [dav] handles everything else. */
    private fun client(dav: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        NextcloudClient.create(testCredentials, MockEngine { request ->
            if (request.url.encodedPath.startsWith("/ocs/")) return@MockEngine json(ocsUserJson("alice-id"))
            requests += request
            dav(request)
        })

    private val note = TrashEntry("Shopping list.md.d1700000000", "Shopping list.md", "Notes/Shopping list.md", 1_700_000_000, fileId = 42, size = 12)
    private val folder = TrashEntry("Old.d1700000500", "Old", "Old", 1_700_000_500, fileId = 7, size = 2048, folder = true)

    @Test
    fun listSendsPropfindForTheUsersTrash() = runTest {
        client { xml(trashMultistatus("alice-id")) }.trash.list()

        val request = requests.single()
        assertEquals("PROPFIND", request.method.value)
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/alice-id/trash", request.url.toString())
        assertEquals("1", request.headers["Depth"])
        val body = request.body.toByteArray().decodeToString()
        assertContains(body, "<nc:trashbin-original-location/>")
        assertContains(body, """xmlns:nc="http://nextcloud.org/ns"""")
    }

    @Test
    fun listMapsItemsNewestFirstAndSkipsTheTrashItself() = runTest {
        val items = client { xml(trashMultistatus("alice-id", note, folder)) }.trash.list()

        assertEquals(
            listOf(
                TrashItem("Old.d1700000500", "Old", "Old", Instant.fromEpochSeconds(1_700_000_500), isFolder = true, size = 2048, fileId = 7),
                TrashItem(
                    "Shopping list.md.d1700000000", "Shopping list.md", "Notes/Shopping list.md",
                    Instant.fromEpochSeconds(1_700_000_000), isFolder = false, size = 12, fileId = 42,
                ),
            ),
            items,
        )
    }

    @Test
    fun restoreMovesTheItemIntoRestore() = runTest {
        val trash = client { request ->
            if (request.method.value == "PROPFIND") xml(trashMultistatus("alice-id", note)) else respond("", HttpStatusCode.Created)
        }.trash

        trash.restore(trash.list().single())

        val move = requests.last()
        assertEquals("MOVE", move.method.value)
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/alice-id/trash/Shopping%20list.md.d1700000000", move.url.toString())
        assertEquals("https://cloud.example.com/remote.php/dav/trashbin/alice-id/restore/Shopping%20list.md.d1700000000", move.headers["Destination"])
        assertEquals("T", move.headers["Overwrite"])
    }

    @Test
    fun deleteAndEmptySendDelete() = runTest {
        val trash = client { request ->
            if (request.method.value == "PROPFIND") xml(trashMultistatus("alice-id", note)) else respond("", HttpStatusCode.NoContent)
        }.trash

        trash.delete(trash.list().single())
        trash.empty()

        assertEquals(
            listOf(
                "DELETE https://cloud.example.com/remote.php/dav/trashbin/alice-id/trash/Shopping%20list.md.d1700000000",
                "DELETE https://cloud.example.com/remote.php/dav/trashbin/alice-id/trash",
            ),
            requests.drop(1).map { "${it.method.value} ${it.url}" },
        )
    }

    @Test
    fun downloadReturnsFileContent() = runTest {
        val trash = client { request ->
            if (request.method.value == "PROPFIND") xml(trashMultistatus("alice-id", note)) else respond("milk, eggs")
        }.trash

        assertContentEquals("milk, eggs".encodeToByteArray(), trash.download(trash.list().single()))
    }

    @Test
    fun userIdIsLookedUpOnce() = runTest {
        var lookups = 0
        val client = NextcloudClient.create(testCredentials, MockEngine { request ->
            if (request.url.encodedPath.startsWith("/ocs/")) json(ocsUserJson("alice-id")).also { lookups++ }
            else xml(trashMultistatus("alice-id"))
        })

        client.trash.list()
        client.trash.list()

        assertEquals(1, lookups)
    }

    @Test
    fun errorsAreMapped() = runTest {
        assertFailsWith<NextcloudException.Forbidden> {
            client { respond("", HttpStatusCode.Forbidden) }.trash.empty()
        }
        assertFailsWith<NextcloudException.NotFound> {
            client { respond("<d:error xmlns:d=\"DAV:\"/>", HttpStatusCode.NotFound) }.trash.list()
        }
    }
}
