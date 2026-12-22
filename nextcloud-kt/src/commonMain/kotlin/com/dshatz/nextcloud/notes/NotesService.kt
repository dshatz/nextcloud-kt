package com.dshatz.nextcloud.notes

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

    /** Updates [note] if it is unchanged on the server, otherwise throws [NoteConflictException]. */
    public suspend fun update(note: Note, draft: NoteDraft): Note

    /** Deletes the note. When the trash bin app is enabled, it can be found in [trashed]. */
    public suspend fun delete(id: Long)

    /** Notes in the trash bin, most recently deleted first. Notes inside a trashed category folder are not listed. */
    public suspend fun trashed(): List<TrashedNote>
}
