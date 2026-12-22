package com.dshatz.nextcloud.user

/** Nextcloud user (OCS provisioning) and avatar APIs. */
public interface UserService {
    /** Profile of the authenticated user. */
    public suspend fun current(): UserProfile

    /**
     * Avatar of [userId] as encoded image bytes (usually PNG), [size] pixels square.
     * The server generates a placeholder with the user's initial when no picture is set.
     */
    public suspend fun avatar(userId: String, size: Int = DEFAULT_AVATAR_SIZE): ByteArray

    public companion object {
        public const val DEFAULT_AVATAR_SIZE: Int = 128
    }
}
