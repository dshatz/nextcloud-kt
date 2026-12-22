package com.dshatz.nextcloud.user

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
internal data class OcsResponse<T>(val ocs: Ocs<T>) {
    @Serializable
    data class Ocs<T>(val data: T)
}

@Serializable
internal data class UserDto(
    val id: String,
    @SerialName("display-name") val displayName: String? = null,
    val email: String? = null,
)
