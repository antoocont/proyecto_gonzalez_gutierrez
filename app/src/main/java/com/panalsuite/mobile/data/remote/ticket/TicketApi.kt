package com.panalsuite.mobile.data.remote.ticket

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface TicketApi {

    @GET("api/tickets")
    suspend fun getTickets(
        @Query("requesterId") requesterId: Long? = null,
        @Query("team") team: String? = null
    ): List<TicketDto>

    @GET("api/tickets/{id}")
    suspend fun getTicket(@Path("id") id: Long): TicketDto

    @POST("api/tickets")
    suspend fun createTicket(@Body body: CreateTicketBody): TicketDto

    @PUT("api/tickets/{id}")
    suspend fun updateTicket(@Path("id") id: Long, @Body body: UpdateTicketBody): TicketDto

    @DELETE("api/tickets/{id}")
    suspend fun deleteTicket(@Path("id") id: Long)

    @PATCH("api/tickets/{id}/status")
    suspend fun changeStatus(@Path("id") id: Long, @Body body: StatusChangeBody): TicketDto

    @PATCH("api/tickets/{id}/assign")
    suspend fun assign(@Path("id") id: Long, @Body body: AssignBody): TicketDto

    @GET("api/tickets/{id}/comments")
    suspend fun getComments(@Path("id") id: Long): List<CommentDto>

    @POST("api/tickets/{id}/comments")
    suspend fun addComment(@Path("id") id: Long, @Body body: CommentBody): CommentDto

    @DELETE("api/tickets/{id}/comments/{commentId}")
    suspend fun deleteComment(@Path("id") id: Long, @Path("commentId") commentId: Long)

    @GET("api/tickets/{id}/history")
    suspend fun getHistory(@Path("id") id: Long): List<HistoryDto>
}