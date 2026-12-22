package com.dshatz.nextcloud.notes

import kotlin.time.Instant

/** A note as returned by the server. [etag] changes whenever the note changes. */
public data class Note(
    val id: Long,
    val etag: String,
    val title: String,
    val content: String,
    val category: String,
    val favorite: Boolean,
    val readOnly: Boolean,
    val unreadable: Boolean,
    val modified: Instant,
)

/** Writable note attributes. Null fields are left unchanged on update and defaulted on create. */
public data class NoteDraft(
    val title: String? = null,
    val content: String? = null,
    val category: String? = null,
    val favorite: Boolean? = null,
    val modified: Instant? = null,
)

/**
 * Result of an incremental fetch. [changed] holds full notes modified since the previous [token],
 * [serverIds] every note id that currently exists, so ids missing from it were deleted on the server.
 * Pass [token] to the next call.
 */
public class NoteChanges(
    public val changed: List<Note>,
    public val serverIds: Set<Long>,
    public val token: Long?,
)
