package com.dshatz.nextcloud.user

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
internal data class UserDto(
    val id: String,
    @SerialName("display-name") val displayName: String? = null,
    val email: String? = null,
)
