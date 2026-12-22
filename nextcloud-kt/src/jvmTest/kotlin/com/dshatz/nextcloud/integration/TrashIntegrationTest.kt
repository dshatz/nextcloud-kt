package com.dshatz.nextcloud.integration

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.notes.NoteDraft
import com.dshatz.nextcloud.testing.DockerNextcloud
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrashIntegrationTest {
    private val client = NextcloudClient.create(DockerNextcloud.shared.credentials())
    private val notes = client.notes
    private val trash = client.trash

    @BeforeTest
    fun emptyTrash() = runBlocking {
        notes.list().forEach { notes.delete(it.id) }
        trash.empty()
    }

    @AfterTest
    fun tearDown() = client.close()

    @Test
    fun deletedNoteAppearsInTrashWithItsContent() = runBlocking<Unit> {
        val note = notes.create(NoteDraft(title = "Groceries", content = "milk, eggs", category = "home"))
        notes.delete(note.id)

        val item = trash.list().single { it.name == "Groceries.md" }
        assertEquals("Notes/home/Groceries.md", item.originalPath)
        assertFalse(item.isFolder)
        assertEquals("milk, eggs", trash.download(item).decodeToString())

        val trashed = notes.trashed().single()
        assertEquals("Groceries", trashed.title)
        assertEquals("home", trashed.category)
        assertEquals(item, trashed.item)
    }

    @Test
    fun restoredNoteIsBackInNotes() = runBlocking<Unit> {
        val note = notes.create(NoteDraft(title = "Comeback", content = "still here"))
        notes.delete(note.id)

        trash.restore(notes.trashed().single().item)

        val restored = notes.list().single { it.title == "Comeback" }
        assertEquals("still here", restored.content)
        assertTrue(notes.trashed().isEmpty())
    }

    @Test
    fun trashedItemKeepsTheFileId() = runBlocking<Unit> {
        val note = notes.create(NoteDraft(title = "Tracked", content = "x"))
        notes.delete(note.id)

        val item = notes.trashed().single().item
        assertEquals(note.id, item.fileId)
        trash.restore(item)
        assertEquals(note.id, notes.list().single { it.title == "Tracked" }.id)
    }

    @Test
    fun restoringOverAnExistingNoteKeepsBoth() = runBlocking<Unit> {
        val original = notes.create(NoteDraft(title = "Twin", content = "old"))
        notes.delete(original.id)
        notes.create(NoteDraft(title = "Twin", content = "new"))

        trash.restore(notes.trashed().single().item)

        val byTitle = notes.list().associate { it.title to it.content }
        assertEquals("new", byTitle["Twin"])
        assertEquals("old", byTitle["Twin (restored)"])
    }

    @Test
    fun deleteAndEmptyRemovePermanently() = runBlocking<Unit> {
        val first = notes.create(NoteDraft(title = "First", content = "1"))
        val second = notes.create(NoteDraft(title = "Second", content = "2"))
        val third = notes.create(NoteDraft(title = "Third", content = "3"))
        listOf(first, second, third).forEach { notes.delete(it.id) }

        trash.delete(trash.list().single { it.name == "First.md" })
        val remaining = trash.list().map { it.name }
        assertFalse("First.md" in remaining)
        assertContains(remaining, "Second.md")

        trash.empty()
        assertTrue(trash.list().isEmpty())
    }
}
