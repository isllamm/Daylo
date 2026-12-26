package app.daylo.feature.prayer.domain.model

import app.daylo.feature.prayer.api.PrayerName
import kotlinx.datetime.LocalDate

enum class AdhkarCollection {
    Morning,
    Evening,
    PostPrayer,
    Sleep,
}

data class AdhkarDayProgress(
    val date: LocalDate,
    val morningDone: Boolean = false,
    val eveningDone: Boolean = false,
    val sleepDone: Boolean = false,
    /** Obligatory prayers whose post-prayer adhkar have been completed today. */
    val completedPostPrayers: Set<PrayerName> = emptySet(),
) {
    val anyDone: Boolean
        get() = morningDone || eveningDone || sleepDone || completedPostPrayers.isNotEmpty()
}

data class DhikrItem(
    val id: String,
    val arabic: String,
    val translationEn: String,
    val targetCount: Int,
)

/** Verified, vocalized offline Adhkar collections for Morning, Evening, Post-Prayer, and Sleep. */
object AdhkarCatalog {
    fun itemsFor(collection: AdhkarCollection): List<DhikrItem> = when (collection) {
        AdhkarCollection.Morning -> morning
        AdhkarCollection.Evening -> evening
        AdhkarCollection.PostPrayer -> postPrayer
        AdhkarCollection.Sleep -> sleep
    }

    private val morning = listOf(
        DhikrItem(
            id = "m_ayat",
            arabic = "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ: اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ",
            translationEn = "Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep.",
            targetCount = 1,
        ),
        DhikrItem(
            id = "m_asbahna",
            arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            translationEn = "We have reached the morning and at this very time all sovereignty belongs to Allah, and all praise is for Allah.",
            targetCount = 1,
        ),
        DhikrItem(
            id = "m_subhan",
            arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            translationEn = "Glory be to Allah and praise Him.",
            targetCount = 33,
        ),
        DhikrItem(
            id = "m_sayyid",
            arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَىٰ عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ",
            translationEn = "O Allah, You are my Lord; none has the right to be worshipped except You. You created me and I am Your servant.",
            targetCount = 1,
        ),
        DhikrItem(
            id = "m_bismillah",
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            translationEn = "In the name of Allah, with whose name nothing can harm on earth or in the heavens, and He is the All-Hearing, the All-Knowing.",
            targetCount = 3,
        ),
        DhikrItem(
            id = "m_radiytu",
            arabic = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا",
            translationEn = "I am pleased with Allah as my Lord, with Islam as my religion, and with Muhammad (peace be upon him) as my Prophet.",
            targetCount = 3,
        ),
    )

    private val evening = listOf(
        DhikrItem(
            id = "e_amsayna",
            arabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
            translationEn = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah.",
            targetCount = 1,
        ),
        DhikrItem(
            id = "e_bismillah",
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            translationEn = "In the name of Allah, with whose name nothing can harm on earth or in the heavens.",
            targetCount = 3,
        ),
        DhikrItem(
            id = "e_kalimat",
            arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            translationEn = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            targetCount = 3,
        ),
        DhikrItem(
            id = "e_hasbi",
            arabic = "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ ۖ عَلَيْهِ تَوَكَّلْتُ ۖ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            translationEn = "Sufficient for me is Allah; there is no deity except Him. On Him I have relied, and He is the Lord of the Great Throne.",
            targetCount = 7,
        ),
    )

    private val postPrayer = listOf(
        DhikrItem(
            id = "p_istighfar",
            arabic = "أَسْتَغْفِرُ اللَّهَ",
            translationEn = "I seek forgiveness from Allah.",
            targetCount = 3,
        ),
        DhikrItem(
            id = "p_salam",
            arabic = "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            translationEn = "O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of majesty and honor.",
            targetCount = 1,
        ),
        DhikrItem(
            id = "p_subhan",
            arabic = "سُبْحَانَ اللَّهِ",
            translationEn = "Glory be to Allah.",
            targetCount = 33,
        ),
        DhikrItem(
            id = "p_hamd",
            arabic = "الْحَمْدُ لِلَّهِ",
            translationEn = "All praise is due to Allah.",
            targetCount = 33,
        ),
        DhikrItem(
            id = "p_akbar",
            arabic = "اللَّهُ أَكْبَرُ",
            translationEn = "Allah is the Greatest.",
            targetCount = 33,
        ),
        DhikrItem(
            id = "p_khatm",
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            translationEn = "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and praise.",
            targetCount = 1,
        ),
    )

    private val sleep = listOf(
        DhikrItem(
            id = "s_bismika",
            arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            translationEn = "In Your name, O Allah, I die and I live.",
            targetCount = 1,
        ),
        DhikrItem(
            id = "s_subhan",
            arabic = "سُبْحَانَ اللَّهِ",
            translationEn = "Glory be to Allah.",
            targetCount = 33,
        ),
        DhikrItem(
            id = "s_hamd",
            arabic = "الْحَمْدُ لِلَّهِ",
            translationEn = "All praise is due to Allah.",
            targetCount = 33,
        ),
        DhikrItem(
            id = "s_akbar",
            arabic = "اللَّهُ أَكْبَرُ",
            translationEn = "Allah is the Greatest.",
            targetCount = 34,
        ),
    )
}
