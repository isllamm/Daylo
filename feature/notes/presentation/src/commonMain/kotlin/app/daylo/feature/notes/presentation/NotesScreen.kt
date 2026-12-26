package app.daylo.feature.notes.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChoiceChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIcon
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloDisintegrate
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.accent
import app.daylo.core.ui.CollectEffects
import app.daylo.feature.notes.domain.model.Note
import app.daylo.feature.notes.domain.model.NoteKind
import app.daylo.feature.notes.presentation.resources.Res
import app.daylo.feature.notes.presentation.resources.note_cancel
import app.daylo.feature.notes.presentation.resources.note_delete_confirm
import app.daylo.feature.notes.presentation.resources.note_delete_yes
import app.daylo.feature.notes.presentation.resources.note_deleted
import app.daylo.feature.notes.presentation.resources.notes_all
import app.daylo.feature.notes.presentation.resources.notes_delete_cd
import app.daylo.feature.notes.presentation.resources.notes_empty_body
import app.daylo.feature.notes.presentation.resources.notes_empty_title
import app.daylo.feature.notes.presentation.resources.notes_new_link
import app.daylo.feature.notes.presentation.resources.notes_new_note
import app.daylo.feature.notes.presentation.resources.notes_nothing_found
import app.daylo.feature.notes.presentation.resources.notes_open
import app.daylo.feature.notes.presentation.resources.notes_pinned
import app.daylo.feature.notes.presentation.resources.notes_search
import app.daylo.feature.notes.presentation.resources.notes_untitled
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NotesRoute(
    header: @Composable () -> Unit,
    onAdd: (link: Boolean) -> Unit,
    onOpenNote: (Long) -> Unit,
    viewModel: NotesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is NotesEffect.Add -> onAdd(effect.kind == NoteKind.Link)
            is NotesEffect.Open -> onOpenNote(effect.noteId)
            NotesEffect.Deleted -> toast.show(getString(Res.string.note_deleted))
        }
    }
    NotesScreen(state, viewModel::onIntent, header)
}

