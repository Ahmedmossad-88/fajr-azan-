package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
import com.example.util.AppHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.sin

object BuiltInSounds {
    private const val SAMPLE_RATE = 22050
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()

    const val DEFAULT_SOUND_ID = "athan_makkah"
    const val DEFAULT_SOUND_TITLE = "Makkah Athan"
    const val DEFAULT_SOUND_URL = "https://www.islamcan.com/audio/adhan/azan1.mp3"
    const val FALLBACK_OFFLINE_ID = "builtin_clear_alert"

    val all: List<SoundEntry> = listOf(
        // --- Athan (الأذان) ---
        SoundEntry(
            id = "athan_makkah",
            source = SoundSource.BUILTIN,
            title = "Makkah Athan",
            titleAr = "أذان المسجد الحرام (مكة)",
            category = "Athan",
            durationSeconds = 180,
            license = "Free Islamic Audio",
            attribution = "Al-Masjid Al-Haram",
            previewUrl = "https://www.islamcan.com/audio/adhan/azan1.mp3"
        ),
        SoundEntry(
            id = "athan_madinah",
            source = SoundSource.BUILTIN,
            title = "Madinah Athan",
            titleAr = "أذان المسجد النبوي (المدينة)",
            category = "Athan",
            durationSeconds = 175,
            license = "Free Islamic Audio",
            attribution = "Al-Masjid An-Nabawi",
            previewUrl = "https://www.islamcan.com/audio/adhan/azan2.mp3"
        ),
        SoundEntry(
            id = "athan_fajr_call",
            source = SoundSource.BUILTIN,
            title = "Fajr Athan",
            titleAr = "أذان الفجر (الصلاة خير من النوم)",
            category = "Athan",
            durationSeconds = 190,
            license = "Free Islamic Audio",
            attribution = "AlAdhan Audio",
            previewUrl = "https://cdn.aladhan.com/audio/adhans/a1.mp3"
        ),
        SoundEntry(
            id = "athan_aqsa",
            source = SoundSource.BUILTIN,
            title = "Al-Aqsa Athan",
            titleAr = "أذان المسجد الأقصى",
            category = "Athan",
            durationSeconds = 165,
            license = "Free Islamic Audio",
            attribution = "Al-Aqsa Mosque",
            previewUrl = "https://www.islamcan.com/audio/adhan/azan3.mp3"
        ),
        SoundEntry(
            id = "athan_egypt",
            source = SoundSource.BUILTIN,
            title = "Egyptian Classic Athan",
            titleAr = "الأذان المصري الأصيل",
            category = "Athan",
            durationSeconds = 170,
            license = "Free Islamic Audio",
            attribution = "Classic Egypt",
            previewUrl = "https://www.islamcan.com/audio/adhan/azan4.mp3"
        ),
        SoundEntry(
            id = "athan_calm_call",
            source = SoundSource.BUILTIN,
            title = "Serene Athan",
            titleAr = "أذان خاشع وهادئ",
            category = "Athan",
            durationSeconds = 160,
            license = "Free Islamic Audio",
            attribution = "AlAdhan Audio",
            previewUrl = "https://cdn.aladhan.com/audio/adhans/a4.mp3"
        ),

        // --- Quran Surahs & Verses (سور وآيات من القرآن الكريم) ---
        SoundEntry(
            id = "quran_fatiha",
            source = SoundSource.BUILTIN,
            title = "Surah Al-Fatihah",
            titleAr = "سورة الفاتحة — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 48,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/1.mp3"
        ),
        SoundEntry(
            id = "quran_kursi",
            source = SoundSource.BUILTIN,
            title = "Ayat Al-Kursi",
            titleAr = "آية الكرسي — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 55,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/262.mp3"
        ),
        SoundEntry(
            id = "quran_fajr",
            source = SoundSource.BUILTIN,
            title = "Surah Al-Fajr",
            titleAr = "سورة الفجر — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 210,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/89.mp3"
        ),
        SoundEntry(
            id = "quran_duha",
            source = SoundSource.BUILTIN,
            title = "Surah Ad-Duha",
            titleAr = "سورة الضحى — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 60,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/93.mp3"
        ),
        SoundEntry(
            id = "quran_sharh",
            source = SoundSource.BUILTIN,
            title = "Surah Ash-Sharh",
            titleAr = "سورة الشرح — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 42,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/94.mp3"
        ),
        SoundEntry(
            id = "quran_ikhlas",
            source = SoundSource.BUILTIN,
            title = "Surah Al-Ikhlas",
            titleAr = "سورة الإخلاص — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 20,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/112.mp3"
        ),
        SoundEntry(
            id = "quran_falaq",
            source = SoundSource.BUILTIN,
            title = "Surah Al-Falaq",
            titleAr = "سورة الفلق — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 26,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/113.mp3"
        ),
        SoundEntry(
            id = "quran_nas",
            source = SoundSource.BUILTIN,
            title = "Surah An-Nas",
            titleAr = "سورة الناس — مشاري العفاسي",
            category = "Quran",
            durationSeconds = 32,
            license = "Islamic Network CDN",
            attribution = "Mishary Alafasy",
            previewUrl = "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/114.mp3"
        ),

        // --- Non-Musical Clear Alarm Beep (100% Offline Fallback) ---
        SoundEntry(
            id = FALLBACK_OFFLINE_ID,
            source = SoundSource.BUILTIN,
            title = "Clear Alarm Beep (No Music)",
            titleAr = "تنبيه منبه واضح (بدون موسيقى)",
            category = "Alert",
            durationSeconds = 4,
            license = "Offline Built-in",
            attribution = "Non-musical alert",
            previewUrl = ""
        )
    )

