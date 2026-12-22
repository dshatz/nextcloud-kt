package com.dshatz.nextcloud.login

import com.dshatz.nextcloud.DEFAULT_USER_AGENT
import com.dshatz.nextcloud.HttpLogging
import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.http.createHttpClient

/** Nextcloud Login Flow v2: the user approves access in a browser and the app receives an app password. */
public interface LoginFlow : AutoCloseable {
    /** Requests a login session from [server]. Open [LoginChallenge.loginUrl] in a browser, then await the credentials. */
    public suspend fun start(server: ServerUrl): LoginChallenge
}

/** [userAgent] is shown to the user when they approve the login. */
public fun LoginFlow(
    userAgent: String = DEFAULT_USER_AGENT,
    logging: HttpLogging = HttpLogging.None,
): LoginFlow = DefaultLoginFlow(createHttpClient(userAgent, logging = logging))
