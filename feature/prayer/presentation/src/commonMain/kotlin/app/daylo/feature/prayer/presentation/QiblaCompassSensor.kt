package app.daylo.feature.prayer.presentation

import androidx.compose.runtime.Composable

/**
 * Returns the device's magnetic/true azimuth heading clockwise from North in degrees `[0, 360)`,
 * or `null` when no compass sensor is available (JVM, simulator, or hardware without sensor).
 */
@Composable
expect fun rememberCompassHeading(): Float?
