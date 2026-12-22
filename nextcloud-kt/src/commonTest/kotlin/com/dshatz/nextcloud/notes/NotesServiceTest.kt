package com.dshatz.nextcloud.notes

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.json
import com.dshatz.nextcloud.noteJson
import com.dshatz.nextcloud.testCredentials
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class NotesServiceTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        NextcloudClient.create(testCredentials, MockEngine { request ->
            requests += request
            handler(request)
        })

    @Test
    fun sendsBasicAuthToNotesBaseUrl() = runTest {
        client { json("[]") }.notes.list()

        val request = requests.single()
        assertEquals("https://cloud.example.com/index.php/apps/notes/api/v1/notes", request.url.toString().substringBefore('?'))
        assertEquals("Basic YWxpY2U6YXBwLXNlY3JldA==", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun mapsNoteAndIgnoresInternalFields() = runTest {
        val note = client { json(noteJson(7, title = "Groceries")) }.notes.get(7)

        assertEquals(7, note.id)
        assertEquals("Groceries", note.title)
        assertEquals("etag7", note.etag)
        assertEquals(Instant.fromEpochSeconds(1_700_000_000), note.modified)
    }

    @Test
    fun listFollowsChunkCursor() = runTest {
        val notes = client { request ->
            when (request.url.parameters["chunkCursor"]) {
                null -> json("[${noteJson(1)}]", headers = arrayOf("X-Notes-Chunk-Cursor" to "next"))
                "next" -> json("[${noteJson(2)}]")
                else -> respond("", HttpStatusCode.BadRequest)
            }
        }.notes.list()

        assertEquals(listOf(1L, 2L), notes.map { it.id })
        assertEquals(2, requests.size)
    }

    @Test
    fun listIgnoresPrunedStubsInLastChunk() = runTest {
        val notes = client { request ->
            when (request.url.parameters["chunkCursor"]) {
                null -> json("[${noteJson(1)},${noteJson(2)}]", headers = arrayOf("X-Notes-Chunk-Cursor" to "next"))
                else -> json("[${noteJson(3)},{\"id\":1},{\"id\":2}]")
            }
        }.notes.list()

        assertEquals(listOf(1L, 2L, 3L), notes.map { it.id })
        assertEquals(listOf("Note 1", "Note 2", "Note 3"), notes.map { it.title })
    }

    @Test
    fun changesSinceSeparatesChangedNotesFromAllServerIds() = runTest {
        val changes = client { request ->
            assertEquals("1000", request.url.parameters["pruneBefore"])
            json("[${noteJson(3)},{\"id\":1},{\"id\":2}]", headers = arrayOf("Last-Modified" to "Thu, 01 Jan 1970 00:33:20 GMT"))
        }.notes.changesSince(1000)

        assertEquals(listOf(3L), changes.changed.map { it.id })
        assertEquals(setOf(1L, 2L, 3L), changes.serverIds)
        assertEquals(2000L, changes.token)
    }

    @Test
    fun changesSinceWithoutTokenSendsNoPruneBeforeAndToleratesMissingLastModified() = runTest {
        val changes = client { json("[${noteJson(1)}]") }.notes.changesSince(null)

        assertNull(requests.single().url.parameters["pruneBefore"])
        assertNull(changes.token)
        assertEquals(1, changes.changed.size)
    }

    @Test
    fun changesSinceTakesTokenFromFirstChunk() = runTest {
        val changes = client { request ->
            if (request.url.parameters["chunkCursor"] == null) {
                json("[${noteJson(1)}]", headers = arrayOf("X-Notes-Chunk-Cursor" to "next", "Last-Modified" to "Thu, 01 Jan 1970 00:16:40 GMT"))
            } else {
                json("[{\"id\":1}]", headers = arrayOf("Last-Modified" to "Thu, 01 Jan 1970 01:06:40 GMT"))
            }
        }.notes.changesSince(null)

        assertEquals(1000L, changes.token)
    }

    @Test
    fun listPassesCategory() = runTest {
        client { json("[]") }.notes.list(category = "recipes")
        assertEquals("recipes", requests.single().url.parameters["category"])
    }

    @Test
    fun createSendsOnlyProvidedFields() = runTest {
        client { json(noteJson(1)) }.notes.create(NoteDraft(title = "T", content = "C"))

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("""{"title":"T","content":"C"}""", request.body.toByteArray().decodeToString())
    }

    @Test
    fun updateSendsIfMatchEtag() = runTest {
        val service = client { json(noteJson(3)) }.notes
        val note = service.get(3)

        service.update(note, NoteDraft(content = "new"))

        val request = requests.last()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("\"etag3\"", request.headers[HttpHeaders.IfMatch])
        assertEquals("""{"content":"new"}""", request.body.toByteArray().decodeToString())
    }

    @Test
    fun staleUpdateThrowsConflictWithServerNote() = runTest {
        val service = client { request ->
            if (request.method == HttpMethod.Put) json(noteJson(3, title = "Server", etag = "fresh"), HttpStatusCode.PreconditionFailed)
            else json(noteJson(3))
        }.notes

        val error = assertFailsWith<NoteConflictException> { service.update(service.get(3), NoteDraft(title = "Mine")) }

        assertEquals("Server", error.serverNote.title)
        assertEquals("fresh", error.serverNote.etag)
    }

    @Test
    fun deleteCallsDeleteEndpoint() = runTest {
        client { respond("", HttpStatusCode.OK) }.notes.delete(9)

        val request = requests.single()
        assertEquals(HttpMethod.Delete, request.method)
        assertEquals("/index.php/apps/notes/api/v1/notes/9", request.url.encodedPath)
        assertNull(request.headers[HttpHeaders.IfMatch])
    }

    @Test
    fun mapsErrorStatuses() = runTest {
        suspend fun failure(status: HttpStatusCode): Throwable =
            assertFailsWith<NextcloudException> { client { respond("", status) }.notes.get(1) }

        assertIs<NextcloudException.Unauthorized>(failure(HttpStatusCode.Unauthorized))
        assertIs<NextcloudException.NotFound>(failure(HttpStatusCode.NotFound))
        assertIs<NextcloudException.Forbidden>(failure(HttpStatusCode.Forbidden))
        assertIs<NextcloudException.Locked>(failure(HttpStatusCode.Locked))
        assertIs<NextcloudException.InsufficientStorage>(failure(HttpStatusCode.InsufficientStorage))
        assertIs<NextcloudException.ServerError>(failure(HttpStatusCode.InternalServerError))
    }
}
