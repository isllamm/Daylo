package app.daylo.shared.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList

/** Every screen the app can show. [id] is used to save and restore the back stacks. */
sealed interface AppKey {
    val id: String

    data object TodayRoot : AppKey { override val id = "today" }
    data object PrayerRoot : AppKey { override val id = "prayer" }
    data object PrayerSettings : AppKey { override val id = "prayer-settings" }
    data object MoneyRoot : AppKey { override val id = "money" }
    data object LifeRoot : AppKey { override val id = "life" }
    data object LifeMedicine : AppKey { override val id = "life/medicine" }
    data object LifeWater : AppKey { override val id = "life/water" }
    data object LifeWorkout : AppKey { override val id = "life/workout" }
    data object LifeFocus : AppKey { override val id = "life/focus" }
    data object LifeReading : AppKey { override val id = "life/reading" }
    data object LifeNotes : AppKey { override val id = "life/notes" }
    data object Settings : AppKey { override val id = "settings" }
    data object AiSettings : AppKey { override val id = "ai-settings" }
    data object Gallery : AppKey { override val id = "gallery" }
    data object WaterSettings : AppKey { override val id = "water-settings" }
    data object Backup : AppKey { override val id = "backup" }

    data class Assistant(val origin: AssistantOrigin = AssistantOrigin.Today) : AppKey {
        override val id get() = "$ASSISTANT${origin.name.lowercase()}"
    }

    data class MedicineDetail(val medicineId: Long) : AppKey {
        override val id get() = "$MEDICINE$medicineId"
    }

    /** [medicineId] null adds a new medicine. */
    data class MedicineEdit(val medicineId: Long?) : AppKey {
        override val id get() = "$MEDICINE_EDIT${medicineId ?: NEW}"
    }

    /** [expenseId] null adds a new expense. */
    data class ExpenseEdit(val expenseId: Long?) : AppKey {
        override val id get() = "$EXPENSE_EDIT${expenseId ?: NEW}"
    }

    /** [billId] null adds a new bill. */
    data class BillEdit(val billId: Long?) : AppKey {
        override val id get() = "$BILL_EDIT${billId ?: NEW}"
    }

    data class SavingsGoal(val goalId: Long) : AppKey {
        override val id get() = "$SAVINGS_GOAL$goalId"
    }

    /** [goalId] null adds a new goal. */
    data class SavingsGoalEdit(val goalId: Long?) : AppKey {
        override val id get() = "$SAVINGS_GOAL_EDIT${goalId ?: NEW}"
    }

    /** [bookId] null adds a new book. */
    data class BookEdit(val bookId: Long?) : AppKey {
        override val id get() = "$BOOK_EDIT${bookId ?: NEW}"
    }

    /** [noteId] null writes a new note; [startAsLink] starts it as a link. */
    data class NoteEdit(val noteId: Long?, val startAsLink: Boolean = false) : AppKey {
        override val id get() = NOTE_EDIT + (noteId?.toString() ?: if (startAsLink) NEW_LINK else NEW)
    }

    /** Logging sets into an open workout. */
    data class WorkoutLog(val workoutId: Long) : AppKey {
        override val id get() = "$WORKOUT_LOG$workoutId"
    }

    /** A finished workout. */
    data class WorkoutDetail(val workoutId: Long) : AppKey {
        override val id get() = "$WORKOUT$workoutId"
    }

    /** [exerciseId] null adds a new exercise. */
    data class ExerciseEdit(val exerciseId: Long?) : AppKey {
        override val id get() = "$EXERCISE_EDIT${exerciseId ?: NEW}"
    }

