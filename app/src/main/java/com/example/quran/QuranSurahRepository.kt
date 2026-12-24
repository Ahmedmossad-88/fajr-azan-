package com.example.quran

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.util.AppHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

@Immutable
data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val ayahCount: Int,
    val isMakki: Boolean
) {
    fun paddedNumber(): String = String.format(Locale.US, "%03d", number)
}

@Immutable
data class SurahAyah(
    val numberInSurah: Int,
    val arabicText: String,
    val englishText: String
) {
    fun singleAyahAudioUrl(surahNumber: Int): String {
        val code = String.format(Locale.US, "%03d%03d", surahNumber, numberInSurah)
        return "https://everyayah.com/data/Alafasy_128kbps/$code.mp3"
    }

    fun singleAyahFallbackAudioUrl(surahNumber: Int): String {
        val code = String.format(Locale.US, "%03d%03d", surahNumber, numberInSurah)
        return "https://everyayah.com/data/Husary_128kbps/$code.mp3"
    }
}

@Immutable
data class LoadedSurah(
    val meta: SurahMeta,
    val ayahs: List<SurahAyah>,
    val fromOfflineCache: Boolean = false
)

@Immutable
data class QuranReciter(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val riwayahAr: String = "حفص عن عاصم - مرتل",
    val riwayahEn: String = "Hafs 'an 'Asim - Murattal",
    val riwayahFilterKey: String = "hafs",
    val letterAr: String = "أ",
    val serverBaseUrl: String,
    val fallbackBaseUrl: String
) {
    fun fullSurahAudioUrl(surahNumber: Int): String {
        val code = String.format(Locale.US, "%03d", surahNumber)
        return "${serverBaseUrl}${code}.mp3"
    }

    fun fullSurahFallbackUrl(surahNumber: Int): String {
        val code = String.format(Locale.US, "%03d", surahNumber)
        return "${fallbackBaseUrl}${code}.mp3"
    }
}

@Immutable
data class QuranRadioStation(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val streamUrl: String,
    val fallbackUrl: String = ""
)

@Immutable
data class RecentQuranEntry(
    val surahNumber: Int,
    val reciterId: String,
    val timestampMs: Long
)

object QuranSurahRepository {

    const val BASMALAH = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

    val arabicAlphabetIndex: List<String> = listOf(
        "أ", "إ", "ب", "خ", "ر", "س", "ع", "ف", "م", "ن", "ه", "ي"
    )

    val riwayahFilterKeys: List<Triple<String, String, String>> = listOf(
        Triple("all", "الكل", "All"),
        Triple("hafs", "حفص عن عاصم", "Hafs 'an 'Asim"),
        Triple("mujawwad", "مجود", "Mujawwad"),
        Triple("qaloon", "قالون عن نافع", "Qaloon"),
        Triple("warsh", "ورش عن نافع", "Warsh")
    )

