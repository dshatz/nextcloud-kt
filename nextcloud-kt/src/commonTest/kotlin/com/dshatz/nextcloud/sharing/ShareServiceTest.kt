package com.dshatz.nextcloud.sharing

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.json
import com.dshatz.nextcloud.ocsUserJson
import com.dshatz.nextcloud.testCredentials
import com.dshatz.nextcloud.xml
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ShareServiceTest {
    private val requests = mutableListOf<Pair<HttpRequestData, String>>()

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        NextcloudClient.create(testCredentials, MockEngine { request ->
            requests += request to request.body.toByteArray().decodeToString()
            handler(request)
        })

    private fun ocs(data: String) = """{"ocs":{"meta":{"status":"ok","statuscode":200,"message":"OK"},"data":$data}}"""

    /** Captured from Nextcloud 35. */
    private val userShare = """{"id":"1","share_type":0,"uid_owner":"alice","displayname_owner":"Alice","permissions":3,"can_edit":true,"can_delete":true,"stime":1798045612,"parent":null,"expiration":"2027-03-01 23:59:59","token":null,"uid_file_owner":"alice","note":"hello","label":"","displayname_file_owner":"Alice","path":"\/Notes\/work\/Shared note.md","item_type":"file","item_permissions":27,"is-mount-root":false,"mount-type":"","mimetype":"text\/markdown","has_preview":true,"storage_id":"home::alice","storage":2,"item_source":88,"file_source":88,"file_parent":87,"file_target":"\/Notes\/Shared note.md","item_size":2,"item_mtime":1798045610,"share_with":"bob","share_with_displayname":"Bob Builder","share_with_displayname_unique":"bob","mail_send":1,"hide_download":0,"attributes":null}"""
    private val linkShare = """{"id":"2","share_type":3,"uid_owner":"alice","displayname_owner":"Alice","permissions":17,"can_edit":true,"can_delete":true,"stime":1798045614,"parent":null,"expiration":null,"token":"65nTEmJCRzrRkok","uid_file_owner":"alice","note":"","label":"","displayname_file_owner":"Alice","path":"\/Notes\/work","item_type":"folder","item_permissions":31,"is-mount-root":false,"mount-type":"","mimetype":"httpd\/unix-directory","has_preview":false,"storage_id":"home::alice","storage":2,"item_source":87,"file_source":87,"file_parent":86,"file_target":"\/work","item_size":2,"item_mtime":1798045610,"share_with":"redacted","share_with_displayname":"(Shared link)","password":"redacted","send_password_by_talk":false,"url":"https:\/\/cloud.example.com\/s\/65nTEmJCRzrRkok","mail_send":1,"hide_download":0,"attributes":null}"""

    @Test
    fun mapsUserShare() = runTest {
        val share = client { json(ocs("[$userShare]")) }.shares.get("1")

        assertEquals(
            Share(
                id = "1", type = ShareType.User, shareWith = "bob", shareWithDisplayName = "Bob Builder",
                path = "/Notes/work/Shared note.md", isFolder = false, fileId = 88,
                permissions = setOf(SharePermission.Read, SharePermission.Update),
                ownerId = "alice", ownerDisplayName = "Alice", created = Instant.fromEpochSeconds(1798045612),
                expiresOn = "2027-03-01", note = "hello", label = "", url = null, token = null, hasPassword = false,
            ),
            share,
        )
        val request = requests.single().first
        assertEquals("https://cloud.example.com/ocs/v2.php/apps/files_sharing/api/v1/shares/1?format=json", request.url.toString())
        assertEquals("true", request.headers["OCS-APIRequest"])
    }

    @Test
    fun linkShareHidesRedactedRecipient() = runTest {
        val share = client { json(ocs("[$linkShare]")) }.shares.list("/Notes/work").single()

        assertEquals(ShareType.PublicLink, share.type)
        assertNull(share.shareWith)
        assertNull(share.shareWithDisplayName)
        assertTrue(share.isFolder)
        assertTrue(share.hasPassword)
        assertNull(share.expiresOn)
        assertEquals("https://cloud.example.com/s/65nTEmJCRzrRkok", share.url)
        assertEquals(setOf(SharePermission.Read, SharePermission.Share), share.permissions)
        assertEquals("/Notes/work", requests.single().first.url.parameters["path"])
    }

    @Test
    fun sharedWithMeSetsTheFlag() = runTest {
        client { json(ocs("[]")) }.shares.sharedWithMe()

        assertEquals("true", requests.single().first.url.parameters["shared_with_me"])
    }

    @Test
    fun createSendsOnlyGivenOptions() = runTest {
        client { json(ocs(userShare)) }.shares.create(
            "/Notes/work/Shared note.md", ShareType.User, "bob",
            ShareOptions(permissions = SharePermission.ReadWrite, expiresOn = "2027-03-01"),
        )

        val (request, body) = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals(
            """{"path":"/Notes/work/Shared note.md","shareType":0,"shareWith":"bob","permissions":3,"expireDate":"2027-03-01"}""",
            body,
        )
    }

    @Test
    fun updateSendsEmptyStringsToClear() = runTest {
        client { json(ocs(linkShare)) }.shares.update("2", ShareOptions(password = "", expiresOn = ""))

        val (request, body) = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/ocs/v2.php/apps/files_sharing/api/v1/shares/2", request.url.encodedPath)
        assertEquals("""{"password":"","expireDate":""}""", body)
    }

    @Test
    fun deleteUsesShareId() = runTest {
        client { json(ocs("[]")) }.shares.delete("7")

        assertEquals(HttpMethod.Delete, requests.single().first.method)
        assertEquals("/ocs/v2.php/apps/files_sharing/api/v1/shares/7", requests.single().first.url.encodedPath)
    }

    @Test
    fun unknownRecipientIsNotFound() = runTest {
        assertFailsWith<NextcloudException.NotFound> {
            client {
                json("""{"ocs":{"meta":{"status":"failure","statuscode":404,"message":"Please specify a valid account to share with"},"data":[]}}""", HttpStatusCode.NotFound)
            }.shares.create("/Notes", ShareType.User, "nobody")
        }
    }

    @Test
    fun shareesPutExactMatchesFirstWithoutDuplicates() = runTest {
        val sharees = client {
            json(ocs("""{"exact":{"users":[{"label":"Bob Builder","subline":"","icon":"icon-user","value":{"shareType":0,"shareWith":"bob"},"shareWithDisplayNameUnique":"bob","status":[]}],"groups":[],"remotes":[],"remote_groups":[],"emails":[],"circles":[],"rooms":[]},"users":[{"label":"Bob Builder","value":{"shareType":0,"shareWith":"bob"}},{"label":"Bobby","value":{"shareType":0,"shareWith":"bobby"}}],"groups":[{"label":"bobs","value":{"shareType":1,"shareWith":"bobs"}}],"remotes":[],"remote_groups":[],"emails":[],"lookup":[],"circles":[],"rooms":[],"lookupEnabled":false}"""))
        }.shares.searchSharees("bob", limit = 10)

        assertEquals(
            listOf(
                Sharee("Bob Builder", ShareType.User, "bob", isExactMatch = true),
                Sharee("Bobby", ShareType.User, "bobby", isExactMatch = false),
                Sharee("bobs", ShareType.Group, "bobs", isExactMatch = false),
            ),
            sharees,
        )
        val url = requests.single().first.url
        assertEquals("bob", url.parameters["search"])
        assertEquals("10", url.parameters["perPage"])
        assertEquals("file", url.parameters["itemType"])
    }

    @Test
    fun noteShareResolvesThePathByFileId() = runTest {
        val client = client { request ->
            when {
                request.url.encodedPath == "/ocs/v2.php/cloud/user" -> json(ocsUserJson("alice"))
                request.method.value == "SEARCH" -> xml(
                    """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:" xmlns:s="http://sabredav.org/ns" xmlns:oc="http://owncloud.org/ns" xmlns:nc="http://nextcloud.org/ns"><d:response><d:href>/remote.php/dav/files/alice/Notes/work/Shared%20note%20(2).md</d:href><d:propstat><d:prop><oc:fileid>88</oc:fileid></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>"""
                )
                else -> json(ocs(userShare))
            }
        }

        client.notes.share(88, ShareType.User, "bob")

        val search = requests.single { it.first.method.value == "SEARCH" }
        assertEquals("https://cloud.example.com/remote.php/dav", search.first.url.toString().trimEnd('/'))
        assertTrue("<d:href>/files/alice</d:href>" in search.second)
        assertTrue("<d:literal>88</d:literal>" in search.second)
        assertTrue(""""path":"/Notes/work/Shared note (2).md"""" in requests.last().second)
    }

    @Test
    fun noteShareOfMissingNoteIsNotFound() = runTest {
        val client = client { request ->
            if (request.method.value == "SEARCH") xml("""<?xml version="1.0"?><d:multistatus xmlns:d="DAV:"/>""")
            else json(ocsUserJson("alice"))
        }

        assertFailsWith<NextcloudException.NotFound> { client.notes.shares(404) }
        assertFalse(requests.any { "files_sharing" in it.first.url.encodedPath })
    }

    @Test
    fun categoryShareUsesTheNotesFolder() = runTest {
        val client = client { request ->
            if (request.url.encodedPath.endsWith("/settings")) json("""{"notesPath":"/Documents/My Notes/","fileSuffix":".md"}""")
            else json(ocs(linkShare))
        }

        client.notes.shareCategory("/work/projects/", ShareType.PublicLink)

        assertTrue(""""path":"/Documents/My Notes/work/projects","shareType":3""" in requests.last().second)
    }
}
