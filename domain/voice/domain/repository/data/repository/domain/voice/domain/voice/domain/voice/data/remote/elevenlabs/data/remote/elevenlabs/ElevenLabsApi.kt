package com.zelnix.ai.data.remote.elevenlabs

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

internal interface ElevenLabsApi {

    @Headers("Accept: audio/mpeg")
    @POST("v1/text-to-speech/{voice_id}")
    suspend fun synthesize(
        @Path("voice_id") voiceId: String,
        @Header("xi-api-key") apiKey: String,
        @Query("output_format") outputFormat: String,
        @Body body: ElevenLabsRequest
    ): Response<ResponseBody>
}
