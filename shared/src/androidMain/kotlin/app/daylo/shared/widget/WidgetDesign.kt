package app.daylo.shared.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNight
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.daylo.core.designsystem.theme.DarkDayloColors
import app.daylo.core.designsystem.theme.LightDayloColors
import app.daylo.shared.R

/** Daylo 2.0 Warm Limestone / Deep Obsidian palette mapped for Android Glance widgets. */
internal object WidgetColors {
    val Surface = DayNight(day = LightDayloColors.surface, night = DarkDayloColors.surface)
    val SurfaceAlt = DayNight(day = LightDayloColors.surfaceAlt, night = DarkDayloColors.surfaceAlt)
    val Text = DayNight(day = LightDayloColors.text, night = DarkDayloColors.text)
    val Muted = DayNight(day = LightDayloColors.textMuted, night = DarkDayloColors.textMuted)
    val White = DayNight(day = Color(0xFFFDFCFA), night = Color(0xFFFDFCFA))
    val OnAccent = DayNight(day = Color(0xFFFDFCFA), night = Color(0xFF0B0E11))

    val Sage = DayNight(day = LightDayloColors.sage, night = DarkDayloColors.sage)
    val SageSoft = DayNight(day = Color(0xFFE3F2EC), night = Color(0xFF172C26))

    val Cobalt = DayNight(day = LightDayloColors.cobalt, night = DarkDayloColors.cobalt)
    val CobaltSoft = DayNight(day = Color(0xFFE2EEF9), night = Color(0xFF172738))

    val Amber = DayNight(day = LightDayloColors.amber, night = DarkDayloColors.amber)
    val AmberSoft = DayNight(day = Color(0xFFF8EBDD), night = Color(0xFF2D2218))

    val Iris = DayNight(day = LightDayloColors.iris, night = DarkDayloColors.iris)
    val IrisSoft = DayNight(day = Color(0xFFEBE8F9), night = Color(0xFF23203A))

    val Rose = DayNight(day = LightDayloColors.rose, night = DarkDayloColors.rose)
    val RoseSoft = DayNight(day = Color(0xFFF9E5E7), night = Color(0xFF331C20))
}

internal fun widgetLaunchAction(context: Context, target: WidgetLaunchTarget): Action? {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    intent.putExtra(WidgetLaunchTarget.EXTRA_KEY, target.id)
    return actionStartActivity(intent)
}

internal fun GlanceModifier.clickableIfPresent(action: Action?): GlanceModifier =
    if (action == null) this else clickable(action)

@Composable
internal fun WidgetShell(
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WidgetColors.Surface)
            .cornerRadius(24.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

@Composable
internal fun WidgetIconBadge(
    iconRes: Int,
    tint: ColorProvider,
    background: ColorProvider,
    sizeDp: Int = 28,
    iconSizeDp: Int = 16,
) {
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .background(background)
            .cornerRadius(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            modifier = GlanceModifier.size(iconSizeDp.dp),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}

@Composable
internal fun WidgetHeader(
    iconRes: Int,
    accent: ColorProvider,
    softBg: ColorProvider,
    title: String,
    subtitle: String = "",
    badgeText: String = "",
    badgeBg: ColorProvider = softBg,
    badgeTextColor: ColorProvider = accent,
    onHeaderClick: Action? = null,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().clickableIfPresent(onHeaderClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WidgetIconBadge(iconRes = iconRes, tint = accent, background = softBg)
        Spacer(GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                style = TextStyle(color = WidgetColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(color = WidgetColors.Muted, fontSize = 11.sp),
                    maxLines = 1,
                )
            }
        }
        if (badgeText.isNotBlank()) {
            Spacer(GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .background(badgeBg)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    style = TextStyle(color = badgeTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun WidgetActionPill(
    label: String,
    background: ColorProvider,
    textColor: ColorProvider,
    action: Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .background(background)
            .cornerRadius(17.dp)
            .clickable(action)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
internal fun WidgetLockedView(
    title: String,
    message: String,
    onClick: Action?,
) {
    WidgetShell(modifier = GlanceModifier.clickableIfPresent(onClick)) {
        WidgetHeader(
            iconRes = R.drawable.ic_widget_lock,
            accent = WidgetColors.Muted,
            softBg = WidgetColors.SurfaceAlt,
            title = title,
        )
        Spacer(GlanceModifier.height(14.dp))
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(WidgetColors.SurfaceAlt)
                .cornerRadius(14.dp)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = message,
                style = TextStyle(color = WidgetColors.Muted, fontSize = 13.sp),
                maxLines = 2,
            )
        }
    }
}
