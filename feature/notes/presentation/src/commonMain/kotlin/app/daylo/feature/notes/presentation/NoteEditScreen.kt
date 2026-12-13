package app.daylo.feature.notes.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.LocalAppLocale
import app.daylo.feature.notes.domain.model.NoteError
import app.daylo.feature.notes.domain.model.NoteKind
import app.daylo.feature.notes.presentation.resources.Res
import app.daylo.feature.notes.presentation.resources.note_ai_organize
import app.daylo.feature.notes.presentation.resources.note_ai_organize_failed
import app.daylo.feature.notes.presentation.resources.note_ai_organize_offline
import app.daylo.feature.notes.presentation.resources.note_ai_organize_rate_limited
import app.daylo.feature.notes.presentation.resources.note_ai_organized
import app.daylo.feature.notes.presentation.resources.note_ai_organizing
import app.daylo.feature.notes.presentation.resources.note_ai_summary
import app.daylo.feature.notes.presentation.resources.note_ai_summary_hide
import app.daylo.feature.notes.presentation.resources.note_body
import app.daylo.feature.notes.presentation.resources.note_cancel
import app.daylo.feature.notes.presentation.resources.note_delete
import app.daylo.feature.notes.presentation.resources.note_delete_confirm
import app.daylo.feature.notes.presentation.resources.note_delete_yes
import app.daylo.feature.notes.presentation.resources.note_deleted
import app.daylo.feature.notes.presentation.resources.note_edit_title
import app.daylo.feature.notes.presentation.resources.note_error_empty
import app.daylo.feature.notes.presentation.resources.note_error_link
import app.daylo.feature.notes.presentation.resources.note_kind_link
import app.daylo.feature.notes.presentation.resources.note_kind_note
import app.daylo.feature.notes.presentation.resources.note_new_title
import app.daylo.feature.notes.presentation.resources.note_open_link
import app.daylo.feature.notes.presentation.resources.note_pin
import app.daylo.feature.notes.presentation.resources.note_pin_hint
import app.daylo.feature.notes.presentation.resources.note_save
import app.daylo.feature.notes.presentation.resources.note_saved
import app.daylo.feature.notes.presentation.resources.note_tags
import app.daylo.feature.notes.presentation.resources.note_tags_hint
import app.daylo.feature.notes.presentation.resources.note_title
import app.daylo.feature.notes.presentation.resources.note_url
import app.daylo.feature.notes.presentation.resources.note_url_hint
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteEditRoute(
    noteId: Long?,
    startAsLink: Boolean,
    onDone: () -> Unit,
    viewModel: NoteEditViewModel = koinViewModel(
        key = "note-edit-${noteId ?: "new"}-$startAsLink",
    ) { parametersOf(noteId, startAsLink) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    val uriHandler = LocalUriHandler.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            NoteEditEffect.Saved -> {
                toast.show(getString(Res.string.note_saved))
                onDone()
            }
            NoteEditEffect.Deleted -> {
                toast.show(getString(Res.string.note_deleted))
                onDone()
            }
            is NoteEditEffect.OpenUrl -> try {
                uriHandler.openUri(effect.url)
            } catch (notOpened: IllegalArgumentException) {
                // No app can open it, or the address is broken: nothing opens and nothing crashes.
            }
            NoteEditEffect.Organized -> toast.show(getString(Res.string.note_ai_organized))
            NoteEditEffect.OrganizeRateLimited -> toast.show(getString(Res.string.note_ai_organize_rate_limited))
            NoteEditEffect.OrganizeOffline -> toast.show(getString(Res.string.note_ai_organize_offline))
            NoteEditEffect.OrganizeFailed -> toast.show(getString(Res.string.note_ai_organize_failed))
            NoteEditEffect.Back -> onDone()
        }
    }
    NoteEditScreen(state, viewModel::onIntent)
}

