package com.hamaraprayas.data

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.URLEncoder

class BloodBankRepository {
    private val service: OverpassService

    init {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder().addInterceptor(logging).build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://overpass-api.de/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        service = retrofit.create(OverpassService::class.java)
    }

    suspend fun fetchNearby(lat: Double, lon: Double, radiusMeters: Int = 10000): Result<List<BloodBank>> {
        return try {
            val rawQuery = """
                [out:json];
                (
                  node["amenity"="blood_bank"](around:$radiusMeters,$lat,$lon);
                  node["healthcare"="blood_bank"](around:$radiusMeters,$lat,$lon);
                  way["amenity"="blood_bank"](around:$radiusMeters,$lat,$lon);
                  way["healthcare"="blood_bank"](around:$radiusMeters,$lat,$lon);
                );
                out center;
            """.trimIndent()

            val encoded = URLEncoder.encode(rawQuery, "UTF-8")
            val response = service.query("$rawQuery")
            if (!response.isSuccessful) {
                return Result.failure(Exception("HTTP ${response.code()}"))
            }

            val bodyStr = response.body()?.string() ?: ""
            val gson = Gson()
            val root = gson.fromJson(bodyStr, JsonObject::class.java)
            val elements = root.getAsJsonArray("elements")
            val items = mutableListOf<BloodBank>()

            elements?.forEach { el ->
                try {
                    val obj = el.asJsonObject
                    val id = obj.get("id").asLong

                    var latVal = Double.NaN
                    var lonVal = Double.NaN
                    if (obj.has("lat") && obj.has("lon")) {
                        latVal = obj.get("lat").asDouble
                        lonVal = obj.get("lon").asDouble
                    } else if (obj.has("center")) {
                        val center = obj.getAsJsonObject("center")
                        latVal = center.get("lat").asDouble
                        lonVal = center.get("lon").asDouble
                    }

                    val tags = if (obj.has("tags")) obj.getAsJsonObject("tags") else null
                    val name = tags?.get("name")?.asString ?: "Unknown"

                    val address = when {
                        tags == null -> null
                        tags.has("addr:full") -> tags.get("addr:full").asString
                        else -> {
                            val parts = mutableListOf<String>()
                            if (tags.has("addr:street")) parts.add(tags.get("addr:street").asString)
                            if (tags.has("addr:housenumber")) parts.add(tags.get("addr:housenumber").asString)
                            if (tags.has("addr:city")) parts.add(tags.get("addr:city").asString)
                            if (parts.isEmpty()) null else parts.joinToString(", ")
                        }
                    }

                    val phone = tags?.let { t ->
                        when {
                            t.has("phone") -> t.get("phone").asString
                            t.has("contact:phone") -> t.get("contact:phone").asString
                            else -> null
                        }
                    }

                    if (!latVal.isNaN() && !lonVal.isNaN()) {
                        items.add(BloodBank(id = id, name = name, lat = latVal, lon = lonVal, address = address, phone = phone))
                    }
                } catch (e: Exception) {
                    Log.w("BloodBankRepository", "parse element failed", e)
                }
            }

            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
