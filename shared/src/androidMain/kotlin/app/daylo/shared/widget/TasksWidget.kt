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
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import app.daylo.shared.R
import kotlinx.coroutines.flow.map

/** Daily task checklist widget with 1-tap completion and today's focus minutes badge. */
class TasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val host = context.applicationContext as WidgetHost
        val first = TasksWidgetTexts.of(host.coreWidgets.currentTasks(), host.appText)
        val openTasks = widgetLaunchAction(context, WidgetLaunchTarget.Tasks)
        provideContent {
            val updates = remember { host.coreWidgets.observeTasks().map { TasksWidgetTexts.of(it, host.appText) } }
            val texts by updates.collectAsState(initial = first)
            if (texts.locked) {
                WidgetLockedView(texts.title, texts.lockedMessage, openTasks)
            } else {
                TasksContent(texts, openTasks)
            }
        }
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}

@Composable
private fun TasksContent(texts: TasksWidgetTexts, openTasks: Action?) {
    WidgetShell {
        WidgetHeader(
            iconRes = R.drawable.ic_widget_tasks,
            accent = WidgetColors.Iris,
            softBg = WidgetColors.IrisSoft,
            title = texts.title,
            subtitle = texts.focusBadge,
            badgeText = texts.progressBadge,
            onHeaderClick = openTasks,
        )
        Spacer(GlanceModifier.height(10.dp))

        if (texts.tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetColors.SurfaceAlt)
                    .cornerRadius(14.dp)
                    .clickableIfPresent(openTasks)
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

        texts.tasks.forEachIndexed { index, task ->
            if (index > 0) Spacer(GlanceModifier.height(6.dp))
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetColors.SurfaceAlt)
                    .cornerRadius(12.dp)
                    .clickable(
                        actionRunCallback<ToggleTaskAction>(
                            actionParametersOf(
                                ToggleTaskAction.KeyTaskId to task.id,
                                ToggleTaskAction.KeyDone to !task.done,
                            ),
                        ),
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(20.dp)
                        .background(if (task.done) WidgetColors.Iris else WidgetColors.Surface)
                        .cornerRadius(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (task.done) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_check),
                            contentDescription = null,
                            modifier = GlanceModifier.size(13.dp),
                            colorFilter = ColorFilter.tint(WidgetColors.OnAccent),
                        )
                    }
                }
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = task.title,
                    style = TextStyle(
                        color = if (task.done) WidgetColors.Muted else WidgetColors.Text,
                        fontSize = 12.sp,
                        fontWeight = if (task.done) FontWeight.Normal else FontWeight.Medium,
                        textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }
    }
}