    val reciters: List<QuranReciter> = listOf(
        QuranReciter(
            id = "yasser",
            nameAr = "ياسر الدوسري",
            nameEn = "Yasser Al-Dosari",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ي",
            serverBaseUrl = "https://server11.mp3quran.net/yasser/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/yasser_ad-dussary/"
        ),
        QuranReciter(
            id = "alafasy",
            nameAr = "مشاري راشد العفاسي",
            nameEn = "Mishary Alafasy",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "م",
            serverBaseUrl = "https://server8.mp3quran.net/afs/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/"
        ),
        QuranReciter(
            id = "husary",
            nameAr = "محمود خليل الحصري",
            nameEn = "Mahmoud Al-Husary",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "م",
            serverBaseUrl = "https://server13.mp3quran.net/husr/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/mahmood_khaleel_al-husaree/"
        ),
        QuranReciter(
            id = "husary_mujawwad",
            nameAr = "محمود خليل الحصري",
            nameEn = "Mahmoud Al-Husary",
            riwayahAr = "حفص عن عاصم - مجود",
            riwayahEn = "Hafs 'an 'Asim - Mujawwad",
            riwayahFilterKey = "mujawwad",
            letterAr = "م",
            serverBaseUrl = "https://server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad/",
            fallbackBaseUrl = "https://server13.mp3quran.net/husr/"
        ),
        QuranReciter(
            id = "minshawi",
            nameAr = "محمد صديق المنشاوي",
            nameEn = "Mohamed Al-Minshawi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "م",
            serverBaseUrl = "https://server10.mp3quran.net/minsh/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/muhammad_siddeeq_al-minshaawee/"
        ),
        QuranReciter(
            id = "minshawi_mujawwad",
            nameAr = "محمد صديق المنشاوي",
            nameEn = "Mohamed Al-Minshawi",
            riwayahAr = "حفص عن عاصم - مجود",
            riwayahEn = "Hafs 'an 'Asim - Mujawwad",
            riwayahFilterKey = "mujawwad",
            letterAr = "م",
            serverBaseUrl = "https://server10.mp3quran.net/minsh/Almusshaf-Al-Mojawwad/",
            fallbackBaseUrl = "https://server10.mp3quran.net/minsh/"
        ),
        QuranReciter(
            id = "abdulbasit",
            nameAr = "عبدالباسط عبدالصمد",
            nameEn = "Abdulbasit Abdulsamad",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ع",
            serverBaseUrl = "https://server7.mp3quran.net/basit/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/abdul_basit_murattal/"
        ),
        QuranReciter(
            id = "abdulbasit_mujawwad",
            nameAr = "عبدالباسط عبدالصمد",
            nameEn = "Abdulbasit Abdulsamad",
            riwayahAr = "حفص عن عاصم - مجود",
            riwayahEn = "Hafs 'an 'Asim - Mujawwad",
            riwayahFilterKey = "mujawwad",
            letterAr = "ع",
            serverBaseUrl = "https://server7.mp3quran.net/basit/Almusshaf-Al-Mojawwad/",
            fallbackBaseUrl = "https://server7.mp3quran.net/basit/"
        ),
        QuranReciter(
            id = "ahmad_huth",
            nameAr = "أحمد الحذيفي",
            nameEn = "Ahmad Al-Hudhaifi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "أ",
            serverBaseUrl = "https://server8.mp3quran.net/ahmad_huth/",
            fallbackBaseUrl = "https://server9.mp3quran.net/hthfi/"
        ),
        QuranReciter(
            id = "hawashi",
            nameAr = "أحمد الحواشي",
            nameEn = "Ahmad Al-Hawashi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "أ",
            serverBaseUrl = "https://server11.mp3quran.net/hawashi/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
        ),
        QuranReciter(
            id = "swilm",
            nameAr = "أحمد السويلم",
            nameEn = "Ahmad Al-Suwailem",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "أ",
            serverBaseUrl = "https://server14.mp3quran.net/swilm/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
        ),
        QuranReciter(
            id = "trabulsi",
            nameAr = "أحمد الطرابلسي",
            nameEn = "Ahmad Al-Trabulsi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "أ",
            serverBaseUrl = "https://server10.mp3quran.net/trabulsi/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
        ),
        QuranReciter(
            id = "trabulsi_qaloon",
            nameAr = "أحمد الطرابلسي",
            nameEn = "Ahmad Al-Trabulsi",
            riwayahAr = "قالون عن نافع - مرتل",
            riwayahEn = "Qaloon 'an Nafi' - Murattal",
            riwayahFilterKey = "qaloon",
            letterAr = "أ",
            serverBaseUrl = "https://server10.mp3quran.net/trablsi_qaloon/",
            fallbackBaseUrl = "https://server10.mp3quran.net/trabulsi/"
        ),
        QuranReciter(
            id = "nufais",
            nameAr = "أحمد النفيس",
            nameEn = "Ahmad Al-Nufais",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "أ",
            serverBaseUrl = "https://server16.mp3quran.net/nufais/Rewayat-Hafs-A-n-Assem/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
        ),
        QuranReciter(
            id = "ajm",
            nameAr = "أحمد بن علي العجمي",
            nameEn = "Ahmad Al-Ajmi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "أ",
            serverBaseUrl = "https://server10.mp3quran.net/ajm/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/ahmed_ibn_3ali_al-3ajamy/"
        ),
        QuranReciter(
            id = "abkr",
            nameAr = "إدريس أبكر",
            nameEn = "Idris Abkar",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "إ",
            serverBaseUrl = "https://server6.mp3quran.net/abkr/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/idrees_abkar/"
        ),
        QuranReciter(
            id = "balilah",
            nameAr = "بندر بليلة",
            nameEn = "Bandar Baleela",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ب",
            serverBaseUrl = "https://server6.mp3quran.net/balilah/",
            fallbackBaseUrl = "https://server11.mp3quran.net/sds/"
        ),
        QuranReciter(
            id = "jleel",
            nameAr = "خالد الجليل",
            nameEn = "Khalid Al-Jaleel",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "خ",
            serverBaseUrl = "https://server10.mp3quran.net/jleel/",
            fallbackBaseUrl = "https://server11.mp3quran.net/yasser/"
        ),
        QuranReciter(
            id = "kurdi",
            nameAr = "رعد محمد الكردي",
            nameEn = "Raad Al-Kurdi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ر",
            serverBaseUrl = "https://server6.mp3quran.net/kurdi/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
        ),
        QuranReciter(
            id = "ghamdi",
            nameAr = "سعد الغامدي",
            nameEn = "Saad Al-Ghamdi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "س",
            serverBaseUrl = "https://server7.mp3quran.net/s_gmd/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/sa3d_al-ghaamidi/complete/"
        ),
        QuranReciter(
            id = "shuraim",
            nameAr = "سعود الشريم",
            nameEn = "Saud Al-Shuraim",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "س",
            serverBaseUrl = "https://server7.mp3quran.net/shur/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/sa3ood_al-shuraym/"
        ),
        QuranReciter(
            id = "sudais",
            nameAr = "عبدالرحمن السديس",
            nameEn = "Abdulrahman Al-Sudais",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ع",
            serverBaseUrl = "https://server11.mp3quran.net/sds/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/abdurrahmaan_as-sudays/"
        ),
        QuranReciter(
            id = "qasm",
            nameAr = "عبدالمحسن القاسم",
            nameEn = "Abdulmohsen Al-Qasim",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ع",
            serverBaseUrl = "https://server8.mp3quran.net/qasm/",
            fallbackBaseUrl = "https://server11.mp3quran.net/sds/"
        ),
        QuranReciter(
            id = "jaber",
            nameAr = "علي جابر",
            nameEn = "Ali Jaber",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ع",
            serverBaseUrl = "https://server11.mp3quran.net/a_jbr/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/ali_jaber/"
        ),
        QuranReciter(
            id = "omar_qazabri_warsh",
            nameAr = "عمر القزابري",
            nameEn = "Omar Al-Qazabri",
            riwayahAr = "ورش عن نافع - مرتل",
            riwayahEn = "Warsh 'an Nafi' - Murattal",
            riwayahFilterKey = "warsh",
            letterAr = "ع",
            serverBaseUrl = "https://server9.mp3quran.net/omar_warsh/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
        ),
        QuranReciter(
            id = "fares",
            nameAr = "فارس عباد",
            nameEn = "Fares Abbad",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ف",
            serverBaseUrl = "https://server8.mp3quran.net/frs_a/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/fares/"
        ),
        QuranReciter(
            id = "maher",
            nameAr = "ماهر المعيقلي",
            nameEn = "Maher Al-Muaiqly",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "م",
            serverBaseUrl = "https://server12.mp3quran.net/maher/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/maher_256/"
        ),
        QuranReciter(
            id = "ayyub",
            nameAr = "محمد أيوب",
            nameEn = "Muhammad Ayyub",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "م",
            serverBaseUrl = "https://server8.mp3quran.net/ayyub/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/muhammad_ayyoob/"
        ),
        QuranReciter(
            id = "qtm",
            nameAr = "ناصر القطامي",
            nameEn = "Nasser Al-Qatami",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ن",
            serverBaseUrl = "https://server6.mp3quran.net/qtm/",
            fallbackBaseUrl = "https://download.quranicaudio.com/quran/nasser_bin_ali_alqatami/"
        ),
        QuranReciter(
            id = "hazza",
            nameAr = "هزاع البلوشي",
            nameEn = "Hazza Al-Balushi",
            riwayahAr = "حفص عن عاصم - مرتل",
            riwayahEn = "Hafs 'an 'Asim - Murattal",
            riwayahFilterKey = "hafs",
            letterAr = "ه",
            serverBaseUrl = "https://server11.mp3quran.net/hazza/",
            fallbackBaseUrl = "https://server8.mp3quran.net/afs/"
        )
    )

