package app.daylo.core.designsystem.gallery

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloAddButton
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloProgressRing
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.DayloToastHost
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.rememberDayloToastState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.DayloShapes

/**
 * Every Daylo component on one screen, for checking the look in light, dark, English and Arabic.
 * Debug builds only (Settings > Design system). Sample text here is not translated on purpose.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayloGalleryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val toast = rememberDayloToastState()
    var period by remember { mutableStateOf("Week") }
    val name = rememberTextFieldState()
    var progress by remember { mutableFloatStateOf(0.62f) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = LocalTabBarInset.current

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = bottom + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { DayloTopBar("Design system", onBack) }

            item { DayloSectionLabel("Colors") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayloSection.entries.forEach { section ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(56.dp).clip(DayloShapes.square).background(section.color))
                            DayloText(section.name, style = Daylo.type.caption, color = Daylo.colors.textMuted)
                        }
                    }
                }
            }

            item { DayloSectionLabel("Type") }
            item {
                Column {
                    DayloText("Display 40", style = Daylo.type.display)
                    DayloText("Title 32 · عنوان", style = Daylo.type.title)
                    DayloText("Heading 17 · فقرة", style = Daylo.type.heading)
                    DayloText("Body 15. Drink water, take your pills. اشرب ماء وخذ دواءك.")
                    DayloText("Label 13", style = Daylo.type.label)
                    DayloText("Caption 12", style = Daylo.type.caption, color = Daylo.colors.textMuted)
                }
            }

            item { DayloSectionLabel("Tiles") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DayloTile(DayloSection.Water.color, Modifier.weight(1f), onClick = { toast.show("Water tile") }) {
                        DayloText("Water", style = Daylo.type.label)
                        DayloText("1,250 ml", style = Daylo.type.title)
                        DayloProgressBar(progress)
                    }
                    DayloTile(DayloSection.Medicine.color, Modifier.weight(1f), onClick = { toast.show("Medicine tile") }) {
                        DayloText("Medicine", style = Daylo.type.label)
                        DayloProgressRing(progress, DayloPalette.Ink, size = 72.dp, stroke = 8.dp) {
                            DayloText("2/3", style = Daylo.type.heading)
                        }
                    }
                }
            }

            item { DayloSectionLabel("Buttons") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayloPillButton("Save", onClick = { toast.show("Saved") })
                    DayloPillButton("Add", onClick = { progress = (progress + 0.1f) % 1.01f }, icon = DayloIcons.Plus, color = DayloPalette.Lime)
                    DayloPillButton("Disabled", onClick = {}, enabled = false)
                    DayloAddButton("Add", onClick = { toast.show("Add") })
                }
            }

            item { DayloSectionLabel("Segments and chips") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayloSegments(listOf("Day", "Week", "Month"), period, { period = it }, label = { it })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayloChip("Refill soon", DayloPalette.Coral)
                        DayloChip("Due in 3 days", DayloPalette.Yellow)
                        DayloChip("Done", DayloPalette.Green)
                    }
                }
            }

            item { DayloSectionLabel("Card with list") }
            item {
                DayloCard {
                    DayloListRow("Vitamin D", subtitle = "08:00 · 1 pill", leading = { DayloIconSquare(DayloIcons.Pill, DayloSection.Medicine.color) })
                    DayloListRow("Internet", subtitle = "EGP 650 / month", leading = { DayloIconSquare(DayloIcons.Bill, DayloSection.Bills.color) }, showDivider = true)
                    DayloListRow("Atomic Habits", subtitle = "Page 120 of 320", leading = { DayloIconSquare(DayloIcons.Book, DayloSection.Reading.color) }, showDivider = true, onClick = { toast.show("Book") })
                }
            }

            item { DayloSectionLabel("Text field") }
            item { DayloTextField(name, placeholder = "Name") }

            item { DayloSectionLabel("Empty state") }
            item {
                DayloCard {
                    DayloEmptyState(
                        icon = DayloIcons.Note,
                        color = DayloSection.Notes.color,
                        title = "No notes yet",
                        body = "Save a link or a thought and it shows up here.",
                        actionText = "Add note",
                        onAction = { toast.show("Add note") },
                    )
                }
            }

            item { Box(Modifier.fillMaxWidth().padding(8.dp)) { DayloText("Ink on white", color = Color.Unspecified) } }
        }
        DayloToastHost(toast, Modifier.align(Alignment.BottomCenter).padding(bottom = bottom + 12.dp))
    }
}
