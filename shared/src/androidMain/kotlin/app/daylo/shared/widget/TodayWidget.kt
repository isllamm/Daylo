package app.daylo.shared.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.daylo.core.ui.AppText
import app.daylo.shared.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The Application class implements this so widgets can reach process-level services. */
interface WidgetHost {
    val todaySummary: TodaySummarySource
    val coreWidgets: CoreWidgetSources
    val appText: AppText
}

/**
 * Daylo 2.0 "Today" Bento cockpit: prayer + money/bills tiles, next dose with 1-tap Take,
 * and water progress with 1-tap +250 ml logging.
 */
class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val host = context.applicationContext as WidgetHost
        val first = TodayWidgetTexts.of(host.todaySummary.current(), host.appText)
        val openToday = widgetLaunchAction(context, WidgetLaunchTarget.Today)
        val openPrayer = widgetLaunchAction(context, WidgetLaunchTarget.Prayer)
        val openMoney = widgetLaunchAction(context, WidgetLaunchTarget.Money)
        val openMedicine = widgetLaunchAction(context, WidgetLaunchTarget.Medicine)
        val openWater = widgetLaunchAction(context, WidgetLaunchTarget.Water)
        provideContent {
            val updates = remember { host.todaySummary.observe().map { TodayWidgetTexts.of(it, host.appText) } }
            val texts by updates.collectAsState(initial = first)
            if (texts.locked) {
                WidgetLockedView(texts.title, texts.medicine, openToday)
            } else {
                TodayContent(
                    texts = texts,
                    onToday = openToday,
                    onPrayer = openPrayer,
                    onMoney = openMoney,
                    onMedicine = openMedicine,
                    onWater = openWater,
                )
            }
        }
    }

    companion object {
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

@Composable
private fun TodayContent(
    texts: TodayWidgetTexts,
    onToday: androidx.glance.action.Action?,
    onPrayer: androidx.glance.action.Action?,
    onMoney: androidx.glance.action.Action?,
    onMedicine: androidx.glance.action.Action?,
    onWater: androidx.glance.action.Action?,
) {
    WidgetShell {
        WidgetHeader(
            iconRes = R.drawable.ic_widget_today,
            accent = WidgetColors.Sage,
            softBg = WidgetColors.SageSoft,
            title = texts.title,
            subtitle = texts.hijriDate,
            badgeText = texts.date,
            badgeBg = WidgetColors.SurfaceAlt,
            badgeTextColor = WidgetColors.Muted,
            onHeaderClick = onToday,
        )
        Spacer(GlanceModifier.height(10.dp))

        // Top 2-column Bento row: Prayer & Money/Bills
        Row(GlanceModifier.fillMaxWidth()) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(WidgetColors.SageSoft)
                    .cornerRadius(14.dp)
                    .clickableIfPresent(onPrayer)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text(
                    text = texts.prayerTitle,
                    style = TextStyle(color = WidgetColors.Sage, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    text = texts.prayerShort.ifBlank { texts.prayer },
                    style = TextStyle(color = WidgetColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(WidgetColors.AmberSoft)
                    .cornerRadius(14.dp)
                    .clickableIfPresent(onMoney)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                val hasSafe = texts.safeTodayShort.isNotBlank()
                Text(
                    text = if (hasSafe) texts.safeTodayTitle else texts.title,
                    style = TextStyle(color = WidgetColors.Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    text = if (hasSafe) texts.safeTodayShort else texts.bills,
                    style = TextStyle(color = WidgetColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        Spacer(GlanceModifier.height(8.dp))

        // Medicine row with 1-tap Take button
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(WidgetColors.SurfaceAlt)
                .cornerRadius(14.dp)
                .clickableIfPresent(onMedicine)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = texts.medicine,
                style = TextStyle(color = WidgetColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )
            val action = texts.nextDoseAction
            if (action != null) {
                Spacer(GlanceModifier.width(6.dp))
                WidgetActionPill(
                    label = texts.takeLabel,
                    background = WidgetColors.Sage,
                    textColor = WidgetColors.OnAccent,
                    action = actionRunCallback<TakeDoseAction>(
                        actionParametersOf(
                            TakeDoseAction.KeyMedicineId to action.medicineId,
                            TakeDoseAction.KeyEpochDays to texts.nextDoseEpochDays,
                            TakeDoseAction.KeyHour to action.time.hour,
                            TakeDoseAction.KeyMinute to action.time.minute,
                        ),
                    ),
                )
            }
        }

        Spacer(GlanceModifier.height(8.dp))

        // Water progress row with 1-tap +250 ml button
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(WidgetColors.CobaltSoft)
                .cornerRadius(14.dp)
                .clickableIfPresent(onWater)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = texts.water,
                    style = TextStyle(color = WidgetColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(4.dp))
                LinearProgressIndicator(
                    progress = texts.waterProgress,
                    modifier = GlanceModifier.fillMaxWidth().height(5.dp),
                    color = WidgetColors.Cobalt,
                    backgroundColor = WidgetColors.Surface,
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            WidgetActionPill(
                label = texts.add250Label,
                background = WidgetColors.Cobalt,
                textColor = WidgetColors.OnAccent,
                action = actionRunCallback<AddWaterAction>(
                    actionParametersOf(AddWaterAction.KeyAmountMl to 250),
                ),
            )
        }
    }
}
