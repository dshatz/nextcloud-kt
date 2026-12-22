package com.dshatz.nextcloud

import com.dshatz.nextcloud.http.createHttpClient
import com.dshatz.nextcloud.notes.NotesApi
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.notes.RemoteNotesService
import com.dshatz.nextcloud.notes.createNotesApi
import com.dshatz.nextcloud.user.RemoteUserService
import com.dshatz.nextcloud.user.UserService
import com.dshatz.nextcloud.user.createUserApi
import de.jensklingenberg.ktorfit.Ktorfit
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine

/** Entry point for authenticated Nextcloud APIs. Call [close] to release the underlying HTTP client. */
public class NextcloudClient internal constructor(
    private val httpClient: HttpClient,
    credentials: Credentials,
) : AutoCloseable {

    public val notes: NotesService = RemoteNotesService(
        Ktorfit.Builder()
            .baseUrl("${credentials.server}/index.php/apps/notes/api/v1/")
            .httpClient(httpClient)
            .build()
            .createNotesApi()
    )

    public val user: UserService = RemoteUserService(
        Ktorfit.Builder()
            .baseUrl("${credentials.server}/")
            .httpClient(httpClient)
            .build()
            .createUserApi()
    )

    override fun close(): Unit = httpClient.close()

    public companion object {
        /** [userAgent] is shown to the user in the Nextcloud list of connected devices. */
        public fun create(
            credentials: Credentials,
            userAgent: String = DEFAULT_USER_AGENT,
            logging: HttpLogging = HttpLogging.None,
        ): NextcloudClient =
            NextcloudClient(createHttpClient(userAgent, credentials, logging = logging), credentials)

        internal fun create(credentials: Credentials, engine: HttpClientEngine): NextcloudClient =
            NextcloudClient(createHttpClient(DEFAULT_USER_AGENT, credentials, engine), credentials)
    }
}
