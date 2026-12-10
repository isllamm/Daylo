package app.daylo.shared.navigation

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
        navigator.selectTab(Tab.Health)
        navigator.navigate(AppKey.Gallery)

        assertTrue(navigator.goBack())
        assertEquals(listOf(AppKey.TodayRoot, AppKey.HealthRoot), navigator.backStack)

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
        navigator.selectTab(Tab.Library)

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
        val keys = listOf(AppKey.MedicineDetail(12), AppKey.MedicineEdit(null), AppKey.MedicineEdit(7), AppKey.WaterSettings, AppKey.Gallery)
        keys.forEach { assertEquals(it, AppKey.fromId(it.id)) }
        assertEquals(null, AppKey.fromId("medicine/abc"))
        assertEquals(null, AppKey.fromId("nothing"))
    }

    @Test
    fun openInTabStartsTheTabFreshAndOpensTheScreen() {
        val navigator = AppNavigator()
        navigator.selectTab(Tab.Health)
        navigator.navigate(AppKey.MedicineDetail(1))
        navigator.selectTab(Tab.Today)

        navigator.openInTab(Tab.Health, AppKey.MedicineEdit(null))
        assertEquals(Tab.Health, navigator.currentTab)
        assertEquals(listOf(AppKey.HealthRoot, AppKey.MedicineEdit(null)), navigator.stackOf(Tab.Health))

        assertTrue(navigator.goBack())
        assertEquals(listOf<AppKey>(AppKey.HealthRoot), navigator.stackOf(Tab.Health))
    }
}
