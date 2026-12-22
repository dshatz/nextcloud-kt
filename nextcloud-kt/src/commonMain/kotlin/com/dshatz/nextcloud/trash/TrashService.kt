package com.dshatz.nextcloud.trash

import com.dshatz.nextcloud.http.NextcloudException

/**
 * The user's trash bin (files_trashbin app).
 *
 * [delete] and [empty] throw [NextcloudException.Forbidden] when the administrator disabled deleting from the trash bin.
 */
public interface TrashService {
    /** Top-level items in the trash bin, most recently deleted first. Contents of trashed folders are not listed. */
    public suspend fun list(): List<TrashItem>

    /** Contents of a trashed file. */
    public suspend fun download(item: TrashItem): ByteArray

    /**
     * Moves [item] back to [TrashItem.originalPath], keeping its [TrashItem.fileId].
     * If that path is taken, the server restores it under a new name such as `Note (restored).md`.
     */
    public suspend fun restore(item: TrashItem)

    /** Deletes [item] permanently. */
    public suspend fun delete(item: TrashItem)

    /** Deletes everything in the trash bin permanently. */
    public suspend fun empty()
}
