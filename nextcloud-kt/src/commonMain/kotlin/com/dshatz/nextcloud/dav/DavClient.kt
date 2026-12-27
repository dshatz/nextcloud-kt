package com.dshatz.nextcloud.dav

import com.dshatz.nextcloud.ServerUrl
import com.dshatz.nextcloud.http.requireSuccess
import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.appendPathSegments
import io.ktor.http.content.TextContent
import io.ktor.http.decodeURLPart
import io.ktor.http.withCharset
import io.ktor.utils.io.charsets.Charsets
import kotlinx.serialization.KSerializer

/** A resource returned by PROPFIND, with the properties the server found. */
internal class DavResource<P>(val path: DavPath, val properties: P)

internal enum class Depth(val header: String) { Zero("0"), One("1") }

/** WebDAV requests against `remote.php/dav` of [server]. */
internal class DavClient(private val http: HttpClient, private val server: ServerUrl) {

    private val rootPath = Url(url(DavPath.Root)).encodedPath.trimEnd('/')

    /** With [Depth.One], the result also contains [path] itself. */
    suspend fun <P> propfind(path: DavPath, properties: KSerializer<P>, depth: Depth = Depth.One): List<DavResource<P>> {
        val response = send(Propfind, path) {
            header(DEPTH, depth.header)
            setBody(TextContent(propfindBody(properties.descriptor), ContentType.Application.Xml.withCharset(Charsets.UTF_8)))
        }
        return DavXml.decodeFromString(Multistatus.serializer(properties), response.bodyAsText())
            .responses
            .mapNotNull { response -> response.found?.let { DavResource(response.href.toDavPath(), it) } }
    }

    /** Resources below [scope] whose `oc:fileid` is [fileId]: at most one, as file ids are unique. */
    suspend fun findByFileId(scope: DavPath, fileId: Long): List<DavPath> {
        val response = send(Search, DavPath.Root) {
            setBody(TextContent(fileIdSearchBody(scope, fileId), ContentType.Text.Xml.withCharset(Charsets.UTF_8)))
        }
        return DavXml.decodeFromString(Multistatus.serializer(FileIdProperties.serializer()), response.bodyAsText())
            .responses
            .filter { it.found != null }
            .map { it.href.toDavPath() }
    }

    suspend fun get(path: DavPath): ByteArray = send(HttpMethod.Get, path).readRawBytes()

    /**
     * With `overwrite = false` the server rejects the move with 412 if it considers the destination taken.
     * Nextcloud's trash `restore` target always appears taken, so restores must overwrite.
     */
    suspend fun move(from: DavPath, to: DavPath, overwrite: Boolean = true) {
        send(Move, from) {
            header(DESTINATION, url(to))
            header(OVERWRITE, if (overwrite) "T" else "F")
        }
    }

    suspend fun delete(path: DavPath) {
        send(HttpMethod.Delete, path)
    }

    private suspend fun send(method: HttpMethod, path: DavPath, configure: HttpRequestBuilder.() -> Unit = {}): HttpResponse =
        http.request(url(path)) {
            this.method = method
            expectSuccess = false
            configure()
        }.requireSuccess()

    private fun url(path: DavPath): String =
        URLBuilder(server.value)
            .appendPathSegments(listOf("remote.php", "dav") + path.segments, encodeSlash = true)
            .buildString()

    /** Hrefs are usually absolute paths, but may be full urls. */
    private fun String.toDavPath(): DavPath {
        val encoded = if ("://" in this) Url(this).encodedPath else this
        require(encoded.startsWith(rootPath)) { "Unexpected href outside $rootPath: $this" }
        return DavPath(encoded.removePrefix(rootPath).split('/').filter { it.isNotEmpty() }.map { it.decodeURLPart() })
    }

    private companion object {
        val Propfind = HttpMethod("PROPFIND")
        val Move = HttpMethod("MOVE")
        val Search = HttpMethod("SEARCH")
        const val DEPTH = "Depth"
        const val DESTINATION = "Destination"
        const val OVERWRITE = "Overwrite"
    }
}
