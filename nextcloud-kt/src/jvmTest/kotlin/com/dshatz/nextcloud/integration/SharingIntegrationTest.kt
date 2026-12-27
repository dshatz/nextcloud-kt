package com.dshatz.nextcloud.integration

import com.dshatz.nextcloud.NextcloudClient
import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.notes.NoteDraft
import com.dshatz.nextcloud.sharing.SharePermission
import com.dshatz.nextcloud.sharing.ShareOptions
import com.dshatz.nextcloud.sharing.ShareType
import com.dshatz.nextcloud.testing.DockerNextcloud
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SharingIntegrationTest {
    private val nextcloud = DockerNextcloud.shared.apply { ensureUser(RECIPIENT, "Bob Builder") }
    private val owner = NextcloudClient.create(nextcloud.credentials())
    private val recipient = NextcloudClient.create(nextcloud.credentials(RECIPIENT))

    @AfterTest
    fun tearDown() = runBlocking<Unit> {
        owner.shares.list().forEach { owner.shares.delete(it.id) }
        owner.notes.list().forEach { owner.notes.delete(it.id) }
        owner.close()
        recipient.close()
    }

    @Test
    fun sharedNoteReachesTheRecipient() = runBlocking<Unit> {
        val note = owner.notes.create(NoteDraft(title = "Plan", content = "ship it", category = "work"))

        val share = owner.notes.share(note.id, ShareType.User, RECIPIENT, ShareOptions(permissions = SharePermission.ReadWrite, note = "for you"))

        assertEquals(note.id, share.fileId)
        assertEquals("/Notes/work/Plan.md", share.path)
        assertEquals(RECIPIENT, share.shareWith)
        assertEquals("Bob Builder", share.shareWithDisplayName)
        assertEquals(SharePermission.ReadWrite, share.permissions)
        assertEquals(listOf(share), owner.notes.shares(note.id))

        val received = recipient.shares.sharedWithMe().single { it.id == share.id }
        assertEquals(note.id, received.fileId)
        assertEquals("for you", received.note)
        assertEquals(nextcloud.adminLogin, received.ownerId)
    }

    @Test
    fun sharingTheSameNoteTwiceKeepsOneShare() = runBlocking<Unit> {
        val note = owner.notes.create(NoteDraft(title = "Once", content = "x"))

        val first = owner.notes.share(note.id, ShareType.User, RECIPIENT)
        val second = owner.notes.share(note.id, ShareType.User, RECIPIENT)

        assertEquals(first.id, second.id)
        assertEquals(1, owner.notes.shares(note.id).size)
    }

    @Test
    fun noteWithADeduplicatedFileNameIsFound() = runBlocking<Unit> {
        owner.notes.create(NoteDraft(title = "Twin", content = "first"))
        val second = owner.notes.create(NoteDraft(title = "Twin", content = "second"))

        val share = owner.notes.share(second.id, ShareType.User, RECIPIENT)

        assertEquals(second.id, share.fileId)
        assertTrue(share.path != "/Notes/Twin.md", share.path)
    }

    @Test
    fun updateAndDelete() = runBlocking<Unit> {
        val note = owner.notes.create(NoteDraft(title = "Draft", content = "x"))
        val share = owner.notes.share(note.id, ShareType.User, RECIPIENT, ShareOptions(expiresOn = "2099-01-31"))
        assertEquals("2099-01-31", share.expiresOn)

        val updated = owner.shares.update(share.id, ShareOptions(permissions = setOf(SharePermission.Read), expiresOn = ""))
        assertEquals(setOf(SharePermission.Read), updated.permissions)
        assertEquals(null, updated.expiresOn)
        assertEquals(setOf(SharePermission.Read), recipient.shares.sharedWithMe().single { it.id == share.id }.permissions)

        owner.shares.delete(share.id)
        assertTrue(owner.notes.shares(note.id).isEmpty())
        assertFalse(recipient.shares.sharedWithMe().any { it.id == share.id })
        assertFailsWith<NextcloudException.NotFound> { owner.shares.get(share.id) }
    }

    @Test
    fun categoryCanBeSharedAsAPasswordProtectedLink() = runBlocking<Unit> {
        val note = owner.notes.create(NoteDraft(title = "Recipe", content = "x", category = "home/kitchen"))

        val link = owner.notes.shareCategory("home/kitchen", ShareType.PublicLink, options = ShareOptions(password = "Correct-Horse-Battery-9", label = "Kitchen"))

        assertEquals("/Notes/home/kitchen", link.path)
        assertTrue(link.isFolder)
        assertTrue(link.hasPassword)
        assertEquals("Kitchen", link.label)
        assertNotNull(link.url)
        assertEquals(listOf(link.id), owner.notes.categoryShares("home/kitchen").map { it.id })
        assertTrue(owner.notes.shares(note.id).isEmpty())
    }

    @Test
    fun invalidRecipientsAndNotesAreRejected() = runBlocking<Unit> {
        val note = owner.notes.create(NoteDraft(title = "Lonely", content = "x"))

        assertFailsWith<NextcloudException.NotFound> { owner.notes.share(note.id, ShareType.User, "nobody-here") }
        assertFailsWith<NextcloudException.NotFound> { owner.notes.share(Long.MAX_VALUE, ShareType.User, RECIPIENT) }
    }

    @Test
    fun shareeSearchFindsTheRecipient() = runBlocking<Unit> {
        val sharee = owner.shares.searchSharees(RECIPIENT).first()

        assertEquals(ShareType.User, sharee.type)
        assertEquals(RECIPIENT, sharee.shareWith)
        assertEquals("Bob Builder", sharee.label)
        assertTrue(sharee.isExactMatch)
    }

    private companion object {
        const val RECIPIENT = "bob"
    }
}
