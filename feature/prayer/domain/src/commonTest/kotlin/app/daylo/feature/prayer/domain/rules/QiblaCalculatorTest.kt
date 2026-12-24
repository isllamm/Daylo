package app.daylo.feature.prayer.domain.rules

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class QiblaCalculatorTest {
    @Test
    fun cairoQiblaPointsSoutheastAround136Degrees() {
        val info = QiblaCalculator.compute(30.0444, 31.2357)
        assertTrue(abs(info.bearingDegrees - 136.1) < 1.5, "Expected ~136°, got ${info.bearingDegrees}")
        assertTrue(info.distanceKm in 1250..1350, "Expected ~1285km, got ${info.distanceKm}")
    }

    @Test
    fun alexandriaQiblaAround135Degrees() {
        val info = QiblaCalculator.compute(31.2001, 29.9187)
        assertTrue(abs(info.bearingDegrees - 135.5) < 2.0, "Expected ~135°, got ${info.bearingDegrees}")
        assertTrue(info.distanceKm in 1400..1550, "Expected ~1460km, got ${info.distanceKm}")
    }

    @Test
    fun riyadhQiblaPointsWestSouthwestAround244Degrees() {
        val info = QiblaCalculator.compute(24.7136, 46.6753)
        assertTrue(abs(info.bearingDegrees - 243.9) < 2.0, "Expected ~244°, got ${info.bearingDegrees}")
        assertTrue(info.distanceKm in 750..850, "Expected ~790km, got ${info.distanceKm}")
    }

    @Test
    fun londonQiblaPointsSoutheastAround119Degrees() {
        val info = QiblaCalculator.compute(51.5072, -0.1276)
        assertTrue(abs(info.bearingDegrees - 119.0) < 2.0, "Expected ~119°, got ${info.bearingDegrees}")
        assertTrue(info.distanceKm in 4700..4900, "Expected ~4790km, got ${info.distanceKm}")
    }
}
