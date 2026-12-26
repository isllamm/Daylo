package app.daylo.shared.widget

/** Which screen a home-screen widget opens when the user taps it. */
enum class WidgetLaunchTarget(val id: String) {
    Today("today"),
    Prayer("prayer"),
    Water("water"),
    Medicine("medicine"),
    Money("money"),
    AddExpense("add-expense"),
    Tasks("tasks"),
    ;

    companion object {
        const val EXTRA_KEY = "app.daylo.widget.TARGET"

        fun fromId(id: String?): WidgetLaunchTarget? = entries.firstOrNull { it.id == id }
    }
}
