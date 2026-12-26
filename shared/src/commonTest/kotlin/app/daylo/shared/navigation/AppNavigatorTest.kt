package app.daylo.shared.navigation

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigatorTest {
    @Test
    fun startsOnToday() {
        val navigator = AppNavigator()
        assertEquals(Tab.Today, navigator.currentTab)
        assertEquals(listOf<AppKey>(AppKey.TodayRoot), navigator.backStack)
        assertEquals(listOf(Tab.Today, Tab.Prayer, Tab.Money, Tab.Life), Tab.entries)
    }

    @Test
    fun eachTabKeepsItsOwnStack() {
        val navigator = AppNavigator()
        navigator.navigate(AppKey.Settings)
        navigator.selectTab(Tab.Money)
        assertEquals(listOf(AppKey.TodayRoot, AppKey.Settings, AppKey.MoneyRoot), navigator.backStack)

        navigator.selectTab(Tab.Today)
        assertEquals(listOf<AppKey>(AppKey.TodayRoot, AppKey.Settings), navigator.backStack)
    }

    @Test
    fun backPopsTheTabThenGoesToTodayThenStops() {
        val navigator = AppNavigator()
        navigator.selectTab(Tab.Life)
        navigator.navigate(AppKey.Gallery)

        assertTrue(navigator.goBack())
        assertEquals(listOf(AppKey.TodayRoot, AppKey.LifeRoot), navigator.backStack)

        assertTrue(navigator.goBack())
        assertEquals(Tab.Today, navigator.currentTab)

        assertFalse(navigator.goBack())
    }

    @Test
    fun tappingTheCurrentTabGoesToItsFirstScreen() {
        val navigator = AppNavigator()
        navigator.navigate(AppKey.Settings)
        navigator.navigate(AppKey.Gallery)
        navigator.selectTab(Tab.Today)
        assertEquals(listOf<AppKey>(AppKey.TodayRoot), navigator.backStack)
    }

    @Test
    fun sameScreenTwiceInARowIsIgnored() {
        val navigator = AppNavigator()
        navigator.navigate(AppKey.Settings)
        navigator.navigate(AppKey.Settings)
        assertEquals(listOf<AppKey>(AppKey.TodayRoot, AppKey.Settings), navigator.backStack)
    }

    @Test
    fun savedStateComesBack() {
        val navigator = AppNavigator()
        navigator.navigate(AppKey.Settings)
        navigator.selectTab(Tab.Life)

        val restored = AppNavigator(
            initialTab = navigator.currentTab,
            initialStacks = Tab.entries.associateWith { navigator.stackOf(it) },
        )
        assertEquals(navigator.backStack, restored.backStack)
    }

    @Test
    fun brokenSavedStackFallsBackToTheRoot() {
        val navigator = AppNavigator(initialStacks = mapOf(Tab.Money to listOf(AppKey.Settings)))
        assertEquals(listOf<AppKey>(AppKey.MoneyRoot), navigator.stackOf(Tab.Money))
    }

    @Test
    fun screensWithAnIdSurviveTheTripThroughText() {
        val keys = listOf(
            AppKey.PrayerRoot, AppKey.PrayerSettings, AppKey.LifeRoot,
            AppKey.LifeMedicine, AppKey.LifeWater, AppKey.LifeWorkout,
            AppKey.LifeFocus, AppKey.LifeReading, AppKey.LifeNotes,
            AppKey.MedicineDetail(12), AppKey.MedicineEdit(null), AppKey.MedicineEdit(7), AppKey.WaterSettings, AppKey.AiSettings, AppKey.Gallery,
            AppKey.ExpenseEdit(null), AppKey.ExpenseEdit(3), AppKey.BillEdit(null), AppKey.BillEdit(4),
            AppKey.SavingsGoal(5), AppKey.SavingsGoalEdit(null), AppKey.SavingsGoalEdit(5), AppKey.Backup,
            AppKey.BookEdit(null), AppKey.BookEdit(3), AppKey.NoteEdit(null), AppKey.NoteEdit(null, startAsLink = true), AppKey.NoteEdit(8),
            AppKey.WorkoutLog(4), AppKey.WorkoutDetail(4), AppKey.ExerciseEdit(null), AppKey.ExerciseEdit(2),
            AppKey.Assistant(AssistantOrigin.Today), AppKey.Assistant(AssistantOrigin.Medicine),
        )
        keys.forEach { assertEquals(it, AppKey.fromId(it.id)) }
        assertEquals(AppKey.LifeRoot, AppKey.fromId("health"))
        assertEquals(AppKey.LifeRoot, AppKey.fromId("library"))
        assertEquals(null, AppKey.fromId("medicine/abc"))
        assertEquals(null, AppKey.fromId("savings-goal/new"))
        assertEquals(null, AppKey.fromId("nothing"))
    }

    @Test
    fun closeWhereDropsDeletedScreensButKeepsTheRoot() {
        val navigator = AppNavigator()
        navigator.selectTab(Tab.Money)
        navigator.navigate(AppKey.SavingsGoal(5))
        navigator.navigate(AppKey.SavingsGoalEdit(5))

        navigator.closeWhere { it == AppKey.SavingsGoal(5) || it == AppKey.SavingsGoalEdit(5) || it == AppKey.MoneyRoot }
        assertEquals(listOf<AppKey>(AppKey.MoneyRoot), navigator.stackOf(Tab.Money))
    }

    @Test
    fun pillarsSegmentsAndStacksSurviveTheSaver() {
        val navigator = AppNavigator(
            initialLifePillar = LifePillar.Mind,
            initialHealthSegment = HealthSegment.Water,
            initialMoneySegment = MoneySegment.Savings,
            initialLibrarySegment = LibrarySegment.Notes,
        )
        navigator.openInTab(Tab.Life, AppKey.NoteEdit(null, startAsLink = true))

        val saved = with(AppNavigator.Saver) { SaverScope { true }.save(navigator) }
        val restored = AppNavigator.Saver.restore(saved!!)!!

        assertEquals(Tab.Life, restored.currentTab)
        assertEquals(LifePillar.Mind, restored.lifePillar)
        assertEquals(listOf(AppKey.LifeRoot, AppKey.NoteEdit(null, startAsLink = true)), restored.stackOf(Tab.Life))
        assertEquals(HealthSegment.Water, restored.healthSegment)
        assertEquals(MoneySegment.Savings, restored.moneySegment)
        assertEquals(LibrarySegment.Notes, restored.librarySegment)
    }

    @Test
    fun openInTabStartsTheTabFreshAndOpensTheScreen() {
        val navigator = AppNavigator()
        navigator.selectTab(Tab.Life)
        navigator.navigate(AppKey.MedicineDetail(1))
        navigator.selectTab(Tab.Today)

        navigator.openInTab(Tab.Life, AppKey.MedicineEdit(null))
        assertEquals(Tab.Life, navigator.currentTab)
        assertEquals(listOf(AppKey.LifeRoot, AppKey.MedicineEdit(null)), navigator.stackOf(Tab.Life))

        assertTrue(navigator.goBack())
        assertEquals(listOf<AppKey>(AppKey.LifeRoot), navigator.stackOf(Tab.Life))
    }

    @Test
    fun openInTabLifeToolStacksAboveLifeRootAndBacksToHub() {
        val navigator = AppNavigator()
        navigator.openInTab(Tab.Life, AppKey.LifeWater)

        assertEquals(Tab.Life, navigator.currentTab)
        assertEquals(listOf(AppKey.LifeRoot, AppKey.LifeWater), navigator.stackOf(Tab.Life))

        assertTrue(navigator.goBack())
        assertEquals(listOf<AppKey>(AppKey.LifeRoot), navigator.stackOf(Tab.Life))
    }
}
