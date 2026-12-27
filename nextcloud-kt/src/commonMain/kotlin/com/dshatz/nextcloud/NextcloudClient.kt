package com.dshatz.nextcloud

import com.dshatz.nextcloud.dav.DavClient
import com.dshatz.nextcloud.dav.UserFiles
import com.dshatz.nextcloud.http.createHttpClient
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.notes.RemoteNotesService
import com.dshatz.nextcloud.notes.createNotesApi
import com.dshatz.nextcloud.sharing.RemoteShareService
import com.dshatz.nextcloud.sharing.ShareService
import com.dshatz.nextcloud.sharing.createSharingApi
import com.dshatz.nextcloud.trash.RemoteTrashService
import com.dshatz.nextcloud.trash.TrashService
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

    public val user: UserService = RemoteUserService(
        Ktorfit.Builder()
            .baseUrl("${credentials.server}/")
            .httpClient(httpClient)
            .build()
            .createUserApi()
    )

    /** WebDAV paths use the user id, which can differ from the login name. */
    private val userId = SuspendLazy { user.current().id }

    private val dav = DavClient(httpClient, credentials.server)

    public val trash: TrashService = RemoteTrashService(dav, userId::get)

    public val shares: ShareService = RemoteShareService(
        Ktorfit.Builder()
            .baseUrl("${credentials.server}/ocs/v2.php/apps/files_sharing/api/v1/")
            .httpClient(httpClient)
            .build()
            .createSharingApi()
    )

    public val notes: NotesService = RemoteNotesService(
        Ktorfit.Builder()
            .baseUrl("${credentials.server}/index.php/apps/notes/api/v1/")
            .httpClient(httpClient)
            .build()
            .createNotesApi(),
        trash,
        shares,
        UserFiles(dav, userId::get),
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
