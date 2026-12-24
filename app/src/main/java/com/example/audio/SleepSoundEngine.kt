package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SleepTrackKind {
    AMBIENT_RAIN,
    AMBIENT_NIGHT_WIND,
    AMBIENT_OCEAN_WAVES,
    AMBIENT_DAWN_HUSH,
    QURAN_AYAT_AL_KURSI,
    QURAN_SURAH_AL_MULK
}

@Immutable
data class SleepTrack(
    val id: String,
    val kind: SleepTrackKind,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val audioUrl: String = "",
    val fallbackUrl: String = ""
)

object SleepSoundCatalog {
    val all: List<SleepTrack> = listOf(
        SleepTrack(
            id = "sleep_rain",
            kind = SleepTrackKind.AMBIENT_RAIN,
            titleEn = "Masjid Rain",
            titleAr = "مطر هادئ",
            subtitleEn = "Gentle offline courtyard rainfall",
            subtitleAr = "صوت مطر لطيف يعمل بدون إنترنت"
        ),
        SleepTrack(
            id = "sleep_wind",
            kind = SleepTrackKind.AMBIENT_NIGHT_WIND,
            titleEn = "Night Breeze",
            titleAr = "نسيم الليل",
            subtitleEn = "Warm low-frequency evening wind",
            subtitleAr = "نسيم ليلي دافئ ومريح للأعصاب"
        ),
        SleepTrack(
            id = "sleep_ocean",
            kind = SleepTrackKind.AMBIENT_OCEAN_WAVES,
            titleEn = "Calm Waves",
            titleAr = "أمواج هادئة",
            subtitleEn = "Slow rhythmic sea tide for deep sleep",
            subtitleAr = "أمواج بحر بطيئة لنوم عميق"
        ),
        SleepTrack(
            id = "sleep_hush",
            kind = SleepTrackKind.AMBIENT_DAWN_HUSH,
            titleEn = "Suhoor Stillness",
            titleAr = "سكينة السحر",
            subtitleEn = "Deep brown noise to mask distractions",
            subtitleAr = "ضوضاء بنية ناعمة لعزل الضوضاء"
        ),
        SleepTrack(
            id = "sleep_kursi",
            kind = SleepTrackKind.QURAN_AYAT_AL_KURSI,
            titleEn = "Ayat Al-Kursi",
            titleAr = "آية الكرسي",
            subtitleEn = "Bedtime protection — Sheikh Alafasy",
            subtitleAr = "حصن قبل النوم — الشيخ مشاري العفاسي",
            audioUrl = "https://everyayah.com/data/Alafasy_128kbps/002255.mp3",
            fallbackUrl = "https://everyayah.com/data/Husary_128kbps/002255.mp3"
        ),
        SleepTrack(
            id = "sleep_mulk",
            kind = SleepTrackKind.QURAN_SURAH_AL_MULK,
            titleEn = "Surah Al-Mulk (1)",
            titleAr = "سورة الملك",
            subtitleEn = "Soothing recitation — Sheikh Alafasy",
            subtitleAr = "تلاوة هادئة قبل النوم — الشيخ العفاسي",
            audioUrl = "https://everyayah.com/data/Alafasy_128kbps/067001.mp3",
            fallbackUrl = "https://everyayah.com/data/Husary_128kbps/067001.mp3"
        )
    )

    fun findById(id: String): SleepTrack = all.firstOrNull { it.id == id } ?: all.first()
}

/**
 * Lightweight, zero-APK-size procedural ambient sleep sound generator using AudioTrack.
 * Produces silky pink/brown noise soundscapes (Rain, Wind, Ocean Waves, Stillness) 100% offline.
 */
object AmbientSleepSynth {
    private const val SAMPLE_RATE = 22050
    @Volatile
    private var running = false
    @Volatile
    private var gain = 0.65f
    private var worker: Thread? = null
    private var track: AudioTrack? = null

    fun start(kind: SleepTrackKind, initialVolume: Float = 0.65f) {
        stop()
        gain = initialVolume.coerceIn(0f, 1f)
        running = true
        val t = Thread({
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                running = false
                return@Thread
            }
            track = audioTrack
            val pcm = ShortArray(2048)
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var b3 = 0.0
            var b4 = 0.0
            var b5 = 0.0
            var b6 = 0.0
            var brown = 0.0
            var lp = 0.0
            var sampleIndex = 0L

            try {
                audioTrack.play()
                while (running) {
                    val curGain = gain
                    for (i in pcm.indices) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        // Paul Kellet pink noise filter
                        b0 = 0.99886 * b0 + white * 0.0555179
                        b1 = 0.99332 * b1 + white * 0.0750759
                        b2 = 0.96900 * b2 + white * 0.1538520
                        b3 = 0.86650 * b3 + white * 0.3104856
                        b4 = 0.55000 * b4 + white * 0.5329522
                        b5 = -0.7616 * b5 - white * 0.0168980
                        val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.11
                        b6 = white * 0.115926

                        // Smooth brown noise
                        brown = (brown + 0.028 * white) / 1.028
                        val tSec = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
                        sampleIndex++

                        val sample = when (kind) {
                            SleepTrackKind.AMBIENT_RAIN -> {
                                // Warm rain + gentle shimmer modulation
                                val shimmer = 0.88 + 0.12 * sin(2.0 * PI * 0.21 * tSec)
                                lp = lp * 0.65 + (pink * 0.72 + white * 0.06) * 0.35
                                lp * shimmer * 1.45
                            }
                            SleepTrackKind.AMBIENT_NIGHT_WIND -> {
                                val breeze = 0.58 + 0.42 * sin(2.0 * PI * 0.085 * tSec)
                                lp = lp * 0.86 + (brown * 2.2 + pink * 0.25) * 0.14
                                lp * breeze * 1.65
                            }
                            SleepTrackKind.AMBIENT_OCEAN_WAVES -> {
                                val wave = 0.35 + 0.65 * ((sin(2.0 * PI * 0.125 * tSec) + 1.0) * 0.5)
                                lp = lp * 0.78 + (pink * 0.65 + brown * 1.6) * 0.22
                                lp * wave * 1.55
                            }
                            else -> {
                                // Deep Suhoor Stillness brown noise
                                lp = lp * 0.90 + (brown * 2.8) * 0.10
                                lp * 1.75
                            }
                        }
                        val scaled = (sample * curGain * 32767.0).toInt().coerceIn(-32767, 32767)
                        pcm[i] = scaled.toShort()
                    }
                    audioTrack.write(pcm, 0, pcm.size)
                }
            } catch (_: Exception) {
                // Stopped cleanly
            } finally {
                try { audioTrack.stop() } catch (_: Exception) {}
                try { audioTrack.release() } catch (_: Exception) {}
            }
        }, "AmbientSleepSynth").apply {
            isDaemon = true
            start()
        }
        worker = t
    }

    fun setVolume(volume: Float) {
        gain = volume.coerceIn(0f, 1f)
    }

    fun stop() {
        running = false
        try { track?.stop() } catch (_: Exception) {}
        track = null
        worker = null
    }
}
