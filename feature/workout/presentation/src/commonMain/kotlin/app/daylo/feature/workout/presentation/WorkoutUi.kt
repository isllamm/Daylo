package app.daylo.feature.workout.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonth
import app.daylo.feature.workout.domain.model.ExerciseType
import app.daylo.feature.workout.domain.model.SetAmount
import app.daylo.feature.workout.presentation.resources.Res
import app.daylo.feature.workout.presentation.resources.workout_days_ago
import app.daylo.feature.workout.presentation.resources.workout_kg
import app.daylo.feature.workout.presentation.resources.workout_minutes
import app.daylo.feature.workout.presentation.resources.workout_reps
import app.daylo.feature.workout.presentation.resources.workout_reps_times_kg
import app.daylo.feature.workout.presentation.resources.workout_seconds
import app.daylo.feature.workout.presentation.resources.workout_today
import app.daylo.feature.workout.presentation.resources.workout_type_reps
import app.daylo.feature.workout.presentation.resources.workout_type_time
import app.daylo.feature.workout.presentation.resources.workout_type_weight
import app.daylo.feature.workout.presentation.resources.workout_yesterday
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

/** "62.5" (or "٦٢٫٥"): kilograms from grams, without the unit. */
@Composable
internal fun kgNumber(grams: Int): String {
    val numbers = LocalDayloNumbers.current
    val arabic = LocalAppLocale.current.substringBefore('-').substringBefore('_').lowercase() == "ar"
    val whole = numbers((grams / 1000).toLong())
    val fraction = (grams % 1000).toString().padStart(3, '0').trimEnd('0')
    if (fraction.isEmpty()) return whole
    return whole + (if (arabic) "٫" else ".") + fraction.map { numbers(it.digitToInt().toLong()) }.joinToString("")
}

/** "62.5 kg" (or "٦٢٫٥ كغ"). Weights are kept in grams. */
@Composable
internal fun kgText(grams: Int): String = stringResource(Res.string.workout_kg, kgNumber(grams))

/** "45" under a minute, "1:30" from a minute on, without a unit. */
@Composable
internal fun clockSeconds(seconds: Int): String {
    val numbers = LocalDayloNumbers.current
    if (seconds < 60) return numbers(seconds.toLong())
    val rest = seconds % 60
    return numbers((seconds / 60).toLong()) + ":" + (if (rest < 10) numbers(0) else "") + numbers(rest.toLong())
}

/** "45 s" under a minute, "1:30" from a minute on. */
@Composable
internal fun secondsText(seconds: Int): String =
    if (seconds < 60) stringResource(Res.string.workout_seconds, clockSeconds(seconds)) else clockSeconds(seconds)

@Composable
internal fun repsText(reps: Int): String =
    pluralStringResource(Res.plurals.workout_reps, reps, LocalDayloNumbers.current(reps.toLong()))

/** One set in words: "10 × 62.5 kg", "12 reps" or "1:30". */
@Composable
internal fun amountText(type: ExerciseType, amount: SetAmount): String = when (type) {
    ExerciseType.Weight -> stringResource(
        Res.string.workout_reps_times_kg,
        LocalDayloNumbers.current(amount.reps.toLong()),
        kgText(amount.weightGrams),
    )
    ExerciseType.Reps -> repsText(amount.reps)
    ExerciseType.Time -> secondsText(amount.seconds)
}

/** How a chart value reads: kg, reps or time, by the exercise type. */
@Composable
internal fun scoreText(type: ExerciseType, score: Int): String = when (type) {
    ExerciseType.Weight -> kgText(score)
    ExerciseType.Reps -> repsText(score)
    ExerciseType.Time -> secondsText(score)
}

internal fun ExerciseType.label(): StringResource = when (this) {
    ExerciseType.Weight -> Res.string.workout_type_weight
    ExerciseType.Reps -> Res.string.workout_type_reps
    ExerciseType.Time -> Res.string.workout_type_time
}

@Composable
internal fun minutesText(from: Instant, to: Instant): String {
    val minutes = (to - from).inWholeMinutes.toInt().coerceAtLeast(0)
    return pluralStringResource(Res.plurals.workout_minutes, minutes, LocalDayloNumbers.current(minutes.toLong()))
}

@Composable
internal fun timeOfDay(at: Instant): String {
    val time = at.toLocalDateTime(TimeZone.currentSystemDefault()).time
    return dayloTimeText(time.hour, time.minute)
}

/** "Today", "Yesterday", "3 days ago", then the date. */
@Composable
internal fun dayText(at: Instant, now: Instant): String {
    val zone = TimeZone.currentSystemDefault()
    val day = at.toLocalDateTime(zone).date
    val days = day.daysUntil(now.toLocalDateTime(zone).date)
    return when {
        days <= 0 -> stringResource(Res.string.workout_today)
        days == 1 -> stringResource(Res.string.workout_yesterday)
        days < 7 -> pluralStringResource(Res.plurals.workout_days_ago, days, LocalDayloNumbers.current(days.toLong()))
        else -> DayloFormat.dayMonth(day, LocalAppLocale.current)
    }
}

/** The time now, updated every second, for timers on screen. */
@Composable
internal fun rememberNow(): State<Instant> = produceState(Clock.System.now()) {
    while (true) {
        value = Clock.System.now()
        // Wake on the next whole second, so a countdown never skips a number.
        delay(1_000 - value.toEpochMilliseconds() % 1_000)
    }
}

/** Reads and writes the weight box in kg. Digits may be in any script ("62.5" or "٦٢٫٥"). */
internal object KgInput {
    private const val MARKS = ".,٫"

    /** Grams for the kg in [text]; null when it is empty or not a weight. */
    fun parse(text: CharSequence): Int? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val mark = trimmed.indexOfFirst { it in MARKS }
        val whole = if (mark < 0) trimmed else trimmed.subSequence(0, mark)
        val decimals = if (mark < 0) "" else trimmed.subSequence(mark + 1, trimmed.length)
        if (whole.length > 4 || decimals.length > 3) return null
        if (!whole.all { it.isDigit() } || !decimals.all { it.isDigit() }) return null
        if (whole.isEmpty() && decimals.isEmpty()) return null
        val kg = whole.fold(0) { total, char -> total * 10 + char.digitToInt() }
        val grams = decimals.padEnd(3, '0').fold(0) { total, char -> total * 10 + char.digitToInt() }
        return kg * 1000 + grams
    }

    /** Text to put in the box: "62.5", "60" or "٦٢٫٥". */
    fun text(grams: Int, languageTag: String): String {
        if (grams < 0) return ""
        val kg = DayloFormat.plainNumber((grams / 1000).toLong(), languageTag)
        val fraction = (grams % 1000).toString().padStart(3, '0').trimEnd('0')
        if (fraction.isEmpty()) return kg
        val arabic = languageTag.substringBefore('-').substringBefore('_').lowercase() == "ar"
        return kg + (if (arabic) "٫" else ".") + fraction.map { DayloFormat.plainNumber(it.digitToInt().toLong(), languageTag) }.joinToString("")
    }
}