    val liveRadioStations: List<QuranRadioStation> = listOf(
        QuranRadioStation(
            id = "radio_cairo",
            titleAr = "إذاعة القرآن الكريم — القاهرة",
            titleEn = "Holy Quran Radio — Cairo",
            subtitleAr = "بث مباشر على مدار الساعة",
            subtitleEn = "24/7 Live Broadcast",
            streamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
            fallbackUrl = "https://backup.qurango.net/radio/tarateel"
        ),
        QuranRadioStation(
            id = "radio_makkah",
            titleAr = "إذاعة القرآن الكريم — مكة المكرمة",
            titleEn = "Holy Quran Radio — Makkah",
            subtitleAr = "تلاوات خاشعة من الحرمين الشريفين",
            subtitleEn = "Recitations from the Two Holy Mosques",
            streamUrl = "https://backup.qurango.net/radio/mix",
            fallbackUrl = "https://backup.qurango.net/radio/tarateel"
        ),
        QuranRadioStation(
            id = "radio_yasser",
            titleAr = "إذاعة ياسر الدوسري",
            titleEn = "Yasser Al-Dosari Radio",
            subtitleAr = "حفص عن عاصم • بث متواصل",
            subtitleEn = "Hafs • Continuous Stream",
            streamUrl = "https://backup.qurango.net/radio/yasser_aldosari",
            fallbackUrl = "https://backup.qurango.net/radio/mix"
        ),
        QuranRadioStation(
            id = "radio_alafasy",
            titleAr = "إذاعة مشاري العفاسي",
            titleEn = "Mishary Alafasy Radio",
            subtitleAr = "حفص عن عاصم • بث متواصل",
            subtitleEn = "Hafs • Continuous Stream",
            streamUrl = "https://backup.qurango.net/radio/mishary_alafasi",
            fallbackUrl = "https://backup.qurango.net/radio/mix"
        ),
        QuranRadioStation(
            id = "radio_husary",
            titleAr = "إذاعة محمود خليل الحصري",
            titleEn = "Mahmoud Al-Husary Radio",
            subtitleAr = "تلاوات مرتلة ومجودة",
            subtitleEn = "Murattal & Mujawwad Recitations",
            streamUrl = "https://backup.qurango.net/radio/mahmoud_khalil_alhussary",
            fallbackUrl = "https://backup.qurango.net/radio/mix"
        ),
        QuranRadioStation(
            id = "radio_minshawi",
            titleAr = "إذاعة محمد صديق المنشاوي",
            titleEn = "Mohamed Al-Minshawi Radio",
            subtitleAr = "تلاوات خاشعة متواصلة",
            subtitleEn = "Classic Recitations 24/7",
            streamUrl = "https://backup.qurango.net/radio/mohammed_siddiq_alminshawi",
            fallbackUrl = "https://backup.qurango.net/radio/mix"
        )
    )

