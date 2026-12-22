package com.dshatz.nextcloud.http

/** Failures reported by the server, mapped from HTTP status codes. */
public sealed class NextcloudException(message: String) : Exception(message) {
    public class BadRequest : NextcloudException("Bad request")
    public class Unauthorized : NextcloudException("Invalid or revoked credentials")
    public class Forbidden : NextcloudException("Forbidden, the resource may be read-only")
    public class NotFound : NextcloudException("Not found")
    public class Locked : NextcloudException("Resource is locked, retry later")
    public class InsufficientStorage : NextcloudException("Not enough storage on the server")

    /**
     * The resource changed on the server since it was read (HTTP 412 Precondition Failed).
     * APIs that return the current server state throw a subclass carrying it.
     */
    public open class Conflict : NextcloudException("Resource changed on the server")

    public class ServerError(public val status: Int) : NextcloudException("Unexpected server response: $status")

    /** The user did not approve the login in the browser before the poll token expired. */
    public class LoginTimeout : NextcloudException("Login was not approved in time")
}
