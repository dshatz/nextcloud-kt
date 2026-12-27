package com.dshatz.nextcloud.sharing

import com.dshatz.nextcloud.http.OcsResponse
import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.DELETE
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Headers
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.PUT
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query
import kotlinx.serialization.json.JsonObject

/** Relative to `ocs/v2.php/apps/files_sharing/api/v1/`. */
internal interface SharingApi {
    @Headers("OCS-APIRequest: true")
    @GET("shares?format=json")
    suspend fun list(
        @Query("path") path: String?,
        @Query("shared_with_me") sharedWithMe: Boolean?,
    ): OcsResponse<List<ShareDto>>

    @Headers("OCS-APIRequest: true")
    @GET("shares/{id}?format=json")
    suspend fun get(@Path("id") id: String): OcsResponse<List<ShareDto>>

    @Headers("OCS-APIRequest: true")
    @POST("shares?format=json")
    suspend fun create(@Body request: CreateShareDto): OcsResponse<ShareDto>

    @Headers("OCS-APIRequest: true")
    @PUT("shares/{id}?format=json")
    suspend fun update(@Path("id") id: String, @Body request: UpdateShareDto): OcsResponse<ShareDto>

    @Headers("OCS-APIRequest: true")
    @DELETE("shares/{id}?format=json")
    suspend fun delete(@Path("id") id: String)

    /** The result groups recipients by kind (`users`, `groups`, …) with an `exact` object of the same shape. */
    @Headers("OCS-APIRequest: true")
    @GET("sharees?format=json&itemType=file&lookup=false")
    suspend fun sharees(@Query("search") search: String, @Query("perPage") perPage: Int): OcsResponse<JsonObject>
}
