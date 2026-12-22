package com.dshatz.nextcloud

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

val testCredentials = Credentials(ServerUrl.parse("https://cloud.example.com"), "alice", "app-secret")

fun MockRequestHandleScope.json(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
    vararg headers: Pair<String, String>,
): HttpResponseData = respond(
    content = body,
    status = status,
    headers = headersOf(
        HttpHeaders.ContentType to listOf("application/json"),
        *headers.map { (name, value) -> name to listOf(value) }.toTypedArray(),
    ),
)

fun noteJson(id: Long, title: String = "Note $id", etag: String = "etag$id") =
    """{"id":$id,"etag":"$etag","readonly":false,"modified":1700000000,"title":"$title","category":"","content":"body","favorite":false,"internalPath":"x","isShared":false,"shareTypes":[]}"""


fun ocsUserJson(id: String) = """{"ocs":{"meta":{"status":"ok","statuscode":200},"data":{"id":"$id"}}}"""

fun MockRequestHandleScope.xml(body: String, status: HttpStatusCode = HttpStatusCode.MultiStatus): HttpResponseData =
    respond(body, status, headersOf(HttpHeaders.ContentType, "application/xml; charset=utf-8"))

class TrashEntry(
    val id: String,
    val filename: String,
    val originalLocation: String,
    val deletionTime: Long,
    val fileId: Long,
    val size: Long = 4,
    val folder: Boolean = false,
)

/** PROPFIND response for `trashbin/{user}/trash` in the shape Nextcloud's Sabre server produces. */
fun trashMultistatus(user: String, vararg entries: TrashEntry): String = buildString {
    append("""<?xml version="1.0"?>""")
    append("""<d:multistatus xmlns:d="DAV:" xmlns:s="http://sabredav.org/ns" xmlns:oc="http://owncloud.org/ns" xmlns:nc="http://nextcloud.org/ns">""")
    append("""<d:response><d:href>/remote.php/dav/trashbin/$user/trash/</d:href>""")
    append("""<d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype><oc:size>0</oc:size></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>""")
    append("""<d:propstat><d:prop><nc:trashbin-filename/><nc:trashbin-original-location/><nc:trashbin-deletion-time/><oc:fileid/></d:prop><d:status>HTTP/1.1 404 Not Found</d:status></d:propstat>""")
    append("</d:response>")
    entries.forEach { entry ->
        val href = entry.id.replace(" ", "%20")
        append("""<d:response><d:href>/remote.php/dav/trashbin/$user/trash/$href${if (entry.folder) "/" else ""}</d:href><d:propstat><d:prop>""")
        append("""<nc:trashbin-filename>${entry.filename}</nc:trashbin-filename>""")
        append("""<nc:trashbin-original-location>${entry.originalLocation}</nc:trashbin-original-location>""")
        append("""<nc:trashbin-deletion-time>${entry.deletionTime}</nc:trashbin-deletion-time>""")
        append("""<oc:fileid>${entry.fileId}</oc:fileid><oc:size>${entry.size}</oc:size>""")
        append(if (entry.folder) "<d:resourcetype><d:collection/></d:resourcetype>" else "<d:resourcetype/>")
        append("""</d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>""")
    }
    append("</d:multistatus>")
}
