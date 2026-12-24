package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.data.SoundEntry
import com.example.data.SoundSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object BuiltInSounds {
    private const val SAMPLE_RATE = 22050
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()

    val all: List<SoundEntry> = listOf(
        SoundEntry(
            id = "builtin_dawn_chime",
            source = SoundSource.BUILTIN,
            title = "Dawn Chime",
            titleAr = "أجراس الفجر الهادئة",
            category = "Gentle",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        ),
        SoundEntry(
            id = "builtin_hijaz_call",
            source = SoundSource.BUILTIN,
            title = "Morning Hijaz",
            titleAr = "مقام حجاز الصباح",
            category = "Athan mood",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        ),
        SoundEntry(
            id = "builtin_serenity_rast",
            source = SoundSource.BUILTIN,
            title = "Fajr Rast Echo",
            titleAr = "صدى الفجر الهادئ",
            category = "Athan mood",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        ),
        SoundEntry(
            id = "builtin_digital_pulse",
            source = SoundSource.BUILTIN,
            title = "Digital Pulse",
            titleAr = "نبض رقمي واضح",
            category = "Alarm",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        ),
        SoundEntry(
            id = "builtin_warm_bell",
            source = SoundSource.BUILTIN,
            title = "Warm Brass Bell",
            titleAr = "جرس نحاسي دافئ",
            category = "Classic",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        ),
        SoundEntry(
            id = "builtin_ascending_arc",
            source = SoundSource.BUILTIN,
            title = "Ascending Dawn",
            titleAr = "صعود تدريجي قوي",
            category = "Progressive",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        ),
        SoundEntry(
            id = "builtin_gentle_drops",
            source = SoundSource.BUILTIN,
            title = "Morning Dew",
            titleAr = "قطرات الصباح",
            category = "Gentle",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        ),
        SoundEntry(
            id = "builtin_loud_siren",
            source = SoundSource.BUILTIN,
            title = "Heavy Sleeper Alarm",
            titleAr = "منبه قوي للنوم الثقيل",
            category = "Loud",
            durationSeconds = 4,
            license = "Commercial-free",
            attribution = "Built-in original"
        )
    )

    fun getOrGeneratePcm(soundId: String): ShortArray {
        pcmCache[soundId]?.let { return it }
        val generated = generateLoopPcm(soundId, SAMPLE_RATE)
        pcmCache[soundId] = generated
        return generated
    }

    fun sampleRate(): Int = SAMPLE_RATE

    private fun generateLoopPcm(soundId: String, sampleRate: Int): ShortArray {
        val durationSec = 4
        val total = sampleRate * durationSec
        val buffer = ShortArray(total)

        val pattern = when (soundId) {
            "builtin_hijaz_call" -> doubleArrayOf(293.66, 311.13, 369.99, 392.00, 440.00, 392.00, 369.99, 293.66)
            "builtin_serenity_rast" -> doubleArrayOf(261.63, 293.66, 329.63, 392.00, 349.23, 329.63, 293.66, 261.63)
            "builtin_warm_bell" -> doubleArrayOf(523.25, 0.0, 659.25, 0.0, 523.25, 0.0, 783.99, 0.0)
            "builtin_digital_pulse" -> doubleArrayOf(1046.5, 1046.5, 0.0, 0.0, 880.0, 880.0, 0.0, 0.0, 1046.5, 1046.5, 0.0, 0.0, 1174.66, 1174.66, 0.0, 0.0)
            "builtin_ascending_arc" -> doubleArrayOf(261.63, 329.63, 392.00, 523.25, 659.25, 783.99, 987.77, 1046.5)
            "builtin_gentle_drops" -> doubleArrayOf(659.25, 0.0, 783.99, 0.0, 987.77, 0.0, 783.99, 0.0)
            "builtin_loud_siren" -> doubleArrayOf(820.0, 1180.0, 820.0, 1180.0, 820.0, 1180.0, 820.0, 1180.0)
            else -> doubleArrayOf(392.00, 493.88, 587.33, 783.99, 587.33, 493.88, 392.00, 0.0)
        }

        val noteSamples = total / pattern.size
        val noteDurationSec = noteSamples.toDouble() / sampleRate

        for (i in 0 until total) {
            val noteIndex = (i / noteSamples).coerceAtMost(pattern.lastIndex)
            val localPos = i % noteSamples
            val localT = localPos.toDouble() / sampleRate
            val freq = pattern[noteIndex]
            val sample = if (freq <= 0.0) {
                0.0
            } else {
                val env = when (soundId) {
                    "builtin_digital_pulse" -> {
                        val pulseCycle = localT % 0.14
                        if (pulseCycle < 0.09) {
                            val a = (pulseCycle / 0.006).coerceAtMost(1.0)
                            val r = ((0.09 - pulseCycle) / 0.012).coerceIn(0.0, 1.0)
                            a * r
                        } else 0.0
                    }
                    "builtin_loud_siren" -> {
                        val fadeIn = (localT / 0.015).coerceAtMost(1.0)
                        val fadeOut = ((noteDurationSec - localT) / 0.015).coerceIn(0.0, 1.0)
                        fadeIn * fadeOut * 0.95
                    }
                    "builtin_warm_bell" -> {
                        val a = (localT / 0.01).coerceAtMost(1.0)
                        a * exp(-localT * 3.8)
                    }
                    "builtin_gentle_drops" -> {
                        val a = (localT / 0.015).coerceAtMost(1.0)
                        a * exp(-localT * 5.2)
                    }
                    else -> {
                        val attack = (localT / 0.035).coerceAtMost(1.0)
                        val decay = exp(-localT * 2.0)
                        val tail = ((noteDurationSec - localT) / 0.025).coerceIn(0.0, 1.0)
                        attack * decay * tail
                    }
                }
                val fundamental = sin(2.0 * PI * freq * localT)
                val overtone = when (soundId) {
                    "builtin_loud_siren" -> 0.45 * sin(2.0 * PI * (freq * 1.5) * localT) + 0.25 * sin(2.0 * PI * (freq * 2.0) * localT)
                    "builtin_digital_pulse" -> 0.30 * sin(2.0 * PI * (freq * 2.0) * localT) + 0.20 * sin(2.0 * PI * (freq * 3.0) * localT)
                    "builtin_hijaz_call", "builtin_serenity_rast" -> 0.28 * sin(2.0 * PI * (freq * 2.0) * localT) + 0.14 * sin(2.0 * PI * (freq * 3.0) * localT)
                    else -> 0.24 * sin(2.0 * PI * (freq * 2.0) * localT) + 0.10 * sin(2.0 * PI * (freq * 3.0) * localT)
                }
                (fundamental + overtone) * 0.72 * env
            }
            buffer[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buffer
    }
}

object AudioCacheManager {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun cacheDir(context: Context): File =
        File(context.filesDir, "cached_sounds").apply { mkdirs() }

    fun getCachedFile(context: Context, soundId: String): File? {
        val safeName = soundId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        val file = File(cacheDir(context), "$safeName.mp3")
        if (file.exists() && file.length() > 1024L) return file
        val legacy = File(cacheDir(context), "$safeName.audio")
        return if (legacy.exists() && legacy.length() > 1024L) legacy else null
    }

    suspend fun downloadAndCache(context: Context, soundId: String, url: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                if (url.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty audio URL"))
                val safeName = soundId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
                val target = File(cacheDir(context), "$safeName.mp3")
                val temp = File(cacheDir(context), "$safeName.tmp")
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "FajrAlarm/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
                    }
                    val body = response.body ?: return@withContext Result.failure(IllegalStateException("Empty body"))
                    temp.outputStream().use { out ->
                        body.byteStream().copyTo(out)
                    }
                }
                if (temp.length() < 1024L) {
                    temp.delete()
                    return@withContext Result.failure(IllegalStateException("Audio file too small"))
                }
                if (target.exists()) target.delete()
                temp.renameTo(target)
                Result.success(target)
            } catch (e: Exception) {
                Log.e("AudioCache", "Failed to cache sound $soundId", e)
                Result.failure(e)
            }
        }
}

