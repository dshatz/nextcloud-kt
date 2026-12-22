package com.dshatz.nextcloud.notes

import kotlin.time.Instant

internal fun NoteDto.toNote(): Note = Note(
    id = id,
    etag = etag.orEmpty(),
    title = title,
    content = content,
    category = category,
    favorite = favorite,
    readOnly = readonly,
    unreadable = error,
    modified = Instant.fromEpochSeconds(modified),
)

internal fun NoteDraft.toDto(): NoteDraftDto = NoteDraftDto(
    title = title,
    content = content,
    category = category,
    favorite = favorite,
    modified = modified?.epochSeconds,
)
