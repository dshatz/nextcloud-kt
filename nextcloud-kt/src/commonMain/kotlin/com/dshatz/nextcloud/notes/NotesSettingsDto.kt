package com.dshatz.nextcloud.notes

import kotlinx.serialization.Serializable

/** [notesPath] is relative to the user's files root; [fileSuffix] is the extension of new notes, e.g. `.md`. */
@Serializable
internal data class NotesSettingsDto(val notesPath: String, val fileSuffix: String)
