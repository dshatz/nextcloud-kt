package com.dshatz.nextcloud.notes

import com.dshatz.nextcloud.http.NextcloudException

/** Nextcloud Notes API v1. */
public interface NotesService {
    /** Loads all notes, optionally limited to [category], following server-side chunking. */
    public suspend fun list(category: String? = null): List<Note>

    /**
     * Loads notes changed since [token] (null for everything) together with the ids that still exist.
     * Chunking is followed internally.
     */
    public suspend fun changesSince(token: Long?): NoteChanges

    public suspend fun get(id: Long): Note

    public suspend fun create(draft: NoteDraft): Note

    /** Updates [note] if it is unchanged on the server, otherwise throws [NextcloudException.Conflict]. */
    public suspend fun update(note: Note, draft: NoteDraft): Note

    public suspend fun delete(id: Long)
}
