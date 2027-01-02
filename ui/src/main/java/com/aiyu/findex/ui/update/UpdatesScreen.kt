package com.aiyu.findex.ui.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aiyu.findex.core.settings.SettingsRepository
import com.aiyu.findex.core.update.UpdateChannel
import com.aiyu.findex.core.update.UpdateRepository
import com.aiyu.findex.core.update.UpdateState
import com.aiyu.findex.ui.R
import com.aiyu.findex.ui.components.*
import com.aiyu.findex.ui.theme.Dimens
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UpdatesViewModel @Inject constructor(private val repo: SettingsRepository, private val updates: UpdateRepository) : ViewModel() {
    val settings = repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val state = updates.state
    val installedVersion = updates.installedName
    fun setAutoUpdate(on: Boolean) = viewModelScope.launch { repo.setAutoUpdate(on) }
    fun setChannel(channel: UpdateChannel) = viewModelScope.launch { repo.setUpdateChannel(channel) }
    fun checkNow(channel: UpdateChannel) = viewModelScope.launch {
        // Install runs through the global dialog, so a hand check must offer even a release put off with "Not now".
        repo.setDismissedUpdateVersion(null)
        updates.check(channel, manual = true)
    }
}

/** Existing update route, retaining the shared global dialog and verified installer. */
@Composable
fun UpdatesScreen(onBack: () -> Unit, viewModel: UpdatesViewModel = hiltViewModel()) {
    val loaded by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.state.collectAsStateWithLifecycle()
    val app = installedFolvira()
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.updates_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back)) } }
        )
    }) { padding ->
        val settings = loaded ?: return@Scaffold
        val channel = settings.updateChannel ?: UpdateChannel.forVersion(viewModel.installedVersion)
        LazyColumn(contentPadding = PaddingValues(start = readableGutter(), end = readableGutter(),
            top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + Dimens.xxl),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                FolviraHeader(app)
            }
            item {
                FolviraSection(stringResource(R.string.settings_updates)) {
                    FolviraToggle(stringResource(R.string.settings_auto_update), stringResource(R.string.settings_auto_update_desc),
                        Icons.Rounded.SystemUpdate, settings.autoUpdate, viewModel::setAutoUpdate)
                    ChannelSelector(channel, viewModel::setChannel)
                    val status = when (val u = updateState) {
                        UpdateState.Checking -> stringResource(R.string.update_checking)
                        UpdateState.UpToDate, UpdateState.ManualUpToDate -> stringResource(R.string.update_up_to_date)
                        is UpdateState.Available -> stringResource(R.string.update_available_row, u.release.name)
                        else -> stringResource(R.string.updates_current, viewModel.installedVersion)
                    }
                    FolviraAction(stringResource(R.string.settings_check_updates), status, Icons.Rounded.Refresh,
                        { viewModel.checkNow(channel) }, enabled = updateState != UpdateState.Checking && updateState !is UpdateState.Downloading)
                }
            }
        }
    }
}

@Composable
private fun ChannelSelector(selected: UpdateChannel, select: (UpdateChannel) -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceBright) {
        Column(Modifier.padding(16.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.settings_channel), style = MaterialTheme.typography.titleMedium)
            val labels = mapOf(UpdateChannel.STABLE to R.string.channel_stable, UpdateChannel.BETA to R.string.channel_beta, UpdateChannel.ALPHA to R.string.channel_alpha)
            for (option in UpdateChannel.entries) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected = selected == option, role = Role.RadioButton, onClick = { select(option) }),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(labels.getValue(option)), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    RadioButton(selected = selected == option, onClick = null)
                }
            }
        }
    }
}