    fun reciterById(id: String): QuranReciter =
        reciters.firstOrNull { it.id == id } ?: reciters.first()

    val quickPickSurahNumbers: List<Int> = listOf(1, 2, 18, 36, 55, 56, 67, 112, 113, 114)

    val allSurahs: List<SurahMeta> = listOf(
        SurahMeta(1, "الفاتحة", "Al-Fatihah", 7, true),
        SurahMeta(2, "البقرة", "Al-Baqarah", 286, false),
        SurahMeta(3, "آل عمران", "Aal-Imran", 200, false),
        SurahMeta(4, "النساء", "An-Nisa", 176, false),
        SurahMeta(5, "المائدة", "Al-Ma'idah", 120, false),
        SurahMeta(6, "الأنعام", "Al-An'am", 165, true),
        SurahMeta(7, "الأعراف", "Al-A'raf", 206, true),
        SurahMeta(8, "الأنفال", "Al-Anfal", 75, false),
        SurahMeta(9, "التوبة", "At-Tawbah", 129, false),
        SurahMeta(10, "يونس", "Yunus", 109, true),
        SurahMeta(11, "هود", "Hud", 123, true),
        SurahMeta(12, "يوسف", "Yusuf", 111, true),
        SurahMeta(13, "الرعد", "Ar-Ra'd", 43, false),
        SurahMeta(14, "إبراهيم", "Ibrahim", 52, true),
        SurahMeta(15, "الحجر", "Al-Hijr", 99, true),
        SurahMeta(16, "النحل", "An-Nahl", 128, true),
        SurahMeta(17, "الإسراء", "Al-Isra", 111, true),
        SurahMeta(18, "الكهف", "Al-Kahf", 110, true),
        SurahMeta(19, "مريم", "Maryam", 98, true),
        SurahMeta(20, "طه", "Ta-Ha", 135, true),
        SurahMeta(21, "الأنبياء", "Al-Anbiya", 112, true),
        SurahMeta(22, "الحج", "Al-Hajj", 78, false),
        SurahMeta(23, "المؤمنون", "Al-Mu'minun", 118, true),
        SurahMeta(24, "النور", "An-Nur", 64, false),
        SurahMeta(25, "الفرقان", "Al-Furqan", 77, true),
        SurahMeta(26, "الشعراء", "Ash-Shu'ara", 227, true),
        SurahMeta(27, "النمل", "An-Naml", 93, true),
        SurahMeta(28, "القصص", "Al-Qasas", 88, true),
        SurahMeta(29, "العنكبوت", "Al-Ankabut", 69, true),
        SurahMeta(30, "الروم", "Ar-Rum", 60, true),
        SurahMeta(31, "لقمان", "Luqman", 34, true),
        SurahMeta(32, "السجدة", "As-Sajdah", 30, true),
        SurahMeta(33, "الأحزاب", "Al-Ahzab", 73, false),
        SurahMeta(34, "سبأ", "Saba", 54, true),
        SurahMeta(35, "فاطر", "Fatir", 45, true),
        SurahMeta(36, "يس", "Ya-Sin", 83, true),
        SurahMeta(37, "الصافات", "As-Saffat", 182, true),
        SurahMeta(38, "ص", "Sad", 88, true),
        SurahMeta(39, "الزمر", "Az-Zumar", 75, true),
        SurahMeta(40, "غافر", "Ghafir", 85, true),
        SurahMeta(41, "فصلت", "Fussilat", 54, true),
        SurahMeta(42, "الشورى", "Ash-Shura", 53, true),
        SurahMeta(43, "الزخرف", "Az-Zukhruf", 89, true),
        SurahMeta(44, "الدخان", "Ad-Dukhan", 59, true),
        SurahMeta(45, "الجاثية", "Al-Jathiyah", 37, true),
        SurahMeta(46, "الأحقاف", "Al-Ahqaf", 35, true),
        SurahMeta(47, "محمد", "Muhammad", 38, false),
        SurahMeta(48, "الفتح", "Al-Fath", 29, false),
        SurahMeta(49, "الحجرات", "Al-Hujurat", 18, false),
        SurahMeta(50, "ق", "Qaf", 45, true),
        SurahMeta(51, "الذاريات", "Adh-Dhariyat", 60, true),
        SurahMeta(52, "الطور", "At-Tur", 49, true),
        SurahMeta(53, "النجم", "An-Najm", 62, true),
        SurahMeta(54, "القمر", "Al-Qamar", 55, true),
        SurahMeta(55, "الرحمن", "Ar-Rahman", 78, false),
        SurahMeta(56, "الواقعة", "Al-Waqi'ah", 96, true),
        SurahMeta(57, "الحديد", "Al-Hadid", 29, false),
        SurahMeta(58, "المجادلة", "Al-Mujadila", 22, false),
        SurahMeta(59, "الحشر", "Al-Hashr", 24, false),
        SurahMeta(60, "الممتحنة", "Al-Mumtahanah", 13, false),
        SurahMeta(61, "الصف", "As-Saff", 14, false),
        SurahMeta(62, "الجمعة", "Al-Jumu'ah", 11, false),
        SurahMeta(63, "المنافقون", "Al-Munafiqun", 11, false),
        SurahMeta(64, "التغابن", "At-Taghabun", 18, false),
        SurahMeta(65, "الطلاق", "At-Talaq", 12, false),
        SurahMeta(66, "التحريم", "At-Tahrim", 12, false),
        SurahMeta(67, "الملك", "Al-Mulk", 30, true),
        SurahMeta(68, "القلم", "Al-Qalam", 52, true),
        SurahMeta(69, "الحاقة", "Al-Haqqah", 52, true),
        SurahMeta(70, "المعارج", "Al-Ma'arij", 44, true),
        SurahMeta(71, "نوح", "Nuh", 28, true),
        SurahMeta(72, "الجن", "Al-Jinn", 28, true),
        SurahMeta(73, "المزمل", "Al-Muzzammil", 20, true),
        SurahMeta(74, "المدثر", "Al-Muddaththir", 56, true),
        SurahMeta(75, "القيامة", "Al-Qiyamah", 40, true),
        SurahMeta(76, "الإنسان", "Al-Insan", 31, false),
        SurahMeta(77, "المرسلات", "Al-Mursalat", 50, true),
        SurahMeta(78, "النبأ", "An-Naba", 40, true),
        SurahMeta(79, "النازعات", "An-Nazi'at", 46, true),
        SurahMeta(80, "عبس", "Abasa", 42, true),
        SurahMeta(81, "التكوير", "At-Takwir", 29, true),
        SurahMeta(82, "الانفطار", "Al-Infitar", 19, true),
        SurahMeta(83, "المطففين", "Al-Mutaffifin", 36, true),
        SurahMeta(84, "الانشقاق", "Al-Inshiqaq", 25, true),
        SurahMeta(85, "البروج", "Al-Buruj", 22, true),
        SurahMeta(86, "الطارق", "At-Tariq", 17, true),
        SurahMeta(87, "الأعلى", "Al-A'la", 19, true),
        SurahMeta(88, "الغاشية", "Al-Ghashiyah", 26, true),
        SurahMeta(89, "الفجر", "Al-Fajr", 30, true),
        SurahMeta(90, "البلد", "Al-Balad", 20, true),
        SurahMeta(91, "الشمس", "Ash-Shams", 15, true),
        SurahMeta(92, "الليل", "Al-Layl", 21, true),
        SurahMeta(93, "الضحى", "Ad-Duha", 11, true),
        SurahMeta(94, "الشرح", "Ash-Sharh", 8, true),
        SurahMeta(95, "التين", "At-Tin", 8, true),
        SurahMeta(96, "العلق", "Al-Alaq", 19, true),
        SurahMeta(97, "القدر", "Al-Qadr", 5, true),
        SurahMeta(98, "البينة", "Al-Bayyinah", 8, false),
        SurahMeta(99, "الزلزلة", "Az-Zalzalah", 8, false),
        SurahMeta(100, "العاديات", "Al-Adiyat", 11, true),
        SurahMeta(101, "القارعة", "Al-Qari'ah", 11, true),
        SurahMeta(102, "التكاثر", "At-Takathur", 8, true),
        SurahMeta(103, "العصر", "Al-Asr", 3, true),
        SurahMeta(104, "الهمزة", "Al-Humazah", 9, true),
        SurahMeta(105, "الفيل", "Al-Fil", 5, true),
        SurahMeta(106, "قريش", "Quraysh", 4, true),
        SurahMeta(107, "الماعون", "Al-Ma'un", 7, true),
        SurahMeta(108, "الكوثر", "Al-Kawthar", 3, true),
        SurahMeta(109, "الكافرون", "Al-Kafirun", 6, true),
        SurahMeta(110, "النصر", "An-Nasr", 3, false),
        SurahMeta(111, "المسد", "Al-Masad", 5, true),
        SurahMeta(112, "الإخلاص", "Al-Ikhlas", 4, true),
        SurahMeta(113, "الفلق", "Al-Falaq", 5, true),
        SurahMeta(114, "الناس", "An-Nas", 6, true)
    )