object AlarmAudioPlayer {
    private const val TAG = "AlarmAudioPlayer"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var synthJob: Job? = null
    @Volatile private var audioTrack: AudioTrack? = null
    @Volatile private var mediaPlayer: MediaPlayer? = null
    @Volatile private var playGeneration: Long = 0L
    @Volatile var currentlyPlayingId: String? = null
        private set

    fun playPreview(
        context: Context,
        sound: SoundEntry,
        onEnded: (() -> Unit)? = null,
        onFallbackUsed: (() -> Unit)? = null
    ) {
        stop()
        val gen = ++playGeneration
        currentlyPlayingId = sound.id
        val localFile = sound.localCachePath?.takeIf { !it.startsWith("content://") && File(it).exists() }
        val resolved = when {
            localFile != null -> Uri.fromFile(File(localFile)).toString()
            sound.localCachePath?.startsWith("content://") == true -> sound.localCachePath
            else -> sound.previewUrl
        }
        playInternal(
            context = context.applicationContext,
            gen = gen,
            source = sound.source,
            soundId = sound.id,
            uriOrUrl = resolved,
            usageAlarm = false,
            loop = false,
            initialVolume = 1.0f,
            onEnded = onEnded,
            onFallbackUsed = onFallbackUsed
        )
    }

    fun playAlarm(
        context: Context,
        source: SoundSource,
        soundId: String,
        uriOrUrl: String,
        initialVolume: Float,
        onFallbackUsed: (() -> Unit)? = null
    ) {
        stop()
        val gen = ++playGeneration
        currentlyPlayingId = soundId
        val cachedFile = AudioCacheManager.getCachedFile(context, soundId)
        val resolvedUri = when {
            cachedFile != null -> Uri.fromFile(cachedFile).toString()
            source == SoundSource.DEVICE && uriOrUrl.isNotBlank() -> uriOrUrl
            else -> uriOrUrl
        }
        playInternal(
            context = context.applicationContext,
            gen = gen,
            source = source,
            soundId = soundId,
            uriOrUrl = resolvedUri,
            usageAlarm = true,
            loop = true,
            initialVolume = initialVolume.coerceIn(0.25f, 1.0f),
            onEnded = null,
            onFallbackUsed = onFallbackUsed
        )
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0.05f, 1.0f)
        try { mediaPlayer?.setVolume(v, v) } catch (_: Exception) {}
        try { audioTrack?.setVolume(v) } catch (_: Exception) {}
    }

    fun stop() {
        playGeneration++
        currentlyPlayingId = null
        synthJob?.cancel()
        synthJob = null
        val track = audioTrack
        audioTrack = null
        if (track != null) {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.flush()
                track.release()
            } catch (_: Exception) {}
        }
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            } catch (_: Exception) {}
        }
    }

    private fun playInternal(
        context: Context,
        gen: Long,
        source: SoundSource,
        soundId: String,
        uriOrUrl: String,
        usageAlarm: Boolean,
        loop: Boolean,
        initialVolume: Float,
        onEnded: (() -> Unit)?,
        onFallbackUsed: (() -> Unit)?
    ) {
        if (source == SoundSource.BUILTIN || uriOrUrl.isBlank()) {
            playSynth(gen, soundId, usageAlarm, loop, initialVolume, onEnded)
            return
        }
        // Prepare MediaPlayer on background thread to prevent UI jank.
        synthJob = scope.launch {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(if (usageAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val mp = MediaPlayer()
                mp.setAudioAttributes(attrs)
                if (uriOrUrl.startsWith("http://") || uriOrUrl.startsWith("https://")) {
                    mp.setDataSource(uriOrUrl)
                } else {
                    mp.setDataSource(context, Uri.parse(uriOrUrl))
                }
                mp.isLooping = loop
                mp.setVolume(initialVolume, initialVolume)
                mp.setOnPreparedListener { player ->
                    if (gen != playGeneration) {
                        try { player.release() } catch (_: Exception) {}
                    } else {
                        try { player.start() } catch (_: Exception) {}
                    }
                }
                mp.setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error ($what/$extra) for $soundId; using fallback")
                    if (gen == playGeneration) {
                        playSynth(gen, "builtin_dawn_chime", usageAlarm, loop, initialVolume, onEnded)
                        onFallbackUsed?.invoke()
                    }
                    true
                }
                if (!loop) {
                    mp.setOnCompletionListener {
                        if (gen == playGeneration) {
                            stop()
                            onEnded?.invoke()
                        }
                    }
                }
                if (gen != playGeneration) {
                    mp.release()
                    return@launch
                }
                mediaPlayer = mp
                mp.prepareAsync()
            } catch (e: Exception) {
                Log.w(TAG, "Could not prepare audio for $soundId; falling back to built-in tone", e)
                if (gen == playGeneration) {
                    playSynth(gen, "builtin_dawn_chime", usageAlarm, loop, initialVolume, onEnded)
                    onFallbackUsed?.invoke()
                }
            }
        }
    }

    private fun playSynth(
        gen: Long,
        soundId: String,
        usageAlarm: Boolean,
        loop: Boolean,
        volume: Float,
        onEnded: (() -> Unit)?
    ) {
        synthJob = scope.launch {
            var localTrack: AudioTrack? = null
            try {
                val sampleRate = BuiltInSounds.sampleRate()
                val pcm = BuiltInSounds.getOrGeneratePcm(soundId)
                if (gen != playGeneration || !isActive) return@launch

                val byteSize = pcm.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(if (usageAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                localTrack = track
                track.write(pcm, 0, pcm.size)
                if (loop) {
                    track.setLoopPoints(0, pcm.size, -1)
                }
                track.setVolume(volume)
                if (gen != playGeneration || !isActive) {
                    track.release()
                    return@launch
                }
                audioTrack = track
                track.play()

                if (loop) {
                    while (isActive && gen == playGeneration) {
                        delay(500L)
                    }
                } else {
                    // Wait until the full 4-second static buffer finishes playing before releasing.
                    val durationMs = (pcm.size * 1000L) / sampleRate + 150L
                    delay(durationMs)
                    if (gen == playGeneration) {
                        stop()
                        onEnded?.invoke()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Synth playback failed for $soundId", e)
                if (gen == playGeneration) {
                    try { localTrack?.release() } catch (_: Exception) {}
                    onEnded?.invoke()
                }
            }
        }
    }

    fun getAlarmMaxVolume(context: Context): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
    }

    fun enforceAlarmVolume(context: Context, minPercent: Float = 0.85f) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val target = (max * minPercent).toInt().coerceAtLeast(1)
            if (am.getStreamVolume(AudioManager.STREAM_ALARM) < target) {
                am.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
            }
        } catch (_: Exception) {}
    }
}
