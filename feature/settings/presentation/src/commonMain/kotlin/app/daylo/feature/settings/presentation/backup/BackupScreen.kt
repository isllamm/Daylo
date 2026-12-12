package app.daylo.feature.settings.presentation.backup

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
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.daylo.core.designsystem.component.DayloCard
import app.daylo.core.designsystem.component.DayloIconSquare
import app.daylo.core.designsystem.component.DayloIcons
import app.daylo.core.designsystem.component.DayloPasswordField
import app.daylo.core.designsystem.component.DayloPillButton
import app.daylo.core.designsystem.component.DayloSectionLabel
import app.daylo.core.designsystem.component.DayloSwitchRow
import app.daylo.core.designsystem.component.DayloText
import app.daylo.core.designsystem.component.DayloTopBar
import app.daylo.core.designsystem.component.LocalDayloToast
import app.daylo.core.designsystem.theme.Daylo
import app.daylo.core.designsystem.theme.DayloPalette
import app.daylo.core.ui.CollectEffects
import app.daylo.core.ui.DayloFormat
import app.daylo.core.ui.LocalAppLocale
import app.daylo.core.ui.dayMonthYear
import app.daylo.feature.settings.domain.model.BackupFailureReason
import app.daylo.feature.settings.domain.model.BackupWork
import app.daylo.feature.settings.domain.model.PassphraseError
import app.daylo.feature.settings.presentation.resources.Res
import app.daylo.feature.settings.presentation.resources.backup_cancel
import app.daylo.feature.settings.presentation.resources.backup_choose
import app.daylo.feature.settings.presentation.resources.backup_chosen
import app.daylo.feature.settings.presentation.resources.backup_error_match
import app.daylo.feature.settings.presentation.resources.backup_error_short
import app.daylo.feature.settings.presentation.resources.backup_intro
import app.daylo.feature.settings.presentation.resources.backup_last
import app.daylo.feature.settings.presentation.resources.backup_make
import app.daylo.feature.settings.presentation.resources.backup_monthly
import app.daylo.feature.settings.presentation.resources.backup_monthly_hint
import app.daylo.feature.settings.presentation.resources.backup_never
import app.daylo.feature.settings.presentation.resources.backup_open_failed
import app.daylo.feature.settings.presentation.resources.backup_passphrase
import app.daylo.feature.settings.presentation.resources.backup_passphrase_note
import app.daylo.feature.settings.presentation.resources.backup_problem_damaged
import app.daylo.feature.settings.presentation.resources.backup_problem_newer
import app.daylo.feature.settings.presentation.resources.backup_problem_not_backup
import app.daylo.feature.settings.presentation.resources.backup_problem_passphrase
import app.daylo.feature.settings.presentation.resources.backup_repeat
import app.daylo.feature.settings.presentation.resources.backup_restore
import app.daylo.feature.settings.presentation.resources.backup_restore_note
import app.daylo.feature.settings.presentation.resources.backup_restore_now
import app.daylo.feature.settings.presentation.resources.backup_restore_passphrase
import app.daylo.feature.settings.presentation.resources.backup_restored
import app.daylo.feature.settings.presentation.resources.backup_restoring
import app.daylo.feature.settings.presentation.resources.backup_save
import app.daylo.feature.settings.presentation.resources.backup_save_failed
import app.daylo.feature.settings.presentation.resources.backup_saved
import app.daylo.feature.settings.presentation.resources.backup_saving
import app.daylo.feature.settings.presentation.resources.backup_title
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BackupRoute(
    onBack: () -> Unit,
    viewModel: BackupViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toast = LocalDayloToast.current
    val language = LocalAppLocale.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            BackupEffect.Saved -> toast.show(getString(Res.string.backup_saved))
            BackupEffect.SaveFailed -> toast.show(getString(Res.string.backup_save_failed))
            BackupEffect.OpenFailed -> toast.show(getString(Res.string.backup_open_failed))
            is BackupEffect.Restored ->
                toast.show(getString(Res.string.backup_restored, DayloFormat.dayMonthYear(effect.backupDate, language)))
            BackupEffect.Back -> onBack()
        }
    }
    BackupScreen(state, viewModel::onIntent)
}

