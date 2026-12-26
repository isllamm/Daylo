package app.daylo.shared.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.daylo.shared.R
import kotlinx.coroutines.flow.map

/** Next prayer hero + 1-tap tracker for the 5 obligatory daily prayers. */
class PrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val host = context.applicationContext as WidgetHost
        val first = PrayerWidgetTexts.of(host.coreWidgets.currentPrayer(), host.appText)
        val openPrayer = widgetLaunchAction(context, WidgetLaunchTarget.Prayer)
        provideContent {
            val updates = remember { host.coreWidgets.observePrayer().map { PrayerWidgetTexts.of(it, host.appText) } }
            val texts by updates.collectAsState(initial = first)
            if (texts.locked) {
                WidgetLockedView(texts.title, texts.lockedMessage, openPrayer)
            } else {
                PrayerContent(texts, openPrayer)
            }
        }
    }
}

class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerWidget()
}

@Composable
private fun PrayerContent(texts: PrayerWidgetTexts, openPrayer: Action?) {
    WidgetShell {
        WidgetHeader(
            iconRes = R.drawable.ic_widget_prayer,
            accent = WidgetColors.Sage,
            softBg = WidgetColors.SageSoft,
            title = texts.title,
            subtitle = texts.subtitle,
            badgeText = texts.progressBadge,
            onHeaderClick = openPrayer,
        )
        Spacer(GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth().clickableIfPresent(openPrayer),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = texts.heroTitle,
                style = TextStyle(color = WidgetColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            if (texts.heroTime.isNotBlank()) {
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = texts.heroTime,
                    style = TextStyle(color = WidgetColors.Sage, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        Spacer(GlanceModifier.height(12.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            texts.slots.forEachIndexed { index, slot ->
                if (index > 0) Spacer(GlanceModifier.width(5.dp))
                val bg = when {
                    slot.prayed -> WidgetColors.Sage
                    slot.isNext -> WidgetColors.SageSoft
                    else -> WidgetColors.SurfaceAlt
                }
                val nameColor = when {
                    slot.prayed -> WidgetColors.OnAccent
                    slot.isNext -> WidgetColors.Sage
                    else -> WidgetColors.Text
                }
                val timeColor = when {
                    slot.prayed -> WidgetColors.OnAccent
                    else -> WidgetColors.Muted
                }
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(bg)
                        .cornerRadius(12.dp)
                        .clickable(
                            actionRunCallback<TogglePrayerAction>(
                                actionParametersOf(
                                    TogglePrayerAction.KeyEpochDays to texts.epochDays,
                                    TogglePrayerAction.KeyPrayer to slot.prayer.name,
                                    TogglePrayerAction.KeyPrayed to !slot.prayed,
                                ),
                            ),
                        )
                        .padding(vertical = 8.dp, horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (slot.prayed) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_check),
                            contentDescription = null,
                            modifier = GlanceModifier.size(13.dp),
                            colorFilter = ColorFilter.tint(WidgetColors.OnAccent),
                        )
                    } else {
                        Box(
                            modifier = GlanceModifier.size(13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .size(6.dp)
                                    .background(if (slot.isNext) WidgetColors.Sage else WidgetColors.Muted)
                                    .cornerRadius(3.dp),
                            ) {}
                        }
                    }
                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = slot.name,
                        style = TextStyle(color = nameColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        text = slot.time,
                        style = TextStyle(color = timeColor, fontSize = 9.sp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
