package com.dshatz.nextcloud.dav

import com.dshatz.nextcloud.dav.DavNamespace.DAV
import com.dshatz.nextcloud.dav.DavNamespace.OWNCLOUD
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import nl.adaptivity.xmlutil.serialization.XML
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

internal object DavNamespace {
    const val DAV = "DAV:"
    const val OWNCLOUD = "http://owncloud.org/ns"
    const val NEXTCLOUD = "http://nextcloud.org/ns"
}

internal val DavXml = XML.v1 { policy { ignoreUnknownChildren() } }

/*
 * Property sets are plain @Serializable classes whose properties each carry an @XmlSerialName with a prefix.
 * The same class describes the PROPFIND request (see [propfindBody]) and decodes the response.
 * Leaf values should be nullable Strings: the server lists properties it does not know as empty elements
 * in a separate non-2xx propstat, and those must still decode.
 */

@Serializable
@XmlSerialName("multistatus", DAV, "d")
internal data class Multistatus<P>(val responses: List<DavResponse<P>> = emptyList())

@Serializable
@XmlSerialName("response", DAV, "d")
internal data class DavResponse<P>(
    @XmlElement @XmlSerialName("href", DAV, "d") val href: String,
    val propstats: List<Propstat<P>> = emptyList(),
) {
    /** Properties the server found, or null when it reported none. */
    val found: P? get() = propstats.firstOrNull { it.isSuccess }?.prop
}

@Serializable
@XmlSerialName("propstat", DAV, "d")
internal data class Propstat<P>(
    @XmlSerialName("prop", DAV, "d") val prop: P,
    @XmlElement @XmlSerialName("status", DAV, "d") val status: String,
) {
    /** [status] is a status line such as `HTTP/1.1 200 OK`. */
    val isSuccess: Boolean get() = status.split(' ').getOrNull(1)?.toIntOrNull() in 200..299
}

@Serializable
internal data class ResourceType(
    @XmlElement @XmlSerialName("collection", DAV, "d") val collection: String? = null,
) {
    val isCollection: Boolean get() = collection != null
}

/** `<d:propfind>` requesting every property declared by [properties]. */
internal fun propfindBody(properties: SerialDescriptor): String {
    val names = (0 until properties.elementsCount).map { index ->
        properties.getElementAnnotations(index).filterIsInstance<XmlSerialName>().singleOrNull()
            ?: error("${properties.serialName}.${properties.getElementName(index)} needs @XmlSerialName")
    }
    val namespaces = (names.map { it.prefix to it.namespace } + ("d" to DAV)).toMap()
    return buildString {
        append("""<?xml version="1.0" encoding="UTF-8"?>""")
        append("<d:propfind")
        namespaces.forEach { (prefix, namespace) -> append(""" xmlns:$prefix="$namespace"""") }
        append("><d:prop>")
        names.forEach { append("<${it.prefix}:${it.value}/>") }
        append("</d:prop></d:propfind>")
    }
}

@Serializable
internal data class FileIdProperties(
    @XmlElement @XmlSerialName("fileid", OWNCLOUD, "oc") val fileId: String? = null,
)

/** RFC 5323 `<d:searchrequest>` for the resource below [scope] with the given `oc:fileid`. */
internal fun fileIdSearchBody(scope: DavPath, fileId: Long): String {
    val href = scope.segments.joinToString("/", prefix = "/") { it.escapeXml() }
    return """<?xml version="1.0" encoding="UTF-8"?>""" +
        """<d:searchrequest xmlns:d="$DAV" xmlns:oc="$OWNCLOUD"><d:basicsearch>""" +
        "<d:select><d:prop><oc:fileid/></d:prop></d:select>" +
        "<d:from><d:scope><d:href>$href</d:href><d:depth>infinity</d:depth></d:scope></d:from>" +
        "<d:where><d:eq><d:prop><oc:fileid/></d:prop><d:literal>$fileId</d:literal></d:eq></d:where>" +
        "</d:basicsearch></d:searchrequest>"
}

private fun String.escapeXml(): String =
    replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
