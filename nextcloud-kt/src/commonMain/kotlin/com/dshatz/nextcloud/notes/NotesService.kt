package com.dshatz.nextcloud.notes

import com.dshatz.nextcloud.sharing.Share
import com.dshatz.nextcloud.sharing.ShareOptions
import com.dshatz.nextcloud.sharing.ShareService
import com.dshatz.nextcloud.sharing.ShareType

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

    /**
     * Shares the note's file through [ShareService.create].
     * A user or group sees it in their Notes app only if the share is mounted inside their notes folder;
     * otherwise it is still in their Files.
     */
    public suspend fun share(
        id: Long,
        type: ShareType,
        shareWith: String? = null,
        options: ShareOptions = ShareOptions(),
    ): Share

    /** Shares the current user created for the note. */
    public suspend fun shares(id: Long): List<Share>

    /** Shares the folder of [category] (e.g. `work/projects`) with every note in it, including notes added later. */
    public suspend fun shareCategory(
        category: String,
        type: ShareType,
        shareWith: String? = null,
        options: ShareOptions = ShareOptions(),
    ): Share

    /** Shares the current user created for the folder of [category]. */
    public suspend fun categoryShares(category: String): List<Share>
}
