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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloToastHost
import app.daylo.core.designsystem.component.GlassTabBar
import app.daylo.core.designsystem.component.GlassTabBarDefaults
import app.daylo.core.designsystem.component.GlassTabItem
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloGlassSource
import app.daylo.core.designsystem.component.rememberDayloGlassState
import app.daylo.core.designsystem.component.rememberDayloToastState
import app.daylo.core.designsystem.gallery.DayloGalleryScreen
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.presentation.AssistantRoute
import app.daylo.feature.bills.presentation.BillEditRoute
import app.daylo.feature.expenses.presentation.ExpenseEditRoute
import app.daylo.feature.medicine.presentation.MedicineDetailRoute
import app.daylo.feature.medicine.presentation.MedicineEditRoute
import app.daylo.feature.notes.presentation.NoteEditRoute
import app.daylo.feature.notes.presentation.ShareEffect
import app.daylo.feature.notes.presentation.ShareIntent
import app.daylo.feature.notes.presentation.ShareViewModel
import app.daylo.feature.prayer.presentation.PrayerRoute
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsRoute
import app.daylo.feature.reading.presentation.BookEditRoute
import app.daylo.feature.savings.presentation.SavingsGoalEditRoute
import app.daylo.feature.savings.presentation.SavingsGoalRoute
import app.daylo.feature.settings.presentation.SettingsRoute
import app.daylo.feature.settings.presentation.ai.AiSettingsRoute
import app.daylo.feature.settings.presentation.backup.BackupRoute
import app.daylo.feature.today.presentation.TodayRoute
import app.daylo.feature.water.presentation.WaterSettingsRoute
import app.daylo.feature.workout.presentation.ExerciseEditRoute
import app.daylo.feature.workout.presentation.WorkoutDetailRoute
import app.daylo.feature.workout.presentation.WorkoutLogRoute
import app.daylo.shared.alerts.DueDoseBannerHost
import app.daylo.shared.health.HealthHub
import app.daylo.shared.library.LibraryHub
import app.daylo.shared.money.MoneyHub
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.AssistantOrigin
import app.daylo.shared.navigation.HealthSegment
import app.daylo.shared.navigation.LibrarySegment
import app.daylo.shared.navigation.MoneySegment
import app.daylo.shared.navigation.Tab
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.alert_taken_toast
import app.daylo.shared.resources.share_known
import app.daylo.shared.resources.share_saved
import app.daylo.shared.resources.tab_health
import app.daylo.shared.resources.tab_library
import app.daylo.shared.resources.tab_money
import app.daylo.shared.resources.tab_prayer
import app.daylo.shared.resources.tab_today
import app.daylo.shared.share.SharedText
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Tab roots swap with a fade, not a slide, so switching tabs feels calm. */
private val tabRootMetadata = NavDisplay.transitionSpec { fadeIn() togetherWith fadeOut() } +
    NavDisplay.popTransitionSpec { fadeIn() togetherWith fadeOut() }

