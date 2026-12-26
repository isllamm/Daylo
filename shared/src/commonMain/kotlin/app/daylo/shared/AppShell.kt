package app.daylo.shared

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.daylo.core.common.AppClock
import app.daylo.core.common.Money
import app.daylo.core.common.localNow
import app.daylo.core.common.today
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloGlassState
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSkyBackdrop
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloToastHost
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.GlassTabBar
import app.daylo.core.designsystem.component.GlassTabBarDefaults
import app.daylo.core.designsystem.component.GlassTabItem
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.SkyPeriod
import app.daylo.core.designsystem.component.dayloGlassSource
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloLiquidGlass
import app.daylo.core.designsystem.component.rememberDayloGlassState
import app.daylo.core.designsystem.component.rememberDayloToastState
import app.daylo.core.designsystem.gallery.DayloGalleryScreen
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.moneyTextShort
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.presentation.AssistantRoute
import app.daylo.feature.bills.presentation.BillEditRoute
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.presentation.ExpenseEditRoute
import app.daylo.feature.medicine.presentation.MedicineDetailRoute
import app.daylo.feature.medicine.presentation.MedicineEditRoute
import app.daylo.feature.medicine.presentation.MedicineRoute
import app.daylo.feature.notes.api.NoteQuickDraft
import app.daylo.feature.notes.api.NotesAssistantApi
import app.daylo.feature.notes.presentation.NoteEditRoute
import app.daylo.feature.notes.presentation.NotesRoute
import app.daylo.feature.notes.presentation.ShareEffect
import app.daylo.feature.notes.presentation.ShareIntent
import app.daylo.feature.notes.presentation.ShareViewModel
import app.daylo.feature.prayer.presentation.PrayerRoute
import app.daylo.feature.prayer.presentation.settings.PrayerSettingsRoute
import app.daylo.feature.reading.presentation.BookEditRoute
import app.daylo.feature.reading.presentation.ReadingRoute
import app.daylo.feature.rituals.api.RitualsToday
import app.daylo.feature.rituals.domain.model.CaptureDraft
import app.daylo.feature.rituals.domain.rules.QuickCaptureParser
import app.daylo.feature.rituals.presentation.RitualsRoute
import app.daylo.feature.savings.presentation.SavingsGoalEditRoute
import app.daylo.feature.savings.presentation.SavingsGoalRoute
import app.daylo.feature.settings.presentation.SettingsRoute
import app.daylo.feature.settings.presentation.ai.AiSettingsRoute
import app.daylo.feature.settings.presentation.backup.BackupRoute
import app.daylo.feature.today.presentation.TodayRoute
import app.daylo.feature.water.api.WaterToday
import app.daylo.feature.water.presentation.WaterRoute
import app.daylo.feature.water.presentation.WaterSettingsRoute
import app.daylo.feature.workout.presentation.ExerciseEditRoute
import app.daylo.feature.workout.presentation.WorkoutDetailRoute
import app.daylo.feature.workout.presentation.WorkoutLogRoute
import app.daylo.feature.workout.presentation.WorkoutRoute
import app.daylo.shared.alerts.DueDoseBannerHost
import app.daylo.shared.life.LifeFeatureHeader
import app.daylo.shared.life.LifeHub
import app.daylo.shared.money.MoneyHub
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.AssistantOrigin
import app.daylo.shared.navigation.HealthSegment
import app.daylo.shared.navigation.LibrarySegment
import app.daylo.shared.navigation.LifePillar
import app.daylo.shared.navigation.MoneySegment
import app.daylo.shared.navigation.Tab
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.alert_dismiss
import app.daylo.shared.resources.alert_taken_toast
import app.daylo.shared.resources.health_medicine
import app.daylo.shared.resources.health_water
import app.daylo.shared.resources.health_workout
import app.daylo.shared.resources.library_reading
import app.daylo.shared.resources.life_tool_focus
import app.daylo.shared.resources.life_tool_notes
import app.daylo.shared.resources.quick_add_ai
import app.daylo.shared.resources.quick_add_bill
import app.daylo.shared.resources.quick_add_expense
import app.daylo.shared.resources.quick_add_link
import app.daylo.shared.resources.quick_add_medicine
import app.daylo.shared.resources.quick_add_note
import app.daylo.shared.resources.quick_add_open
import app.daylo.shared.resources.quick_add_title
import app.daylo.shared.resources.quick_capture_hint
import app.daylo.shared.resources.quick_capture_save
import app.daylo.shared.resources.quick_capture_saved
import app.daylo.shared.resources.quick_draft_expense
import app.daylo.shared.resources.quick_draft_note
import app.daylo.shared.resources.quick_draft_task
import app.daylo.shared.resources.quick_draft_water
import app.daylo.shared.resources.quick_preset_coffee
import app.daylo.shared.resources.quick_preset_coffee_note
import app.daylo.shared.resources.quick_preset_fuel
import app.daylo.shared.resources.quick_preset_fuel_note
import app.daylo.shared.resources.quick_preset_water
import app.daylo.shared.resources.share_bank_captured
import app.daylo.shared.resources.share_known
import app.daylo.shared.resources.share_saved
import app.daylo.shared.resources.tab_deen
import app.daylo.shared.resources.tab_life
import app.daylo.shared.resources.tab_now
import app.daylo.shared.resources.tab_wealth
import app.daylo.shared.share.SharedText
import app.daylo.shared.widget.WidgetLaunchTarget
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Tab roots swap with a calm crossfade, not a slide. */
private val tabRootMetadata = NavDisplay.transitionSpec { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) } +
    NavDisplay.popTransitionSpec { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) }

