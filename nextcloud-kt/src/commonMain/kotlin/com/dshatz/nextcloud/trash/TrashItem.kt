package com.dshatz.nextcloud.trash

import kotlin.time.Instant

/** A file or folder in the user's trash bin. */
public data class TrashItem(
    /** Name of the entry inside the trash bin, unique per user. */
    val id: String,
    /** File name before deletion. */
    val name: String,
    /** Path before deletion, relative to the user's files root, e.g. `Notes/Shopping.md`. */
    val originalPath: String,
    val deletedAt: Instant,
    val isFolder: Boolean,
    /** Size in bytes; for a folder, the size of its contents. */
    val size: Long,
    val fileId: Long,
)
