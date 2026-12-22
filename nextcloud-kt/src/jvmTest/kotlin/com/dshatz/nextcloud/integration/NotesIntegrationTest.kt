package com.dshatz.nextcloud.integration

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.testing.DockerNextcloud
import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.notes.NoteConflictException
import com.dshatz.nextcloud.notes.NoteDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class NotesIntegrationTest {
    private val nextcloud = DockerNextcloud.shared
    private val client = NextcloudClient.create(nextcloud.credentials())
    private val notes = client.notes

    @AfterTest
    fun tearDown() = runBlocking<Unit> {
        notes.list().forEach { notes.delete(it.id) }
        client.close()
    }

    @Test
    fun crudRoundTrip() = runBlocking<Unit> {
        val created = notes.create(NoteDraft(title = "Groceries", content = "milk", category = "home/shopping", favorite = true))

        assertEquals("Groceries", created.title)
        assertEquals("home/shopping", created.category)
        assertTrue(created.favorite)
        assertFalse(created.readOnly)
        assertEquals(created, notes.get(created.id))
        assertContains(notes.list().map { it.id }, created.id)
        assertEquals(listOf(created.id), notes.list(category = "home/shopping").map { it.id })

        val updated = notes.update(created, NoteDraft(content = "milk, eggs"))

        assertEquals("milk, eggs", updated.content)
        assertEquals("Groceries", updated.title)
        assertTrue(updated.etag != created.etag)

        notes.delete(created.id)
        assertFailsWith<NextcloudException.NotFound> { notes.get(created.id) }
    }

    @Test
    fun favoriteOnlyUpdateKeepsOtherFields() = runBlocking<Unit> {
        val created = notes.create(NoteDraft(title = "Pin me", content = "body"))

        val pinned = notes.update(created, NoteDraft(favorite = true))

        assertTrue(pinned.favorite)
        assertEquals("Pin me", pinned.title)
        assertEquals("body", pinned.content)
        assertFalse(notes.update(pinned, NoteDraft(favorite = false)).favorite)
    }

    @Test
    fun changesSinceReportsUpdatesAndDeletions() = runBlocking<Unit> {
        val kept = notes.create(NoteDraft(title = "Kept", content = "k"))
        val removed = notes.create(NoteDraft(title = "Removed", content = "r"))
        val first = notes.changesSince(null)
        assertEquals(setOf(kept.id, removed.id), first.serverIds)
        assertNotNull(first.token)
        delay(1_500)

        val edited = notes.update(kept, NoteDraft(content = "k2"))
        notes.delete(removed.id)
        val second = notes.changesSince(first.token)

        assertEquals(setOf(kept.id), second.serverIds)
        assertEquals("k2", second.changed.single { it.id == kept.id }.content)
        assertEquals(edited.etag, second.changed.single { it.id == kept.id }.etag)
    }

    @Test
    fun staleUpdateIsRejectedWithServerState() = runBlocking<Unit> {
        val original = notes.create(NoteDraft(title = "Shared", content = "v1"))
        val remoteEdit = notes.update(original, NoteDraft(content = "v2"))

        val conflict = assertFailsWith<NoteConflictException> {
            notes.update(original, NoteDraft(content = "v3"))
        }

        assertEquals("v2", conflict.serverNote.content)
        assertEquals(remoteEdit.etag, conflict.serverNote.etag)
        assertEquals("v2", notes.get(original.id).content)
    }

    @Test
    fun listFollowsChunksBeyondOnePage() = runBlocking<Unit> {
        val ids = (1..101).map { notes.create(NoteDraft(title = "Bulk $it", content = "n$it")).id }

        val listed = notes.list().map { it.id }

        assertEquals(ids.toSet(), listed.toSet())
        assertEquals(listed.size, listed.toSet().size)
    }

    @Test
    fun invalidCredentialsAreUnauthorized() = runBlocking<Unit> {
        val wrong = Credentials(nextcloud.server, nextcloud.adminLogin, "not-a-valid-app-password")
        NextcloudClient.create(wrong).use { bad ->
            assertFailsWith<NextcloudException.Unauthorized> { bad.notes.list() }
        }
    }
}
