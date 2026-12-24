package com.example.audio

import com.example.BuildConfig
import com.example.data.SoundEntry
import com.example.data.SoundSource
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class FreesoundPreviews(
    @Json(name = "preview-hq-mp3") val previewHqMp3: String? = null,
    @Json(name = "preview-lq-mp3") val previewLqMp3: String? = null
)

@JsonClass(generateAdapter = true)
data class FreesoundItem(
    val id: Long,
    val name: String = "",
    val username: String = "",
    val duration: Double = 0.0,
    val license: String = "",
    val previews: FreesoundPreviews? = null
)

@JsonClass(generateAdapter = true)
data class FreesoundSearchResponse(
    val count: Int = 0,
    val results: List<FreesoundItem> = emptyList()
)

interface FreesoundApi {
    @GET("apiv2/search/text/")
    suspend fun searchSounds(
        @Query("query") query: String,
        @Query("token") token: String,
        @Query("filter") filter: String = "license:\"Creative Commons 0\" duration:[2 TO 180]",
        @Query("fields") fields: String = "id,name,username,duration,license,previews",
        @Query("page_size") pageSize: Int = 15
    ): FreesoundSearchResponse
}

sealed interface FreesoundSearchResult {
    data object KeyMissing : FreesoundSearchResult
    data class Success(val items: List<SoundEntry>) : FreesoundSearchResult
    data class Error(val message: String) : FreesoundSearchResult
}

object FreesoundRepository {
    private const val PLACEHOLDER_KEY = "MY_FREESOUND_API_KEY"

    private val api: FreesoundApi by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        Retrofit.Builder()
            .baseUrl("https://freesound.org/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FreesoundApi::class.java)
    }

    fun isConfigured(): Boolean {
        val key = BuildConfig.FREESOUND_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    suspend fun search(query: String): FreesoundSearchResult {
        val key = BuildConfig.FREESOUND_API_KEY.trim()
        if (key.isEmpty() || key == PLACEHOLDER_KEY) return FreesoundSearchResult.KeyMissing
        val cleanQuery = query.trim().ifBlank { "adhan" }
        return try {
            val response = api.searchSounds(query = cleanQuery, token = key)
            val entries = response.results.mapNotNull { item ->
                val url = item.previews?.previewHqMp3 ?: item.previews?.previewLqMp3 ?: return@mapNotNull null
                SoundEntry(
                    id = "fs_${item.id}",
                    source = SoundSource.FREESOUND,
                    title = item.name.take(80),
                    category = "Freesound CC0",
                    durationSeconds = item.duration.toInt().coerceAtLeast(1),
                    license = "CC0",
                    attribution = item.username.ifBlank { "Freesound" },
                    previewUrl = url
                )
            }
            FreesoundSearchResult.Success(entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FreesoundSearchResult.Error(e.localizedMessage ?: "Freesound search failed.")
        }
    }
}
