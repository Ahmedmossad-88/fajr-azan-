package com.example.fajr

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Free, zero-API-key prayer times API client using Aladhan.com.
 * Falls back transparently to offline FajrCalculator when offline or unreachable.
 */
object AladhanApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun fetchTodayTimings(
        latitude: Double,
        longitude: Double,
        method: FajrCalcMethod
    ): DailyDawnTimes? = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.aladhan.com/v1/timings?latitude=$latitude&longitude=$longitude&method=${method.aladhanMethodId}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "FajrAlarm/1.0")
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                resp.body?.string().orEmpty()
            }
            val timings = JSONObject(body)
                .optJSONObject("data")
                ?.optJSONObject("timings")
                ?: return@withContext null

            val f = parseHm(timings.optString("Fajr")) ?: return@withContext null
            val s = parseHm(timings.optString("Sunrise")) ?: return@withContext null
            val d = parseHm(timings.optString("Dhuhr")) ?: return@withContext null
            val a = parseHm(timings.optString("Asr")) ?: return@withContext null
            val m = parseHm(timings.optString("Maghrib")) ?: return@withContext null
            val i = parseHm(timings.optString("Isha")) ?: return@withContext null

            val now = Calendar.getInstance()
            fun toMillis(pair: Pair<Int, Int>): Long = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, pair.first)
                set(Calendar.MINUTE, pair.second)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            DailyDawnTimes(
                fajrHour = f.first, fajrMinute = f.second,
                sunriseHour = s.first, sunriseMinute = s.second,
                dhuhrHour = d.first, dhuhrMinute = d.second,
                asrHour = a.first, asrMinute = a.second,
                maghribHour = m.first, maghribMinute = m.second,
                ishaHour = i.first, ishaMinute = i.second,
                fajrTimeMillis = toMillis(f),
                sunriseTimeMillis = toMillis(s),
                dhuhrTimeMillis = toMillis(d),
                asrTimeMillis = toMillis(a),
                maghribTimeMillis = toMillis(m),
                ishaTimeMillis = toMillis(i),
                fromApi = true
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseHm(raw: String): Pair<Int, Int>? {
        val clean = raw.trim().substringBefore(" ")
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return Pair(h.coerceIn(0, 23), m.coerceIn(0, 59))
    }
}