@Composable
fun BackupScreen(
    state: BackupState,
    onIntent: (BackupIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLocale.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val busy = state.work != null

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 8.dp, bottom = maxOf(keyboard, 24.dp) + 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { DayloTopBar(stringResource(Res.string.backup_title), onBack = { onIntent(BackupIntent.Back) }) }
        item {
            DayloCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    DayloIconSquare(DayloIcons.Lock, DayloPalette.Yellow)
                    Column(Modifier.weight(1f)) {
                        val last = state.lastBackup
                        DayloText(
                            if (last == null) stringResource(Res.string.backup_never)
                            else stringResource(Res.string.backup_last, DayloFormat.dayMonthYear(last, language)),
                            style = Daylo.type.heading,
                        )
                        DayloText(stringResource(Res.string.backup_intro), color = Daylo.colors.textMuted)
                    }
                }
            }
        }

        item { DayloSectionLabel(stringResource(Res.string.backup_make)) }
        item { SaveCard(state, busy, onIntent) }

        item { DayloSectionLabel(stringResource(Res.string.backup_restore)) }
        item { RestoreCard(state, busy, onIntent) }

        item {
            DayloCard {
                DayloSwitchRow(
                    title = stringResource(Res.string.backup_monthly),
                    subtitle = stringResource(Res.string.backup_monthly_hint),
                    checked = state.monthlyReminder,
                    onCheckedChange = { onIntent(BackupIntent.MonthlyReminder(it)) },
                )
            }
        }
    }
}

@Composable
private fun SaveCard(state: BackupState, busy: Boolean, onIntent: (BackupIntent) -> Unit) {
    val passphrase = remember { TextFieldState() }
    val repeat = remember { TextFieldState() }
    // A saved backup empties the boxes, so the passphrase does not stay on screen.
    LaunchedEffect(state.exportVersion) {
        if (state.exportVersion > 0) {
            passphrase.clearText()
            repeat.clearText()
        }
    }
    DayloCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloPasswordField(passphrase, stringResource(Res.string.backup_passphrase))
            DayloPasswordField(repeat, stringResource(Res.string.backup_repeat), imeAction = ImeAction.Done)
            when (state.exportError) {
                PassphraseError.TooShort -> ErrorText(stringResource(Res.string.backup_error_short))
                PassphraseError.NoMatch -> ErrorText(stringResource(Res.string.backup_error_match))
                null -> Unit
            }
            DayloText(stringResource(Res.string.backup_passphrase_note), style = Daylo.type.caption, color = Daylo.colors.textMuted)
            DayloPillButton(
                text = stringResource(if (state.work == BackupWork.Saving) Res.string.backup_saving else Res.string.backup_save),
                onClick = { onIntent(BackupIntent.Save(passphrase.text.toString(), repeat.text.toString())) },
                enabled = !busy,
                icon = DayloIcons.Download,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RestoreCard(state: BackupState, busy: Boolean, onIntent: (BackupIntent) -> Unit) {
    val passphrase = remember(state.restoreVersion) { TextFieldState() }
    DayloCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayloText(stringResource(Res.string.backup_restore_note), color = Daylo.colors.textMuted)
            val file = state.restoreFile
            if (file == null) {
                state.restoreError?.let { ErrorText(it.text()) }
                DayloPillButton(
                    text = stringResource(Res.string.backup_choose),
                    onClick = { onIntent(BackupIntent.ChooseFile) },
                    enabled = !busy,
                    icon = DayloIcons.Upload,
                    color = Daylo.colors.surfaceAlt,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                DayloText(stringResource(Res.string.backup_chosen, file), style = Daylo.type.heading, maxLines = 2)
                DayloPasswordField(passphrase, stringResource(Res.string.backup_restore_passphrase), imeAction = ImeAction.Done)
                state.restoreError?.let { ErrorText(it.text()) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayloPillButton(
                        text = stringResource(if (state.work == BackupWork.Restoring) Res.string.backup_restoring else Res.string.backup_restore_now),
                        onClick = { onIntent(BackupIntent.Restore(passphrase.text.toString())) },
                        enabled = !busy,
                        color = DayloPalette.Coral,
                        modifier = Modifier.weight(1f),
                    )
                    DayloPillButton(
                        text = stringResource(Res.string.backup_cancel),
                        onClick = { onIntent(BackupIntent.CancelRestore) },
                        enabled = !busy,
                        color = Daylo.colors.surfaceAlt,
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupFailureReason.text(): String = stringResource(
    when (this) {
        BackupFailureReason.NotABackup -> Res.string.backup_problem_not_backup
        BackupFailureReason.WrongPassphrase -> Res.string.backup_problem_passphrase
        BackupFailureReason.FromNewerApp -> Res.string.backup_problem_newer
        BackupFailureReason.Damaged -> Res.string.backup_problem_damaged
    },
)

@Composable
private fun ErrorText(text: String) {
    DayloText(text, style = Daylo.type.caption, color = DayloPalette.Coral)
}
