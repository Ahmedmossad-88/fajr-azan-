package com.example.quran

import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.Locale

@Immutable
data class DailyQuranVerse(
    val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val arabicText: String,
    val englishTranslation: String,
    val reciterAr: String = "مشاري راشد العفاسي",
    val reciterEn: String = "Mishary Rashid Alafasy"
) {
    private val paddedCode: String
        get() = String.format(Locale.US, "%03d%03d", surahNumber, ayahNumber)

    val audioUrl: String
        get() = "https://everyayah.com/data/Alafasy_128kbps/$paddedCode.mp3"

    val fallbackAudioUrl: String
        get() = "https://everyayah.com/data/Husary_128kbps/$paddedCode.mp3"

    fun referenceLabel(isArabic: Boolean): String =
        if (isArabic) "سورة $surahNameAr • $ayahNumber"
        else "$surahNameEn • $surahNumber:$ayahNumber"
}

object DailyQuranRepository {

    val verses: List<DailyQuranVerse> = listOf(
        DailyQuranVerse(
            id = "ayah_017_078",
            surahNumber = 17,
            ayahNumber = 78,
            surahNameAr = "الإسراء",
            surahNameEn = "Al-Isra",
            arabicText = "أَقِمِ الصَّلَاةَ لِدُلُوكِ الشَّمْسِ إِلَىٰ غَسَقِ اللَّيْلِ وَقُرْآنَ الْفَجْرِ ۖ إِنَّ قُرْآنَ الْفَجْرِ كَانَ مَشْهُودًا",
            englishTranslation = "Establish prayer at the decline of the sun until the darkness of the night and the recitation of dawn. Indeed, the recitation of dawn is ever witnessed."
        ),
        DailyQuranVerse(
            id = "ayah_002_152",
            surahNumber = 2,
            ayahNumber = 152,
            surahNameAr = "البقرة",
            surahNameEn = "Al-Baqarah",
            arabicText = "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ",
            englishTranslation = "So remember Me; I will remember you. And be grateful to Me and do not deny Me."
        ),
        DailyQuranVerse(
            id = "ayah_013_028",
            surahNumber = 13,
            ayahNumber = 28,
            surahNameAr = "الرعد",
            surahNameEn = "Ar-Ra'd",
            arabicText = "الَّذِينَ آمَنُوا وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ اللَّهِ ۗ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            englishTranslation = "Those who have believed and whose hearts are assured by the remembrance of Allah. Unquestionably, by the remembrance of Allah hearts are assured."
        ),
        DailyQuranVerse(
            id = "ayah_002_153",
            surahNumber = 2,
            ayahNumber = 153,
            surahNameAr = "البقرة",
            surahNameEn = "Al-Baqarah",
            arabicText = "يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ۚ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
            englishTranslation = "O you who have believed, seek help through patience and prayer. Indeed, Allah is with the patient."
        ),
        DailyQuranVerse(
            id = "ayah_094_005",
            surahNumber = 94,
            ayahNumber = 5,
            surahNameAr = "الشرح",
            surahNameEn = "Ash-Sharh",
            arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
            englishTranslation = "For indeed, with hardship will be ease."
        ),
        DailyQuranVerse(
            id = "ayah_093_005",
            surahNumber = 93,
            ayahNumber = 5,
            surahNameAr = "الضحى",
            surahNameEn = "Ad-Duha",
            arabicText = "وَلَسَوْفَ يُعْطِيكَ رَبُّكَ فَتَرْضَىٰ",
            englishTranslation = "And your Lord is going to give you, and you will be satisfied."
        ),
        DailyQuranVerse(
            id = "ayah_003_008",
            surahNumber = 3,
            ayahNumber = 8,
            surahNameAr = "آل عمران",
            surahNameEn = "Aal-Imran",
            arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ",
            englishTranslation = "Our Lord, let not our hearts deviate after You have guided us and grant us from Yourself mercy. Indeed, You are the Bestower."
        ),
        DailyQuranVerse(
            id = "ayah_020_130",
            surahNumber = 20,
            ayahNumber = 130,
            surahNameAr = "طه",
            surahNameEn = "Ta-Ha",
            arabicText = "فَاصْبِرْ عَلَىٰ مَا يَقُولُونَ وَسَبِّحْ بِحَمْدِ رَبِّكَ قَبْلَ طُلُوعِ الشَّمْسِ وَقَبْلَ غُرُوبِهَا ۖ وَمِنْ آنَاءِ اللَّيْلِ فَسَبِّحْ وَأَطْرَافَ النَّهَارِ لَعَلَّكَ تَرْضَىٰ",
            englishTranslation = "So be patient over what they say and exalt Allah with praise of your Lord before the rising of the sun and before its setting; and during periods of the night and at the ends of the day, that you may be satisfied."
        ),
        DailyQuranVerse(
            id = "ayah_003_139",
            surahNumber = 3,
            ayahNumber = 139,
            surahNameAr = "آل عمران",
            surahNameEn = "Aal-Imran",
            arabicText = "وَلَا تَهِنُوا وَلَا تَحْزَنُوا وَأَنتُمُ الْأَعْلَوْنَ إِن كُنتُم مُّؤْمِنِينَ",
            englishTranslation = "So do not weaken and do not grieve, and you will be superior if you are true believers."
        ),
        DailyQuranVerse(
            id = "ayah_014_007",
            surahNumber = 14,
            ayahNumber = 7,
            surahNameAr = "إبراهيم",
            surahNameEn = "Ibrahim",
            arabicText = "وَإِذْ تَأَذَّنَ رَبُّكُمْ لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ ۖ وَلَئِن كَفَرْتُمْ إِنَّ عَذَابِي لَشَدِيدٌ",
            englishTranslation = "And remember when your Lord proclaimed, 'If you are grateful, I will surely increase you in favor; but if you deny, indeed, My punishment is severe.'"
        ),
        DailyQuranVerse(
            id = "ayah_002_201",
            surahNumber = 2,
            ayahNumber = 201,
            surahNameAr = "البقرة",
            surahNameEn = "Al-Baqarah",
            arabicText = "وَمِنْهُم مَّن يَقُولُ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            englishTranslation = "Our Lord, give us in this world that which is good and in the Hereafter that which is good and protect us from the punishment of the Fire."
        ),
        DailyQuranVerse(
            id = "ayah_029_069",
            surahNumber = 29,
            ayahNumber = 69,
            surahNameAr = "العنكبوت",
            surahNameEn = "Al-Ankabut",
            arabicText = "وَالَّذِينَ جَاهَدُوا فِينَا لَنَهْدِيَنَّهُمْ سُبُلَنَا ۚ وَإِنَّ اللَّهَ لَمَعَ الْمُحْسِنِينَ",
            englishTranslation = "And those who strive for Us — We will surely guide them to Our ways. And indeed, Allah is with the doers of good."
        ),
        DailyQuranVerse(
            id = "ayah_033_041",
            surahNumber = 33,
            ayahNumber = 41,
            surahNameAr = "الأحزاب",
            surahNameEn = "Al-Ahzab",
            arabicText = "يَا أَيُّهَا الَّذِينَ آمَنُوا اذْكُرُوا اللَّهَ ذِكْرًا كَثِيرًا",
            englishTranslation = "O you who have believed, remember Allah with much remembrance."
        ),
        DailyQuranVerse(
            id = "ayah_093_004",
            surahNumber = 93,
            ayahNumber = 4,
            surahNameAr = "الضحى",
            surahNameEn = "Ad-Duha",
            arabicText = "وَلَلْآخِرَةُ خَيْرٌ لَّكَ مِنَ الْأُولَىٰ",
            englishTranslation = "And the Hereafter is better for you than the first life."
        ),
        DailyQuranVerse(
            id = "ayah_002_255",
            surahNumber = 2,
            ayahNumber = 255,
            surahNameAr = "البقرة",
            surahNameEn = "Al-Baqarah",
            arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            englishTranslation = "Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth."
        )
    )

    fun indexForToday(calendar: Calendar = Calendar.getInstance()): Int {
        val daySeed = calendar.get(Calendar.YEAR) * 366 + calendar.get(Calendar.DAY_OF_YEAR)
        return (daySeed % verses.size + verses.size) % verses.size
    }

    fun verseAt(index: Int): DailyQuranVerse {
        val safe = (index % verses.size + verses.size) % verses.size
        return verses[safe]
    }
}
