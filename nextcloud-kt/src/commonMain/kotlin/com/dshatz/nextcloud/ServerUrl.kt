package com.dshatz.nextcloud

/** Normalized base url of a Nextcloud server, without trailing slash. */
public class ServerUrl private constructor(public val value: String) {

    override fun equals(other: Any?): Boolean = other is ServerUrl && other.value == value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = value

    public companion object {
        /** Adds `https://` when no scheme is given. Throws [IllegalArgumentException] on blank or non-http(s) input. */
        public fun parse(input: String): ServerUrl {
            val trimmed = input.trim().trimEnd('/')
            require(trimmed.isNotEmpty()) { "Server url is blank" }
            val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
            require(withScheme.startsWith("https://") || withScheme.startsWith("http://")) {
                "Unsupported scheme in server url: $input"
            }
            require(withScheme.substringAfter("://").isNotEmpty()) { "Server url has no host: $input" }
            return ServerUrl(withScheme)
        }
    }
}
