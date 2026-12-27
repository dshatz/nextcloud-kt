package com.dshatz.nextcloud.sharing

import com.dshatz.nextcloud.http.NextcloudException

/**
 * File and folder sharing (files_sharing app, OCS Share API).
 *
 * Paths are relative to the user's files root, e.g. `/Notes/work/Plan.md`.
 * Invalid recipients, missing paths and missing shares throw [NextcloudException.NotFound];
 * settings the server rejects, such as unsupported permissions, throw [NextcloudException.BadRequest].
 */
public interface ShareService {
    /** Shares created by the current user, or only those of [path] when given. */
    public suspend fun list(path: String? = null): List<Share>

    /** Shares other users created for the current user. */
    public suspend fun sharedWithMe(): List<Share>

    public suspend fun get(id: String): Share

    /**
     * Shares [path]. [shareWith] is the user id, group id, email address or cloud id;
     * leave it null for [ShareType.PublicLink].
     * Sharing again with the same user or group returns the existing share unchanged.
     */
    public suspend fun create(
        path: String,
        type: ShareType,
        shareWith: String? = null,
        options: ShareOptions = ShareOptions(),
    ): Share

    public suspend fun update(id: String, options: ShareOptions): Share

    public suspend fun delete(id: String)

    /** Users, groups and other recipients matching [query], exact matches first. */
    public suspend fun searchSharees(query: String, limit: Int = 25): List<Sharee>
}
