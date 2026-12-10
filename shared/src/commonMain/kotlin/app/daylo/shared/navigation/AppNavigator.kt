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
    data object HealthRoot : AppKey { override val id = "health" }
    data object MoneyRoot : AppKey { override val id = "money" }
    data object LibraryRoot : AppKey { override val id = "library" }
    data object Settings : AppKey { override val id = "settings" }
    data object Gallery : AppKey { override val id = "gallery" }
    data object WaterSettings : AppKey { override val id = "water-settings" }

    data class MedicineDetail(val medicineId: Long) : AppKey {
        override val id get() = "$MEDICINE$medicineId"
    }

    /** [medicineId] null adds a new medicine. */
    data class MedicineEdit(val medicineId: Long?) : AppKey {
        override val id get() = "$MEDICINE_EDIT${medicineId ?: NEW}"
    }

    companion object {
        private const val MEDICINE = "medicine/"
        private const val MEDICINE_EDIT = "medicine-edit/"
        private const val NEW = "new"
        private val fixed by lazy { listOf(TodayRoot, HealthRoot, MoneyRoot, LibraryRoot, Settings, Gallery, WaterSettings) }

        fun fromId(id: String): AppKey? = fixed.firstOrNull { it.id == id } ?: when {
            id.startsWith(MEDICINE) -> id.removePrefix(MEDICINE).toLongOrNull()?.let(::MedicineDetail)
            id.startsWith(MEDICINE_EDIT) -> id.removePrefix(MEDICINE_EDIT).let { rest ->
                if (rest == NEW) MedicineEdit(null) else rest.toLongOrNull()?.let(::MedicineEdit)
            }
            else -> null
        }
    }
}

/** The two parts of the Health tab. */
enum class HealthSegment { Medicine, Water }

enum class Tab(val root: AppKey) {
    Today(AppKey.TodayRoot),
    Health(AppKey.HealthRoot),
    Money(AppKey.MoneyRoot),
    Library(AppKey.LibraryRoot),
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
    initialHealthSegment: HealthSegment = HealthSegment.Medicine,
) {
    var currentTab: Tab by mutableStateOf(initialTab)
        private set

    var healthSegment: HealthSegment by mutableStateOf(initialHealthSegment)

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

    fun stackOf(tab: Tab): List<AppKey> = stacks.getValue(tab).toList()

    companion object {
        /** Keeps the tabs and stacks when Android recreates the screen (rotation, process death). */
        val Saver: Saver<AppNavigator, Any> = listSaver(
            save = { navigator ->
                listOf(navigator.currentTab.name) +
                    Tab.entries.map { tab -> navigator.stackOf(tab).joinToString(",") { it.id } } +
                    navigator.healthSegment.name
            },
            restore = { saved ->
                val tab = Tab.entries.firstOrNull { it.name == saved.first() } ?: Tab.Today
                val stacks = Tab.entries.mapIndexed { index, each ->
                    each to saved.getOrNull(index + 1).orEmpty().split(",").mapNotNull(AppKey::fromId)
                }.toMap()
                val segment = HealthSegment.entries.firstOrNull { it.name == saved.getOrNull(Tab.entries.size + 1) }
                AppNavigator(tab, stacks, segment ?: HealthSegment.Medicine)
            },
        )
    }
}
