package com.simapp.api

import com.simapp.model.SmsMessage
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

data class SmsBatch(
    val messages: List<SmsMessage>
)

data class ApiResponse(
    val status: String,
    val count: Int
)

data class PingResponse(
    val status: String
)

interface ApiService {

    @POST("/api/sms")
    suspend fun sendSmsBatch(@Body batch: SmsBatch): Response<ApiResponse>

    @GET("/api/ping")
    suspend fun ping(): Response<PingResponse>
}
