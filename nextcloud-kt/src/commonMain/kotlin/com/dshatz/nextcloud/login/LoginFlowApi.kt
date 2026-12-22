package com.dshatz.nextcloud.login

import com.dshatz.nextcloud.login.dto.LoginInitDto
import com.dshatz.nextcloud.login.dto.LoginResultDto
import de.jensklingenberg.ktorfit.http.Field
import de.jensklingenberg.ktorfit.http.FormUrlEncoded
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.Url

internal interface LoginFlowApi {
    @POST("login/v2")
    suspend fun start(): LoginInitDto

    @FormUrlEncoded
    @POST("")
    suspend fun poll(@Url url: String, @Field("token") token: String): LoginResultDto
}
