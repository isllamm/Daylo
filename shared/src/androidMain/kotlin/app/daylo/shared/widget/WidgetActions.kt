package app.daylo.shared.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

private fun Context.widgetHost(): WidgetHost? = applicationContext as? WidgetHost

/** Marks or unmarks one of the 5 obligatory prayers directly from the Prayer widget. */
public class TogglePrayerAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val host = context.widgetHost() ?: return
        val epochDays = parameters[KeyEpochDays] ?: return
        val prayer = parameters[KeyPrayer] ?: return
        val prayed = parameters[KeyPrayed] ?: return
        if (host.coreWidgets.togglePrayer(epochDays, prayer, prayed)) {
            DayloWidgets.updatePrayerAndToday(context)
        }
    }

    public companion object {
        public val KeyEpochDays: ActionParameters.Key<Long> = ActionParameters.Key("epochDays")
        public val KeyPrayer: ActionParameters.Key<String> = ActionParameters.Key("prayer")
        public val KeyPrayed: ActionParameters.Key<Boolean> = ActionParameters.Key("prayed")
    }
}

/** Logs a drink (+250 ml / +500 ml) directly from the Water or Today widget. */
public class AddWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val host = context.widgetHost() ?: return
        val amountMl = parameters[KeyAmountMl] ?: return
        if (host.coreWidgets.addWater(amountMl)) {
            DayloWidgets.updateWaterAndToday(context)
        }
    }

    public companion object {
        public val KeyAmountMl: ActionParameters.Key<Int> = ActionParameters.Key("amountMl")
    }
}

/** Marks a scheduled dose as taken directly from the Medicine or Today widget. */
public class TakeDoseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val host = context.widgetHost() ?: return
        val medicineId = parameters[KeyMedicineId] ?: return
        val epochDays = parameters[KeyEpochDays] ?: return
        val hour = parameters[KeyHour] ?: return
        val minute = parameters[KeyMinute] ?: return
        if (host.coreWidgets.takeDose(medicineId, epochDays, hour, minute)) {
            DayloWidgets.updateMedicineAndToday(context)
        }
    }

    public companion object {
        public val KeyMedicineId: ActionParameters.Key<Long> = ActionParameters.Key("medicineId")
        public val KeyEpochDays: ActionParameters.Key<Long> = ActionParameters.Key("epochDays")
        public val KeyHour: ActionParameters.Key<Int> = ActionParameters.Key("hour")
        public val KeyMinute: ActionParameters.Key<Int> = ActionParameters.Key("minute")
    }
}

/** Logs a 1-tap preset expense directly from the Money widget. */
public class LogQuickExpenseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val host = context.widgetHost() ?: return
        val piasters = parameters[KeyPiasters] ?: return
        val note = parameters[KeyNote].orEmpty()
        if (host.coreWidgets.logQuickExpense(piasters, note)) {
            DayloWidgets.updateMoneyAndToday(context)
        }
    }

    public companion object {
        public val KeyPiasters: ActionParameters.Key<Long> = ActionParameters.Key("piasters")
        public val KeyNote: ActionParameters.Key<String> = ActionParameters.Key("note")
    }
}

/** Marks the upcoming bill as paid directly from the Money widget. */
public class MarkBillPaidAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val host = context.widgetHost() ?: return
        val billId = parameters[KeyBillId] ?: return
        if (host.coreWidgets.markBillPaid(billId)) {
            DayloWidgets.updateMoneyAndToday(context)
        }
    }

    public companion object {
        public val KeyBillId: ActionParameters.Key<Long> = ActionParameters.Key("billId")
    }
}

/** Checks or unchecks a daily task directly from the Tasks widget. */
public class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val host = context.widgetHost() ?: return
        val taskId = parameters[KeyTaskId] ?: return
        val done = parameters[KeyDone] ?: return
        if (host.coreWidgets.toggleTask(taskId, done)) {
            DayloWidgets.updateTasks(context)
        }
    }

    public companion object {
        public val KeyTaskId: ActionParameters.Key<Long> = ActionParameters.Key("taskId")
        public val KeyDone: ActionParameters.Key<Boolean> = ActionParameters.Key("done")
    }
}
