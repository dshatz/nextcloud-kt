package com.dshatz.nextcloud.notes

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.TrashEntry
import com.dshatz.nextcloud.json
import com.dshatz.nextcloud.ocsUserJson
import com.dshatz.nextcloud.testCredentials
import com.dshatz.nextcloud.trashMultistatus
import com.dshatz.nextcloud.xml
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TrashedNotesTest {

    private fun client(notesPath: String, fileSuffix: String, vararg trash: TrashEntry) =
        NextcloudClient.create(testCredentials, MockEngine { request ->
            when {
                request.url.encodedPath.startsWith("/ocs/") -> json(ocsUserJson("alice"))
                request.url.encodedPath.endsWith("/settings") -> json("""{"notesPath":"$notesPath","fileSuffix":"$fileSuffix","noteMode":"rich"}""")
                else -> xml(trashMultistatus("alice", *trash))
            }
        })

    private fun entry(path: String, time: Long = 1_700_000_000, folder: Boolean = false): TrashEntry {
        val name = path.substringAfterLast('/')
        return TrashEntry("$name.d$time", name, path, time, fileId = time, folder = folder)
    }

    @Test
    fun keepsNoteFilesBelowTheNotesFolder() = runTest {
        val trashed = client(
            "Notes", ".md",
            entry("Notes/Groceries.md", time = 3),
            entry("Notes/home/shopping/Hardware.txt", time = 2),
            entry("Documents/Report.md"),
            entry("Notes/photo.jpg"),
            entry("Notes/work", folder = true),
            entry("NotesArchive/Old.md"),
        ).notes.trashed()

        assertEquals(
            listOf("Groceries" to "", "Hardware" to "home/shopping"),
            trashed.map { it.title to it.category },
        )
    }

    @Test
    fun acceptsTheCustomSuffixAndANestedNotesFolder() = runTest {
        val trashed = client(
            "/Documents/My Notes/", ".journal",
            entry("Documents/My Notes/Day one.journal"),
            entry("Documents/My Notes/Plain.md"),
        ).notes.trashed()

        assertEquals(listOf("Day one", "Plain"), trashed.map { it.title }.sorted())
    }
}
