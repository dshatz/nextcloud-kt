package com.dshatz.nextcloud.login.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class LoginInitDto(val poll: PollDto, val login: String) {
    @Serializable
    data class PollDto(val token: String, val endpoint: String)
}

@Serializable
internal data class LoginResultDto(val server: String, val loginName: String, val appPassword: String)
