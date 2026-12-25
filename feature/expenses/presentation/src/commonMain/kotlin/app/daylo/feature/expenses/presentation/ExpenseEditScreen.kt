package app.daylo.feature.expenses.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.common.AppConfig
import app.daylo.core.designsystem.component.DayloAmountField
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloDateField
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloNumbers
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.MoneyInput
import app.daylo.core.ui.currencySymbol
import app.daylo.feature.expenses.domain.rules.BuiltInCategories
import app.daylo.feature.expenses.domain.model.ExpenseError
import app.daylo.feature.expenses.presentation.resources.Res
import app.daylo.feature.expenses.presentation.resources.expenses_add_category
import app.daylo.feature.expenses.presentation.resources.expenses_add_title
import app.daylo.feature.expenses.presentation.resources.expenses_amount
import app.daylo.feature.expenses.presentation.resources.expenses_cancel
import app.daylo.feature.expenses.presentation.resources.expenses_category
import app.daylo.feature.expenses.presentation.resources.expenses_category_name_hint
import app.daylo.feature.expenses.presentation.resources.expenses_color
import app.daylo.feature.expenses.presentation.resources.expenses_date
import app.daylo.feature.expenses.presentation.resources.expenses_delete
import app.daylo.feature.expenses.presentation.resources.expenses_delete_confirm
import app.daylo.feature.expenses.presentation.resources.expenses_delete_yes
import app.daylo.feature.expenses.presentation.resources.expenses_deleted
import app.daylo.feature.expenses.presentation.resources.expenses_edit_title
import app.daylo.feature.expenses.presentation.resources.expenses_error_amount
import app.daylo.feature.expenses.presentation.resources.expenses_error_category
import app.daylo.feature.expenses.presentation.resources.expenses_error_category_name
import app.daylo.feature.expenses.presentation.resources.expenses_from_bill
import app.daylo.feature.expenses.presentation.resources.expenses_new_category
import app.daylo.feature.expenses.presentation.resources.expenses_note
import app.daylo.feature.expenses.presentation.resources.expenses_note_hint
import app.daylo.feature.expenses.presentation.resources.expenses_photo_failed
import app.daylo.feature.expenses.presentation.resources.expenses_receipt
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_bigger
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_camera
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_choose
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_hint
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_missing
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_photo
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_remove
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_retake
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_scan
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_scan_failed
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_scan_offline
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_scan_rate_limited
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_scanned
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_scanning
import app.daylo.feature.expenses.presentation.resources.expenses_receipt_smaller
import app.daylo.feature.expenses.presentation.resources.expenses_save
import app.daylo.feature.expenses.presentation.resources.expenses_saved
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExpenseEditRoute(
    expenseId: Long?,
    onDone: () -> Unit,
    viewModel: ExpenseEditViewModel = koinViewModel(
        key = "expense-edit-$expenseId",
    ) { parametersOf(expenseId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ExpenseEditEffect.Saved -> {
                toast.show(getString(Res.string.expenses_saved))
                onDone()
            }
            ExpenseEditEffect.Deleted -> {
                toast.show(getString(Res.string.expenses_deleted))
                onDone()
            }
            ExpenseEditEffect.Back -> onDone()
            ExpenseEditEffect.PhotoFailed -> toast.show(getString(Res.string.expenses_photo_failed))
            ExpenseEditEffect.ReceiptScanned -> toast.show(getString(Res.string.expenses_receipt_scanned))
            ExpenseEditEffect.ScanRateLimited -> toast.show(getString(Res.string.expenses_receipt_scan_rate_limited))
            ExpenseEditEffect.ScanOffline -> toast.show(getString(Res.string.expenses_receipt_scan_offline))
            ExpenseEditEffect.ScanFailed -> toast.show(getString(Res.string.expenses_receipt_scan_failed))
        }
    }
    ExpenseEditScreen(state, viewModel::onIntent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseEditScreen(
    state: ExpenseEditState,
    onIntent: (ExpenseEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()

    // The text boxes keep their own text; they start again only when a saved expense finishes loading.
    val amount = remember(state.formVersion) { TextFieldState(state.amount?.let { MoneyInput.text(it, language) }.orEmpty()) }
    val note = remember(state.formVersion) { TextFieldState(state.note) }
    LaunchedEffect(amount) { snapshotFlow { MoneyInput.parse(amount.text) }.collect { onIntent(ExpenseEditIntent.Amount(it)) } }
    LaunchedEffect(note) { snapshotFlow { note.text.toString() }.collect { onIntent(ExpenseEditIntent.Note(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = stringResource(if (state.isNew) Res.string.expenses_add_title else Res.string.expenses_edit_title),
                onBack = { onIntent(ExpenseEditIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn

        item { DayloSectionLabel(stringResource(Res.string.expenses_amount)) }
        item {
            Column(Modifier.dayloShake(ExpenseError.AmountMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloAmountField(state = amount, currency = currencySymbol())
                ErrorText(ExpenseError.AmountMissing in state.errors, stringResource(Res.string.expenses_error_amount))
                if (state.fromBill) DayloText(stringResource(Res.string.expenses_from_bill), style = Daylo.type.caption, color = Daylo.colors.textMuted)
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.expenses_category)) }
        item {
            Column(Modifier.dayloShake(ExpenseError.CategoryMissing.takeIf { it in state.errors }), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.categories.forEach { category ->
                        DayloChoiceChip(
                            text = category.label(),
                            selected = category.id == state.categoryId,
                            onClick = { onIntent(ExpenseEditIntent.PickCategory(category.id)) },
                            color = Color(category.colorArgb),
                        )
                    }
                    DayloChoiceChip(
                        text = "+ " + stringResource(Res.string.expenses_new_category),
                        selected = false,
                        onClick = { onIntent(ExpenseEditIntent.OpenNewCategory(!state.newCategoryOpen)) },
                        showDot = false,
                    )
                }
                ErrorText(ExpenseError.CategoryMissing in state.errors, stringResource(Res.string.expenses_error_category))
                if (state.newCategoryOpen) NewCategoryCard(state, onIntent)
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.expenses_note)) }
        item {
            DayloTextField(
                state = note,
                placeholder = stringResource(Res.string.expenses_note_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                inputTransformation = InputTransformation.maxLengthTrim(80),
            )
        }

        item { DayloSectionLabel(stringResource(Res.string.expenses_receipt)) }
        item { ReceiptCard(state, onIntent) }

        item { DayloSectionLabel(stringResource(Res.string.expenses_date)) }
        item {
            DayloDateField(
                date = state.date,
                onDateChange = { onIntent(ExpenseEditIntent.Date(it)) },
                expanded = state.dateExpanded,
                onExpandedChange = { onIntent(ExpenseEditIntent.ExpandDate(it)) },
                firstDayOfWeek = AppConfig.firstDayOfWeek,
                today = state.today,
                max = state.today,
                color = DayloSection.Expenses.color,
            )
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.expenses_save),
                onClick = { onIntent(ExpenseEditIntent.Save) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!state.isNew) {
            item {
                if (state.confirmDelete) {
                    DayloCard {
                        DayloText(stringResource(Res.string.expenses_delete_confirm), style = Daylo.type.heading)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayloPillButton(
                                text = stringResource(Res.string.expenses_delete_yes),
                                onClick = { onIntent(ExpenseEditIntent.ConfirmDelete) },
                                color = DayloPalette.Coral,
                                compact = true,
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.expenses_cancel),
                                onClick = { onIntent(ExpenseEditIntent.CancelDelete) },
                                color = Daylo.colors.surfaceAlt,
                                compact = true,
                            )
                        }
                    }
                } else {
                    DayloPillButton(
                        text = stringResource(Res.string.expenses_delete),
                        onClick = { onIntent(ExpenseEditIntent.Delete) },
                        color = Daylo.colors.surfaceAlt,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewCategoryCard(state: ExpenseEditState, onIntent: (ExpenseEditIntent) -> Unit) {
    val name = remember { TextFieldState() }
    val builtIns = builtInLabels()
    val numbers = LocalDayloNumbers.current
    LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect { onIntent(ExpenseEditIntent.NewCategoryName(it)) } }
    DayloCard(Modifier.dayloShake(state.newCategoryError.takeIf { it })) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloTextField(
                state = name,
                placeholder = stringResource(Res.string.expenses_category_name_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                inputTransformation = InputTransformation.maxLengthTrim(30),
            )
            ErrorText(state.newCategoryError, stringResource(Res.string.expenses_error_category_name))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BuiltInCategories.colors.forEachIndexed { index, argb ->
                    val selected = argb == state.newCategoryColor
                    val label = stringResource(Res.string.expenses_color, numbers((index + 1).toLong()))
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .then(if (selected) Modifier.border(3.dp, Daylo.colors.text, CircleShape) else Modifier)
                            .selectable(selected = selected, role = Role.RadioButton) { onIntent(ExpenseEditIntent.NewCategoryColor(argb)) }
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {}
                }
            }
            DayloPillButton(
                text = stringResource(Res.string.expenses_add_category),
                onClick = { onIntent(ExpenseEditIntent.AddCategory(builtIns)) },
                icon = DayloIcons.Plus,
                color = Color(state.newCategoryColor),
                compact = true,
            )
        }
    }
}

/** The receipt photo: a strip you tap to see whole, or buttons to add one. */
@Composable
private fun ReceiptCard(state: ExpenseEditState, onIntent: (ExpenseEditIntent) -> Unit) {
    DayloCard {
        val photo = state.photo
        val image by produceState<ImageBitmap?>(null, photo) {
            value = photo?.let { bytes ->
                withContext(Dispatchers.Default) {
                    try {
                        bytes.decodeToImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
        val shown = image
        when {
            shown != null -> {
                val description = stringResource(Res.string.expenses_receipt_photo)
                Image(
                    bitmap = shown,
                    contentDescription = description,
                    contentScale = if (state.photoOpen) ContentScale.FillWidth else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (state.photoOpen) Modifier else Modifier.height(160.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = stringResource(if (state.photoOpen) Res.string.expenses_receipt_smaller else Res.string.expenses_receipt_bigger)) {
                            onIntent(ExpenseEditIntent.TogglePhoto)
                        },
                )
                PhotoButtons(state, onIntent, hasPhoto = true)
            }
            state.photoMissing -> {
                DayloText(stringResource(Res.string.expenses_receipt_missing), color = Daylo.colors.textMuted)
                PhotoButtons(state, onIntent, hasPhoto = true)
            }
            else -> PhotoButtons(state, onIntent, hasPhoto = false)
        }
        DayloText(stringResource(Res.string.expenses_receipt_hint), style = Daylo.type.caption, color = Daylo.colors.textMuted)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoButtons(state: ExpenseEditState, onIntent: (ExpenseEditIntent) -> Unit, hasPhoto: Boolean) {
    val locale = LocalAppLocale.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasPhoto && state.photo != null && state.aiReady) {
            DayloPillButton(
                text = stringResource(if (state.scanningReceipt) Res.string.expenses_receipt_scanning else Res.string.expenses_receipt_scan),
                onClick = { onIntent(ExpenseEditIntent.ScanReceipt(locale)) },
                icon = DayloIcons.Sparkle,
                enabled = !state.photoBusy && !state.scanningReceipt,
                color = DayloPalette.Aqua,
                compact = true,
            )
        }
        DayloPillButton(
            text = stringResource(if (hasPhoto) Res.string.expenses_receipt_retake else Res.string.expenses_receipt_camera),
            onClick = { onIntent(ExpenseEditIntent.AddPhoto(fromCamera = true)) },
            enabled = !state.photoBusy,
            color = DayloSection.Expenses.color,
            compact = true,
        )
        DayloPillButton(
            text = stringResource(Res.string.expenses_receipt_choose),
            onClick = { onIntent(ExpenseEditIntent.AddPhoto(fromCamera = false)) },
            enabled = !state.photoBusy,
            color = Daylo.colors.surfaceAlt,
            compact = true,
        )
        if (hasPhoto) {
            DayloPillButton(
                text = stringResource(Res.string.expenses_receipt_remove),
                onClick = { onIntent(ExpenseEditIntent.RemovePhoto) },
                color = Daylo.colors.surfaceAlt,
                compact = true,
            )
        }
    }
}

@Composable
private fun ErrorText(show: Boolean, text: String) {
    if (show) DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