    companion object {
        private const val MEDICINE = "medicine/"
        private const val MEDICINE_EDIT = "medicine-edit/"
        private const val EXPENSE_EDIT = "expense-edit/"
        private const val BILL_EDIT = "bill-edit/"
        private const val SAVINGS_GOAL = "savings-goal/"
        private const val SAVINGS_GOAL_EDIT = "savings-goal-edit/"
        private const val BOOK_EDIT = "book-edit/"
        private const val NOTE_EDIT = "note-edit/"
        private const val WORKOUT_LOG = "workout-log/"
        private const val WORKOUT = "workout/"
        private const val EXERCISE_EDIT = "exercise-edit/"
        private const val ASSISTANT = "assistant/"
        private const val NEW = "new"
        private const val NEW_LINK = "new-link"
        private const val LEGACY_HEALTH = "health"
        private const val LEGACY_LIBRARY = "library"
        private val fixed by lazy {
            listOf(
                TodayRoot, PrayerRoot, PrayerSettings, MoneyRoot, LifeRoot,
                LifeMedicine, LifeWater, LifeWorkout, LifeFocus, LifeReading, LifeNotes,
                Settings, AiSettings, Gallery, WaterSettings, Backup,
            )
        }

        fun fromId(id: String): AppKey? = when (id) {
            LEGACY_HEALTH, LEGACY_LIBRARY -> LifeRoot
            else -> fixed.firstOrNull { it.id == id } ?: when {
                id.startsWith(MEDICINE) -> id.removePrefix(MEDICINE).toLongOrNull()?.let(::MedicineDetail)
                id.startsWith(MEDICINE_EDIT) -> optionalId(id.removePrefix(MEDICINE_EDIT), ::MedicineEdit)
                id.startsWith(EXPENSE_EDIT) -> optionalId(id.removePrefix(EXPENSE_EDIT), ::ExpenseEdit)
                id.startsWith(BILL_EDIT) -> optionalId(id.removePrefix(BILL_EDIT), ::BillEdit)
                id.startsWith(SAVINGS_GOAL) -> id.removePrefix(SAVINGS_GOAL).toLongOrNull()?.let(::SavingsGoal)
                id.startsWith(SAVINGS_GOAL_EDIT) -> optionalId(id.removePrefix(SAVINGS_GOAL_EDIT), ::SavingsGoalEdit)
                id.startsWith(BOOK_EDIT) -> optionalId(id.removePrefix(BOOK_EDIT), ::BookEdit)
                id == NOTE_EDIT + NEW_LINK -> NoteEdit(null, startAsLink = true)
                id.startsWith(NOTE_EDIT) -> optionalId(id.removePrefix(NOTE_EDIT)) { NoteEdit(it) }
                id.startsWith(WORKOUT_LOG) -> id.removePrefix(WORKOUT_LOG).toLongOrNull()?.let(::WorkoutLog)
                id.startsWith(WORKOUT) -> id.removePrefix(WORKOUT).toLongOrNull()?.let(::WorkoutDetail)
                id.startsWith(EXERCISE_EDIT) -> optionalId(id.removePrefix(EXERCISE_EDIT), ::ExerciseEdit)
                id.startsWith(ASSISTANT) -> AssistantOrigin.entries.firstOrNull {
                    it.name.equals(id.removePrefix(ASSISTANT), ignoreCase = true)
                }?.let(::Assistant)
                else -> null
            }
        }

        /** "new" means null; anything else must be a number. */
        private fun optionalId(rest: String, make: (Long?) -> AppKey): AppKey? =
            if (rest == NEW) make(null) else rest.toLongOrNull()?.let(make)
    }
}

/** The tab/segment context from which the Assistant was opened. */
enum class AssistantOrigin {
    Today,
    Medicine,
    Water,
    Workout,
    Expenses,
    Bills,
    Savings,
    Reading,
    Notes,
}

/** The two pillars inside the unified Life tab. */
enum class LifePillar { Body, Mind }

/** The three parts of the Body pillar. */
enum class HealthSegment { Medicine, Water, Workout }

/** The three parts of the Wealth (Money) tab. */
enum class MoneySegment { Expenses, Bills, Savings }

/** The three parts of the Mind pillar. */
enum class LibrarySegment { Focus, Reading, Notes }

enum class Tab(val root: AppKey) {
    Today(AppKey.TodayRoot),
    Prayer(AppKey.PrayerRoot),
    Money(AppKey.MoneyRoot),
    Life(AppKey.LifeRoot),
}

/**
 * One back stack per tab. Switching tabs keeps each tab where you left it.
 * The list shown on screen is Today's stack, then the current tab's stack on top,
 * so Back walks out of a tab and then lands on Today, and Back on Today closes the app.
 */