@Composable
internal fun AppShell(
    navigator: AppNavigator,
    showDeveloperTools: Boolean,
    shares: StateFlow<SharedText?>,
    onShareHandled: () -> Unit,
) {
    val glass = rememberDayloGlassState()
    val toast = rememberDayloToastState()
    ReceiveShares(navigator, shares, onShareHandled, onSaved = { isNew ->
        toast.show(getString(if (isNew) Res.string.share_saved else Res.string.share_known))
    })
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabBarInset = GlassTabBarDefaults.Height + GlassTabBarDefaults.Margin + navigationBar
    val isRootTab = navigator.backStack.lastOrNull() in setOf(
        AppKey.TodayRoot,
        AppKey.PrayerRoot,
        AppKey.HealthRoot,
        AppKey.MoneyRoot,
        AppKey.LibraryRoot,
    )

    Box(Modifier.fillMaxSize().background(Daylo.colors.background)) {
        CompositionLocalProvider(LocalTabBarInset provides tabBarInset, LocalDayloToast provides toast) {
            NavDisplay(
                backStack = navigator.backStack,
                // On tablets and in landscape the screens keep a readable width, centered.
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxSize()
                    .dayloGlassSource(glass),
                onBack = { navigator.goBack() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<AppKey.TodayRoot>(metadata = tabRootMetadata) {
                        TodayRoute(
                            onOpenAssistant = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Today)) },
                            onOpenSettings = { navigator.navigate(AppKey.Settings) },
                            onOpenPrayer = { navigator.openInTab(Tab.Prayer) },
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
                            onOpenReading = {
                                navigator.librarySegment = LibrarySegment.Reading
                                navigator.openInTab(Tab.Library)
                            },
                        )
                    }
                    entry<AppKey.PrayerRoot>(metadata = tabRootMetadata) {
                        PrayerRoute(onOpenSettings = { navigator.navigate(AppKey.PrayerSettings) })
                    }
                    entry<AppKey.PrayerSettings> {
                        PrayerSettingsRoute(onBack = { navigator.goBack() })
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
                    entry<AppKey.LibraryRoot>(metadata = tabRootMetadata) { LibraryHub(navigator) }
                    entry<AppKey.BookEdit> { key ->
                        BookEditRoute(bookId = key.bookId, onDone = { navigator.goBack() })
                    }
                    entry<AppKey.WorkoutLog> { key ->
                        WorkoutLogRoute(
                            workoutId = key.workoutId,
                            onNewExercise = { navigator.navigate(AppKey.ExerciseEdit(null)) },
                            onDone = { navigator.closeWhere { it == key } },
                        )
                    }
                    entry<AppKey.WorkoutDetail> { key ->
                        WorkoutDetailRoute(workoutId = key.workoutId, onDone = { navigator.closeWhere { it == key } })
                    }
                    entry<AppKey.ExerciseEdit> { key ->
                        ExerciseEditRoute(exerciseId = key.exerciseId, onDone = { navigator.goBack() })
                    }
                    entry<AppKey.NoteEdit> { key ->
                        NoteEditRoute(noteId = key.noteId, startAsLink = key.startAsLink, onDone = { navigator.goBack() })
                    }
                    entry<AppKey.Settings> {
                        SettingsRoute(
                            onBack = { navigator.goBack() },
                            onOpenGallery = { navigator.navigate(AppKey.Gallery) },
                            onOpenBackup = { navigator.navigate(AppKey.Backup) },
                            onOpenAiSettings = { navigator.navigate(AppKey.AiSettings) },
                            showDeveloperTools = showDeveloperTools,
                        )
                    }
                    entry<AppKey.AiSettings> { AiSettingsRoute(onBack = { navigator.goBack() }) }
                    entry<AppKey.Assistant> { key ->
                        AssistantRoute(
                            context = key.origin.toContext(),
                            onBack = { navigator.goBack() },
                            onOpenAiSettings = { navigator.navigate(AppKey.AiSettings) },
                            onEditMedicine = {
                                navigator.healthSegment = HealthSegment.Medicine
                                navigator.openInTab(Tab.Health, AppKey.MedicineEdit(null))
                            },
                            onEditExpense = {
                                navigator.moneySegment = MoneySegment.Expenses
                                navigator.openInTab(Tab.Money, AppKey.ExpenseEdit(null))
                            },
                        )
                    }
                    entry<AppKey.Gallery> { DayloGalleryScreen(onBack = { navigator.goBack() }) }
                    entry<AppKey.Backup> { BackupRoute(onBack = { navigator.goBack() }) }
                },
            )
        }

        DueDoseBannerHost(
            visible = isRootTab,
            onOpenMedicine = {
                navigator.healthSegment = HealthSegment.Medicine
                navigator.openInTab(Tab.Health)
            },
            onTakenToast = { name -> toast.show(getString(Res.string.alert_taken_toast, name)) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = TabBarMaxWidth)
                .padding(horizontal = GlassTabBarDefaults.Margin)
                .padding(bottom = tabBarInset + 8.dp),
        )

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
                .widthIn(max = TabBarMaxWidth)
                .padding(horizontal = GlassTabBarDefaults.Margin)
                .padding(bottom = navigationBar + GlassTabBarDefaults.Margin),
        )
    }
}

/** The widest the screens get: about a phone and a half, so lines and tiles stay easy to read. */
private val ContentMaxWidth = 720.dp

private val TabBarMaxWidth = 520.dp

/**
 * Text shared from another app is saved as a note or link, then opened so you can add tags.
 * Handled here, above the tabs, because it can arrive while any screen is open.
 */
@Composable
private fun ReceiveShares(
    navigator: AppNavigator,
    shares: StateFlow<SharedText?>,
    onShareHandled: () -> Unit,
    onSaved: suspend (isNew: Boolean) -> Unit,
    viewModel: ShareViewModel = koinViewModel(),
) {
    LaunchedEffect(shares) {
        shares.filterNotNull().collect { shared ->
            onShareHandled()
            viewModel.onIntent(ShareIntent.Receive(shared.text, shared.subject))
        }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ShareEffect.Saved -> {
                navigator.librarySegment = LibrarySegment.Notes
                navigator.openInTab(Tab.Library, AppKey.NoteEdit(effect.noteId))
                onSaved(effect.isNew)
            }
        }
    }
}

@Composable
private fun Tab.item(): GlassTabItem = when (this) {
    Tab.Today -> GlassTabItem(stringResource(Res.string.tab_today), DayloIcons.Today, color = null)
    Tab.Prayer -> GlassTabItem(stringResource(Res.string.tab_prayer), DayloIcons.Prayer, DayloSection.Prayer.color)
    Tab.Health -> GlassTabItem(stringResource(Res.string.tab_health), DayloIcons.Health, DayloSection.Medicine.color)
    Tab.Money -> GlassTabItem(stringResource(Res.string.tab_money), DayloIcons.Money, DayloSection.Expenses.color)
    Tab.Library -> GlassTabItem(stringResource(Res.string.tab_library), DayloIcons.Library, DayloSection.Reading.color)
}

private fun AssistantOrigin.toContext(): AssistantContext = when (this) {
    AssistantOrigin.Today -> AssistantContext.Today
    AssistantOrigin.Medicine -> AssistantContext.Medicine
    AssistantOrigin.Water -> AssistantContext.Water
    AssistantOrigin.Workout -> AssistantContext.Workout
    AssistantOrigin.Expenses -> AssistantContext.Expenses
    AssistantOrigin.Bills -> AssistantContext.Bills
    AssistantOrigin.Savings -> AssistantContext.Savings
    AssistantOrigin.Reading -> AssistantContext.Reading
    AssistantOrigin.Notes -> AssistantContext.Notes
}
