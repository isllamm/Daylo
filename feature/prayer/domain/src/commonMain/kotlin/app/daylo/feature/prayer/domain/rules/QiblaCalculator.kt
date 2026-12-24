package app.daylo.feature.prayer.domain.rules

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class QiblaInfo(
    /** Bearing clockwise from true North in degrees `[0, 360)`. */
    val bearingDegrees: Double,
    /** Great-circle distance to the Kaaba in kilometres. */
    val distanceKm: Int,
)

/** Pure-Kotlin spherical trigonometry for Qibla direction and distance to Makkah. */
object QiblaCalculator {
    private const val KAABA_LAT_DEG = 21.422487
    private const val KAABA_LON_DEG = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    fun compute(latitudeDeg: Double, longitudeDeg: Double): QiblaInfo {
        val lat1 = latitudeDeg.toRadians()
        val lon1 = longitudeDeg.toRadians()
        val lat2 = KAABA_LAT_DEG.toRadians()
        val lon2 = KAABA_LON_DEG.toRadians()
        val dLon = lon2 - lon1

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearing = ((atan2(y, x).toDegrees()) + 360.0) % 360.0

        val cosAngle = (sin(lat1) * sin(lat2) + cos(lat1) * cos(lat2) * cos(dLon)).coerceIn(-1.0, 1.0)
        val distanceKm = (EARTH_RADIUS_KM * acos(cosAngle)).toInt()
        return QiblaInfo(bearingDegrees = bearing, distanceKm = distanceKm)
    }

    private fun Double.toRadians(): Double = this * PI / 180.0
    private fun Double.toDegrees(): Double = this * 180.0 / PI
}