@Composable
internal fun AppShell(
    navigator: AppNavigator,
    showDeveloperTools: Boolean,
    shares: StateFlow<SharedText?>,
    onShareHandled: () -> Unit,
    widgetTarget: StateFlow<WidgetLaunchTarget?>,
    onWidgetTargetHandled: () -> Unit,
) {
    val clock: AppClock = koinInject()
    val glass = rememberDayloGlassState()
    val toast = rememberDayloToastState()
    var showQuickAdd by remember { mutableStateOf(false) }

    LaunchedEffect(widgetTarget) {
        widgetTarget.filterNotNull().collect { target ->
            onWidgetTargetHandled()
            showQuickAdd = false
            when (target) {
                WidgetLaunchTarget.Today -> navigator.openInTab(Tab.Today)
                WidgetLaunchTarget.Prayer -> navigator.openInTab(Tab.Prayer)
                WidgetLaunchTarget.Water -> {
                    navigator.lifePillar = LifePillar.Body
                    navigator.healthSegment = HealthSegment.Water
                    navigator.openInTab(Tab.Life, AppKey.LifeWater)
                }
                WidgetLaunchTarget.Medicine -> {
                    navigator.lifePillar = LifePillar.Body
                    navigator.healthSegment = HealthSegment.Medicine
                    navigator.openInTab(Tab.Life, AppKey.LifeMedicine)
                }
                WidgetLaunchTarget.Money -> navigator.openInTab(Tab.Money)
                WidgetLaunchTarget.AddExpense -> {
                    navigator.moneySegment = MoneySegment.Expenses
                    navigator.openInTab(Tab.Money, AppKey.ExpenseEdit(null))
                }
                WidgetLaunchTarget.Tasks -> {
                    navigator.lifePillar = LifePillar.Mind
                    navigator.librarySegment = LibrarySegment.Focus
                    navigator.openInTab(Tab.Life, AppKey.LifeFocus)
                }
            }
        }
    }

    ReceiveShares(
        navigator = navigator,
        shares = shares,
        onShareHandled = onShareHandled,
        onSaved = { isNew ->
            toast.show(getString(if (isNew) Res.string.share_saved else Res.string.share_known))
        },
        onBankCaptured = {
            toast.show(getString(Res.string.share_bank_captured))
        },
    )
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabBarInset = GlassTabBarDefaults.Height + GlassTabBarDefaults.Margin + navigationBar
    val isRootTab = navigator.backStack.lastOrNull() in setOf(
        AppKey.TodayRoot,
        AppKey.PrayerRoot,
        AppKey.MoneyRoot,
        AppKey.LifeRoot,
    )
    val contentBottomInset = if (isRootTab) tabBarInset else navigationBar
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dir = if (isRtl) -1 else 1
    val skyPeriod = remember(clock, navigator.currentTab) { SkyPeriod.fromHour(clock.localNow().hour) }

    Box(Modifier.fillMaxSize()) {
        // Glint Liquid Glass rule: behindGlass MUST be placed BEFORE .background(...) on the scrolling source.
        Box(
            Modifier
                .fillMaxSize()
                .dayloGlassSource(glass)
                .background(Daylo.colors.background),
        ) {
            DayloSkyBackdrop(
                period = skyPeriod,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            CompositionLocalProvider(LocalTabBarInset provides contentBottomInset, LocalDayloToast provides toast) {
                NavDisplay(
                    backStack = navigator.backStack,
                    // On tablets and in landscape the screens keep a readable width, centered.
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxSize(),
                    onBack = {
                        if (showQuickAdd) showQuickAdd = false else navigator.goBack()
                    },
                    transitionSpec = {
                        (slideInHorizontally(tween(260)) { dir * it / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(260)) { -dir * it / 8 } + fadeOut(tween(180)))
                    },
                    popTransitionSpec = {
                        (slideInHorizontally(tween(240)) { -dir * it / 6 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(240)) { dir * it / 4 } + fadeOut(tween(180)))
                    },
                    predictivePopTransitionSpec = {
                        (slideInHorizontally(tween(240)) { -dir * it / 6 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(240)) { dir * it / 4 } + fadeOut(tween(180)))
                    },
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
                                    navigator.lifePillar = LifePillar.Body
                                    navigator.healthSegment = HealthSegment.Medicine
                                    navigator.openInTab(Tab.Life, AppKey.LifeMedicine)
                                },
                                onAddMedicine = {
                                    navigator.lifePillar = LifePillar.Body
                                    navigator.healthSegment = HealthSegment.Medicine
                                    navigator.openInTab(Tab.Life, AppKey.MedicineEdit(null))
                                },
                                onOpenWater = {
                                    navigator.lifePillar = LifePillar.Body
                                    navigator.healthSegment = HealthSegment.Water
                                    navigator.openInTab(Tab.Life, AppKey.LifeWater)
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
                                    navigator.lifePillar = LifePillar.Mind
                                    navigator.librarySegment = LibrarySegment.Reading
                                    navigator.openInTab(Tab.Life, AppKey.LifeReading)
                                },
                            )
                        }
                        entry<AppKey.PrayerRoot>(metadata = tabRootMetadata) {
                            PrayerRoute(onOpenSettings = { navigator.navigate(AppKey.PrayerSettings) })
                        }
                        entry<AppKey.PrayerSettings> {
                            PrayerSettingsRoute(onBack = { navigator.goBack() })
                        }
                        entry<AppKey.MoneyRoot>(metadata = tabRootMetadata) { MoneyHub(navigator) }
                        entry<AppKey.LifeRoot>(metadata = tabRootMetadata) { LifeHub(navigator) }
                        entry<AppKey.LifeMedicine> {
                            MedicineRoute(
                                header = {
                                    LifeFeatureHeader(
                                        title = stringResource(Res.string.health_medicine),
                                        onBack = { navigator.goBack() },
                                        onOpenAssistant = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Medicine)) },
                                    )
                                },
                                onOpenMedicine = { navigator.navigate(AppKey.MedicineDetail(it)) },
                                onAddMedicine = { navigator.navigate(AppKey.MedicineEdit(null)) },
                            )
                        }
                        entry<AppKey.LifeWater> {
                            WaterRoute(
                                header = {
                                    LifeFeatureHeader(
                                        title = stringResource(Res.string.health_water),
                                        onBack = { navigator.goBack() },
                                        onOpenAssistant = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Water)) },
                                    )
                                },
                                onOpenSettings = { navigator.navigate(AppKey.WaterSettings) },
                            )
                        }
                        entry<AppKey.LifeWorkout> {
                            WorkoutRoute(
                                header = {
                                    LifeFeatureHeader(
                                        title = stringResource(Res.string.health_workout),
                                        onBack = { navigator.goBack() },
                                        onOpenAssistant = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Workout)) },
                                    )
                                },
                                onOpenLog = { navigator.navigate(AppKey.WorkoutLog(it)) },
                                onOpenHistory = { navigator.navigate(AppKey.WorkoutDetail(it)) },
                                onAddExercise = { navigator.navigate(AppKey.ExerciseEdit(null)) },
                                onOpenExercise = { navigator.navigate(AppKey.ExerciseEdit(it)) },
                            )
                        }
                        entry<AppKey.LifeFocus> {
                            RitualsRoute(
                                header = {
                                    LifeFeatureHeader(
                                        title = stringResource(Res.string.life_tool_focus),
                                        onBack = { navigator.goBack() },
                                        onOpenAssistant = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Today)) },
                                    )
                                },
                            )
                        }
                        entry<AppKey.LifeReading> {
                            ReadingRoute(
                                header = {
                                    LifeFeatureHeader(
                                        title = stringResource(Res.string.library_reading),
                                        onBack = { navigator.goBack() },
                                        onOpenAssistant = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Reading)) },
                                    )
                                },
                                onAddBook = { navigator.navigate(AppKey.BookEdit(null)) },
                                onOpenBook = { navigator.navigate(AppKey.BookEdit(it)) },
                            )
                        }
                        entry<AppKey.LifeNotes> {
                            NotesRoute(
                                header = {
                                    LifeFeatureHeader(
                                        title = stringResource(Res.string.life_tool_notes),
                                        onBack = { navigator.goBack() },
                                        onOpenAssistant = { navigator.navigate(AppKey.Assistant(AssistantOrigin.Notes)) },
                                    )
                                },
                                onAdd = { link -> navigator.navigate(AppKey.NoteEdit(null, startAsLink = link)) },
                                onOpenNote = { navigator.navigate(AppKey.NoteEdit(it)) },
                            )
                        }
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
                                    navigator.lifePillar = LifePillar.Body
                                    navigator.healthSegment = HealthSegment.Medicine
                                    navigator.openInTab(Tab.Life, AppKey.MedicineEdit(null))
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
        }

        DueDoseBannerHost(
            visible = isRootTab && !showQuickAdd,
            glass = glass,
            onOpenMedicine = {
                navigator.lifePillar = LifePillar.Body
                navigator.healthSegment = HealthSegment.Medicine
                navigator.openInTab(Tab.Life, AppKey.LifeMedicine)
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
                .padding(bottom = contentBottomInset + 12.dp),
        )

        AnimatedVisibility(
            visible = isRootTab && !showQuickAdd,
            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = TabBarMaxWidth)
                .padding(horizontal = GlassTabBarDefaults.Margin)
                .padding(bottom = navigationBar + GlassTabBarDefaults.Margin),
        ) {
            GlassTabBar(
                items = Tab.entries.map { it.item() },
                selectedIndex = navigator.currentTab.ordinal,
                onSelect = { navigator.selectTab(Tab.entries[it]) },
                glass = glass,
                onQuickAdd = { showQuickAdd = true },
                quickAddContentDescription = stringResource(Res.string.quick_add_open),
            )
        }

        QuickAddOverlay(
            visible = showQuickAdd,
            glass = glass,
            bottomInset = navigationBar + 16.dp,
            onDismiss = { showQuickAdd = false },
            onAddExpense = {
                showQuickAdd = false
                navigator.moneySegment = MoneySegment.Expenses
                navigator.openInTab(Tab.Money, AppKey.ExpenseEdit(null))
            },
            onAddBill = {
                showQuickAdd = false
                navigator.moneySegment = MoneySegment.Bills
                navigator.openInTab(Tab.Money, AppKey.BillEdit(null))
            },
            onAddMedicine = {
                showQuickAdd = false
                navigator.lifePillar = LifePillar.Body
                navigator.healthSegment = HealthSegment.Medicine
                navigator.openInTab(Tab.Life, AppKey.MedicineEdit(null))
            },
            onAddNote = {
                showQuickAdd = false
                navigator.lifePillar = LifePillar.Mind
                navigator.librarySegment = LibrarySegment.Notes
                navigator.openInTab(Tab.Life, AppKey.NoteEdit(null, startAsLink = false))
            },
            onAddLink = {
                showQuickAdd = false
                navigator.lifePillar = LifePillar.Mind
                navigator.librarySegment = LibrarySegment.Notes
                navigator.openInTab(Tab.Life, AppKey.NoteEdit(null, startAsLink = true))
            },
            onAskAi = {
                showQuickAdd = false
                navigator.navigate(AppKey.Assistant(AssistantOrigin.Today))
            },
        )
    }
}

