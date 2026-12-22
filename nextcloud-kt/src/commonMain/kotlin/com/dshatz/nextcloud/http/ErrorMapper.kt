package com.dshatz.nextcloud.http

import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess

internal fun HttpStatusCode.toNextcloudException(): NextcloudException = when (this) {
    HttpStatusCode.BadRequest -> NextcloudException.BadRequest()
    HttpStatusCode.Unauthorized -> NextcloudException.Unauthorized()
    HttpStatusCode.Forbidden -> NextcloudException.Forbidden()
    HttpStatusCode.NotFound -> NextcloudException.NotFound()
    HttpStatusCode.PreconditionFailed -> NextcloudException.Conflict()
    HttpStatusCode.Locked -> NextcloudException.Locked()
    HttpStatusCode.InsufficientStorage -> NextcloudException.InsufficientStorage()
    else -> NextcloudException.ServerError(value)
}

/** For requests sent with `expectSuccess = false`: throws the mapped [NextcloudException] unless the status is 2xx. */
internal fun HttpResponse.requireSuccess(): HttpResponse = apply {
    if (!status.isSuccess()) throw status.toNextcloudException()
}
