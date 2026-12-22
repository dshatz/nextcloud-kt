package com.dshatz.nextcloud.notes

import kotlinx.serialization.Serializable

@Serializable
internal data class NoteDto(
    val id: Long,
    val etag: String? = null,
    val title: String = "",
    val content: String = "",
    val category: String = "",
    val favorite: Boolean = false,
    val readonly: Boolean = false,
    val error: Boolean = false,
    val modified: Long = 0,
)

@Serializable
internal data class NoteDraftDto(
    val title: String? = null,
    val content: String? = null,
    val category: String? = null,
    val favorite: Boolean? = null,
    val modified: Long? = null,
)
