package com.zelnix.ai.data.remote.openai

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

internal interface OpenAiApi {

    @POST("chat/completions")
    suspend fun chat(
        @Header("Authorization") authorization: String,
        @Body body: OpenAiChatRequest
    ): Response<OpenAiChatResponse>

    @GET("models")
    suspend fun models(
        @Header("Authorization") authorization: String
    ): Response<OpenAiModelsResponse>
}
