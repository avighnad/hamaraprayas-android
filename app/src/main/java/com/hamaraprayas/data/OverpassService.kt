package com.hamaraprayas.data

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface OverpassService {
    @GET("api/interpreter")
    suspend fun query(@Query("data") data: String): Response<ResponseBody>
}
