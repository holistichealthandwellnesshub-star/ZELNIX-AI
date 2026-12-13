package com.zelnix.ai.data.remote.gemini

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

internal interface GeminiApi {

    @POST("models/{model}:generateContent")
    suspend fun generate(
        @Header("x-goog-api-key") apiKey: String,
        @Path("model") model: String,
        @Body body: GeminiGenerateRequest
    ): Response<GeminiGenerateResponse>

    @GET("models")
    suspend fun models(
        @Header("x-goog-api-key") apiKey: String,
        @Query("pageSize") pageSize: Int
    ): Response<GeminiModelsResponse>
}
