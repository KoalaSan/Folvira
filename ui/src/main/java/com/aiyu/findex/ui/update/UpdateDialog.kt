package com.aiyu.findex.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aiyu.findex.core.update.Release
import com.aiyu.findex.core.update.UpdateState
import com.aiyu.findex.core.update.Version
import com.aiyu.findex.ui.R

/** One shared updater controller; the manual destination temporarily owns the same panel. */
internal class UpdatePanelHost(
    val manualActive: MutableState<Boolean>,
    val canInstall: () -> Boolean,
    val onInstall: () -> Unit,
    val onRetry: () -> Unit,
    val onDismiss: () -> Unit
)
internal val LocalUpdatePanelHost = staticCompositionLocalOf<UpdatePanelHost?> { null }

private fun versionLabel(version: Version): String = "${version.major}.${version.minor}.${version.patch}" + when (version.stage) {
    Version.ALPHA -> "-alpha.${version.stageNumber}"
    Version.BETA -> "-beta.${version.stageNumber}"
    else -> ""
}

/** One bottom panel for the original verified updater. The repository owns download and install security. */
@Composable
fun UpdateDialog(
    state: UpdateState,
    installed: String,
    canInstall: Boolean,
    onInstall: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    if (state is UpdateState.Idle || state is UpdateState.UpToDate) return
    val release: Release? = when (state) {
        is UpdateState.Available -> state.release
        is UpdateState.Downloading -> state.release
        is UpdateState.Ready -> state.release
        else -> null
    }
    val busy = state is UpdateState.Checking || state is UpdateState.Downloading
    val liveBusy by rememberUpdatedState(busy)
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { target -> target != SheetValue.Hidden || !liveBusy })
    val statusText = stringResource(when (state) {
        UpdateState.Checking -> R.string.update_checking
        UpdateState.ManualUpToDate -> R.string.update_up_to_date
        is UpdateState.Downloading -> R.string.suite_update_status_downloading
        is UpdateState.Ready -> R.string.suite_update_status_ready
        is UpdateState.Failed -> R.string.update_failed
        else -> R.string.update_title
    })
    val statusIcon: ImageVector = when (state) {
        UpdateState.Checking -> Icons.Rounded.Refresh
        UpdateState.ManualUpToDate, is UpdateState.Ready -> Icons.Rounded.CheckCircle
        is UpdateState.Downloading -> Icons.Rounded.Downloading
        is UpdateState.Failed -> Icons.Rounded.ErrorOutline
        else -> Icons.Rounded.SystemUpdate
    }
    val isError = state is UpdateState.Failed
    val tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val badgeColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    ModalBottomSheet(onDismissRequest = { if (!busy) onDismiss() }, sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * .84f).dp)
                .verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(Modifier.size(88.dp), shape = RoundedCornerShape(30.dp), color = badgeColor) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(statusIcon, null, tint = tint, modifier = Modifier.size(44.dp))
                }
            }
            Text(statusText, color = tint, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(installed, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    if (release != null) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = MaterialTheme.colorScheme.primary)
                        Text(versionLabel(release.version), style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
            }
            when (state) {
                UpdateState.Checking -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                is UpdateState.Downloading -> {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.update_downloading, (state.progress * 100).toInt()),
                                style = MaterialTheme.typography.titleMedium)
                            LinearProgressIndicator(progress = { state.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                is UpdateState.Ready -> Text(stringResource(R.string.suite_update_ready_desc), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                is UpdateState.Failed -> Text(state.message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                is UpdateState.Available -> Text(stringResource(R.string.suite_update_available_desc), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                else -> Unit
            }
            // Actions are real. No pause, resume or background-cancel buttons are fabricated.
            if (!busy) {
                when (state) {
                    is UpdateState.Available, is UpdateState.Ready -> {
                        Button(onClick = onInstall, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(stringResource(when { state is UpdateState.Available -> R.string.update_now; !canInstall -> R.string.update_allow_install; else -> R.string.update_install }))
                        }
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.update_not_now))
                        }
                    }
                    is UpdateState.Failed -> {
                        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(stringResource(R.string.suite_update_retry))
                        }
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(android.R.string.cancel))
                        }
                    }
                    UpdateState.ManualUpToDate -> Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(android.R.string.ok))
                    }
                    else -> Unit
                }
            }
            if (release != null && release.notes.isNotBlank()) {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.update_whats_new), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        ReleaseNotes(release.notes, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
