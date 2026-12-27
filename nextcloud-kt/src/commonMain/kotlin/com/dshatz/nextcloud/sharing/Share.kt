package com.dshatz.nextcloud.sharing

import kotlin.time.Instant

/** Who a share is with. Values not listed here are reported as [Unknown]. */
public enum class ShareType(internal val code: Int) {
    User(0),
    Group(1),
    PublicLink(3),
    Email(4),
    FederatedCloud(6),
    Team(7),
    TalkConversation(10),
    Unknown(-1);

    internal companion object {
        fun of(code: Int): ShareType = entries.firstOrNull { it.code == code } ?: Unknown
    }
}

/** What a recipient may do with the shared file or folder. */
public enum class SharePermission(internal val bit: Int) {
    Read(1),
    Update(2),
    Create(4),
    Delete(8),
    Share(16);

    public companion object {
        /** Read and edit, the usual choice for a note. */
        public val ReadWrite: Set<SharePermission> = setOf(Read, Update)
        public val All: Set<SharePermission> = entries.toSet()

        internal fun of(mask: Int): Set<SharePermission> = entries.filterTo(LinkedHashSet()) { mask and it.bit != 0 }
    }
}

internal fun Set<SharePermission>.toMask(): Int = sumOf { it.bit }

/**
 * A share of a file or folder.
 *
 * [path] is relative to the files root of the current user: the owner sees the original location,
 * a recipient sees where the share was mounted for them.
 */
public data class Share(
    val id: String,
    val type: ShareType,
    /** User, group, email address or cloud id the share is with. Null for [ShareType.PublicLink]. */
    val shareWith: String?,
    val shareWithDisplayName: String?,
    val path: String,
    val isFolder: Boolean,
    /** Id of the shared file. For a note this is [com.dshatz.nextcloud.notes.Note.id]. */
    val fileId: Long,
    val permissions: Set<SharePermission>,
    val ownerId: String,
    val ownerDisplayName: String,
    val created: Instant,
    /** Last day the share is valid, as `YYYY-MM-DD`. */
    val expiresOn: String?,
    val note: String,
    val label: String,
    /** Public address of a [ShareType.PublicLink]. */
    val url: String?,
    val token: String?,
    val hasPassword: Boolean,
)

/**
 * Optional share settings. On create, null fields get the server's defaults
 * (all permissions for user and group shares, read only for links). On update, null fields are left unchanged.
 */
public data class ShareOptions(
    val permissions: Set<SharePermission>? = null,
    /** Password of a [ShareType.PublicLink] or [ShareType.Email] share. On update, an empty string removes it. */
    val password: String? = null,
    /** Last day the share is valid, as `YYYY-MM-DD`. On update, an empty string removes the expiration. */
    val expiresOn: String? = null,
    /** Message shown to the recipient. */
    val note: String? = null,
    /** Name of a [ShareType.PublicLink], shown in the share list. */
    val label: String? = null,
)

/** A possible recipient found by [ShareService.searchSharees]. Pass [type] and [shareWith] to [ShareService.create]. */
public data class Sharee(
    val label: String,
    val type: ShareType,
    val shareWith: String,
    /** True when the search term matched the recipient exactly. */
    val isExactMatch: Boolean,
)
