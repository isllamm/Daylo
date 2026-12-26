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
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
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
import app.daylo.shared.R
import kotlinx.coroutines.flow.map

/** Safe-to-spend / monthly spending hero, next due bill with 1-tap Paid, and 3 quick expense presets. */
class MoneyWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val host = context.applicationContext as WidgetHost
        val first = MoneyWidgetTexts.of(host.coreWidgets.currentMoney(), host.appText)
        val openMoney = widgetLaunchAction(context, WidgetLaunchTarget.Money)
        val addExpense = widgetLaunchAction(context, WidgetLaunchTarget.AddExpense)
        provideContent {
            val updates = remember { host.coreWidgets.observeMoney().map { MoneyWidgetTexts.of(it, host.appText) } }
            val texts by updates.collectAsState(initial = first)
            if (texts.locked) {
                WidgetLockedView(texts.title, texts.lockedMessage, openMoney)
            } else {
                MoneyContent(texts, openMoney, addExpense)
            }
        }
    }
}

class MoneyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoneyWidget()
}

@Composable
private fun MoneyContent(
    texts: MoneyWidgetTexts,
    openMoney: Action?,
    addExpense: Action?,
) {
    WidgetShell {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight().clickableIfPresent(openMoney),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetIconBadge(
                    iconRes = R.drawable.ic_widget_money,
                    tint = WidgetColors.Amber,
                    background = WidgetColors.AmberSoft,
                )
                Spacer(GlanceModifier.width(8.dp))
                Column {
                    Text(
                        text = texts.heroLabel,
                        style = TextStyle(color = WidgetColors.Muted, fontSize = 11.sp),
                        maxLines = 1,
                    )
                    Text(
                        text = texts.heroAmount,
                        style = TextStyle(color = WidgetColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }
            if (addExpense != null) {
                Spacer(GlanceModifier.width(6.dp))
                WidgetActionPill(
                    label = texts.addLabel,
                    background = WidgetColors.Amber,
                    textColor = WidgetColors.OnAccent,
                    action = addExpense,
                )
            }
        }

        if (texts.spentSubtitle.isNotBlank()) {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = texts.spentSubtitle,
                style = TextStyle(color = WidgetColors.Muted, fontSize = 11.sp),
                maxLines = 1,
            )
        }

        val bill = texts.nextBill
        if (bill != null) {
            Spacer(GlanceModifier.height(8.dp))
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetColors.SurfaceAlt)
                    .cornerRadius(14.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = bill.name,
                        style = TextStyle(color = WidgetColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        text = bill.detail,
                        style = TextStyle(color = WidgetColors.Muted, fontSize = 11.sp),
                        maxLines = 1,
                    )
                }
                Spacer(GlanceModifier.width(6.dp))
                WidgetActionPill(
                    label = texts.paidLabel,
                    background = WidgetColors.AmberSoft,
                    textColor = WidgetColors.Amber,
                    action = actionRunCallback<MarkBillPaidAction>(
                        actionParametersOf(MarkBillPaidAction.KeyBillId to bill.billId),
                    ),
                )
            }
        }

        Spacer(GlanceModifier.height(10.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            texts.presets.forEachIndexed { index, preset ->
                if (index > 0) Spacer(GlanceModifier.width(6.dp))
                WidgetActionPill(
                    label = preset.label,
                    background = WidgetColors.AmberSoft,
                    textColor = WidgetColors.Amber,
                    action = actionRunCallback<LogQuickExpenseAction>(
                        actionParametersOf(
                            LogQuickExpenseAction.KeyPiasters to preset.piasters,
                            LogQuickExpenseAction.KeyNote to preset.note,
                        ),
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }
    }
}
