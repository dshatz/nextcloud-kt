package com.dshatz.nextcloud.trash

import com.dshatz.nextcloud.dav.DavClient
import com.dshatz.nextcloud.dav.DavNamespace.DAV
import com.dshatz.nextcloud.dav.DavNamespace.NEXTCLOUD
import com.dshatz.nextcloud.dav.DavNamespace.OWNCLOUD
import com.dshatz.nextcloud.dav.DavPath
import com.dshatz.nextcloud.dav.DavResource
import com.dshatz.nextcloud.dav.ResourceType
import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import kotlin.time.Instant

/** Uses `remote.php/dav/trashbin/{userId}`, which has `trash` (the items) and `restore` (a MOVE target) below it. */
internal class RemoteTrashService(
    private val dav: DavClient,
    private val userId: suspend () -> String,
) : TrashService {

    override suspend fun list(): List<TrashItem> {
        val trash = trash()
        return dav.propfind(trash, TrashProperties.serializer())
            .filter { it.path != trash }
            .mapNotNull { it.toTrashItem() }
            .sortedByDescending { it.deletedAt }
    }

    override suspend fun download(item: TrashItem): ByteArray {
        require(!item.isFolder) { "Cannot download folder ${item.name}" }
        return dav.get(trash() / item.id)
    }

    override suspend fun restore(item: TrashItem) {
        dav.move(trash() / item.id, home() / "restore" / item.id)
    }

    override suspend fun delete(item: TrashItem) {
        dav.delete(trash() / item.id)
    }

    override suspend fun empty() {
        dav.delete(trash())
    }

    private suspend fun home() = DavPath.Root / "trashbin" / userId()

    private suspend fun trash() = home() / "trash"
}

@Serializable
internal data class TrashProperties(
    @XmlElement @XmlSerialName("trashbin-filename", NEXTCLOUD, "nc") val filename: String? = null,
    @XmlElement @XmlSerialName("trashbin-original-location", NEXTCLOUD, "nc") val originalLocation: String? = null,
    @XmlElement @XmlSerialName("trashbin-deletion-time", NEXTCLOUD, "nc") val deletionTime: String? = null,
    @XmlElement @XmlSerialName("fileid", OWNCLOUD, "oc") val fileId: String? = null,
    @XmlElement @XmlSerialName("size", OWNCLOUD, "oc") val size: String? = null,
    @XmlSerialName("resourcetype", DAV, "d") val resourceType: ResourceType? = null,
)

private fun DavResource<TrashProperties>.toTrashItem(): TrashItem? = with(properties) {
    TrashItem(
        id = path.name,
        name = filename ?: return null,
        originalPath = originalLocation ?: return null,
        deletedAt = Instant.fromEpochSeconds(deletionTime?.toLongOrNull() ?: return null),
        isFolder = resourceType?.isCollection == true,
        size = size?.toLongOrNull() ?: 0,
        fileId = fileId?.toLongOrNull() ?: return null,
    )
}
