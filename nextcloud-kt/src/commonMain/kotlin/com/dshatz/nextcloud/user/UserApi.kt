package com.dshatz.nextcloud.user

import com.dshatz.nextcloud.http.OcsResponse
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Headers
import de.jensklingenberg.ktorfit.http.Path
import io.ktor.client.statement.HttpResponse

/** Relative to the server root. */
internal interface UserApi {
    @Headers("OCS-APIRequest: true")
    @GET("ocs/v2.php/cloud/user?format=json")
    suspend fun current(): OcsResponse<UserDto>

    @GET("index.php/avatar/{userId}/{size}")
    suspend fun avatar(@Path("userId") userId: String, @Path("size") size: Int): HttpResponse
}
