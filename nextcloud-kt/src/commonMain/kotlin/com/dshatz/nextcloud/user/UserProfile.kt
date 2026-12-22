package com.dshatz.nextcloud.user

/** The account the client is authenticated as. [id] is the user id, which may differ from the login name. */
public data class UserProfile(
    val id: String,
    val displayName: String,
    val email: String?,
)
