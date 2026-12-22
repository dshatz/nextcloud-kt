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

