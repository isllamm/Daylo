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

/** Displays up to 3 scheduled doses with 1-tap Take buttons directly from the home screen. */
class MedicineWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val host = context.applicationContext as WidgetHost
        val first = MedicineWidgetTexts.of(host.coreWidgets.currentMedicine(), host.appText)
        val openMedicine = widgetLaunchAction(context, WidgetLaunchTarget.Medicine)
        provideContent {
            val updates = remember { host.coreWidgets.observeMedicine().map { MedicineWidgetTexts.of(it, host.appText) } }
            val texts by updates.collectAsState(initial = first)
            if (texts.locked) {
                WidgetLockedView(texts.title, texts.lockedMessage, openMedicine)
            } else {
                MedicineContent(texts, openMedicine)
            }
        }
    }
}

class MedicineWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MedicineWidget()
}

@Composable
private fun MedicineContent(texts: MedicineWidgetTexts, openMedicine: Action?) {
    WidgetShell {
        WidgetHeader(
            iconRes = R.drawable.ic_widget_pill,
            accent = WidgetColors.Sage,
            softBg = WidgetColors.SageSoft,
            title = texts.title,
            badgeText = texts.badge,
            badgeBg = if (texts.badgeIsAlert) WidgetColors.AmberSoft else WidgetColors.SageSoft,
            badgeTextColor = if (texts.badgeIsAlert) WidgetColors.Amber else WidgetColors.Sage,
            onHeaderClick = openMedicine,
        )
        Spacer(GlanceModifier.height(10.dp))

        if (texts.doses.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetColors.SurfaceAlt)
                    .cornerRadius(14.dp)
                    .clickableIfPresent(openMedicine)
                    .padding(horizontal = 12.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = texts.emptyMessage,
                    style = TextStyle(color = WidgetColors.Muted, fontSize = 13.sp),
                    maxLines = 2,
                )
            }
            return@WidgetShell
        }

        texts.doses.forEachIndexed { index, dose ->
            if (index > 0) Spacer(GlanceModifier.height(6.dp))
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetColors.SurfaceAlt)
                    .cornerRadius(14.dp)
                    .clickableIfPresent(openMedicine)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = dose.name,
                        style = TextStyle(
                            color = if (dose.isOpen) WidgetColors.Text else WidgetColors.Muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = dose.subtitle,
                        style = TextStyle(color = WidgetColors.Muted, fontSize = 11.sp),
                        maxLines = 1,
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                if (dose.isOpen) {
                    WidgetActionPill(
                        label = texts.takeLabel,
                        background = if (dose.strongAlert) WidgetColors.Amber else WidgetColors.Sage,
                        textColor = WidgetColors.OnAccent,
                        action = actionRunCallback<TakeDoseAction>(
                            actionParametersOf(
                                TakeDoseAction.KeyMedicineId to dose.medicineId,
                                TakeDoseAction.KeyEpochDays to texts.epochDays,
                                TakeDoseAction.KeyHour to dose.hour,
                                TakeDoseAction.KeyMinute to dose.minute,
                            ),
                        ),
                    )
                } else {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .background(WidgetColors.SageSoft)
                            .cornerRadius(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_check),
                            contentDescription = null,
                            modifier = GlanceModifier.size(16.dp),
                            colorFilter = ColorFilter.tint(WidgetColors.Sage),
                        )
                    }
                }
            }
        }
    }
}