@Composable
private fun QuickAddOverlay(
    visible: Boolean,
    glass: DayloGlassState,
    bottomInset: androidx.compose.ui.unit.Dp,
    onDismiss: () -> Unit,
    onAddExpense: () -> Unit,
    onAddBill: () -> Unit,
    onAddMedicine: () -> Unit,
    onAddNote: () -> Unit,
    onAddLink: () -> Unit,
    onAskAi: () -> Unit,
) {
    val clock: AppClock = koinInject()
    val waterToday: WaterToday = koinInject()
    val expensesToday: ExpensesToday = koinInject()
    val ritualsToday: RitualsToday = koinInject()
    val notesApi: NotesAssistantApi = koinInject()
    val scope = rememberCoroutineScope()
    val numbers = LocalDayloNumbers.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (Daylo.colors.isDark) 0.56f else 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        val captureField = rememberTextFieldState()
        val parsedDrafts = remember(captureField.text.toString()) {
            QuickCaptureParser.parse(captureField.text.toString())
        }
        val coffeeNote = stringResource(Res.string.quick_preset_coffee_note)
        val fuelNote = stringResource(Res.string.quick_preset_fuel_note)
        val toast = LocalDayloToast.current

        suspend fun commitDrafts(drafts: List<CaptureDraft>) {
            val today = clock.today()
            drafts.forEach { draft ->
                when (draft) {
                    is CaptureDraft.Expense -> expensesToday.addQuickExpense(draft.amount, draft.note, today)
                    is CaptureDraft.Water -> waterToday.add(draft.amountMl)
                    is CaptureDraft.Task -> ritualsToday.addTask(draft.title, today, draft.anchorPrayer)
                    is CaptureDraft.Note -> notesApi.createNote(
                        NoteQuickDraft(isLink = false, title = "", body = draft.text, url = "", tags = emptyList()),
                    )
                }
            }
            captureField.setTextAndPlaceCursorAtEnd("")
            onDismiss()
            toast.show(getString(Res.string.quick_capture_saved, numbers(drafts.size.toLong())))
        }

        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomInset),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val sheetTint = Daylo.colors.surface.copy(alpha = if (Daylo.colors.isDark) 0.72f else 0.84f)
            Column(
                modifier = Modifier
                    .widthIn(max = TabBarMaxWidth)
                    .fillMaxWidth()
                    .dayloGlowBorder(
                        shape = DayloShapes.card,
                        colors = listOf(Daylo.colors.sage, Daylo.colors.cobalt, Daylo.colors.iris),
                        enabled = parsedDrafts.isNotEmpty(),
                    )
                    .dayloLiquidGlass(glass, DayloShapes.card, tint = sheetTint)
                    .border(1.dp, Daylo.colors.line, DayloShapes.card)
                    .clip(DayloShapes.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(DayloShapes.pill)
                            .background(Daylo.colors.line),
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DayloText(stringResource(Res.string.quick_add_title), style = Daylo.type.heading)
                        DayloIconButton(
                            icon = DayloIcons.Close,
                            contentDescription = stringResource(Res.string.alert_dismiss),
                            onClick = onDismiss,
                            color = Daylo.colors.surfaceAlt,
                        )
                    }
                    DayloTextField(
                        state = captureField,
                        placeholder = stringResource(Res.string.quick_capture_hint),
                    )
                    if (parsedDrafts.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            parsedDrafts.forEach { draft ->
                                val (text, color) = when (draft) {
                                    is CaptureDraft.Expense -> stringResource(Res.string.quick_draft_expense, moneyTextShort(draft.amount), draft.note) to Daylo.colors.amber
                                    is CaptureDraft.Water -> stringResource(Res.string.quick_draft_water, numbers(draft.amountMl.toLong())) to Daylo.colors.cobalt
                                    is CaptureDraft.Task -> stringResource(Res.string.quick_draft_task, draft.title) to Daylo.colors.iris
                                    is CaptureDraft.Note -> stringResource(Res.string.quick_draft_note, draft.text) to Daylo.colors.sage
                                }
                                DayloChip(text = text, color = color)
                            }
                        }
                        DayloPillButton(
                            text = stringResource(Res.string.quick_capture_save, numbers(parsedDrafts.size.toLong())),
                            onClick = { scope.launch { commitDrafts(parsedDrafts) } },
                            color = Daylo.colors.sage,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAddAction(stringResource(Res.string.quick_preset_water), DayloIcons.Drop, Daylo.colors.cobalt) {
                            scope.launch { commitDrafts(listOf(CaptureDraft.Water(250))) }
                        }
                        QuickAddAction(stringResource(Res.string.quick_preset_coffee), DayloIcons.Money, Daylo.colors.amber) {
                            scope.launch { commitDrafts(listOf(CaptureDraft.Expense(Money.pounds(85), coffeeNote))) }
                        }
                        QuickAddAction(stringResource(Res.string.quick_preset_fuel), DayloIcons.Money, Daylo.colors.amber) {
                            scope.launch { commitDrafts(listOf(CaptureDraft.Expense(Money.pounds(200), fuelNote))) }
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAddAction(stringResource(Res.string.quick_add_expense), DayloIcons.Money, Daylo.colors.amber, onAddExpense)
                        QuickAddAction(stringResource(Res.string.quick_add_bill), DayloIcons.Bill, Daylo.colors.amber, onAddBill)
                        QuickAddAction(stringResource(Res.string.quick_add_medicine), DayloIcons.Pill, Daylo.colors.sage, onAddMedicine)
                        QuickAddAction(stringResource(Res.string.quick_add_note), DayloIcons.Note, Daylo.colors.iris, onAddNote)
                        QuickAddAction(stringResource(Res.string.quick_add_link), DayloIcons.Link, Daylo.colors.iris, onAddLink)
                    }
                    DayloPillButton(
                        text = stringResource(Res.string.quick_add_ai),
                        onClick = onAskAi,
                        icon = DayloIcons.Sparkle,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAddAction(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(DayloShapes.input)
            .background(Daylo.colors.surfaceAlt)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DayloIconSquare(icon = icon, color = color, size = 32.dp, iconSize = 16.dp)
        DayloText(label, style = Daylo.type.label, maxLines = 1)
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
    onBankCaptured: suspend () -> Unit,
    expensesToday: ExpensesToday = koinInject(),
    viewModel: ShareViewModel = koinViewModel(),
) {
    LaunchedEffect(shares) {
        shares.filterNotNull().collect { shared ->
            onShareHandled()
            val captured = expensesToday.captureSharedBankText(shared.subject.orEmpty(), shared.text)
            if (captured) {
                navigator.moneySegment = MoneySegment.Expenses
                navigator.openInTab(Tab.Money)
                onBankCaptured()
            } else {
                viewModel.onIntent(ShareIntent.Receive(shared.text, shared.subject))
            }
        }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ShareEffect.Saved -> {
                navigator.lifePillar = LifePillar.Mind
                navigator.librarySegment = LibrarySegment.Notes
                navigator.openInTab(Tab.Life, AppKey.NoteEdit(effect.noteId))
                onSaved(effect.isNew)
            }
        }
    }
}

@Composable
private fun Tab.item(): GlassTabItem = when (this) {
    Tab.Today -> GlassTabItem(stringResource(Res.string.tab_now), DayloIcons.Today, color = null)
    Tab.Prayer -> GlassTabItem(stringResource(Res.string.tab_deen), DayloIcons.Prayer, Daylo.colors.sage)
    Tab.Money -> GlassTabItem(stringResource(Res.string.tab_wealth), DayloIcons.Money, Daylo.colors.amber)
    Tab.Life -> GlassTabItem(stringResource(Res.string.tab_life), DayloIcons.Health, Daylo.colors.cobalt)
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
