package com.dshatz.nextcloud.dav

import kotlin.jvm.JvmInline

/** Location below `remote.php/dav`, as decoded path segments. */
@JvmInline
internal value class DavPath(val segments: List<String>) {

    val name: String get() = segments.last()

    operator fun div(segment: String): DavPath = DavPath(segments + segment)

    override fun toString(): String = segments.joinToString("/", prefix = "/")

    companion object {
        val Root: DavPath = DavPath(emptyList())
    }
}
