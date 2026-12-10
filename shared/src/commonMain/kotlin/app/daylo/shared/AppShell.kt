package app.daylo.shared

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.GlassTabBar
import app.daylo.core.designsystem.component.GlassTabBarDefaults
import app.daylo.core.designsystem.component.GlassTabItem
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloGlassSource
import app.daylo.core.designsystem.component.rememberDayloGlassState
import app.daylo.core.designsystem.gallery.DayloGalleryScreen
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloToastHost
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.rememberDayloToastState
import app.daylo.feature.medicine.impl.presentation.MedicineDetailRoute
import app.daylo.feature.medicine.impl.presentation.MedicineEditRoute
import app.daylo.feature.water.impl.presentation.WaterSettingsRoute
import app.daylo.shared.health.HealthHub
import app.daylo.shared.navigation.HealthSegment
import app.daylo.feature.settings.SettingsRoute
import app.daylo.feature.settings.backup.BackupRoute
import app.daylo.feature.today.TodayRoute
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.Tab
import app.daylo.shared.placeholder.LibraryPlaceholder
import app.daylo.shared.money.MoneyHub
import app.daylo.shared.navigation.MoneySegment
import app.daylo.feature.bills.impl.presentation.BillEditRoute
import app.daylo.feature.expenses.impl.presentation.ExpenseEditRoute
import app.daylo.feature.savings.presentation.SavingsGoalEditRoute
import app.daylo.feature.savings.presentation.SavingsGoalRoute
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.tab_health
import app.daylo.shared.resources.tab_library
import app.daylo.shared.resources.tab_money
import app.daylo.shared.resources.tab_today
import org.jetbrains.compose.resources.stringResource

/** Tab roots swap with a fade, not a slide, so switching tabs feels calm. */
private val tabRootMetadata = NavDisplay.transitionSpec { fadeIn() togetherWith fadeOut() } +
    NavDisplay.popTransitionSpec { fadeIn() togetherWith fadeOut() }

@Composable
internal fun AppShell(
    navigator: AppNavigator,
    showDeveloperTools: Boolean,
) {
    val glass = rememberDayloGlassState()
    val toast = rememberDayloToastState()
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabBarInset = GlassTabBarDefaults.Height + GlassTabBarDefaults.Margin + navigationBar

    Box(Modifier.fillMaxSize().background(Daylo.colors.background)) {
        CompositionLocalProvider(LocalTabBarInset provides tabBarInset, LocalDayloToast provides toast) {
            NavDisplay(
                backStack = navigator.backStack,
                modifier = Modifier.fillMaxSize().dayloGlassSource(glass),
                onBack = { navigator.goBack() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<AppKey.TodayRoot>(metadata = tabRootMetadata) {
                        TodayRoute(
                            onOpenSettings = { navigator.navigate(AppKey.Settings) },
                            onOpenMedicine = {
                                navigator.healthSegment = HealthSegment.Medicine
                                navigator.openInTab(Tab.Health)
                            },
                            onAddMedicine = {
                                navigator.healthSegment = HealthSegment.Medicine
                                navigator.openInTab(Tab.Health, AppKey.MedicineEdit(null))
                            },
                            onOpenWater = {
                                navigator.healthSegment = HealthSegment.Water
                                navigator.openInTab(Tab.Health)
                            },
                            onOpenExpenses = {
                                navigator.moneySegment = MoneySegment.Expenses
                                navigator.openInTab(Tab.Money)
                            },
                            onOpenBills = {
                                navigator.moneySegment = MoneySegment.Bills
                                navigator.openInTab(Tab.Money)
                            },
                        )
                    }
                    entry<AppKey.HealthRoot>(metadata = tabRootMetadata) { HealthHub(navigator) }
                    entry<AppKey.MedicineDetail> { key ->
                        MedicineDetailRoute(
                            medicineId = key.medicineId,
                            onBack = { navigator.goBack() },
                            onEdit = { navigator.navigate(AppKey.MedicineEdit(it)) },
                        )
                    }
                    entry<AppKey.MedicineEdit> { key ->
                        MedicineEditRoute(medicineId = key.medicineId, onDone = { navigator.goBack() })
                    }
                    entry<AppKey.WaterSettings> { WaterSettingsRoute(onBack = { navigator.goBack() }) }
                    entry<AppKey.MoneyRoot>(metadata = tabRootMetadata) { MoneyHub(navigator) }
                    entry<AppKey.ExpenseEdit> { key ->
                        ExpenseEditRoute(expenseId = key.expenseId, onDone = { navigator.goBack() })
                    }
                    entry<AppKey.BillEdit> { key ->
                        BillEditRoute(billId = key.billId, onDone = { navigator.goBack() })
                    }
                    entry<AppKey.SavingsGoal> { key ->
                        SavingsGoalRoute(
                            goalId = key.goalId,
                            onBack = { navigator.goBack() },
                            onEdit = { navigator.navigate(AppKey.SavingsGoalEdit(key.goalId)) },
                        )
                    }
                    entry<AppKey.SavingsGoalEdit> { key ->
                        SavingsGoalEditRoute(
                            goalId = key.goalId,
                            onDone = { navigator.goBack() },
                            onDeleted = {
                                navigator.closeWhere { it == AppKey.SavingsGoal(key.goalId ?: -1) || it == key }
                            },
                        )
                    }
                    entry<AppKey.LibraryRoot>(metadata = tabRootMetadata) { LibraryPlaceholder() }
                    entry<AppKey.Settings> {
                        SettingsRoute(
                            onBack = { navigator.goBack() },
                            onOpenGallery = { navigator.navigate(AppKey.Gallery) },
                            onOpenBackup = { navigator.navigate(AppKey.Backup) },
                            showDeveloperTools = showDeveloperTools,
                        )
                    }
                    entry<AppKey.Gallery> { DayloGalleryScreen(onBack = { navigator.goBack() }) }
                    entry<AppKey.Backup> { BackupRoute(onBack = { navigator.goBack() }) }
                },
            )
        }

        DayloToastHost(
            state = toast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = tabBarInset + 12.dp),
        )

        GlassTabBar(
            items = Tab.entries.map { it.item() },
            selectedIndex = navigator.currentTab.ordinal,
            onSelect = { navigator.selectTab(Tab.entries[it]) },
            glass = glass,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = GlassTabBarDefaults.Margin)
                .padding(bottom = navigationBar + GlassTabBarDefaults.Margin),
        )
    }
}

@Composable
private fun Tab.item(): GlassTabItem = when (this) {
    Tab.Today -> GlassTabItem(stringResource(Res.string.tab_today), DayloIcons.Today, color = null)
    Tab.Health -> GlassTabItem(stringResource(Res.string.tab_health), DayloIcons.Health, DayloSection.Medicine.color)
    Tab.Money -> GlassTabItem(stringResource(Res.string.tab_money), DayloIcons.Money, DayloSection.Expenses.color)
    Tab.Library -> GlassTabItem(stringResource(Res.string.tab_library), DayloIcons.Library, DayloSection.Reading.color)
}