    fun metaFor(surahNumber: Int): SurahMeta =
        allSurahs.getOrNull(surahNumber - 1) ?: allSurahs.first()

    fun formatArabicDigits(number: Int): String {
        val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return number.toString().map { ch ->
            if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
        }.joinToString("")
    }

    /**
     * Estimates the active Ayah index proportionally by character weight so the full-screen player
     * smoothly tracks verses during continuous full-Surah MP3 playback.
     */
    fun estimateActiveAyahIndex(ayahs: List<SurahAyah>, positionMs: Int, durationMs: Int): Int {
        if (ayahs.isEmpty() || durationMs <= 0) return 0
        val fraction = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.999f)
        val totalChars = ayahs.sumOf { it.arabicText.length.coerceAtLeast(8) }.coerceAtLeast(1)
        val targetWeight = fraction * totalChars
        var acc = 0
        for (i in ayahs.indices) {
            acc += ayahs[i].arabicText.length.coerceAtLeast(8)
            if (acc >= targetWeight) return i
        }
        return ayahs.lastIndex
    }

    private val builtInOfflineSurahs: Map<Int, List<SurahAyah>> = mapOf(
        1 to listOf(
            SurahAyah(1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful."),
            SurahAyah(2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "All praise is due to Allah, Lord of the worlds."),
            SurahAyah(3, "الرَّحْمَٰنِ الرَّحِيمِ", "The Entirely Merciful, the Especially Merciful,"),
            SurahAyah(4, "مَالِكِ يَوْمِ الدِّينِ", "Sovereign of the Day of Recompense."),
            SurahAyah(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help."),
            SurahAyah(6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", "Guide us to the straight path —"),
            SurahAyah(7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked anger or of those who are astray.")
        ),
        94 to listOf(
            SurahAyah(1, "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ", "Did We not expand for you your breast,"),
            SurahAyah(2, "وَوَضَعْنَا عَنكَ وِزْرَكَ", "And We removed from you your burden"),
            SurahAyah(3, "الَّذِي أَنقَضَ ظَهْرَكَ", "Which had weighed upon your back"),
            SurahAyah(4, "وَرَفَعْنَا لَكَ ذِكْرَكَ", "And raised high for you your repute."),
            SurahAyah(5, "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "For indeed, with hardship will be ease."),
            SurahAyah(6, "إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Indeed, with hardship will be ease."),
            SurahAyah(7, "فَإِذَا فَرَغْتَ فَانصَبْ", "So when you have finished, then stand up for worship."),
            SurahAyah(8, "وَإِلَىٰ رَبِّكَ فَارْغَب", "And to your Lord direct your longing.")
        ),
        97 to listOf(
            SurahAyah(1, "إِنَّا أَنزَلْنَاهُ فِي لَيْلَةِ الْقَدْرِ", "Indeed, We sent the Qur'an down during the Night of Decree."),
            SurahAyah(2, "وَمَا أَدْرَاكَ مَا لَيْلَةُ الْقَدْرِ", "And what can make you know what is the Night of Decree?"),
            SurahAyah(3, "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ", "The Night of Decree is better than a thousand months."),
            SurahAyah(4, "تَنَزَّلُ الْمَلَائِكَةُ وَالرُّوحُ فِيهَا بِإِذْنِ رَبِّهِم مِّن كُلِّ أَمْرٍ", "The angels and the Spirit descend therein by permission of their Lord for every matter."),
            SurahAyah(5, "سَلَامٌ هِيَ حَتَّىٰ مَطْلَعِ الْفَجْرِ", "Peace it is until the emergence of dawn.")
        ),
        103 to listOf(
            SurahAyah(1, "وَالْعَصْرِ", "By time,"),
            SurahAyah(2, "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ", "Indeed, mankind is in loss,"),
            SurahAyah(3, "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ", "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience.")
        ),
        108 to listOf(
            SurahAyah(1, "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ", "Indeed, We have granted you Al-Kawthar."),
            SurahAyah(2, "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "So pray to your Lord and sacrifice."),
            SurahAyah(3, "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ", "Indeed, your enemy is the one cut off.")
        ),
        112 to listOf(
            SurahAyah(1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say, He is Allah, the One."),
            SurahAyah(2, "اللَّهُ الصَّمَدُ", "Allah, the Eternal Refuge."),
            SurahAyah(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,"),
            SurahAyah(4, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Nor is there to Him any equivalent.")
        ),
        113 to listOf(
            SurahAyah(1, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "Say, I seek refuge in the Lord of daybreak"),
            SurahAyah(2, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created"),
            SurahAyah(3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles"),
            SurahAyah(4, "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "And from the evil of the blowers in knots"),
            SurahAyah(5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.")
        ),
        114 to listOf(
            SurahAyah(1, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "Say, I seek refuge in the Lord of mankind,"),
            SurahAyah(2, "مَلِكِ النَّاسِ", "The Sovereign of mankind,"),
            SurahAyah(3, "إِلَٰهِ النَّاسِ", "The God of mankind,"),
            SurahAyah(4, "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "From the evil of the retreating whisperer —"),
            SurahAyah(5, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "Who whispers into the breasts of mankind —"),
            SurahAyah(6, "مِنَ الْجِنَّةِ وَالنَّاسِ", "From among the jinn and mankind.")
        )
    )

    private fun textCacheFile(context: Context, surahNumber: Int): File {
        val dir = File(context.applicationContext.filesDir, "quran_surahs").apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "surah_$surahNumber.json")
    }

    private fun tafsirCacheFile(context: Context, surahNumber: Int): File {
        val dir = File(context.applicationContext.filesDir, "quran_tafsir").apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "tafsir_$surahNumber.json")
    }

    fun offlineAudioFile(context: Context, reciterId: String, surahNumber: Int): File {
        val safeReciter = reciterId.replace(Regex("[^a-zA-Z0-9_]"), "_")
        val dir = File(File(context.applicationContext.filesDir, "quran_audio"), safeReciter).apply {
            if (!exists()) mkdirs()
        }
        return File(dir, String.format(Locale.US, "%03d.mp3", surahNumber))
    }

    fun getOfflineAudioFileIfReady(context: Context, reciterId: String, surahNumber: Int): File? {
        val f = offlineAudioFile(context, reciterId, surahNumber)
        return if (f.exists() && f.length() > 4096L) f else null
    }

    fun listDownloadedSurahsByReciter(context: Context): Map<String, Set<Int>> {
        val root = File(context.applicationContext.filesDir, "quran_audio")
        if (!root.exists()) return emptyMap()
        val map = LinkedHashMap<String, Set<Int>>()
        root.listFiles()?.forEach { reciterDir ->
            if (reciterDir.isDirectory) {
                val nums = HashSet<Int>()
                reciterDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.endsWith(".mp3") && f.length() > 4096L) {
                        val n = f.name.removeSuffix(".mp3").toIntOrNull()
                        if (n != null && n in 1..114) nums.add(n)
                    }
                }
                if (nums.isNotEmpty()) map[reciterDir.name] = nums
            }
        }
        return map
    }

    suspend fun downloadSurahAudio(
        context: Context,
        reciter: QuranReciter,
        surahNumber: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        val target = offlineAudioFile(context, reciter.id, surahNumber)
        if (target.exists() && target.length() > 4096L) {
            return@withContext Result.success(target)
        }
        val urls = listOf(reciter.fullSurahAudioUrl(surahNumber), reciter.fullSurahFallbackUrl(surahNumber))
            .filter { it.isNotBlank() }
            .distinct()

        var lastError: Exception = Exception("Download failed")
        for (url in urls) {
            val tmp = File(target.parentFile, "${target.name}.part")
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "FajrAlarmAndroid/2.0")
                    .build()
                AppHttpClient.shared.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        lastError = Exception("HTTP ${resp.code}")
                        return@use
                    }
                    val body = resp.body ?: run {
                        lastError = Exception("Empty audio stream")
                        return@use
                    }
                    body.byteStream().use { input ->
                        tmp.outputStream().use { out ->
                            input.copyTo(out, bufferSize = 16 * 1024)
                        }
                    }
                    if (tmp.length() > 4096L) {
                        if (target.exists()) target.delete()
                        tmp.renameTo(target)
                        return@withContext Result.success(target)
                    }
                }
            } catch (e: Exception) {
                lastError = e
            } finally {
                if (tmp.exists()) runCatching { tmp.delete() }
            }
        }
        Result.failure(lastError)
    }

    suspend fun loadCompleteSurah(context: Context, surahNumber: Int): Result<LoadedSurah> =
        withContext(Dispatchers.IO) {
            val meta = metaFor(surahNumber)

            builtInOfflineSurahs[surahNumber]?.let { ayahs ->
                return@withContext Result.success(LoadedSurah(meta = meta, ayahs = ayahs, fromOfflineCache = true))
            }

            val file = textCacheFile(context, surahNumber)
            if (file.exists() && file.length() > 64L) {
                try {
                    val cached = parseCachedJson(file.readText())
                    if (cached.isNotEmpty()) {
                        return@withContext Result.success(LoadedSurah(meta = meta, ayahs = cached, fromOfflineCache = true))
                    }
                } catch (_: Exception) {
                    runCatching { file.delete() }
                }
            }

            try {
                val url = "https://api.alquran.cloud/v1/surah/$surahNumber/editions/quran-uthmani,en.sahih"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "FajrAlarmAndroid/2.0")
                    .build()

                val bodyText = AppHttpClient.shared.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(Exception("HTTP ${resp.code}"))
                    }
                    resp.body?.string().orEmpty()
                }

                val root = JSONObject(bodyText)
                val editions = root.optJSONArray("data")
                    ?: return@withContext Result.failure(Exception("Invalid Quran response"))
                if (editions.length() == 0) {
                    return@withContext Result.failure(Exception("Empty Surah data"))
                }

                val arAyahs = editions.getJSONObject(0).optJSONArray("ayahs")
                    ?: return@withContext Result.failure(Exception("Missing Arabic ayahs"))
                val enAyahs = if (editions.length() > 1) {
                    editions.getJSONObject(1).optJSONArray("ayahs")
                } else null

                val parsed = ArrayList<SurahAyah>(arAyahs.length())
                for (i in 0 until arAyahs.length()) {
                    val arObj = arAyahs.getJSONObject(i)
                    val num = arObj.optInt("numberInSurah", i + 1)
                    var arText = arObj.optString("text", "").trim()
                    if (num == 1 && surahNumber != 1 && surahNumber != 9) {
                        arText = stripLeadingBasmalah(arText)
                    }
                    val enText = enAyahs?.optJSONObject(i)?.optString("text", "")?.trim().orEmpty()
                    parsed.add(SurahAyah(numberInSurah = num, arabicText = arText, englishText = enText))
                }

                if (parsed.isEmpty()) {
                    return@withContext Result.failure(Exception("No ayahs found"))
                }

                runCatching {
                    val arr = JSONArray()
                    parsed.forEach { a ->
                        arr.put(
                            JSONObject()
                                .put("n", a.numberInSurah)
                                .put("ar", a.arabicText)
                                .put("en", a.englishText)
                        )
                    }
                    file.writeText(arr.toString())
                }

                Result.success(LoadedSurah(meta = meta, ayahs = parsed, fromOfflineCache = false))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Fetches authentic Arabic Al-Muyassar Tafsir for a Surah and caches it permanently offline.
     */
    suspend fun loadSurahTafsir(context: Context, surahNumber: Int): Result<Map<Int, String>> =
        withContext(Dispatchers.IO) {
            val file = tafsirCacheFile(context, surahNumber)
            if (file.exists() && file.length() > 32L) {
                try {
                    val obj = JSONObject(file.readText())
                    val out = HashMap<Int, String>(obj.length())
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val num = k.toIntOrNull()
                        if (num != null) out[num] = obj.optString(k, "")
                    }
                    if (out.isNotEmpty()) return@withContext Result.success(out)
                } catch (_: Exception) {
                    runCatching { file.delete() }
                }
            }

            try {
                val url = "https://api.alquran.cloud/v1/surah/$surahNumber/ar.muyassar"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "FajrAlarmAndroid/2.0")
                    .build()
                val body = AppHttpClient.shared.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Result.failure(Exception("HTTP ${resp.code}"))
                    resp.body?.string().orEmpty()
                }
                val root = JSONObject(body)
                val data = root.optJSONObject("data")
                    ?: return@withContext Result.failure(Exception("Invalid Tafsir response"))
                val ayahs = data.optJSONArray("ayahs")
                    ?: return@withContext Result.failure(Exception("Missing Tafsir ayahs"))

                val out = LinkedHashMap<Int, String>(ayahs.length())
                val jsonOut = JSONObject()
                for (i in 0 until ayahs.length()) {
                    val item = ayahs.getJSONObject(i)
                    val num = item.optInt("numberInSurah", i + 1)
                    val text = item.optString("text", "").trim()
                    if (text.isNotEmpty()) {
                        out[num] = text
                        jsonOut.put(num.toString(), text)
                    }
                }
                if (out.isNotEmpty()) {
                    runCatching { file.writeText(jsonOut.toString()) }
                }
                Result.success(out)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseCachedJson(raw: String): List<SurahAyah> {
        val arr = JSONArray(raw)
        val out = ArrayList<SurahAyah>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            out.add(
                SurahAyah(
                    numberInSurah = obj.optInt("n", i + 1),
                    arabicText = obj.optString("ar", ""),
                    englishText = obj.optString("en", "")
                )
            )
        }
        return out
    }

    private fun stripLeadingBasmalah(text: String): String {
        val prefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ",
            "بِسْمِ ٱللّٰهِ ٱلرَّحْمٰنِ ٱلرَّحِيْمِ ",
            "بسم الله الرحمن الرحيم "
        )
        for (p in prefixes) {
            if (text.startsWith(p)) {
                return text.removePrefix(p).trim()
            }
        }
        return text
    }

    fun listCachedSurahNumbers(context: Context): Set<Int> {
        val result = HashSet<Int>(builtInOfflineSurahs.keys)
        val dir = File(context.applicationContext.filesDir, "quran_surahs")
        dir.listFiles()?.forEach { f ->
            val num = f.name.removePrefix("surah_").removeSuffix(".json").toIntOrNull()
            if (num != null && f.length() > 64L) result.add(num)
        }
        return result
    }
}
