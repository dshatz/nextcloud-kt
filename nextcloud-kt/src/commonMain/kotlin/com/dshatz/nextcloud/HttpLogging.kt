package com.dshatz.nextcloud

/**
 * How much of the HTTP traffic is logged. `Authorization` and cookie headers are always redacted.
 * [Body] also prints note contents and login responses, which contain the app password, so use it for debugging only.
 */
public enum class HttpLogging {
    None,
    Basic,
    Headers,
    Body,
}
