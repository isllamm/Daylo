package app.daylo.feature.assistant.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloAiOrb
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloStreamingText
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.component.dayloTextShine
import app.daylo.core.designsystem.component.dayloTimeText
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonthYear
import app.daylo.core.ui.moneyText
import app.daylo.feature.assistant.domain.model.ActionStatus
import app.daylo.feature.assistant.domain.model.AssistantContext
import app.daylo.feature.assistant.domain.model.AssistantErrorKind
import app.daylo.feature.assistant.domain.model.AssistantMessage
import app.daylo.feature.assistant.domain.model.ProposedAction
import app.daylo.feature.assistant.presentation.resources.Res
import app.daylo.feature.assistant.presentation.resources.assistant_action_add_pages
import app.daylo.feature.assistant.presentation.resources.assistant_action_add_water
import app.daylo.feature.assistant.presentation.resources.assistant_action_cancel
import app.daylo.feature.assistant.presentation.resources.assistant_action_cancelled
import app.daylo.feature.assistant.presentation.resources.assistant_action_confirm
import app.daylo.feature.assistant.presentation.resources.assistant_action_confirmed
import app.daylo.feature.assistant.presentation.resources.assistant_action_create_medicine
import app.daylo.feature.assistant.presentation.resources.assistant_action_create_note
import app.daylo.feature.assistant.presentation.resources.assistant_action_edit_form
import app.daylo.feature.assistant.presentation.resources.assistant_action_failed
import app.daylo.feature.assistant.presentation.resources.assistant_action_log_expense
import app.daylo.feature.assistant.presentation.resources.assistant_action_mark_bill_paid
import app.daylo.feature.assistant.presentation.resources.assistant_action_mark_dose_skip
import app.daylo.feature.assistant.presentation.resources.assistant_action_mark_dose_take
import app.daylo.feature.assistant.presentation.resources.assistant_camera
import app.daylo.feature.assistant.presentation.resources.assistant_context_bills
import app.daylo.feature.assistant.presentation.resources.assistant_context_expenses
import app.daylo.feature.assistant.presentation.resources.assistant_context_medicine
import app.daylo.feature.assistant.presentation.resources.assistant_context_notes
import app.daylo.feature.assistant.presentation.resources.assistant_context_reading
import app.daylo.feature.assistant.presentation.resources.assistant_context_savings
import app.daylo.feature.assistant.presentation.resources.assistant_context_today
import app.daylo.feature.assistant.presentation.resources.assistant_context_water
import app.daylo.feature.assistant.presentation.resources.assistant_context_workout
import app.daylo.feature.assistant.presentation.resources.assistant_duration_days
import app.daylo.feature.assistant.presentation.resources.assistant_error_disabled
import app.daylo.feature.assistant.presentation.resources.assistant_error_failed
import app.daylo.feature.assistant.presentation.resources.assistant_error_invalid_key
import app.daylo.feature.assistant.presentation.resources.assistant_error_missing_key
import app.daylo.feature.assistant.presentation.resources.assistant_error_offline
import app.daylo.feature.assistant.presentation.resources.assistant_error_rate_limit
import app.daylo.feature.assistant.presentation.resources.assistant_error_safety
import app.daylo.feature.assistant.presentation.resources.assistant_error_timeout
import app.daylo.feature.assistant.presentation.resources.assistant_gallery
import app.daylo.feature.assistant.presentation.resources.assistant_input_placeholder
import app.daylo.feature.assistant.presentation.resources.assistant_medical_disclaimer
import app.daylo.feature.assistant.presentation.resources.assistant_open_settings
import app.daylo.feature.assistant.presentation.resources.assistant_pages_delta
import app.daylo.feature.assistant.presentation.resources.assistant_photo_attached
import app.daylo.feature.assistant.presentation.resources.assistant_photo_preview
import app.daylo.feature.assistant.presentation.resources.assistant_remove_photo
import app.daylo.feature.assistant.presentation.resources.assistant_send
import app.daylo.feature.assistant.presentation.resources.assistant_setup_body
import app.daylo.feature.assistant.presentation.resources.assistant_setup_title
import app.daylo.feature.assistant.presentation.resources.assistant_starter_expense
import app.daylo.feature.assistant.presentation.resources.assistant_starter_medicine
import app.daylo.feature.assistant.presentation.resources.assistant_starter_note
import app.daylo.feature.assistant.presentation.resources.assistant_starter_reading
import app.daylo.feature.assistant.presentation.resources.assistant_starter_water
import app.daylo.feature.assistant.presentation.resources.assistant_starters_title
import app.daylo.feature.assistant.presentation.resources.assistant_strong_alert_badge
import app.daylo.feature.assistant.presentation.resources.assistant_switch_lite
import app.daylo.feature.assistant.presentation.resources.assistant_thinking
import app.daylo.feature.assistant.presentation.resources.assistant_title
import app.daylo.feature.assistant.presentation.resources.assistant_toast_action_failed
import app.daylo.feature.assistant.presentation.resources.assistant_toast_confirmed
import app.daylo.feature.assistant.presentation.resources.assistant_toast_photo_failed
import app.daylo.feature.assistant.presentation.resources.assistant_toast_switched_lite
import app.daylo.feature.assistant.presentation.resources.assistant_water_ml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AssistantRoute(
    context: AssistantContext,
    onBack: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onEditMedicine: () -> Unit,
    onEditExpense: () -> Unit,
    viewModel: AssistantViewModel = koinViewModel(
        key = "assistant-${context.name}",
    ) { parametersOf(context) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AssistantEffect.Back -> onBack()
            AssistantEffect.OpenAiSettings -> onOpenAiSettings()
            AssistantEffect.OpenMedicineEdit -> onEditMedicine()
            AssistantEffect.OpenExpenseEdit -> onEditExpense()
            AssistantEffect.ActionConfirmed -> toast.show(getString(Res.string.assistant_toast_confirmed))
            AssistantEffect.ActionFailed -> toast.show(getString(Res.string.assistant_toast_action_failed))
            AssistantEffect.PhotoFailed -> toast.show(getString(Res.string.assistant_toast_photo_failed))
            AssistantEffect.SwitchedToLite -> toast.show(getString(Res.string.assistant_toast_switched_lite))
        }
    }
    AssistantScreen(state, viewModel::onIntent)
}

