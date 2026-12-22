package com.dshatz.nextcloud.http

import com.dshatz.nextcloud.notes.NoteDto
import com.dshatz.nextcloud.notes.toNote
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode

internal suspend fun HttpResponse.toNextcloudException(): NextcloudException = when (status) {
    HttpStatusCode.BadRequest -> NextcloudException.BadRequest()
    HttpStatusCode.Unauthorized -> NextcloudException.Unauthorized()
    HttpStatusCode.Forbidden -> NextcloudException.Forbidden()
    HttpStatusCode.NotFound -> NextcloudException.NotFound()
    HttpStatusCode.PreconditionFailed -> NextcloudException.Conflict(body<NoteDto>().toNote())
    HttpStatusCode.Locked -> NextcloudException.Locked()
    HttpStatusCode.InsufficientStorage -> NextcloudException.InsufficientStorage()
    else -> NextcloudException.ServerError(status.value)
}
