package com.dshatz.nextcloud.notes

import com.dshatz.nextcloud.trash.TrashItem

/** A note in the trash bin. Restore or delete it with [com.dshatz.nextcloud.trash.TrashService] using [item]. */
public data class TrashedNote(
    val title: String,
    /** Category the note was in, empty for none. */
    val category: String,
    val item: TrashItem,
)