    fun findById(id: String): SoundEntry? = all.firstOrNull { it.id == id }

    fun getOrGenerateClearBeepPcm(): ShortArray {
        pcmCache[FALLBACK_OFFLINE_ID]?.let { return it }
        val durationSec = 2
        val total = SAMPLE_RATE * durationSec
        val buffer = ShortArray(total)
        val freq = 960.0
        for (i in 0 until total) {
            val t = i.toDouble() / SAMPLE_RATE
            // Crisp non-musical double-beep digital clock alert: beep-beep ... pause
            val inPulse = (t in 0.05..0.18) || (t in 0.25..0.38) || (t in 1.05..1.18) || (t in 1.25..1.38)
            val sample = if (inPulse) {
                val localStart = when {
                    t < 0.2 -> 0.05
                    t < 0.5 -> 0.25
                    t < 1.2 -> 1.05
                    else -> 1.25
                }
                val lt = t - localStart
                val attack = (lt / 0.008).coerceAtMost(1.0)
                val release = ((0.13 - lt) / 0.012).coerceIn(0.0, 1.0)
                sin(2.0 * PI * freq * t) * 0.78 * attack * release
            } else {
                0.0
            }
            buffer[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        pcmCache[FALLBACK_OFFLINE_ID] = buffer
        return buffer
    }

    fun sampleRate(): Int = SAMPLE_RATE
}

object AudioCacheManager {
    private val SAFE_NAME_REGEX = Regex("[^a-zA-Z0-9_\\-]")

    fun safeNameForId(soundId: String): String =
        soundId.replace(SAFE_NAME_REGEX, "_").take(80)

    fun cacheDir(context: Context): File =
        File(context.filesDir, "cached_sounds").apply { mkdirs() }

    fun getCachedFile(context: Context, soundId: String): File? {
        val safeName = safeNameForId(soundId)
        val file = File(cacheDir(context), "$safeName.mp3")
        if (file.exists() && file.length() > 1024L) return file
        val legacy = File(cacheDir(context), "$safeName.audio")
        return if (legacy.exists() && legacy.length() > 1024L) legacy else null
    }

    suspend fun listCachedSafeNames(context: Context): Set<String> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "cached_sounds")
            if (!dir.exists()) return@withContext emptySet()
            dir.listFiles()
                ?.asSequence()
                ?.filter {
                    it.isFile &&
                        it.length() > 1024L &&
                        (it.name.endsWith(".mp3") || it.name.endsWith(".audio"))
                }
                ?.map { it.nameWithoutExtension }
                ?.toSet()
                ?: emptySet()
        }

