package com.example.audio

import com.example.data.SoundEntry
import com.example.data.SoundSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface OnlineSoundResult {
    data class Success(val items: List<SoundEntry>) : OnlineSoundResult
    data class Error(val message: String) : OnlineSoundResult
}

/**
 * Fast zero-API-key free online sound search backed by Internet Archive public audio
 * (sorted by popularity, filtered for MP3, resolving direct URLs in parallel).
 */
object OnlineFreeSoundRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String): OnlineSoundResult = withContext(Dispatchers.IO) {
        val raw = query.trim().ifBlank { "bell" }
        try {
            var items = runArchiveQuery(raw)
            if (items.isEmpty() && raw.contains(" ")) {
                // Retry with single primary keyword so searches never come back needlessly empty.
                items = runArchiveQuery(raw.substringBefore(" "))
            }
            if (items.isEmpty()) {
                items = runArchiveQuery("adhan")
            }
            OnlineSoundResult.Success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            OnlineSoundResult.Error(e.localizedMessage ?: "Unable to connect to online free sound library.")
        }
    }

    private suspend fun runArchiveQuery(keyword: String): List<SoundEntry> = coroutineScope {
        val safeKw = keyword.replace(Regex("[^a-zA-Z0-9\\s]"), " ").trim().ifBlank { "bell" }
        val encoded = URLEncoder.encode(
            "($safeKw) AND mediatype:audio AND format:MP3",
            "UTF-8"
        )
        val searchUrl = "https://archive.org/advancedsearch.php?q=$encoded" +
            "&fl[]=identifier,title,creator&sort[]=downloads+desc&rows=12&page=1&output=json"
        val req = Request.Builder()
            .url(searchUrl)
            .header("User-Agent", "FajrAlarm/1.0")
            .build()
        val bodyStr = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        val docs = JSONObject(bodyStr).optJSONObject("response")?.optJSONArray("docs") ?: return@coroutineScope emptyList()

        val candidates = mutableListOf<Triple<String, String, String>>()
        for (i in 0 until minOf(docs.length(), 8)) {
            val doc = docs.optJSONObject(i) ?: continue
            val id = doc.optString("identifier").takeIf { it.isNotBlank() } ?: continue
            val title = doc.optString("title").ifBlank { id }.take(70)
            val creator = doc.optString("creator").ifBlank { "Archive.org" }.take(40)
            candidates.add(Triple(id, title, creator))
        }

        // Resolve direct MP3 URLs in parallel so search completes quickly without freezing.
        candidates.map { (id, title, creator) ->
            async(Dispatchers.IO) {
                val mp3Url = resolveDirectMp3Url(id) ?: return@async null
                SoundEntry(
                    id = "ia_${id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)}",
                    source = SoundSource.CATALOG,
                    title = title,
                    category = "Online Free",
                    durationSeconds = 0,
                    license = "Public / CC",
                    attribution = creator,
                    previewUrl = mp3Url
                )
            }
        }.awaitAll().filterNotNull().take(8)
    }

    private fun resolveDirectMp3Url(identifier: String): String? {
        return try {
            val metaUrl = "https://archive.org/metadata/$identifier/files"
            val req = Request.Builder()
                .url(metaUrl)
                .header("User-Agent", "FajrAlarm/1.0")
                .build()
            val jsonStr = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string().orEmpty()
            }
            val files = JSONObject(jsonStr).optJSONArray("result") ?: return null
            for (i in 0 until files.length()) {
                val f = files.optJSONObject(i) ?: continue
                val name = f.optString("name")
                val size = f.optString("size").toLongOrNull() ?: 0L
                val lower = name.lowercase()
                if (lower.endsWith(".mp3") && size in 15_000L..12_000_000L) {
                    val encodedName = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
                    return "https://archive.org/download/$identifier/$encodedName"
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
