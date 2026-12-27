package com.dshatz.nextcloud.sharing

import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.http.NextcloudJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlin.time.Instant

internal class RemoteShareService(private val api: SharingApi) : ShareService {

    override suspend fun list(path: String?): List<Share> = api.list(path, sharedWithMe = null).ocs.data.map { it.toShare() }

    override suspend fun sharedWithMe(): List<Share> = api.list(path = null, sharedWithMe = true).ocs.data.map { it.toShare() }

    override suspend fun get(id: String): Share =
        api.get(id).ocs.data.firstOrNull()?.toShare() ?: throw NextcloudException.NotFound()

    override suspend fun create(path: String, type: ShareType, shareWith: String?, options: ShareOptions): Share {
        require(type != ShareType.Unknown) { "Cannot create a share of unknown type" }
        val request = CreateShareDto(
            path = path,
            shareType = type.code,
            shareWith = shareWith,
            permissions = options.permissions?.toMask(),
            password = options.password,
            expireDate = options.expiresOn,
            note = options.note,
            label = options.label,
        )
        return api.create(request).ocs.data.toShare()
    }

    override suspend fun update(id: String, options: ShareOptions): Share {
        val request = UpdateShareDto(
            permissions = options.permissions?.toMask(),
            password = options.password,
            expireDate = options.expiresOn,
            note = options.note,
            label = options.label,
        )
        return api.update(id, request).ocs.data.toShare()
    }

    override suspend fun delete(id: String) {
        api.delete(id)
    }

    override suspend fun searchSharees(query: String, limit: Int): List<Sharee> {
        val data = api.sharees(query, limit).ocs.data
        val exact = (data["exact"] as? JsonObject)?.sharees(isExactMatch = true).orEmpty()
        return (exact + data.sharees(isExactMatch = false)).distinctBy { it.type to it.shareWith }
    }

    /** Every array in [this] is a list of sharees of one kind. */
    private fun JsonObject.sharees(isExactMatch: Boolean): List<Sharee> =
        values.filterIsInstance<JsonArray>().flatten().map { element ->
            val dto = NextcloudJson.decodeFromJsonElement<ShareeDto>(element)
            Sharee(dto.label, ShareType.of(dto.value.shareType), dto.value.shareWith, isExactMatch)
        }
}

internal fun ShareDto.toShare(): Share {
    val type = ShareType.of(shareType)
    return Share(
        id = id,
        type = type,
        shareWith = shareWith.takeUnless { type == ShareType.PublicLink },
        shareWithDisplayName = shareWithDisplayName.takeUnless { type == ShareType.PublicLink },
        path = path,
        isFolder = itemType == "folder",
        fileId = fileSource,
        permissions = SharePermission.of(permissions),
        ownerId = ownerId,
        ownerDisplayName = ownerDisplayName?.takeIf { it.isNotBlank() } ?: ownerId,
        created = Instant.fromEpochSeconds(stime),
        expiresOn = expiration?.substringBefore(' ')?.takeIf { it.isNotBlank() },
        note = note.orEmpty(),
        label = label.orEmpty(),
        url = url,
        token = token,
        hasPassword = password != null,
    )
}
