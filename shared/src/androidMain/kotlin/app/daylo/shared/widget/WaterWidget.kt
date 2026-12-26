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
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.daylo.shared.R
import kotlinx.coroutines.flow.map

/** Hydration tracker widget with 1-tap +250 ml and +500 ml logging buttons. */
class WaterWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val host = context.applicationContext as WidgetHost
        val first = WaterWidgetTexts.of(host.coreWidgets.currentWater(), host.appText)
        val openWater = widgetLaunchAction(context, WidgetLaunchTarget.Water)
        provideContent {
            val updates = remember { host.coreWidgets.observeWater().map { WaterWidgetTexts.of(it, host.appText) } }
            val texts by updates.collectAsState(initial = first)
            if (texts.locked) {
                WidgetLockedView(texts.title, texts.lockedMessage, openWater)
            } else {
                WaterContent(texts, openWater)
            }
        }
    }
}

class WaterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WaterWidget()
}

@Composable
private fun WaterContent(texts: WaterWidgetTexts, openWater: Action?) {
    WidgetShell {
        WidgetHeader(
            iconRes = R.drawable.ic_widget_drop,
            accent = WidgetColors.Cobalt,
            softBg = WidgetColors.CobaltSoft,
            title = texts.title,
            badgeText = texts.statusBadge,
            badgeBg = if (texts.goalReached) WidgetColors.SageSoft else WidgetColors.CobaltSoft,
            badgeTextColor = if (texts.goalReached) WidgetColors.Sage else WidgetColors.Cobalt,
            onHeaderClick = openWater,
        )
        Spacer(GlanceModifier.height(10.dp))

        Column(modifier = GlanceModifier.fillMaxWidth().clickableIfPresent(openWater)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = texts.amountText,
                    style = TextStyle(color = WidgetColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = texts.goalText,
                    style = TextStyle(color = WidgetColors.Muted, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
            Spacer(GlanceModifier.height(8.dp))
            LinearProgressIndicator(
                progress = texts.progress,
                modifier = GlanceModifier.fillMaxWidth().height(8.dp),
                color = if (texts.goalReached) WidgetColors.Sage else WidgetColors.Cobalt,
                backgroundColor = WidgetColors.SurfaceAlt,
            )
        }

        Spacer(GlanceModifier.height(12.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetActionPill(
                label = texts.add250Label,
                background = WidgetColors.CobaltSoft,
                textColor = WidgetColors.Cobalt,
                action = actionRunCallback<AddWaterAction>(actionParametersOf(AddWaterAction.KeyAmountMl to 250)),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(GlanceModifier.width(8.dp))
            WidgetActionPill(
                label = texts.add500Label,
                background = WidgetColors.Cobalt,
                textColor = WidgetColors.OnAccent,
                action = actionRunCallback<AddWaterAction>(actionParametersOf(AddWaterAction.KeyAmountMl to 500)),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}
