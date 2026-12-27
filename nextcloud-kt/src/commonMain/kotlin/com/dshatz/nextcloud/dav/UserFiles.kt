package com.dshatz.nextcloud.dav

import com.dshatz.nextcloud.http.NextcloudException

/** The user's files below `remote.php/dav/files/{userId}`. */
internal class UserFiles(private val dav: DavClient, private val userId: suspend () -> String) {

    /** Path of the file or folder with [fileId], relative to the user's files root, e.g. `/Notes/Plan.md`. */
    suspend fun pathOf(fileId: Long): String {
        val home = DavPath.Root / "files" / userId()
        val found = dav.findByFileId(home, fileId).singleOrNull() ?: throw NextcloudException.NotFound()
        return found.segments.drop(home.segments.size).joinToString("/", prefix = "/")
    }
}
