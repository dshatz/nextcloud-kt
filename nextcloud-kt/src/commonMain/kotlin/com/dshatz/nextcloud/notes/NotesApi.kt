package com.dshatz.nextcloud.notes

import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.DELETE
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Header
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.PUT
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query
import de.jensklingenberg.ktorfit.http.ReqBuilder
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.HttpResponse

internal interface NotesApi {
    @GET("notes")
    suspend fun list(
        @Query("chunkSize") chunkSize: Int,
        @Query("chunkCursor") chunkCursor: String?,
        @Query("category") category: String?,
        @Query("pruneBefore") pruneBefore: Long?,
    ): HttpResponse

    @GET("notes/{id}")
    suspend fun get(@Path("id") id: Long): NoteDto

    @POST("notes")
    suspend fun create(@Body draft: NoteDraftDto): NoteDto

    @PUT("notes/{id}")
    suspend fun update(
        @Path("id") id: Long,
        @Header("If-Match") etag: String,
        @Body draft: NoteDraftDto,
        @ReqBuilder builder: HttpRequestBuilder.() -> Unit,
    ): HttpResponse

    @DELETE("notes/{id}")
    suspend fun delete(@Path("id") id: Long)

    @GET("settings")
    suspend fun settings(): NotesSettingsDto
}