    suspend fun downloadAndCache(context: Context, soundId: String, url: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                if (url.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty audio URL"))
                val safeName = safeNameForId(soundId)
                val target = File(cacheDir(context), "$safeName.mp3")
                val temp = File(cacheDir(context), "$safeName.tmp")
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "FajrAlarm/1.0")
                    .build()
                AppHttpClient.audioDownload.newCall(request).execute().use { response ->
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
    private var playJob: Job? = null
    @Volatile private var audioTrack: AudioTrack? = null
    @Volatile private var mediaPlayer: MediaPlayer? = null
    @Volatile private var loudnessEnhancer: LoudnessEnhancer? = null
    @Volatile private var playGeneration: Long = 0L
    @Volatile var currentlyPlayingId: String? = null
        private set

    private fun attachExtraLoudBoost(sessionId: Int, gainMb: Int = 950) {
        releaseLoudnessEnhancer()
        if (sessionId <= 0) return
        try {
            val enhancer = LoudnessEnhancer(sessionId)
            enhancer.setTargetGain(gainMb.coerceIn(0, 1400))
            enhancer.enabled = true
            loudnessEnhancer = enhancer
        } catch (e: Exception) {
            Log.w(TAG, "LoudnessEnhancer unavailable on device", e)
        }
    }

    private fun releaseLoudnessEnhancer() {
        val le = loudnessEnhancer
        loudnessEnhancer = null
        if (le != null) {
            try {
                le.enabled = false
                le.release()
            } catch (_: Exception) {}
        }
    }

    /**
     * Triggered by Mission Inactivity Guard if user stops interacting mid-mission:
     * immediately spikes alarm volume to 100% + engages LoudnessEnhancer booster.
     */
    fun boostToMaxUrgency(context: Context) {
        enforceAlarmVolume(context, 1.0f)
        setVolume(1.0f)
        val sid = try {
            mediaPlayer?.audioSessionId ?: audioTrack?.audioSessionId ?: 0
        } catch (_: Exception) { 0 }
        if (sid > 0) {
            attachExtraLoudBoost(sid, gainMb = 1100)
        }
    }

    fun playPreview(
        context: Context,
        sound: SoundEntry,
        onEnded: (() -> Unit)? = null,
        onFallbackUsed: (() -> Unit)? = null
    ) {
        stop()
        val gen = ++playGeneration
        currentlyPlayingId = sound.id
        val cached = AudioCacheManager.getCachedFile(context, sound.id)
        val resolved = when {
            cached != null -> Uri.fromFile(cached).toString()
            sound.localCachePath?.startsWith("content://") == true -> sound.localCachePath
            sound.localCachePath?.let { File(it).exists() } == true -> Uri.fromFile(File(sound.localCachePath)).toString()
            sound.previewUrl.isNotBlank() -> sound.previewUrl
            else -> BuiltInSounds.findById(sound.id)?.previewUrl.orEmpty()
        }
        // Background-cache remote Athan/Quran tracks while streaming preview so next alarm works 100% offline.
        if (cached == null && (resolved.startsWith("https://") || resolved.startsWith("http://"))) {
            scope.launch {
                AudioCacheManager.downloadAndCache(context.applicationContext, sound.id, resolved)
            }
        }
        playInternal(
            context = context.applicationContext,
            gen = gen,
            soundId = sound.id,
            uriOrUrl = resolved,
            usageAlarm = false,
            loop = false,
            initialVolume = 1.0f,
            onEnded = onEnded,
            onFallbackUsed = onFallbackUsed
        )
    }

    fun playRecitation(
        context: Context,
        verseId: String,
        primaryUrl: String,
        fallbackUrl: String,
        onPrepared: () -> Unit,
        onEnded: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        val gen = ++playGeneration
        currentlyPlayingId = verseId
        val appContext = context.applicationContext

        fun startSource(urlOrUri: String, retryUrl: String?) {
            playJob = scope.launch {
                try {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    val mp = MediaPlayer()
                    mp.setAudioAttributes(attrs)
                    if (urlOrUri.startsWith("http://") || urlOrUri.startsWith("https://")) {
                        mp.setDataSource(urlOrUri)
                    } else {
                        mp.setDataSource(appContext, Uri.parse(urlOrUri))
                    }
                    mp.isLooping = false
                    mp.setVolume(1.0f, 1.0f)
                    mp.setOnPreparedListener { player ->
                        if (gen != playGeneration) {
                            try { player.release() } catch (_: Exception) {}
                        } else {
                            try {
                                player.start()
                                onPrepared()
                            } catch (e: Exception) {
                                onError(e.localizedMessage ?: "Playback error")
                            }
                        }
                    }
                    mp.setOnCompletionListener {
                        if (gen == playGeneration) {
                            stop()
                            onEnded()
                        }
                    }
                    mp.setOnErrorListener { player, _, _ ->
                        try { player.release() } catch (_: Exception) {}
                        if (gen == playGeneration) {
                            mediaPlayer = null
                            if (!retryUrl.isNullOrBlank()) {
                                startSource(retryUrl, null)
                            } else {
                                stop()
                                onError("Unable to stream recitation. Check your internet connection.")
                            }
                        }
                        true
                    }
                    if (gen != playGeneration) {
                        mp.release()
                        return@launch
                    }
                    mediaPlayer = mp
                    mp.prepareAsync()
                } catch (e: Exception) {
                    if (gen == playGeneration) {
                        if (!retryUrl.isNullOrBlank()) {
                            startSource(retryUrl, null)
                        } else {
                            stop()
                            onError(e.localizedMessage ?: "Unable to play recitation.")
                        }
                    }
                }
            }
        }

        playJob = scope.launch {
            val cached = AudioCacheManager.getCachedFile(appContext, verseId)
            if (gen != playGeneration) return@launch
            if (cached != null) {
                startSource(Uri.fromFile(cached).toString(), primaryUrl)
            } else {
                // Background cache while streaming so future replays work 100% offline
                scope.launch {
                    val res = AudioCacheManager.downloadAndCache(appContext, verseId, primaryUrl)
                    if (res.isFailure && fallbackUrl.isNotBlank()) {
                        AudioCacheManager.downloadAndCache(appContext, verseId, fallbackUrl)
                    }
                }
                startSource(primaryUrl, fallbackUrl.takeIf { it.isNotBlank() && it != primaryUrl })
            }
        }
    }

    /**
     * Streams a complete Quran Surah or plays an offline downloaded MP3 continuously,
     * with automatic fallback server, playback speed (0.75x..2.0x), pause/resume, and seek support.
     */
    fun playFullSurah(
        context: Context,
        trackId: String,
        primaryUrl: String,
        fallbackUrl: String,
        localFilePath: String? = null,
        playbackSpeed: Float = 1.0f,
        isLiveStream: Boolean = false,
        onPrepared: (durationMs: Int) -> Unit,
        onEnded: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        val gen = ++playGeneration
        currentlyPlayingId = trackId
        val appContext = context.applicationContext

        fun startStream(url: String, retryUrl: String?) {
            playJob = scope.launch {
                try {
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                    val mp = MediaPlayer()
                    mp.setAudioAttributes(attrs)
                    when {
                        url.startsWith("http://") || url.startsWith("https://") -> mp.setDataSource(url)
                        url.startsWith("/") -> mp.setDataSource(url)
                        else -> mp.setDataSource(appContext, Uri.parse(url))
                    }
                    mp.isLooping = false
                    mp.setVolume(1.0f, 1.0f)
                    mp.setOnPreparedListener { player ->
                        if (gen != playGeneration) {
                            try { player.release() } catch (_: Exception) {}
                        } else {
                            try {
                                val dur = if (isLiveStream) 0 else runCatching { player.duration }.getOrDefault(0).coerceAtLeast(0)
                                if (!isLiveStream && playbackSpeed != 1.0f) {
                                    runCatching {
                                        player.playbackParams = player.playbackParams.setSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
                                    }
                                }
                                player.start()
                                onPrepared(dur)
                            } catch (e: Exception) {
                                onError(e.localizedMessage ?: "Playback error")
                            }
                        }
                    }
                    mp.setOnCompletionListener {
                        if (gen == playGeneration) {
                            stop()
                            onEnded()
                        }
                    }
                    mp.setOnErrorListener { player, _, _ ->
                        try { player.release() } catch (_: Exception) {}
                        if (gen == playGeneration) {
                            mediaPlayer = null
                            if (!retryUrl.isNullOrBlank()) {
                                startStream(retryUrl, null)
                            } else {
                                stop()
                                onError("Unable to stream recitation. Check your internet connection.")
                            }
                        }
                        true
                    }
                    if (gen != playGeneration) {
                        mp.release()
                        return@launch
                    }
                    mediaPlayer = mp
                    mp.prepareAsync()
                } catch (e: Exception) {
                    if (gen == playGeneration) {
                        if (!retryUrl.isNullOrBlank()) {
                            startStream(retryUrl, null)
                        } else {
                            stop()
                            onError(e.localizedMessage ?: "Unable to stream recitation.")
                        }
                    }
                }
            }
        }

        val initialUrl = if (!localFilePath.isNullOrBlank() && File(localFilePath).exists()) {
            localFilePath
        } else {
            primaryUrl
        }
        val retry = when {
            initialUrl == localFilePath -> primaryUrl
            fallbackUrl.isNotBlank() && fallbackUrl != primaryUrl -> fallbackUrl
            else -> null
        }
        startStream(initialUrl, retry)
    }

    fun setPlaybackSpeed(speed: Float) {
        try {
            val mp = mediaPlayer ?: return
            val clamped = speed.coerceIn(0.5f, 2.0f)
            val wasPlaying = mp.isPlaying
            mp.playbackParams = mp.playbackParams.setSpeed(clamped)
            if (!wasPlaying && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Exception) {}
    }

    fun pauseMedia(): Boolean {
        return try {
            val mp = mediaPlayer
            if (mp != null && mp.isPlaying) {
                mp.pause()
                true
            } else false
        } catch (_: Exception) { false }
    }

    fun resumeMedia(): Boolean {
        return try {
            val mp = mediaPlayer
            if (mp != null && !mp.isPlaying) {
                mp.start()
                true
            } else false
        } catch (_: Exception) { false }
    }

    fun seekMediaTo(positionMs: Int) {
        try {
            mediaPlayer?.seekTo(positionMs.coerceAtLeast(0))
        } catch (_: Exception) {}
    }

    fun seekRelativeMs(deltaMs: Int): Int {
        return try {
            val mp = mediaPlayer ?: return 0
            val dur = mp.duration.coerceAtLeast(0)
            val target = (mp.currentPosition + deltaMs).coerceIn(0, if (dur > 0) dur else Int.MAX_VALUE)
            mp.seekTo(target)
            target
        } catch (_: Exception) { 0 }
    }

    fun currentMediaPositionMs(): Int = try {
        mediaPlayer?.currentPosition?.coerceAtLeast(0) ?: 0
    } catch (_: Exception) { 0 }

    fun currentMediaDurationMs(): Int = try {
        mediaPlayer?.duration?.coerceAtLeast(0) ?: 0
    } catch (_: Exception) { 0 }

    fun playAlarm(
        context: Context,
        source: SoundSource,
        soundId: String,
        uriOrUrl: String,
        initialVolume: Float,
        extraLoud: Boolean = false,
        onFallbackUsed: (() -> Unit)? = null
    ) {
        stop()
        val gen = ++playGeneration
        currentlyPlayingId = soundId
        val cachedFile = AudioCacheManager.getCachedFile(context, soundId)
        val builtInUrl = BuiltInSounds.findById(soundId)?.previewUrl.orEmpty()
        val resolvedUri = when {
            cachedFile != null -> Uri.fromFile(cachedFile).toString()
            source == SoundSource.DEVICE && uriOrUrl.isNotBlank() -> uriOrUrl
            uriOrUrl.isNotBlank() -> uriOrUrl
            builtInUrl.isNotBlank() -> builtInUrl
            else -> ""
        }
        playInternal(
            context = context.applicationContext,
            gen = gen,
            soundId = soundId,
            uriOrUrl = resolvedUri,
            usageAlarm = true,
            loop = true,
            initialVolume = initialVolume.coerceIn(0.25f, 1.0f),
            extraLoud = extraLoud,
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
        playJob?.cancel()
        playJob = null
        releaseLoudnessEnhancer()
        AlarmVoiceAnnouncer.stop()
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
        soundId: String,
        uriOrUrl: String,
        usageAlarm: Boolean,
        loop: Boolean,
        initialVolume: Float,
        extraLoud: Boolean = false,
        onEnded: (() -> Unit)?,
        onFallbackUsed: (() -> Unit)?
    ) {
        if (uriOrUrl.isBlank() || soundId == BuiltInSounds.FALLBACK_OFFLINE_ID) {
            playOfflineBeep(gen, usageAlarm, loop, initialVolume, extraLoud, onEnded)
            return
        }
        playJob = scope.launch {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(if (usageAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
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
                        try {
                            if (extraLoud) attachExtraLoudBoost(player.audioSessionId)
                            player.start()
                        } catch (_: Exception) {}
                    }
                }
                mp.setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error ($what/$extra) for $soundId; using non-musical offline alert")
                    if (gen == playGeneration) {
                        playOfflineBeep(gen, usageAlarm, loop, initialVolume, extraLoud, onEnded)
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
                Log.w(TAG, "Could not prepare audio for $soundId; falling back to offline alert", e)
                if (gen == playGeneration) {
                    playOfflineBeep(gen, usageAlarm, loop, initialVolume, extraLoud, onEnded)
                    onFallbackUsed?.invoke()
                }
            }
        }
    }

    private fun playOfflineBeep(
        gen: Long,
        usageAlarm: Boolean,
        loop: Boolean,
        volume: Float,
        extraLoud: Boolean = false,
        onEnded: (() -> Unit)?
    ) {
        playJob = scope.launch {
            var localTrack: AudioTrack? = null
            try {
                val sampleRate = BuiltInSounds.sampleRate()
                val pcm = BuiltInSounds.getOrGenerateClearBeepPcm()
                if (gen != playGeneration || !isActive) return@launch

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
                    .setBufferSizeInBytes(pcm.size * 2)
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
                if (extraLoud) attachExtraLoudBoost(track.audioSessionId)
                track.play()

                if (loop) {
                    while (isActive && gen == playGeneration) {
                        delay(500L)
                    }
                } else {
                    val durationMs = (pcm.size * 1000L) / sampleRate + 150L
                    delay(durationMs)
                    if (gen == playGeneration) {
                        stop()
                        onEnded?.invoke()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Offline beep playback failed", e)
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

/**
 * Announces the current time and an encouraging Islamic morning greeting via Android TextToSpeech
 * on the ALARM audio stream when an alarm starts ringing.
 */
object AlarmVoiceAnnouncer {
    @Volatile
    private var tts: TextToSpeech? = null

    fun announceAlarm(context: Context, label: String, isArabic: Boolean) {
        stop()
        val appCtx = context.applicationContext
        val timeText = SimpleDateFormat("h:mm a", if (isArabic) Locale("ar") else Locale.US).format(Date())
        val message = if (isArabic) {
            "الساعة الآن $timeText. $label. الصلاة خير من النوم، استيقظ بنشاط وبارك الله في يومك."
        } else {
            "It is $timeText. $label. Prayer is better than sleep. Rise and begin your blessed morning."
        }
        try {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(appCtx) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val t = engine ?: return@TextToSpeech
                    val targetLocale = if (isArabic) Locale("ar") else Locale.US
                    val res = t.setLanguage(targetLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        t.setLanguage(Locale.US)
                    }
                    t.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    t.setSpeechRate(0.95f)
                    t.speak(message, TextToSpeech.QUEUE_FLUSH, null, "fajr_alarm_greeting")
                }
            }
            tts = engine
        } catch (_: Exception) {}
    }

    fun stop() {
        val current = tts
        tts = null
        if (current != null) {
            try {
                current.stop()
                current.shutdown()
            } catch (_: Exception) {}
        }
    }
}
