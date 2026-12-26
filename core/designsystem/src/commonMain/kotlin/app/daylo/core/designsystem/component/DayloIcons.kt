package app.daylo.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.theme.LocalDayloContentColor

/** Daylo's own icon set: solid 24×24 shapes, the same as the prototype. No Material icons. */
object DayloIcons {
    val Today by lazy { icon("Today", "M7 2h2v2h6V2h2v2h2a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2zM5 9v10h14V9zm2 2h4v4H7z") }
    val Health by lazy { icon("Health", "M12 21l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54z") }
    val Money by lazy { icon("Money", "M4 5h14a2 2 0 0 1 2 2v1h-7a3 3 0 0 0-3 3v2a3 3 0 0 0 3 3h7v1a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zm9 5h8v4h-8a1 1 0 0 1-1-1v-2a1 1 0 0 1 1-1zm1.5 1a1 1 0 1 0 0 2 1 1 0 0 0 0-2z") }
    val Library by lazy { icon("Library", "M6 2h12a2 2 0 0 1 2 2v14H7a1 1 0 0 0 0 2h13v2H7a3 3 0 0 1-3-3V4a2 2 0 0 1 2-2zm2 4v2h8V6z") }
    val Plus by lazy { icon("Plus", "M11 4h2v7h7v2h-7v7h-2v-7H4v-2h7z") }
    val Check by lazy { icon("Check", "M9 16.17 4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z") }
    val Pill by lazy { icon("Pill", "M4.93 12.36l7.43-7.43a5.25 5.25 0 0 1 7.42 7.42l-7.42 7.43a5.25 5.25 0 0 1-7.43-7.42zm1.41 1.42a3.25 3.25 0 0 0 4.6 4.6l3.7-3.71-4.6-4.6z") }
    val Drop by lazy { icon("Drop", "M12 2.5S5 10 5 14.5a7 7 0 0 0 14 0C19 10 12 2.5 12 2.5z") }
    val Lift by lazy { icon("Lift", "M1 10h2V8h2v8H3v-2H1zm5-3h3v10H6zm9 0h3v10h-3zm4 1h2v2h2v4h-2v2h-2zM9 11h6v2H9z") }
    val Book by lazy { icon("Book", "M6 2h12a2 2 0 0 1 2 2v14H7a1 1 0 0 0 0 2h13v2H7a3 3 0 0 1-3-3V4a2 2 0 0 1 2-2z") }
    val Note by lazy { icon("Note", "M5 3h10l4 4v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zm9 1.5V8h3.5zM7 11v2h10v-2zm0 4v2h7v-2z") }
    val Link by lazy { icon("Link", "M8 11h8v2H8zM7 7h3v2H7a3 3 0 0 0 0 6h3v2H7A5 5 0 0 1 7 7zm7 0h3a5 5 0 0 1 0 10h-3v-2h3a3 3 0 0 0 0-6h-3z") }
    val Search by lazy { icon("Search", "M10 3a7 7 0 0 1 5.6 11.19l5.1 5.1-1.41 1.42-5.1-5.1A7 7 0 1 1 10 3zm0 2a5 5 0 1 0 0 10 5 5 0 0 0 0-10z") }
    val Bill by lazy { icon("Bill", "M6 2h12v20l-3-2-3 2-3-2-3 2zm3 5v2h6V7zm0 4v2h6v-2z") }
    val Grid by lazy { icon("Grid", "M4 4h7v7H4zm9 0h7v7h-7zM4 13h7v7H4zm9 0h7v7h-7z") }
    val Minus by lazy { icon("Minus", "M5 11h14v2H5z") }
    val Clock by lazy { icon("Clock", "M12 2a10 10 0 1 1 0 20 10 10 0 0 1 0-20zm0 2a8 8 0 1 0 0 16 8 8 0 0 0 0-16zm1 3v5.4l3.5 2.1-1 1.7L11 13.5V7z") }
    val Close by lazy { icon("Close", "M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z") }
    val Back by lazy { icon("Back", "M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z", autoMirror = true) }
    val Chevron by lazy { icon("Chevron", "M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z", autoMirror = true) }
    val ChevronBack by lazy { icon("ChevronBack", "M14 6l1.41 1.41L10.83 12l4.58 4.59L14 18l-6-6z", autoMirror = true) }
    val Piggy by lazy { icon("Piggy", "M19 9.5V7a1 1 0 0 0-1-1c-1.1 0-2.07.5-2.72 1.28A7.6 7.6 0 0 0 12 6.5C7.86 6.5 4.5 9.3 4.5 13c0 1.86.86 3.55 2.25 4.76V21h3v-2.1c.7.16 1.45.25 2.25.25s1.55-.09 2.25-.25V21h3v-3.24A6.1 6.1 0 0 0 18.9 15H21v-4h-1.5c-.14-.53-.31-1.03-.5-1.5zM16 13a1 1 0 1 1 0-2 1 1 0 0 1 0 2zM2 10h2a3 3 0 0 0-.03.5H2z") }
    val Lock by lazy { icon("Lock", "M12 2a5 5 0 0 1 5 5v3h1a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h1V7a5 5 0 0 1 5-5zm0 2a3 3 0 0 0-3 3v3h6V7a3 3 0 0 0-3-3zm0 9a2 2 0 0 0-1 3.73V19h2v-2.27A2 2 0 0 0 12 13z") }
    val Upload by lazy { icon("Upload", "M11 16V7.83l-3.59 3.58L6 10l6-6 6 6-1.41 1.41L13 7.83V16zm-7 2h16v2H4z") }
    val Edit by lazy { icon("Edit", "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75z") }
    val Eye by lazy { icon("Eye", "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17a5 5 0 1 1 0-10 5 5 0 0 1 0 10zm0-8a3 3 0 1 0 0 6 3 3 0 0 0 0-6z") }
    val EyeOff by lazy { icon("EyeOff", "M12 7a5 5 0 0 1 5 5c0 .65-.13 1.26-.36 1.83l2.92 2.92A11.8 11.8 0 0 0 23 12c-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46A11.8 11.8 0 0 0 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3zM7.53 9.8l1.55 1.55A3 3 0 0 0 12 15c.22 0 .44-.03.65-.08l1.55 1.55A5 5 0 0 1 7.53 9.8zm4.31-.78 3.15 3.15.02-.16a3 3 0 0 0-3-3z") }
    val Download by lazy { icon("Download", "M11 4h2v8.17l3.59-3.58L18 10l-6 6-6-6 1.41-1.41L11 12.17zM4 18h16v2H4z") }
    val Star by lazy { icon("Star", "M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01z") }
    val Pin by lazy { icon("Pin", "M12 2a5 5 0 0 1 1 9.9V21l-1 1-1-1v-9.1A5 5 0 0 1 12 2z") }
    val Repeat by lazy { icon("Repeat", "M17 1l4 4-4 4V6H7a2 2 0 0 0-2 2v3H3V8a4 4 0 0 1 4-4h10zM7 23l-4-4 4-4v3h10a2 2 0 0 0 2-2v-3h2v3a4 4 0 0 1-4 4H7z") }
    val Alarm by lazy { icon("Alarm", "M12 22a2 2 0 0 0 2-2h-4a2 2 0 0 0 2 2zm6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4a1.5 1.5 0 0 0-3 0v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z") }
    val Prayer by lazy { icon("Prayer", "M12.3 3a9 9 0 1 0 8.7 11.4A7.2 7.2 0 0 1 12.3 3zm5.2 2l.7 1.9 1.8.6-1.8.6-.7 1.9-.7-1.9-1.8-.6 1.8-.6z") }
    val Sparkle by lazy { icon("Sparkle", "M12 2l2.2 6.2L20 10l-5.8 1.8L12 18l-2.2-6.2L4 10l5.8-1.8L12 2zm7 13l1 2.7L22.5 19 20 20l-1 2.5L18 20l-2.5-1 2.5-1.3L19 15z") }
    val Send by lazy { icon("Send", "M2.01 21L23 12 2.01 3 2 10l15 2-15 2z", autoMirror = true) }
    val Trash by lazy { icon("Trash", "M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z") }
    val Settings by lazy {
        icon(
            "Settings",
            "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58c.18-.14.23-.41.12-.61l-1.92-3.32c-.12-.22-.37-.29-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54c-.04-.24-.24-.41-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58c-.18.14-.23.41-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z",
        )
    }
}

private fun icon(name: String, path: String, autoMirror: Boolean = false): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror,
    ).addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)).build()

/** Pass a [contentDescription] when the icon means something on its own; null when a label sits next to it. */
@Composable
fun DayloIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = 22.dp,
) {
    val color = tint.takeOrElse { LocalDayloContentColor.current }
    Image(
        painter = rememberVectorPainter(icon),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(color),
    )
}
