package com.dshatz.nextcloud.notes

import io.ktor.client.call.body
import io.ktor.http.HttpHeaders
import io.ktor.http.fromHttpToGmtDate

internal class RemoteNotesService(private val api: NotesApi) : NotesService {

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

    override suspend fun update(note: Note, draft: NoteDraft): Note =
        api.update(note.id, "\"${note.etag}\"", draft.toDto()).toNote()

    override suspend fun delete(id: Long) {
        api.delete(id)
    }

    private companion object {
        const val CHUNK_SIZE = 100
        const val MILLIS_PER_SECOND = 1000
        const val CHUNK_CURSOR_HEADER = "X-Notes-Chunk-Cursor"
    }
}
