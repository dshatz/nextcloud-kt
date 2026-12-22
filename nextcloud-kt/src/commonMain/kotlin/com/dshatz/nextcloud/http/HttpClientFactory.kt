package com.dshatz.nextcloud.http

import com.dshatz.nextcloud.Credentials
import com.dshatz.nextcloud.HttpLogging
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.basicAuth
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal val NextcloudJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = false
}

internal fun createHttpClient(
    userAgent: String,
    credentials: Credentials? = null,
    engine: HttpClientEngine? = null,
    logging: HttpLogging = HttpLogging.None,
    logger: Logger = platformLogger(),
): HttpClient {
    val configure: HttpClientConfig<*>.() -> Unit = {
        expectSuccess = true
        install(ContentNegotiation) { json(NextcloudJson) }
        if (logging != HttpLogging.None) {
            install(Logging) {
                this.logger = logger
                level = logging.toLogLevel()
                sanitizeHeader { header -> header in REDACTED_HEADERS }
            }
        }
        defaultRequest {
            header(HttpHeaders.UserAgent, userAgent)
            contentType(ContentType.Application.Json)
            credentials?.let { basicAuth(it.loginName, it.appPassword) }
        }
        HttpResponseValidator {
            handleResponseExceptionWithRequest { cause, _ ->
                if (cause is ResponseException) throw cause.response.status.toNextcloudException()
            }
        }
    }
    return if (engine != null) HttpClient(engine, configure) else HttpClient(configure)
}

private val REDACTED_HEADERS = setOf(HttpHeaders.Authorization, HttpHeaders.Cookie, HttpHeaders.SetCookie)

private fun HttpLogging.toLogLevel(): LogLevel = when (this) {
    HttpLogging.None -> LogLevel.NONE
    HttpLogging.Basic -> LogLevel.INFO
    HttpLogging.Headers -> LogLevel.HEADERS
    HttpLogging.Body -> LogLevel.ALL
}
