package com.dshatz.nextcloud

/** Per-device credentials: [appPassword] is the app password issued by the login flow, never the account password. */
public data class Credentials(
    val server: ServerUrl,
    val loginName: String,
    val appPassword: String,
) {
    override fun toString(): String = "Credentials(server=$server, loginName=$loginName, appPassword=***)"
}
