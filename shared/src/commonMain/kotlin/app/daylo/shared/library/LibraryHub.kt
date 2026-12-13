package app.daylo.shared.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloIconButton
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloScreenHeader
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.feature.notes.presentation.NotesRoute
import app.daylo.feature.reading.presentation.ReadingRoute
import app.daylo.shared.navigation.AppKey
import app.daylo.shared.navigation.AppNavigator
import app.daylo.shared.navigation.AssistantOrigin
import app.daylo.shared.navigation.LibrarySegment
import app.daylo.shared.resources.Res
import app.daylo.shared.resources.assistant_open
import app.daylo.shared.resources.library_notes
import app.daylo.shared.resources.library_reading
import app.daylo.shared.resources.tab_library
import org.jetbrains.compose.resources.stringResource

/** The Library tab: Reading or Notes, picked at the top. */
@Composable
internal fun LibraryHub(navigator: AppNavigator) {
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DayloScreenHeader(
                title = stringResource(Res.string.tab_library),
                trailing = {
                    val origin = when (navigator.librarySegment) {
                        LibrarySegment.Reading -> AssistantOrigin.Reading
                        LibrarySegment.Notes -> AssistantOrigin.Notes
                    }
                    DayloIconButton(
                        icon = DayloIcons.Sparkle,
                        contentDescription = stringResource(Res.string.assistant_open),
                        onClick = { navigator.navigate(AppKey.Assistant(origin)) },
                    )
                },
            )
            DayloSegments(
                options = LibrarySegment.entries,
                selected = navigator.librarySegment,
                onSelect = { navigator.librarySegment = it },
                label = { segment ->
                    stringResource(
                        when (segment) {
                            LibrarySegment.Reading -> Res.string.library_reading
                            LibrarySegment.Notes -> Res.string.library_notes
                        },
                    )
                },
            )
        }
    }
    when (navigator.librarySegment) {
        LibrarySegment.Reading -> ReadingRoute(
            header = header,
            onAddBook = { navigator.navigate(AppKey.BookEdit(null)) },
            onOpenBook = { navigator.navigate(AppKey.BookEdit(it)) },
        )
        LibrarySegment.Notes -> NotesRoute(
            header = header,
            onAdd = { link -> navigator.navigate(AppKey.NoteEdit(null, startAsLink = link)) },
            onOpenNote = { navigator.navigate(AppKey.NoteEdit(it)) },
        )
    }
}