@Composable
fun AssistantScreen(
    state: AssistantState,
    onIntent: (AssistantIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val inputState = remember(state.formVersion) { TextFieldState(state.input) }
    LaunchedEffect(inputState) {
        snapshotFlow { inputState.text.toString() }.collect { onIntent(AssistantIntent.Input(it)) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    DayloTopBar(
                        title = stringResource(Res.string.assistant_title),
                        onBack = { onIntent(AssistantIntent.Back) },
                        trailing = {
                            DayloChip(
                                text = stringResource(state.context.labelRes()),
                                color = Daylo.colors.sage,
                            )
                        },
                    )
                }

                if (!state.statusLoading && !state.isReady) {
                    item {
                        DayloCard {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DayloIconSquare(DayloIcons.Sparkle, Daylo.colors.sage)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    DayloText(stringResource(Res.string.assistant_setup_title), style = Daylo.type.heading)
                                    DayloText(stringResource(Res.string.assistant_setup_body), color = Daylo.colors.textMuted)
                                }
                            }
                            Box(Modifier.padding(top = 12.dp)) {
                                DayloPillButton(
                                    text = stringResource(Res.string.assistant_open_settings),
                                    onClick = { onIntent(AssistantIntent.OpenAiSettings) },
                                    color = Daylo.colors.sage,
                                    compact = true,
                                )
                            }
                        }
                    }
                } else if (state.messages.isEmpty()) {
                    item { StarterChipsCard(state.context, onIntent) }
                }

                val latestAssistantId = state.messages.lastOrNull { !it.fromUser }?.id
                items(state.messages, key = { it.id }) { message ->
                    MessageRow(
                        message = message,
                        confirmBusy = state.confirmingMessageId == message.id,
                        stream = !message.fromUser && message.id == latestAssistantId,
                        onIntent = onIntent,
                    )
                }

                if (state.sending) {
                    item {
                        val orbColors = listOf(Daylo.colors.sage, Daylo.colors.cobalt, Daylo.colors.iris)
                        DayloCard {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DayloAiOrb(
                                    colors = orbColors,
                                    modifier = Modifier.size(28.dp),
                                    active = true,
                                )
                                DayloText(
                                    text = stringResource(Res.string.assistant_thinking),
                                    color = Daylo.colors.textMuted,
                                    modifier = Modifier.dayloTextShine(enabled = true),
                                )
                            }
                        }
                    }
                }

                state.errorKind?.let { error ->
                    item {
                        ErrorBannerCard(
                            error = error,
                            canSwitchToLite = error == AssistantErrorKind.RateLimited && !state.usingLiteModel,
                            onIntent = onIntent,
                        )
                    }
                }
            }
        }

        if (state.isReady) {
            ComposerBar(
                state = state,
                inputState = inputState,
                locale = locale,
                bottomInset = maxOf(keyboard, LocalTabBarInset.current) + 8.dp,
                onIntent = onIntent,
            )
        } else {
            Box(Modifier.padding(bottom = maxOf(keyboard, LocalTabBarInset.current)))
        }
    }
}

