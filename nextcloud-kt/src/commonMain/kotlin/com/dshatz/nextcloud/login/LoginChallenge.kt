package com.dshatz.nextcloud.login

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.http.NextcloudException

/** A pending login approval. */
public interface LoginChallenge {
    /** Url the user must open in a browser to approve the login. */
    public val loginUrl: String

    /** Polls the server until the user approves. Throws [NextcloudException.LoginTimeout] after the token expires; cancellable. */
    public suspend fun awaitCredentials(): Credentials
}
