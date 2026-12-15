package app.daylo.feature.prayer.domain.rules

import app.daylo.feature.prayer.domain.model.CalculationMethod
import app.daylo.feature.prayer.domain.model.CityPreset

/** Built-in offline city coordinates across Egypt, the Arab world, and major hubs. */
object EgyptAndArabCities {
    const val CAIRO_ID = "cairo"
    const val CUSTOM_ID = "custom"
    const val CAIRO_LAT = 30.0444
    const val CAIRO_LON = 31.2357

    val all: List<CityPreset> = listOf(
        // Egypt governorates
        CityPreset("cairo", "Cairo", "القاهرة", "Egypt", "مصر", 30.0444, 31.2357, CalculationMethod.Egyptian),
        CityPreset("giza", "Giza", "الجيزة", "Egypt", "مصر", 30.0131, 31.2089, CalculationMethod.Egyptian),
        CityPreset("alexandria", "Alexandria", "الإسكندرية", "Egypt", "مصر", 31.2001, 29.9187, CalculationMethod.Egyptian),
        CityPreset("mansoura", "Mansoura", "المنصورة", "Egypt", "مصر", 31.0409, 31.3785, CalculationMethod.Egyptian),
        CityPreset("tanta", "Tanta", "طنطا", "Egypt", "مصر", 30.7865, 31.0004, CalculationMethod.Egyptian),
        CityPreset("zagazig", "Zagazig", "الزقازيق", "Egypt", "مصر", 30.5877, 31.5020, CalculationMethod.Egyptian),
        CityPreset("portsaid", "Port Said", "بورسعيد", "Egypt", "مصر", 31.2653, 32.3019, CalculationMethod.Egyptian),
        CityPreset("suez", "Suez", "السويس", "Egypt", "مصر", 29.9668, 32.5498, CalculationMethod.Egyptian),
        CityPreset("ismailia", "Ismailia", "الإسماعيلية", "Egypt", "مصر", 30.5965, 32.2715, CalculationMethod.Egyptian),
        CityPreset("damietta", "Damietta", "دمياط", "Egypt", "مصر", 31.4175, 31.8144, CalculationMethod.Egyptian),
        CityPreset("damanhur", "Damanhur", "دمنهور", "Egypt", "مصر", 31.0341, 30.4682, CalculationMethod.Egyptian),
        CityPreset("kafr_elsheikh", "Kafr El-Sheikh", "كفر الشيخ", "Egypt", "مصر", 31.1107, 30.9388, CalculationMethod.Egyptian),
        CityPreset("benha", "Banha", "بنها", "Egypt", "مصر", 30.4660, 31.1848, CalculationMethod.Egyptian),
        CityPreset("shebin_elkom", "Shibin El-Kom", "شبين الكوم", "Egypt", "مصر", 30.5503, 31.0106, CalculationMethod.Egyptian),
        CityPreset("benisuef", "Beni Suef", "بني سويف", "Egypt", "مصر", 29.0661, 31.0994, CalculationMethod.Egyptian),
        CityPreset("fayoum", "Fayoum", "الفيوم", "Egypt", "مصر", 29.3084, 30.8428, CalculationMethod.Egyptian),
        CityPreset("minya", "Minya", "المنيا", "Egypt", "مصر", 28.0871, 30.7618, CalculationMethod.Egyptian),
        CityPreset("assiut", "Assiut", "أسيوط", "Egypt", "مصر", 27.1810, 31.1837, CalculationMethod.Egyptian),
        CityPreset("sohag", "Sohag", "سوهاج", "Egypt", "مصر", 26.5569, 31.6948, CalculationMethod.Egyptian),
        CityPreset("qena", "Qena", "قنا", "Egypt", "مصر", 26.1551, 32.7160, CalculationMethod.Egyptian),
        CityPreset("luxor", "Luxor", "الأقصر", "Egypt", "مصر", 25.6872, 32.6396, CalculationMethod.Egyptian),
        CityPreset("aswan", "Aswan", "أسوان", "Egypt", "مصر", 24.0889, 32.8998, CalculationMethod.Egyptian),
        CityPreset("hurghada", "Hurghada", "الغردقة", "Egypt", "مصر", 27.2579, 33.8116, CalculationMethod.Egyptian),
        CityPreset("sharm", "Sharm El-Sheikh", "شرم الشيخ", "Egypt", "مصر", 27.9158, 34.3300, CalculationMethod.Egyptian),
        CityPreset("matruh", "Marsa Matruh", "مرسى مطروح", "Egypt", "مصر", 31.3543, 27.2373, CalculationMethod.Egyptian),
        // Arab & World cities
        CityPreset("makkah", "Makkah", "مكة المكرمة", "Saudi Arabia", "السعودية", 21.4225, 39.8262, CalculationMethod.UmmAlQura),
        CityPreset("madinah", "Madinah", "المدينة المنورة", "Saudi Arabia", "السعودية", 24.4672, 39.6111, CalculationMethod.UmmAlQura),
        CityPreset("riyadh", "Riyadh", "الرياض", "Saudi Arabia", "السعودية", 24.7136, 46.6753, CalculationMethod.UmmAlQura),
        CityPreset("jeddah", "Jeddah", "جدة", "Saudi Arabia", "السعودية", 21.5433, 39.1728, CalculationMethod.UmmAlQura),
        CityPreset("dubai", "Dubai", "دبي", "UAE", "الإمارات", 25.2048, 55.2708, CalculationMethod.UmmAlQura),
        CityPreset("abudhabi", "Abu Dhabi", "أبوظبي", "UAE", "الإمارات", 24.4539, 54.3773, CalculationMethod.UmmAlQura),
        CityPreset("amman", "Amman", "عمّان", "Jordan", "الأردن", 31.9454, 35.9284, CalculationMethod.MuslimWorldLeague),
        CityPreset("kuwait", "Kuwait City", "الكويت", "Kuwait", "الكويت", 29.3759, 47.9774, CalculationMethod.UmmAlQura),
        CityPreset("doha", "Doha", "الدوحة", "Qatar", "قطر", 25.2854, 51.5310, CalculationMethod.UmmAlQura),
        CityPreset("casablanca", "Casablanca", "الدار البيضاء", "Morocco", "المغرب", 33.5731, -7.5898, CalculationMethod.MuslimWorldLeague),
        CityPreset("tunis", "Tunis", "تونس", "Tunisia", "تونس", 36.8065, 10.1815, CalculationMethod.MuslimWorldLeague),
        CityPreset("istanbul", "Istanbul", "إسطنبول", "Turkey", "تركيا", 41.0082, 28.9784, CalculationMethod.MuslimWorldLeague),
        CityPreset("london", "London", "لندن", "UK", "المملكة المتحدة", 51.5072, -0.1276, CalculationMethod.MuslimWorldLeague),
        CityPreset("newyork", "New York", "نيويورك", "USA", "الولايات المتحدة", 40.7128, -74.0060, CalculationMethod.ISNA),
    )

    fun findById(id: String): CityPreset? = all.firstOrNull { it.id == id }

    fun search(query: String): List<CityPreset> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter {
            q in it.nameEn.lowercase() ||
                q in it.nameAr ||
                q in it.countryEn.lowercase() ||
                q in it.countryAr
        }
    }
}
