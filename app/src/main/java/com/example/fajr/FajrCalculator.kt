package com.example.fajr

import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

enum class FajrCalcMethod(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val aladhanMethodId: Int
) {
    EGYPT("EGYPT", "Egyptian Authority", "الهيئة المصرية للمساحة", 19.5, 17.5, 5),
    UMM_AL_QURA("UMM_AL_QURA", "Umm al-Qura (Makkah)", "أم القرى (مكة)", 18.5, 0.0, 4),
    MWL("MWL", "Muslim World League", "رابطة العالم الإسلامي", 18.0, 17.0, 3),
    KARACHI("KARACHI", "Karachi University", "جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0, 1),
    ISNA("ISNA", "ISNA (North America)", "أمريكا الشمالية (ISNA)", 15.0, 15.0, 2),
    TURKEY("TURKEY", "Diyanet (Turkey)", "رئاسة الشؤون الدينية التركية", 18.0, 17.0, 13);

    companion object {
        fun fromId(raw: String?): FajrCalcMethod =
            entries.firstOrNull { it.id == raw } ?: EGYPT
    }
}

@Immutable
data class CityPreset(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val latitude: Double,
    val longitude: Double,
    val defaultMethod: FajrCalcMethod
)

val DEFAULT_CITY_PRESETS = listOf(
    CityPreset("cairo", "Cairo, Egypt", "القاهرة، مصر", 30.0444, 31.2357, FajrCalcMethod.EGYPT),
    CityPreset("alexandria", "Alexandria, Egypt", "الإسكندرية، مصر", 31.2001, 29.9187, FajrCalcMethod.EGYPT),
    CityPreset("makkah", "Makkah, Saudi Arabia", "مكة المكرمة، السعودية", 21.3891, 39.8579, FajrCalcMethod.UMM_AL_QURA),
    CityPreset("madinah", "Madinah, Saudi Arabia", "المدينة المنورة، السعودية", 24.5247, 39.5692, FajrCalcMethod.UMM_AL_QURA),
    CityPreset("riyadh", "Riyadh, Saudi Arabia", "الرياض، السعودية", 24.7136, 46.6753, FajrCalcMethod.UMM_AL_QURA),
    CityPreset("dubai", "Dubai, UAE", "دبي، الإمارات", 25.2048, 55.2708, FajrCalcMethod.UMM_AL_QURA),
    CityPreset("istanbul", "Istanbul, Turkey", "إسطنبول، تركيا", 41.0082, 28.9784, FajrCalcMethod.TURKEY),
    CityPreset("jakarta", "Jakarta, Indonesia", "جاكرتا، إندونيسيا", -6.2088, 106.8456, FajrCalcMethod.MWL),
    CityPreset("kuala_lumpur", "Kuala Lumpur, Malaysia", "كوالالمبور، ماليزيا", 3.1390, 101.6869, FajrCalcMethod.MWL),
    CityPreset("london", "London, UK", "لندن، بريطانيا", 51.5072, -0.1276, FajrCalcMethod.MWL),
    CityPreset("new_york", "New York, USA", "نيويورك، أمريكا", 40.7128, -74.0060, FajrCalcMethod.ISNA),
    CityPreset("toronto", "Toronto, Canada", "تورونتو، كندا", 43.6532, -79.3832, FajrCalcMethod.ISNA),
    CityPreset("casablanca", "Casablanca, Morocco", "الدار البيضاء، المغرب", 33.5731, -7.5898, FajrCalcMethod.MWL)
)

@Immutable
data class DailyDawnTimes(
    val fajrHour: Int,
    val fajrMinute: Int,
    val sunriseHour: Int,
    val sunriseMinute: Int,
    val dhuhrHour: Int,
    val dhuhrMinute: Int,
    val asrHour: Int = 15,
    val asrMinute: Int = 30,
    val maghribHour: Int = 18,
    val maghribMinute: Int = 0,
    val ishaHour: Int = 19,
    val ishaMinute: Int = 30,
    val fajrTimeMillis: Long,
    val sunriseTimeMillis: Long,
    val dhuhrTimeMillis: Long = fajrTimeMillis,
    val asrTimeMillis: Long = fajrTimeMillis,
    val maghribTimeMillis: Long = fajrTimeMillis,
    val ishaTimeMillis: Long = fajrTimeMillis,
    val fromApi: Boolean = false
)

/**
 * Pure offline astronomical calculator for all 5 daily prayers + Sunrise
 * (used instantly offline and as automatic fallback when Aladhan API is unreachable).
 */
object FajrCalculator {

    fun calculate(
        year: Int,
        monthZeroBased: Int,
        dayOfMonth: Int,
        latitude: Double,
        longitude: Double,
        method: FajrCalcMethod,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyDawnTimes {
        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tzOffsetHours = timeZone.getOffset(cal.timeInMillis) / 3_600_000.0
        val jd = julianDate(year, monthZeroBased + 1, dayOfMonth) - longitude / (15.0 * 24.0)

        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))

        val midDay = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqt)
        val sunriseAngle = 0.833

        val sunriseDiff = hourAngleHours(latitude, decl, sunriseAngle)
        val fajrDiff = hourAngleHours(latitude, decl, method.fajrAngle)
        val asrDiff = asrHourAngleHours(latitude, decl, 1.0) // Shafi/standard shadow factor = 1
        val ishaHours = if (method == FajrCalcMethod.UMM_AL_QURA) {
            fixHour(midDay + sunriseDiff + 1.5) // 90 min after Maghrib
        } else {
            fixHour(midDay + hourAngleHours(latitude, decl, method.ishaAngle))
        }

        val fajrHours = fixHour(midDay - fajrDiff)
        val sunriseHours = fixHour(midDay - sunriseDiff)
        val dhuhrHours = fixHour(midDay)
        val asrHours = fixHour(midDay + asrDiff)
        val maghribHours = fixHour(midDay + sunriseDiff)

        val (fH, fM) = hoursToHourMinute(fajrHours)
        val (sH, sM) = hoursToHourMinute(sunriseHours)
        val (dH, dM) = hoursToHourMinute(dhuhrHours)
        val (aH, aM) = hoursToHourMinute(asrHours)
        val (mH, mM) = hoursToHourMinute(maghribHours)
        val (iH, iM) = hoursToHourMinute(ishaHours)

        fun toMillis(h: Int, m: Int): Long = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return DailyDawnTimes(
            fajrHour = fH,
            fajrMinute = fM,
            sunriseHour = sH,
            sunriseMinute = sM,
            dhuhrHour = dH,
            dhuhrMinute = dM,
            asrHour = aH,
            asrMinute = aM,
            maghribHour = mH,
            maghribMinute = mM,
            ishaHour = iH,
            ishaMinute = iM,
            fajrTimeMillis = toMillis(fH, fM),
            sunriseTimeMillis = toMillis(sH, sM),
            dhuhrTimeMillis = toMillis(dH, dM),
            asrTimeMillis = toMillis(aH, aM),
            maghribTimeMillis = toMillis(mH, mM),
            ishaTimeMillis = toMillis(iH, iM),
            fromApi = false
        )
    }

    fun calculateForDate(
        calendar: Calendar,
        latitude: Double,
        longitude: Double,
        method: FajrCalcMethod
    ): DailyDawnTimes = calculate(
        year = calendar.get(Calendar.YEAR),
        monthZeroBased = calendar.get(Calendar.MONTH),
        dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
        latitude = latitude,
        longitude = longitude,
        method = method,
        timeZone = calendar.timeZone
    )

    private fun hourAngleHours(lat: Double, decl: Double, depressionDeg: Double): Double {
        val numerator = -sinDeg(depressionDeg) - sinDeg(lat) * sinDeg(decl)
        val denominator = cosDeg(lat) * cosDeg(decl)
        if (abs(denominator) < 1e-6) return 6.0
        val cosH = (numerator / denominator).coerceIn(-0.9999, 0.9999)
        return acosDeg(cosH) / 15.0
    }

    private fun asrHourAngleHours(lat: Double, decl: Double, factor: Double): Double {
        val angle = -acotDeg(factor + tanDeg(abs(lat - decl)))
        return hourAngleHours(lat, decl, angle)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hoursToHourMinute(hours: Double): Pair<Int, Int> {
        val totalMinutes = (fixHour(hours) * 60.0).roundToInt() % (24 * 60)
        return Pair(totalMinutes / 60, totalMinutes % 60)
    }

    private fun fixAngle(a: Double): Double = (a % 360.0 + 360.0) % 360.0
    private fun fixHour(h: Double): Double = (h % 24.0 + 24.0) % 24.0
    private fun sinDeg(d: Double): Double = sin(Math.toRadians(d))
    private fun cosDeg(d: Double): Double = cos(Math.toRadians(d))
    private fun tanDeg(d: Double): Double = tan(Math.toRadians(d))
    private fun asinDeg(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosDeg(x: Double): Double = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun acotDeg(x: Double): Double = Math.toDegrees(atan(1.0 / x))
    private fun atan2Deg(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))
}
