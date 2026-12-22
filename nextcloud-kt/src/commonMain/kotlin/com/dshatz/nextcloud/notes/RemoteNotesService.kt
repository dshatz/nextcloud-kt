package com.dshatz.nextcloud.notes

import com.dshatz.nextcloud.http.requireSuccess
import com.dshatz.nextcloud.trash.TrashItem
import com.dshatz.nextcloud.trash.TrashService
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.fromHttpToGmtDate

internal class RemoteNotesService(
    private val api: NotesApi,
    private val trash: TrashService,
) : NotesService {

    override suspend fun list(category: String?): List<Note> = fetch(category, pruneBefore = null).changed

    override suspend fun changesSince(token: Long?): NoteChanges = fetch(category = null, pruneBefore = token)

    /** The last chunk repeats already delivered notes as id-only stubs, which only contribute their id. */
    private suspend fun fetch(category: String?, pruneBefore: Long?): NoteChanges {
        val notes = LinkedHashMap<Long, Note>()
        val ids = LinkedHashSet<Long>()
        var token: Long? = null
        var cursor: String? = null
        do {
            val response = api.list(CHUNK_SIZE, cursor, category, pruneBefore)
            if (token == null) token = response.headers[HttpHeaders.LastModified]?.let { it.fromHttpToGmtDate().timestamp / MILLIS_PER_SECOND }
            response.body<List<NoteDto>>().forEach { dto ->
                ids += dto.id
                if (dto.etag != null) notes.getOrPut(dto.id) { dto.toNote() }
            }
            cursor = response.headers[CHUNK_CURSOR_HEADER]
        } while (cursor != null)
        return NoteChanges(notes.values.toList(), ids, token)
    }

    override suspend fun get(id: Long): Note = api.get(id).toNote()

    override suspend fun create(draft: NoteDraft): Note = api.create(draft.toDto()).toNote()

    /** A 412 carries the current server note, so the response is checked here instead of by the client. */
    override suspend fun update(note: Note, draft: NoteDraft): Note {
        val response = api.update(note.id, "\"${note.etag}\"", draft.toDto()) { expectSuccess = false }
        if (response.status == HttpStatusCode.PreconditionFailed) throw NoteConflictException(response.body<NoteDto>().toNote())
        return response.requireSuccess().body<NoteDto>().toNote()
    }

    override suspend fun delete(id: Long) {
        api.delete(id)
    }

    override suspend fun trashed(): List<TrashedNote> {
        val settings = api.settings()
        val folder = settings.notesPath.trim('/')
        val extensions = NOTE_EXTENSIONS + settings.fileSuffix.extension()
        return trash.list().mapNotNull { it.toTrashedNote(folder, extensions) }
    }

    /** Mirrors the server's rules for which files are notes. */
    private fun TrashItem.toTrashedNote(folder: String, extensions: Set<String>): TrashedNote? {
        val path = originalPath.trim('/')
        if (isFolder || name.extension() !in extensions) return null
        val relative = when {
            folder.isEmpty() -> path
            path.startsWith("$folder/") -> path.removePrefix("$folder/")
            else -> return null
        }
        return TrashedNote(
            title = name.substringBeforeLast('.'),
            category = relative.substringBeforeLast('/', missingDelimiterValue = ""),
            item = this,
        )
    }

    private fun String.extension() = substringAfterLast('.', missingDelimiterValue = "").lowercase()

    private companion object {
        const val CHUNK_SIZE = 100
        const val MILLIS_PER_SECOND = 1000
        const val CHUNK_CURSOR_HEADER = "X-Notes-Chunk-Cursor"
        val NOTE_EXTENSIONS = setOf("txt", "org", "markdown", "md", "note")
    }
}