@Composable
private fun StarterChipsCard(
    context: AssistantContext,
    onIntent: (AssistantIntent) -> Unit,
) {
    val starters = startersFor(context).map { stringResource(it) }
    DayloCard {
        DayloText(stringResource(Res.string.assistant_starters_title), style = Daylo.type.label, color = Daylo.colors.textMuted)
        FlowRow(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            starters.forEach { prompt ->
                DayloChoiceChip(
                    text = prompt,
                    selected = false,
                    onClick = { onIntent(AssistantIntent.UseStarter(prompt)) },
                    color = DayloPalette.Aqua,
                )
            }
        }
    }
}

@Composable
private fun MessageRow(
    message: AssistantMessage,
    confirmBusy: Boolean,
    stream: Boolean,
    onIntent: (AssistantIntent) -> Unit,
) {
    if (message.fromUser) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .clip(DayloShapes.card)
                    .background(DayloPalette.Aqua.copy(alpha = 0.2f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (message.hasImage) {
                    DayloText(
                        stringResource(Res.string.assistant_photo_attached),
                        style = Daylo.type.caption,
                        color = Daylo.colors.textMuted,
                    )
                }
                if (message.text.isNotEmpty()) {
                    DayloText(message.text)
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (message.text.isNotEmpty()) {
                DayloCard(Modifier.fillMaxWidth()) {
                    if (stream) {
                        DayloStreamingText(
                            text = message.text,
                            style = Daylo.type.body,
                            color = Daylo.colors.text,
                        )
                    } else {
                        DayloText(message.text)
                    }
                    if (message.isMedicalNotice) {
                        DayloText(
                            text = stringResource(Res.string.assistant_medical_disclaimer),
                            style = Daylo.type.caption,
                            color = Daylo.colors.textMuted,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
            message.action?.let { action ->
                ProposedActionCard(
                    messageId = message.id,
                    action = action,
                    status = message.actionStatus,
                    confirmBusy = confirmBusy,
                    onIntent = onIntent,
                )
            }
        }
    }
}

@Composable
private fun ProposedActionCard(
    messageId: Long,
    action: ProposedAction,
    status: ActionStatus,
    confirmBusy: Boolean,
    onIntent: (AssistantIntent) -> Unit,
) {
    val numbers = LocalDayloNumbers.current
    val locale = LocalAppLocale.current
    DayloCard(Modifier.fillMaxWidth()) {
        when (action) {
            is ProposedAction.CreateMedicine -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DayloText(stringResource(Res.string.assistant_action_create_medicine), style = Daylo.type.label, color = DayloPalette.Aqua)
                    if (action.strongAlert) {
                        DayloChip(stringResource(Res.string.assistant_strong_alert_badge), DayloPalette.Coral)
                    }
                }
                val titleLine = if (action.dose.isNotBlank()) "${action.name} · ${action.dose}" else action.name
                DayloText(titleLine, style = Daylo.type.heading, modifier = Modifier.padding(top = 4.dp))
                val formattedTimes = action.times.map { dayloTimeText(it.hour, it.minute) }
                DayloText(formattedTimes.joinToString(" · "), color = Daylo.colors.textMuted)
                action.durationDays?.let { days ->
                    DayloText(
                        pluralStringResource(Res.plurals.assistant_duration_days, days, numbers(days.toLong())),
                        style = Daylo.type.caption,
                        color = Daylo.colors.textMuted,
                    )
                }
            }
            is ProposedAction.LogExpense -> {
                DayloText(stringResource(Res.string.assistant_action_log_expense), style = Daylo.type.label, color = DayloPalette.Orange)
                val summary = moneyText(action.amount) + " · " + action.categoryName
                DayloText(summary, style = Daylo.type.heading, modifier = Modifier.padding(top = 4.dp))
                val subtitle = listOfNotNull(
                    action.note.takeIf { it.isNotBlank() },
                    DayloFormat.dayMonthYear(action.date, locale),
                ).joinToString(" · ")
                DayloText(subtitle, color = Daylo.colors.textMuted)
            }
            is ProposedAction.MarkDose -> {
                DayloText(
                    stringResource(if (action.taken) Res.string.assistant_action_mark_dose_take else Res.string.assistant_action_mark_dose_skip),
                    style = Daylo.type.label,
                    color = DayloPalette.Green,
                )
                DayloText(
                    action.medicineName + " · " + dayloTimeText(action.time.hour, action.time.minute),
                    style = Daylo.type.heading,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            is ProposedAction.AddWater -> {
                DayloText(stringResource(Res.string.assistant_action_add_water), style = Daylo.type.label, color = DayloPalette.Aqua)
                DayloText(
                    stringResource(Res.string.assistant_water_ml, numbers(action.amountMl.toLong())),
                    style = Daylo.type.heading,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            is ProposedAction.MarkBillPaid -> {
                DayloText(stringResource(Res.string.assistant_action_mark_bill_paid), style = Daylo.type.label, color = DayloPalette.Yellow)
                DayloText(action.billName + " · " + moneyText(action.amount), style = Daylo.type.heading, modifier = Modifier.padding(top = 4.dp))
            }
            is ProposedAction.AddReadingPages -> {
                DayloText(stringResource(Res.string.assistant_action_add_pages), style = Daylo.type.label, color = DayloPalette.Violet)
                DayloText(
                    action.bookTitle + " · " + pluralStringResource(Res.plurals.assistant_pages_delta, action.pages, numbers(action.pages.toLong())),
                    style = Daylo.type.heading,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            is ProposedAction.CreateNote -> {
                DayloText(stringResource(Res.string.assistant_action_create_note), style = Daylo.type.label, color = DayloPalette.Lime)
                val head = action.title.ifBlank { action.url }.ifBlank { action.body.take(40) }
                DayloText(head, style = Daylo.type.heading, modifier = Modifier.padding(top = 4.dp))
                if (action.tags.isNotEmpty()) {
                    DayloText(action.tags.joinToString(" · ") { "#$it" }, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                }
            }
        }

        when (status) {
            ActionStatus.Pending -> {
                FlowRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DayloPillButton(
                        text = stringResource(Res.string.assistant_action_confirm),
                        onClick = { onIntent(AssistantIntent.ConfirmAction(messageId)) },
                        color = DayloPalette.Green,
                        compact = true,
                        enabled = !confirmBusy,
                    )
                    if (action is ProposedAction.CreateMedicine) {
                        DayloChoiceChip(
                            text = stringResource(Res.string.assistant_action_edit_form),
                            selected = false,
                            onClick = { onIntent(AssistantIntent.EditMedicineAction) },
                            showDot = false,
                        )
                    } else if (action is ProposedAction.LogExpense) {
                        DayloChoiceChip(
                            text = stringResource(Res.string.assistant_action_edit_form),
                            selected = false,
                            onClick = { onIntent(AssistantIntent.EditExpenseAction) },
                            showDot = false,
                        )
                    }
                    DayloChoiceChip(
                        text = stringResource(Res.string.assistant_action_cancel),
                        selected = false,
                        onClick = { onIntent(AssistantIntent.CancelAction(messageId)) },
                        showDot = false,
                    )
                }
            }
            ActionStatus.Confirmed -> {
                DayloText(
                    text = stringResource(Res.string.assistant_action_confirmed),
                    style = Daylo.type.caption,
                    color = DayloPalette.Green,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            ActionStatus.Cancelled -> {
                DayloText(
                    text = stringResource(Res.string.assistant_action_cancelled),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            ActionStatus.Failed -> {
                DayloText(
                    text = stringResource(Res.string.assistant_action_failed),
                    style = Daylo.type.caption,
                    color = DayloPalette.Coral,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ErrorBannerCard(
    error: AssistantErrorKind,
    canSwitchToLite: Boolean,
    onIntent: (AssistantIntent) -> Unit,
) {
    val text = when (error) {
        AssistantErrorKind.Disabled -> stringResource(Res.string.assistant_error_disabled)
        AssistantErrorKind.MissingKey -> stringResource(Res.string.assistant_error_missing_key)
        AssistantErrorKind.InvalidKey -> stringResource(Res.string.assistant_error_invalid_key)
        AssistantErrorKind.RateLimited -> stringResource(Res.string.assistant_error_rate_limit)
        AssistantErrorKind.Offline -> stringResource(Res.string.assistant_error_offline)
        AssistantErrorKind.Timeout -> stringResource(Res.string.assistant_error_timeout)
        AssistantErrorKind.Safety -> stringResource(Res.string.assistant_error_safety)
        AssistantErrorKind.Failed -> stringResource(Res.string.assistant_error_failed)
    }
    DayloCard(Modifier.fillMaxWidth().dayloShake(error)) {
        DayloText(text, color = DayloPalette.Coral)
        if (canSwitchToLite) {
            Box(Modifier.padding(top = 10.dp)) {
                DayloPillButton(
                    text = stringResource(Res.string.assistant_switch_lite),
                    onClick = { onIntent(AssistantIntent.SwitchToLite) },
                    color = DayloPalette.Yellow,
                    compact = true,
                )
            }
        }
    }
}

@Composable
private fun ComposerBar(
    state: AssistantState,
    inputState: TextFieldState,
    locale: String,
    bottomInset: androidx.compose.ui.unit.Dp,
    onIntent: (AssistantIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Daylo.colors.surface)
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.pendingImage?.let { bytes ->
            val preview by produceState<ImageBitmap?>(null, bytes) {
                value = withContext(Dispatchers.Default) {
                    runCatching { bytes.decodeToImageBitmap() }.getOrNull()
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                preview?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = stringResource(Res.string.assistant_photo_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
                DayloText(
                    text = stringResource(Res.string.assistant_photo_attached),
                    style = Daylo.type.caption,
                    color = Daylo.colors.textMuted,
                    modifier = Modifier.weight(1f),
                )
                DayloIconButton(
                    icon = DayloIcons.Close,
                    contentDescription = stringResource(Res.string.assistant_remove_photo),
                    onClick = { onIntent(AssistantIntent.RemovePhoto) },
                    color = Daylo.colors.surfaceAlt,
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayloPillButton(
                text = stringResource(Res.string.assistant_camera),
                onClick = { onIntent(AssistantIntent.PickPhoto(fromCamera = true)) },
                color = Daylo.colors.cobalt,
                compact = true,
                enabled = !state.photoBusy && !state.sending,
            )
            DayloChoiceChip(
                text = stringResource(Res.string.assistant_gallery),
                selected = false,
                onClick = { if (!state.photoBusy && !state.sending) onIntent(AssistantIntent.PickPhoto(fromCamera = false)) },
                showDot = false,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val glowColors = listOf(Daylo.colors.sage, Daylo.colors.cobalt, Daylo.colors.iris)
            Box(
                Modifier
                    .weight(1f)
                    .dayloGlowBorder(
                        shape = DayloShapes.input,
                        colors = glowColors,
                        enabled = state.sending,
                    ),
            ) {
                DayloTextField(
                    state = inputState,
                    placeholder = stringResource(Res.string.assistant_input_placeholder),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                    onKeyboardAction = { onIntent(AssistantIntent.Send(locale)) },
                )
            }
            DayloIconButton(
                icon = DayloIcons.Send,
                contentDescription = stringResource(Res.string.assistant_send),
                onClick = {
                    if (!state.sending) onIntent(AssistantIntent.Send(locale))
                },
                color = Daylo.colors.surfaceAlt,
            )
        }
    }
}

private fun AssistantContext.labelRes() = when (this) {
    AssistantContext.Today -> Res.string.assistant_context_today
    AssistantContext.Medicine -> Res.string.assistant_context_medicine
    AssistantContext.Water -> Res.string.assistant_context_water
    AssistantContext.Workout -> Res.string.assistant_context_workout
    AssistantContext.Expenses -> Res.string.assistant_context_expenses
    AssistantContext.Bills -> Res.string.assistant_context_bills
    AssistantContext.Savings -> Res.string.assistant_context_savings
    AssistantContext.Reading -> Res.string.assistant_context_reading
    AssistantContext.Notes -> Res.string.assistant_context_notes
}

private fun startersFor(context: AssistantContext) = when (context) {
    AssistantContext.Medicine -> listOf(Res.string.assistant_starter_medicine, Res.string.assistant_starter_water, Res.string.assistant_starter_expense)
    AssistantContext.Expenses, AssistantContext.Bills, AssistantContext.Savings ->
        listOf(Res.string.assistant_starter_expense, Res.string.assistant_starter_medicine, Res.string.assistant_starter_note)
    AssistantContext.Reading, AssistantContext.Notes ->
        listOf(Res.string.assistant_starter_note, Res.string.assistant_starter_reading, Res.string.assistant_starter_expense)
    AssistantContext.Today, AssistantContext.Water, AssistantContext.Workout ->
        listOf(Res.string.assistant_starter_medicine, Res.string.assistant_starter_expense, Res.string.assistant_starter_water, Res.string.assistant_starter_note)
}
