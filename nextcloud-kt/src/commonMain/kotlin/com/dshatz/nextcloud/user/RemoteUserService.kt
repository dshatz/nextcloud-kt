package com.dshatz.nextcloud.user

import io.ktor.client.statement.readRawBytes

internal class RemoteUserService(private val api: UserApi) : UserService {

    override suspend fun current(): UserProfile {
        val dto = api.current().ocs.data
        return UserProfile(
            id = dto.id,
            displayName = dto.displayName?.takeIf { it.isNotBlank() } ?: dto.id,
            email = dto.email?.takeIf { it.isNotBlank() },
        )
    }

    override suspend fun avatar(userId: String, size: Int): ByteArray = api.avatar(userId, size).readRawBytes()
}
