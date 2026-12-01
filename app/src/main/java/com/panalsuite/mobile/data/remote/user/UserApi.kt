package com.panalsuite.mobile.data.remote.user

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST


interface UserApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginBody): UserDto

    @GET("api/users")
    suspend fun getUsers(): List<UserDto>
}