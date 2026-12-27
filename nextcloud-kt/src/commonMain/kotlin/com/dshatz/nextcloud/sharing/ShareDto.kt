package com.dshatz.nextcloud.sharing

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ShareDto(
    val id: String,
    @SerialName("share_type") val shareType: Int,
    @SerialName("share_with") val shareWith: String? = null,
    @SerialName("share_with_displayname") val shareWithDisplayName: String? = null,
    val path: String,
    @SerialName("item_type") val itemType: String,
    @SerialName("file_source") val fileSource: Long,
    val permissions: Int,
    @SerialName("uid_owner") val ownerId: String,
    @SerialName("displayname_owner") val ownerDisplayName: String? = null,
    val stime: Long,
    /** `YYYY-MM-DD HH:MM:SS`, the end of the last valid day. */
    val expiration: String? = null,
    val note: String? = null,
    val label: String? = null,
    val url: String? = null,
    val token: String? = null,
    /** Present, with a redacted value, when the share has a password. */
    val password: String? = null,
)

@Serializable
internal data class CreateShareDto(
    val path: String,
    val shareType: Int,
    val shareWith: String? = null,
    val permissions: Int? = null,
    val password: String? = null,
    val expireDate: String? = null,
    val note: String? = null,
    val label: String? = null,
)

@Serializable
internal data class UpdateShareDto(
    val permissions: Int? = null,
    val password: String? = null,
    val expireDate: String? = null,
    val note: String? = null,
    val label: String? = null,
)

@Serializable
internal data class ShareeDto(val label: String, val value: Value) {
    @Serializable
    data class Value(val shareType: Int, val shareWith: String)
}