@Stable
class AppNavigator(
    initialTab: Tab = Tab.Today,
    initialStacks: Map<Tab, List<AppKey>> = emptyMap(),
    initialLifePillar: LifePillar = LifePillar.Body,
    initialHealthSegment: HealthSegment = HealthSegment.Medicine,
    initialMoneySegment: MoneySegment = MoneySegment.Expenses,
    initialLibrarySegment: LibrarySegment = LibrarySegment.Reading,
) {
    var currentTab: Tab by mutableStateOf(initialTab)
        private set

    var lifePillar: LifePillar by mutableStateOf(initialLifePillar)

    var healthSegment: HealthSegment by mutableStateOf(initialHealthSegment)

    var moneySegment: MoneySegment by mutableStateOf(initialMoneySegment)

    var librarySegment: LibrarySegment by mutableStateOf(initialLibrarySegment)

    private val stacks: Map<Tab, SnapshotStateList<AppKey>> = Tab.entries.associateWith { tab ->
        val saved = initialStacks[tab]?.takeIf { it.firstOrNull() == tab.root }
        mutableStateListOf<AppKey>().apply { addAll(saved ?: listOf(tab.root)) }
    }

    val backStack: List<AppKey> by derivedStateOf {
        buildList {
            addAll(stacks.getValue(Tab.Today))
            if (currentTab != Tab.Today) addAll(stacks.getValue(currentTab))
        }
    }

    /** Tapping the tab you are on takes you back to its first screen. */
    fun selectTab(tab: Tab) {
        if (tab == currentTab) {
            val stack = stacks.getValue(tab)
            if (stack.size > 1) stack.removeRange(1, stack.size)
        } else {
            currentTab = tab
        }
    }

    fun navigate(key: AppKey) {
        val stack = stacks.getValue(currentTab)
        if (stack.last() != key) stack.add(key)
    }

    /** Jumps to [tab] at its first screen, then opens [key] on top (for example Today's "Add medicine"). */
    fun openInTab(tab: Tab, key: AppKey? = null) {
        currentTab = tab
        val stack = stacks.getValue(tab)
        if (stack.size > 1) stack.removeRange(1, stack.size)
        if (key != null && key != tab.root) stack.add(key)
    }

    /** Returns false when there is nowhere to go back to (the app should close). */
    fun goBack(): Boolean {
        val stack = stacks.getValue(currentTab)
        return when {
            stack.size > 1 -> {
                stack.removeAt(stack.lastIndex)
                true
            }
            currentTab != Tab.Today -> {
                currentTab = Tab.Today
                true
            }
            else -> false
        }
    }

    /**
     * Closes every screen in the current tab that [shouldClose] picks, keeping the tab's first screen.
     * Used after a delete, so Back never lands on something that is gone.
     */
    fun closeWhere(shouldClose: (AppKey) -> Boolean) {
        val stack = stacks.getValue(currentTab)
        val keep = listOf(stack.first()) + stack.drop(1).filterNot(shouldClose)
        if (keep.size != stack.size) {
            stack.clear()
            stack.addAll(keep)
        }
    }

    fun stackOf(tab: Tab): List<AppKey> = stacks.getValue(tab).toList()

    companion object {
        /** Keeps the tabs and stacks when Android recreates the screen (rotation, process death). */
        val Saver: Saver<AppNavigator, Any> = listSaver(
            save = { navigator ->
                listOf(navigator.currentTab.name) +
                    Tab.entries.map { tab -> navigator.stackOf(tab).joinToString(",") { it.id } } +
                    navigator.lifePillar.name +
                    navigator.healthSegment.name +
                    navigator.moneySegment.name +
                    navigator.librarySegment.name
            },
            restore = { saved ->
                val rawTab = saved.firstOrNull()
                val tab = when (rawTab) {
                    "Health", "Library" -> Tab.Life
                    else -> Tab.entries.firstOrNull { it.name == rawTab } ?: Tab.Today
                }
                val base = Tab.entries.size
                val stacks = Tab.entries.mapIndexed { index, each ->
                    each to saved.getOrNull(index + 1).orEmpty().split(",").mapNotNull(AppKey::fromId)
                }.toMap()
                val pillar = LifePillar.entries.firstOrNull { it.name == saved.getOrNull(base + 1) }
                    ?: if (rawTab == "Library") LifePillar.Mind else LifePillar.Body
                val health = HealthSegment.entries.firstOrNull { it.name == saved.getOrNull(base + 2) }
                val money = MoneySegment.entries.firstOrNull { it.name == saved.getOrNull(base + 3) }
                val library = LibrarySegment.entries.firstOrNull { it.name == saved.getOrNull(base + 4) }
                AppNavigator(
                    initialTab = tab,
                    initialStacks = stacks,
                    initialLifePillar = pillar,
                    initialHealthSegment = health ?: HealthSegment.Medicine,
                    initialMoneySegment = money ?: MoneySegment.Expenses,
                    initialLibrarySegment = library ?: LibrarySegment.Reading,
                )
            },
        )
    }
}