@Composable
fun NotesScreen(
    state: NotesState,
    onIntent: (NotesIntent) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val search: TextFieldState = rememberTextFieldState()
    LaunchedEffect(search) { snapshotFlow { search.text.toString() }.collect { onIntent(NotesIntent.Search(it)) } }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = top + 8.dp,
            bottom = maxOf(keyboard, LocalTabBarInset.current) + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }
        if (state.loading) {
            item { DayloLoadingCards(count = 3) }
            return@LazyColumn
        }
        if (state.nothingSaved) {
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Note,
                        color = DayloSection.Notes.color,
                        title = stringResource(Res.string.notes_empty_title),
                        body = stringResource(Res.string.notes_empty_body),
                        actionText = stringResource(Res.string.notes_new_note),
                        onAction = { onIntent(NotesIntent.Add(NoteKind.Note)) },
                    )
                }
            }
            item { AddButtons(onIntent) }
            return@LazyColumn
        }

        item {
            DayloTextField(
                state = search,
                placeholder = stringResource(Res.string.notes_search),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }
        if (state.tags.isNotEmpty()) {
            item { TagChips(state.tags, state.tag, onIntent) }
        }
        if (state.notes.isEmpty()) {
            item { DayloText(stringResource(Res.string.notes_nothing_found), color = Daylo.colors.textMuted) }
        }
        items(state.notes.chunked(2), key = { row -> row.joinToString("-") { it.id.toString() } }) { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { note ->
                    NoteCard(
                        note = note,
                        confirmingDelete = state.confirmDeleteId == note.id,
                        onClick = { onIntent(NotesIntent.Open(note.id)) },
                        onRequestDelete = { onIntent(NotesIntent.RequestDelete(note.id)) },
                        onCancelDelete = { onIntent(NotesIntent.CancelDelete) },
                        onConfirmDelete = { onIntent(NotesIntent.ConfirmDelete(note.id)) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { AddButtons(onIntent) }
    }
}

@Composable
private fun TagChips(tags: List<String>, chosen: String?, onIntent: (NotesIntent) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DayloChoiceChip(
            text = stringResource(Res.string.notes_all),
            selected = chosen == null,
            onClick = { onIntent(NotesIntent.ChooseTag(null)) },
            showDot = false,
        )
        tags.forEach { tag ->
            DayloChoiceChip(
                text = "#$tag",
                selected = chosen == tag,
                onClick = { onIntent(NotesIntent.ChooseTag(if (chosen == tag) null else tag)) },
                color = tagColor(tag),
                showDot = false,
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    confirmingDelete: Boolean,
    onClick: () -> Unit,
    onRequestDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = note.title.ifEmpty { note.body.lineSequence().firstOrNull().orEmpty() }.ifEmpty { stringResource(Res.string.notes_untitled) }
    val accent = note.tags.firstOrNull()?.let { tagColor(it) } ?: DayloSection.Notes.accent()
    val tilt = rememberDayloTiltState()
    val dissolve = remember(note.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    DayloTile(
        color = if (confirmingDelete) Daylo.colors.rose else accent,
        onClick = if (confirmingDelete) null else onClick,
        onClickLabel = stringResource(Res.string.notes_open, title),
        modifier = modifier
            .dayloDisintegrate { dissolve.value }
            .dayloTilt(tilt, subtle = true, enabled = note.pinned && !confirmingDelete),
    ) {
        if (confirmingDelete) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                DayloText(
                    stringResource(Res.string.note_delete_confirm),
                    style = Daylo.type.heading,
                    maxLines = 2,
                )
                DayloPillButton(
                    text = stringResource(Res.string.note_delete_yes),
                    onClick = {
                        scope.launch {
                            dissolve.animateTo(1f, tween(380))
                            onConfirmDelete()
                        }
                    },
                    color = Daylo.colors.rose,
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DayloPillButton(
                    text = stringResource(Res.string.note_cancel),
                    onClick = onCancelDelete,
                    color = Daylo.colors.surfaceAlt,
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayloIcon(if (note.kind == NoteKind.Link) DayloIcons.Link else DayloIcons.Note, contentDescription = null, tint = accent, size = 19.dp)
                Spacer(Modifier.weight(1f))
                if (note.pinned) DayloIcon(DayloIcons.Pin, contentDescription = stringResource(Res.string.notes_pinned), tint = accent, size = 16.dp)
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Daylo.colors.rose.copy(alpha = if (Daylo.colors.isDark) 0.16f else 0.10f))
                        .clickable(role = Role.Button, onClick = onRequestDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    DayloIcon(
                        DayloIcons.Trash,
                        contentDescription = stringResource(Res.string.notes_delete_cd, title),
                        tint = Daylo.colors.rose.copy(alpha = 0.85f),
                        size = 16.dp,
                    )
                }
            }
            DayloText(title, style = Daylo.type.heading, maxLines = 3)
            val detail = if (note.kind == NoteKind.Link) note.host else note.body.takeIf { note.title.isNotEmpty() }.orEmpty()
            if (detail.isNotEmpty()) DayloText(detail, style = Daylo.type.caption, color = Daylo.colors.textMuted, maxLines = 3)
            Spacer(Modifier.weight(1f))
            if (note.tags.isNotEmpty()) {
                DayloText(note.tags.joinToString(" ") { "#$it" }, style = Daylo.type.caption, color = accent, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AddButtons(onIntent: (NotesIntent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DayloPillButton(
            text = stringResource(Res.string.notes_new_note),
            onClick = { onIntent(NotesIntent.Add(NoteKind.Note)) },
            icon = DayloIcons.Plus,
            modifier = Modifier.weight(1f),
        )
        DayloPillButton(
            text = stringResource(Res.string.notes_new_link),
            onClick = { onIntent(NotesIntent.Add(NoteKind.Link)) },
            icon = DayloIcons.Link,
            color = DayloSection.Notes.color,
            modifier = Modifier.weight(1f),
        )
    }
}

private val tagColors = listOf(
    DayloSection.Notes.color,
    DayloSection.Reading.color,
    DayloSection.Water.color,
    DayloSection.Savings.color,
    DayloSection.Bills.color,
    DayloSection.Expenses.color,
    DayloSection.Workout.color,
    DayloSection.Medicine.color,
)

/** Each tag always gets the same color, on every phone. */
internal fun tagColor(tag: String): Color {
    val hash = tag.fold(7) { total, char -> (total * 31 + char.code) and 0x7FFFFFFF }
    return tagColors[hash % tagColors.size]
}
