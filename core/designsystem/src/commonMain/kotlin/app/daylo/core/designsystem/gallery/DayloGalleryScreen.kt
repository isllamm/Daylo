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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.daylo.core.designsystem.component.DayloAddButton
import app.daylo.core.designsystem.component.DayloAiOrb
import app.daylo.core.designsystem.component.DayloAutoSkeleton
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloChip
import app.daylo.core.designsystem.component.DayloEmptyState
import app.daylo.core.designsystem.component.DayloFoilStyle
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloListRow
import app.daylo.core.designsystem.component.DayloLoadingCards
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloProgressBar
import app.daylo.core.designsystem.component.DayloProgressRing
import app.daylo.core.designsystem.component.DayloRollingNumber
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloStepper
import app.daylo.core.designsystem.component.DayloStreamingText
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloTimeField
import app.daylo.core.designsystem.component.DayloToggleChip
import app.daylo.core.designsystem.component.DayloTypewriterText
import app.daylo.core.designsystem.component.DayloSegments
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTextField
import app.daylo.core.designsystem.component.DayloTile
import app.daylo.core.designsystem.component.DayloToastHost
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalTabBarInset
import app.daylo.core.designsystem.component.dayloBreathing
import app.daylo.core.designsystem.component.dayloConfetti
import app.daylo.core.designsystem.component.dayloFloating
import app.daylo.core.designsystem.component.dayloFoil
import app.daylo.core.designsystem.component.dayloGlowBorder
import app.daylo.core.designsystem.component.dayloMeshGradient
import app.daylo.core.designsystem.component.dayloPop
import app.daylo.core.designsystem.component.dayloPulse
import app.daylo.core.designsystem.component.dayloShake
import app.daylo.core.designsystem.component.dayloShockwave
import app.daylo.core.designsystem.component.dayloTextShine
import app.daylo.core.designsystem.component.dayloTilt
import app.daylo.core.designsystem.component.rememberDayloConfettiState
import app.daylo.core.designsystem.component.rememberDayloShockwaveState
import app.daylo.core.designsystem.component.rememberDayloTiltState
import app.daylo.core.designsystem.component.rememberDayloToastState
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.designsystem.theme.DayloSection
import app.daylo.core.designsystem.theme.DayloShapes
import app.daylo.core.designsystem.theme.accent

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
    var time by remember { mutableStateOf(8 to 0) }
    var timeOpen by remember { mutableStateOf(false) }
    var glasses by remember { mutableIntStateOf(2500) }
    var remind by remember { mutableStateOf(true) }
    var days by remember { mutableStateOf(setOf(0, 2, 4)) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = LocalTabBarInset.current

    val confetti = rememberDayloConfettiState()
    var shakeCount by remember { mutableIntStateOf(0) }
    var popActive by remember { mutableStateOf(false) }
    var showSkeleton by remember { mutableStateOf(false) }
    val tilt = rememberDayloTiltState()
    val shockwave = rememberDayloShockwaveState()

    Box(modifier.fillMaxSize().dayloConfetti(confetti)) {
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
                    DayloTile(DayloSection.Water.accent(), Modifier.weight(1f), onClick = { toast.show("Water tile") }) {
                        DayloText("Water", style = Daylo.type.label)
                        DayloText("1,250 ml", style = Daylo.type.title)
                        DayloProgressBar(progress, color = DayloSection.Water.accent())
                    }
                    DayloTile(DayloSection.Medicine.accent(), Modifier.weight(1f), onClick = { toast.show("Medicine tile") }) {
                        DayloText("Medicine", style = Daylo.type.label)
                        DayloProgressRing(progress, DayloSection.Medicine.accent(), size = 72.dp, stroke = 8.dp) {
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

            item { DayloSectionLabel("Time") }
            item {
                DayloTimeField(
                    hour = time.first,
                    minute = time.second,
                    onTimeChange = { hour, minute -> time = hour to minute },
                    expanded = timeOpen,
                    onExpandedChange = { timeOpen = it },
                    label = "Reminder",
                )
            }

            item { DayloSectionLabel("Stepper, switch and day chips") }
            item {
                DayloStepper(value = glasses, onValueChange = { glasses = it }, valueText = "$glasses ml", range = 500..6000, step = 250, label = "Daily goal")
            }
            item {
                DayloCard { DayloSwitchRow("Remind me", checked = remind, onCheckedChange = { remind = it }, subtitle = "Every 2 hours") }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEachIndexed { index, letter ->
                        DayloToggleChip(letter, selected = index in days, onSelectedChange = { on -> days = if (on) days + index else days - index })
                    }
                }
            }

            item { DayloSectionLabel("Glint effects showcase") }
            item {
                val orbColors = listOf(Daylo.colors.sage, Daylo.colors.cobalt, Daylo.colors.iris)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .dayloShockwave(shockwave)
                            .dayloTilt(tilt, subtle = false)
                            .clip(DayloShapes.tile)
                            .dayloMeshGradient(listOf(Daylo.colors.surface, Daylo.colors.iris.copy(alpha = 0.25f), Daylo.colors.cobalt.copy(alpha = 0.25f)))
                            .dayloFoil(tilt, style = DayloFoilStyle.Prism, intensity = 0.45f)
                            .padding(18.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            DayloAiOrb(colors = orbColors, modifier = Modifier.size(40.dp).dayloBreathing(), active = true)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                DayloTypewriterText("Calm, alive, offline.", style = Daylo.type.heading, color = Daylo.colors.text)
                                DayloStreamingText("Mesh + Tilt + Foil + Shockwave + Orb", style = Daylo.type.caption, color = Daylo.colors.textMuted)
                            }
                        }
                    }
                    DayloCard(Modifier.dayloGlowBorder(DayloShapes.card, orbColors, enabled = true).dayloShake(shakeCount.takeIf { it > 0 })) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DayloIconSquare(DayloIcons.Sparkle, Daylo.colors.amber, modifier = Modifier.dayloFloating())
                            Column(Modifier.weight(1f)) {
                                DayloText("Thinking…", style = Daylo.type.heading, modifier = Modifier.dayloTextShine(enabled = true))
                                DayloRollingNumber(
                                    value = glasses.toLong(),
                                    style = Daylo.type.title,
                                    color = Daylo.colors.cobalt,
                                    format = { "$it ml" },
                                )
                            }
                            DayloIconSquare(DayloIcons.Alarm, Daylo.colors.rose, modifier = Modifier.dayloPulse())
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayloPillButton("Wave", onClick = { shockwave.trigger() }, color = Daylo.colors.cobalt, compact = true)
                        DayloPillButton("Pop", onClick = { popActive = !popActive }, color = Daylo.colors.sage, compact = true, modifier = Modifier.dayloPop(popActive, orbColors))
                        DayloPillButton("Shake", onClick = { shakeCount++ }, color = Daylo.colors.rose, compact = true)
                        DayloPillButton("Confetti", onClick = { confetti.celebrate() }, color = Daylo.colors.amber, compact = true)
                        DayloPillButton(if (showSkeleton) "Hide skeleton" else "Skeleton", onClick = { showSkeleton = !showSkeleton }, color = Daylo.colors.surfaceAlt, compact = true)
                    }
                    DayloAutoSkeleton(loading = showSkeleton) {
                        DayloCard {
                            DayloListRow("AutoSkeleton preview", subtitle = "Inferred straight from layout", leading = { DayloIconSquare(DayloIcons.Check, Daylo.colors.sage) })
                        }
                    }
                    if (showSkeleton) {
                        DayloLoadingCards(count = 2)
                    }
                }
            }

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
