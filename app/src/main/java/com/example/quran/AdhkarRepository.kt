package com.example.quran

import androidx.compose.runtime.Immutable

@Immutable
data class DhikrItem(
    val id: String,
    val arabicText: String,
    val englishMeaning: String,
    val referenceAr: String,
    val referenceEn: String,
    val targetCount: Int
)

@Immutable
data class TasbihPreset(
    val id: String,
    val arabicText: String,
    val englishText: String,
    val target: Int
)

object AdhkarRepository {
    val morningAdhkar: List<DhikrItem> = listOf(
        DhikrItem(
            id = "m_asbahna",
            arabicText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            englishMeaning = "We have entered the morning and the whole dominion belongs to Allah. Praise be to Allah; none has the right to be worshipped except Allah alone.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            targetCount = 1
        ),
        DhikrItem(
            id = "m_allahumma_bika",
            arabicText = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
            englishMeaning = "O Allah, by You we enter the morning and by You we enter the evening, by You we live and die, and to You is the resurrection.",
            referenceAr = "رواه الترمذي",
            referenceEn = "At-Tirmidhi",
            targetCount = 1
        ),
        DhikrItem(
            id = "m_sayyid_istighfar",
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
            englishMeaning = "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant. Forgive me, for none forgives sins except You.",
            referenceAr = "سيد الاستغفار — رواه البخاري",
            referenceEn = "Sayyid Al-Istighfar — Bukhari",
            targetCount = 1
        ),
        DhikrItem(
            id = "m_raditu",
            arabicText = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.",
            englishMeaning = "I am pleased with Allah as my Lord, Islam as my religion, and Muhammad (peace be upon him) as my Prophet.",
            referenceAr = "ثلاث مرات — رواه أبو داود",
            referenceEn = "3 times — Abu Dawud",
            targetCount = 3
        ),
        DhikrItem(
            id = "m_bismillah",
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            englishMeaning = "In the name of Allah, with whose name nothing on earth or in heaven can cause harm, and He is the All-Hearing, All-Knowing.",
            referenceAr = "ثلاث مرات — رواه الترمذي",
            referenceEn = "3 times — At-Tirmidhi",
            targetCount = 3
        ),
        DhikrItem(
            id = "m_subhanallah",
            arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
            englishMeaning = "Glory be to Allah and praise be to Him, by the number of His creation, His pleasure, the weight of His Throne, and the ink of His words.",
            referenceAr = "ثلاث مرات — رواه مسلم",
            referenceEn = "3 times — Sahih Muslim",
            targetCount = 3
        ),
        DhikrItem(
            id = "m_hasbiyallah",
            arabicText = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ، عَلَيْهِ تَوَكَّلْتُ، وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
            englishMeaning = "Allah is sufficient for me. There is no deity except Him. Upon Him I rely, and He is the Lord of the Great Throne.",
            referenceAr = "سبع مرات — رواه أبو داود",
            referenceEn = "7 times — Abu Dawud",
            targetCount = 7
        )
    )

    val eveningAdhkar: List<DhikrItem> = listOf(
        DhikrItem(
            id = "e_amsayna",
            arabicText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            englishMeaning = "We have entered the evening and the whole dominion belongs to Allah. Praise be to Allah; none has the right to be worshipped except Allah alone.",
            referenceAr = "رواه مسلم",
            referenceEn = "Sahih Muslim",
            targetCount = 1
        ),
        DhikrItem(
            id = "e_allahumma_bika",
            arabicText = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            englishMeaning = "O Allah, by You we enter the evening and by You we enter the morning, by You we live and die, and to You is the final return.",
            referenceAr = "رواه الترمذي",
            referenceEn = "At-Tirmidhi",
            targetCount = 1
        ),
        DhikrItem(
            id = "e_audhu_bikalimat",
            arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            englishMeaning = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            referenceAr = "ثلاث مرات — رواه مسلم",
            referenceEn = "3 times — Sahih Muslim",
            targetCount = 3
        ),
        DhikrItem(
            id = "e_bismillah",
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            englishMeaning = "In the name of Allah, with whose name nothing on earth or in heaven can cause harm, and He is the All-Hearing, All-Knowing.",
            referenceAr = "ثلاث مرات — رواه الترمذي",
            referenceEn = "3 times — At-Tirmidhi",
            targetCount = 3
        ),
        DhikrItem(
            id = "e_ya_hayyu",
            arabicText = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
            englishMeaning = "O Ever-Living, O Sustainer, in Your mercy I seek relief. Rectify all of my affairs and do not leave me to myself even for the blink of an eye.",
            referenceAr = "رواه النسائي والحاكم",
            referenceEn = "An-Nasa'i",
            targetCount = 1
        )
    )

    val tasbihPresets: List<TasbihPreset> = listOf(
        TasbihPreset("t_subhan", "سُبْحَانَ اللَّهِ", "SubhanAllah", 33),
        TasbihPreset("t_hamd", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", 33),
        TasbihPreset("t_akbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", 33),
        TasbihPreset("t_istighfar", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ", "Astaghfirullah", 100),
        TasbihPreset("t_salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "Salawat", 100),
        TasbihPreset("t_tahlil", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", "La ilaha illallah", 100)
    )
}