@Composable
fun NoteEditScreen(
    state: NoteEditState,
    onIntent: (NoteEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val locale = LocalAppLocale.current

    // The text boxes keep their own text; they start again only when a saved note finishes loading.
    val title = remember(state.formVersion) { TextFieldState(state.title) }
    val body = remember(state.formVersion) { TextFieldState(state.body) }
    val url = remember(state.formVersion) { TextFieldState(state.url) }
    val tags = remember(state.formVersion) { TextFieldState(state.tagsText) }
    LaunchedEffect(title) { snapshotFlow { title.text.toString() }.collect { onIntent(NoteEditIntent.Title(it)) } }
    LaunchedEffect(body) { snapshotFlow { body.text.toString() }.collect { onIntent(NoteEditIntent.Body(it)) } }
    LaunchedEffect(url) { snapshotFlow { url.text.toString() }.collect { onIntent(NoteEditIntent.Url(it)) } }
    LaunchedEffect(tags) { snapshotFlow { tags.text.toString() }.collect { onIntent(NoteEditIntent.TagsText(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DayloTopBar(
                title = stringResource(if (state.isNew) Res.string.note_new_title else Res.string.note_edit_title),
                onBack = { onIntent(NoteEditIntent.Back) },
            )
        }
        if (state.loading) return@LazyColumn

        item {
            DayloSegments(
                options = NoteKind.entries,
                selected = state.kind,
                onSelect = { onIntent(NoteEditIntent.Kind(it)) },
                label = { stringResource(if (it == NoteKind.Link) Res.string.note_kind_link else Res.string.note_kind_note) },
            )
        }

        if (state.kind == NoteKind.Link) {
            item { DayloSectionLabel(stringResource(Res.string.note_url)) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayloTextField(
                        state = url,
                        placeholder = stringResource(Res.string.note_url_hint),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next,
                        ),
                        inputTransformation = InputTransformation.maxLengthTrim(2_000),
                    )
                    if (NoteError.LinkMissing in state.errors) ErrorText(stringResource(Res.string.note_error_link))
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.note_title)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloTextField(
                    state = title,
                    placeholder = stringResource(Res.string.note_title),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    inputTransformation = InputTransformation.maxLengthTrim(200),
                )
                DayloTextField(
                    state = body,
                    placeholder = stringResource(Res.string.note_body),
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 5),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    inputTransformation = InputTransformation.maxLengthTrim(20_000),
                )
                if (NoteError.Empty in state.errors) ErrorText(stringResource(Res.string.note_error_empty))
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.note_tags)) }
        item {
            DayloTextField(
                state = tags,
                placeholder = stringResource(Res.string.note_tags_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                inputTransformation = InputTransformation.maxLengthTrim(200),
            )
        }

        if (state.aiReady && (state.title.isNotBlank() || state.body.isNotBlank() || state.url.isNotBlank())) {
            item {
                DayloPillButton(
                    text = stringResource(if (state.organizing) Res.string.note_ai_organizing else Res.string.note_ai_organize),
                    onClick = { onIntent(NoteEditIntent.OrganizeWithAi(locale)) },
                    icon = DayloIcons.Sparkle,
                    color = DayloPalette.Aqua,
                    enabled = !state.organizing,
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        state.aiSummary?.let { summary ->
            item {
                DayloCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloText(stringResource(Res.string.note_ai_summary), style = Daylo.type.label, color = DayloPalette.Aqua)
                        DayloText(summary, color = Daylo.colors.textMuted)
                        DayloChoiceChip(
                            text = stringResource(Res.string.note_ai_summary_hide),
                            selected = false,
                            onClick = { onIntent(NoteEditIntent.DismissSummary) },
                            showDot = false,
                        )
                    }
                }
            }
        }

        item {
            DayloCard {
                DayloSwitchRow(
                    title = stringResource(Res.string.note_pin),
                    subtitle = stringResource(Res.string.note_pin_hint),
                    checked = state.pinned,
                    onCheckedChange = { onIntent(NoteEditIntent.Pinned(it)) },
                    color = DayloSection.Notes.color,
                )
            }
        }

        item {
            DayloPillButton(
                text = stringResource(Res.string.note_save),
                onClick = { onIntent(NoteEditIntent.Save) },
                enabled = !state.saving,
                color = DayloSection.Notes.color,
                icon = DayloIcons.Check,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.kind == NoteKind.Link && (state.url.isNotBlank() || state.savedUrl.isNotEmpty())) {
            item {
                DayloPillButton(
                    text = stringResource(Res.string.note_open_link),
                    onClick = { onIntent(NoteEditIntent.OpenLink) },
                    icon = DayloIcons.Link,
                    color = Daylo.colors.surfaceAlt,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (!state.isNew) {
            item {
                if (state.confirmDelete) {
                    DayloCard {
                        DayloText(stringResource(Res.string.note_delete_confirm), style = Daylo.type.heading)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayloPillButton(
                                text = stringResource(Res.string.note_delete_yes),
                                onClick = { onIntent(NoteEditIntent.ConfirmDelete) },
                                color = DayloPalette.Coral,
                                modifier = Modifier.weight(1f),
                            )
                            DayloPillButton(
                                text = stringResource(Res.string.note_cancel),
                                onClick = { onIntent(NoteEditIntent.CancelDelete) },
                                color = Daylo.colors.surfaceAlt,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    DayloPillButton(
                        text = stringResource(Res.string.note_delete),
                        onClick = { onIntent(NoteEditIntent.Delete) },
                        color = Daylo.colors.surfaceAlt,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
