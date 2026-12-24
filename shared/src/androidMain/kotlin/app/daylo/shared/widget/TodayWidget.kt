package app.daylo.shared.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNight
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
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
import app.daylo.core.designsystem.theme.DarkDayloColors
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.LightDayloColors
import app.daylo.core.ui.AppText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The Application class implements this, so the widget can reach the app's summary and text services. */
interface WidgetHost {
    val todaySummary: TodaySummarySource
    val appText: AppText
}

/**
 * "Today" on the home screen: the next dose, water against the goal, and bills due this week.
 * Tapping it opens Daylo. With App lock on it only says Daylo is locked.
 */
class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val host = context.applicationContext as WidgetHost
        val first = TodayWidgetTexts.of(host.todaySummary.current(), host.appText)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        provideContent {
            val updates = remember { host.todaySummary.observe().map { TodayWidgetTexts.of(it, host.appText) } }
            val texts by updates.collectAsState(initial = first)
            TodayContent(texts, if (open == null) GlanceModifier else GlanceModifier.clickable(actionStartActivity(open)))
        }
    }

    companion object {
        /** Redraws the widgets whenever today's summary changes, while the app process runs. */
        fun keepUpdated(context: Context, todaySummary: TodaySummarySource, scope: CoroutineScope) {
            scope.launch {
                todaySummary.observe().drop(1).collect { TodayWidget().updateAll(context) }
            }
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

private val Background = DayNight(day = LightDayloColors.surface, night = DarkDayloColors.surface)
private val Track = DayNight(day = LightDayloColors.surfaceAlt, night = DarkDayloColors.surfaceAlt)
private val TextColor = DayNight(day = LightDayloColors.text, night = DarkDayloColors.text)
private val Muted = DayNight(day = LightDayloColors.textMuted, night = DarkDayloColors.textMuted)

@Composable
private fun TodayContent(texts: TodayWidgetTexts, modifier: GlanceModifier) {
    Column(
        modifier = modifier.fillMaxSize().background(Background).cornerRadius(24.dp).padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(texts.title, style = TextStyle(color = TextColor, fontSize = 18.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Text(texts.date, style = TextStyle(color = Muted, fontSize = 13.sp))
        }
        if (!texts.locked && texts.hijriDate.isNotBlank()) {
            Spacer(GlanceModifier.height(2.dp))
            Text(texts.hijriDate, style = TextStyle(color = DayNight(LightDayloColors.sage, DarkDayloColors.sage), fontSize = 12.sp))
        }
        Spacer(GlanceModifier.height(10.dp))
        if (texts.locked) {
            Text(texts.medicine, style = TextStyle(color = Muted, fontSize = 14.sp))
            return@Column
        }
        if (texts.prayer.isNotBlank()) {
            Line(DayloSection.Prayer.color, texts.prayer)
            Spacer(GlanceModifier.height(6.dp))
        }
        if (texts.safeToday.isNotBlank()) {
            Line(DayloSection.Expenses.color, texts.safeToday)
            Spacer(GlanceModifier.height(6.dp))
        }
        Line(DayloSection.Medicine.color, texts.medicine)
        Spacer(GlanceModifier.height(6.dp))
        Line(DayloSection.Water.color, texts.water)
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = texts.waterProgress,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = DayNight(DayloSection.Water.color, DayloSection.Water.color),
            backgroundColor = Track,
        )
        Spacer(GlanceModifier.height(6.dp))
        Line(DayloSection.Bills.color, texts.bills)
    }
}

@Composable
private fun Line(dot: Color, text: String) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(GlanceModifier.size(10.dp).background(dot).cornerRadius(5.dp)) {}
        Spacer(GlanceModifier.width(8.dp))
        Text(text, style = TextStyle(color = TextColor, fontSize = 14.sp), maxLines = 1)
    }
}
