package com.example.util

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Single shared OkHttpClient pool for the entire app.
 * Reuses one Dispatcher thread pool and one ConnectionPool across Aladhan prayer times,
 * Freesound, Archive.org sound search, and offline audio downloads to minimize idle RAM.
 */
object AppHttpClient {
    val shared: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    val audioDownload: OkHttpClient by lazy {
        shared.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}
