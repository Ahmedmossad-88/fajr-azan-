package com.example.audio

import com.example.BuildConfig
import com.example.data.SoundEntry
import com.example.data.SoundSource
import com.example.util.AppHttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.json.JSONObject

sealed interface FreesoundSearchResult {
    data object KeyMissing : FreesoundSearchResult
    data class Success(val items: List<SoundEntry>) : FreesoundSearchResult
    data class Error(val message: String) : FreesoundSearchResult
}

/**
 * Lightweight OkHttp + org.json Freesound CC0 client (zero Retrofit / Moshi / kotlin-reflect overhead).
 */
object FreesoundRepository {
    private const val PLACEHOLDER_KEY = "MY_FREESOUND_API_KEY"

    fun isConfigured(): Boolean {
        val key = BuildConfig.FREESOUND_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    suspend fun search(query: String): FreesoundSearchResult = withContext(Dispatchers.IO) {
        val key = BuildConfig.FREESOUND_API_KEY.trim()
        if (key.isEmpty() || key == PLACEHOLDER_KEY) return@withContext FreesoundSearchResult.KeyMissing
        val cleanQuery = query.trim().ifBlank { "adhan" }
        try {
            val url = "https://freesound.org/apiv2/search/text/".toHttpUrl().newBuilder()
                .addQueryParameter("query", cleanQuery)
                .addQueryParameter("token", key)
                .addQueryParameter("filter", "license:\"Creative Commons 0\" duration:[2 TO 180]")
                .addQueryParameter("fields", "id,name,username,duration,license,previews")
                .addQueryParameter("page_size", "15")
                .build()
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "FajrAlarm/2.0")
                .build()
            val body = AppHttpClient.shared.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext FreesoundSearchResult.Error("HTTP ${resp.code}")
                }
                resp.body?.string().orEmpty()
            }
            val results = JSONObject(body).optJSONArray("results")
            val entries = ArrayList<SoundEntry>()
            if (results != null) {
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val previews = item.optJSONObject("previews")
                    val previewUrl = previews?.optString("preview-hq-mp3").orEmpty()
                        .ifBlank { previews?.optString("preview-lq-mp3").orEmpty() }
                    if (previewUrl.isBlank()) continue
                    val id = item.optLong("id", 0L)
                    if (id == 0L) continue
                    entries.add(
                        SoundEntry(
                            id = "fs_$id",
                            source = SoundSource.FREESOUND,
                            title = item.optString("name").take(80),
                            category = "Freesound CC0",
                            durationSeconds = item.optDouble("duration", 1.0).toInt().coerceAtLeast(1),
                            license = "CC0",
                            attribution = item.optString("username").ifBlank { "Freesound" },
                            previewUrl = previewUrl
                        )
                    )
                }
            }
            FreesoundSearchResult.Success(entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FreesoundSearchResult.Error(e.localizedMessage ?: "Freesound search failed.")
        }
    }
}
