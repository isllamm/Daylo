package app.daylo.shared.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Central coordinator that keeps all 6 Daylo home-screen widgets synchronized. */
object DayloWidgets {
    suspend fun updateAll(context: Context) {
        TodayWidget().updateAll(context)
        PrayerWidget().updateAll(context)
        WaterWidget().updateAll(context)
        MedicineWidget().updateAll(context)
        MoneyWidget().updateAll(context)
        TasksWidget().updateAll(context)
    }

    suspend fun updatePrayerAndToday(context: Context) {
        PrayerWidget().updateAll(context)
        TodayWidget().updateAll(context)
    }

    suspend fun updateWaterAndToday(context: Context) {
        WaterWidget().updateAll(context)
        TodayWidget().updateAll(context)
    }

    suspend fun updateMedicineAndToday(context: Context) {
        MedicineWidget().updateAll(context)
        TodayWidget().updateAll(context)
    }

    suspend fun updateMoneyAndToday(context: Context) {
        MoneyWidget().updateAll(context)
        TodayWidget().updateAll(context)
    }

    suspend fun updateTasks(context: Context) {
        TasksWidget().updateAll(context)
    }

    /** Watches every widget's data stream and redraws its widgets whenever data changes. */
    fun keepUpdated(context: Context, host: WidgetHost, scope: CoroutineScope) {
        scope.launch { host.todaySummary.observe().drop(1).collect { TodayWidget().updateAll(context) } }
        scope.launch { host.coreWidgets.observePrayer().drop(1).collect { PrayerWidget().updateAll(context) } }
        scope.launch { host.coreWidgets.observeWater().drop(1).collect { WaterWidget().updateAll(context) } }
        scope.launch { host.coreWidgets.observeMedicine().drop(1).collect { MedicineWidget().updateAll(context) } }
        scope.launch { host.coreWidgets.observeMoney().drop(1).collect { MoneyWidget().updateAll(context) } }
        scope.launch { host.coreWidgets.observeTasks().drop(1).collect { TasksWidget().updateAll(context) } }
    }
}
