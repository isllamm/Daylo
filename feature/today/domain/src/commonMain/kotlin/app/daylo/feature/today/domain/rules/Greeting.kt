package app.daylo.feature.today.domain.rules

enum class Greeting {
    Morning, Afternoon, Evening, Night;

    companion object {
        fun forHour(hour: Int): Greeting = when (hour) {
            in 5..11 -> Morning
            in 12..16 -> Afternoon
            in 17..21 -> Evening
            else -> Night
        }
    }
}
