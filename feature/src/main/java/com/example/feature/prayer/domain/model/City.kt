package com.example.feature.prayer.domain.model

import kotlin.math.cos
import kotlin.math.pow

data class City(
    val name: String,
    val country: String,
    val lat: Double,
    val lng: Double,
    /** IANA zone of the city, so a manually chosen city shows its own local prayer times. */
    val zoneId: String = "UTC"
)

object CityProvider {
    val cities = listOf(
        // سوريا
        City("حلب", "سوريا", 36.2021, 37.1343, "Asia/Damascus"),
        City("دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        City("حمص", "سوريا", 34.7324, 36.7137, "Asia/Damascus"),
        City("حماة", "سوريا", 35.1318, 36.7578, "Asia/Damascus"),
        City("اللاذقية", "سوريا", 35.5312, 35.7879, "Asia/Damascus"),
        City("إدلب", "سوريا", 35.9306, 36.6339, "Asia/Damascus"),
        City("طرطوس", "سوريا", 34.8890, 35.8866, "Asia/Damascus"),
        City("درعا", "سوريا", 32.6208, 36.1030, "Asia/Damascus"),
        City("دير الزور", "سوريا", 35.3359, 40.1408, "Asia/Damascus"),
        City("الرقة", "سوريا", 35.9528, 39.0079, "Asia/Damascus"),
        // بلاد الشام
        City("عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        City("إربد", "الأردن", 32.5556, 35.8500, "Asia/Amman"),
        City("القدس", "فلسطين", 31.7683, 35.2137, "Asia/Hebron"),
        City("غزة", "فلسطين", 31.5017, 34.4668, "Asia/Gaza"),
        City("بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        City("طرابلس", "لبنان", 34.4367, 35.8497, "Asia/Beirut"),
        // العراق
        City("بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        City("الموصل", "العراق", 36.3489, 43.1577, "Asia/Baghdad"),
        City("البصرة", "العراق", 30.5085, 47.7804, "Asia/Baghdad"),
        City("أربيل", "العراق", 36.1911, 44.0092, "Asia/Baghdad"),
        // الجزيرة العربية والخليج
        City("مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        City("المدينة المنورة", "السعودية", 24.4672, 39.6068, "Asia/Riyadh"),
        City("الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        City("جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        City("الدمام", "السعودية", 26.4207, 50.0888, "Asia/Riyadh"),
        City("الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        City("الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        City("المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        City("دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        City("أبوظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        City("مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        City("صنعاء", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        City("عدن", "اليمن", 12.7855, 45.0187, "Asia/Aden"),
        // مصر وشمال أفريقيا والسودان
        City("القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        City("الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        City("الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        City("طرابلس", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        City("تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        City("الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        City("الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        City("الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        City("نواكشوط", "موريتانيا", 18.0735, -15.9582, "Africa/Nouakchott"),
        City("مقديشو", "الصومال", 2.0469, 45.3182, "Africa/Mogadishu"),
        // تركيا وآسيا
        City("إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        City("أنقرة", "تركيا", 39.9334, 32.8597, "Europe/Istanbul"),
        City("غازي عنتاب", "تركيا", 37.0662, 37.3833, "Europe/Istanbul"),
        City("طهران", "إيران", 35.6892, 51.3890, "Asia/Tehran"),
        City("كراتشي", "باكستان", 24.8607, 67.0011, "Asia/Karachi"),
        City("إسلام آباد", "باكستان", 33.6844, 73.0479, "Asia/Karachi"),
        City("كابل", "أفغانستان", 34.5553, 69.2075, "Asia/Kabul"),
        City("دكا", "بنغلاديش", 23.8103, 90.4125, "Asia/Dhaka"),
        City("دلهي", "الهند", 28.6139, 77.2090, "Asia/Kolkata"),
        City("كوالالمبور", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        City("جاكرتا", "إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta"),
        // أوروبا وأمريكا الشمالية
        City("لندن", "المملكة المتحدة", 51.5074, -0.1278, "Europe/London"),
        City("باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        City("برلين", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        City("أمستردام", "هولندا", 52.3676, 4.9041, "Europe/Amsterdam"),
        City("ستوكهولم", "السويد", 59.3293, 18.0686, "Europe/Stockholm"),
        City("نيويورك", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York"),
        City("ديترويت", "الولايات المتحدة", 42.3314, -83.0458, "America/Detroit"),
        City("تورنتو", "كندا", 43.6532, -79.3832, "America/Toronto")
    )

    private val aleppo = cities.first { it.name == "حلب" }

    // Use the same local preset for a city selection and a nearby GPS fix, keeping the
    // original coordinates for solar calculations. This is a radius, not a province boundary.
    fun isNearAleppo(latitude: Double, longitude: Double): Boolean =
        distanceDegrees(aleppo, latitude, longitude) * 111.2 <= 20.0

    /**
     * Zone of the listed city at these coordinates (a manual choice stores only its name and
     * coordinates). Null when nothing in the list is within ~60 km.
     */
    fun zoneFor(latitude: Double, longitude: Double): String? {
        val nearest = cities.minByOrNull { distanceDegrees(it, latitude, longitude) } ?: return null
        return nearest.zoneId.takeIf { distanceDegrees(nearest, latitude, longitude) < 0.55 }
    }

    private fun distanceDegrees(city: City, latitude: Double, longitude: Double): Double {
        val dLng = (city.lng - longitude) * cos(Math.toRadians(latitude))
        return kotlin.math.sqrt((city.lat - latitude).pow(2) + dLng.pow(2))
    }
}
