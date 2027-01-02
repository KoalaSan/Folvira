package com.aiyu.findex.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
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
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.PrivacyTip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aiyu.findex.core.model.ThemeMode
import com.aiyu.findex.core.settings.AppLocale
import com.aiyu.findex.core.settings.SettingsRepository
import com.aiyu.findex.core.update.UpdateRepository
import com.aiyu.findex.ui.R
import com.aiyu.findex.ui.components.*
import com.aiyu.findex.ui.theme.Dimens
import com.aiyu.findex.ui.theme.isDark
import dagger.hilt.android.lifecycle.HiltViewModel
import es.koalasan.suite.report.SuiteReports
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(private val repo: SettingsRepository, updates: UpdateRepository) : ViewModel() {
    val installedVersion = updates.installedName

    val settings = repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { repo.setThemeMode(mode) }
    fun setDynamic(on: Boolean) = viewModelScope.launch { repo.setDynamicColor(on) }
    fun setAmoled(on: Boolean) = viewModelScope.launch { repo.setAmoled(on) }
    fun setHidden(on: Boolean) = viewModelScope.launch { repo.setShowHidden(on) }
    fun setStorageHistory(on: Boolean) = viewModelScope.launch { repo.setStorageHistory(on) }
    fun setGrid(on: Boolean) = viewModelScope.launch { repo.setGridView(on) }
    fun setDeletePermanently(on: Boolean) = viewModelScope.launch { repo.setDeletePermanently(on) }
    fun setBuiltInViewers(on: Boolean) = viewModelScope.launch { repo.setBuiltInViewers(on) }
    fun setCleanupReminder(on: Boolean) = viewModelScope.launch { repo.setCleanupReminder(on) }
    fun rated() = viewModelScope.launch { repo.setRated() }
    fun setAnalytics(on: Boolean) = viewModelScope.launch { repo.setAnalytics(on) }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenLanguage: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val loaded by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentLanguage = AppLocale.current(context)
    val app = installedFolvira()
    val open = rememberFolviraLink()

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.nav_settings)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back)) } }
        )
    }) { padding ->
        val settings = loaded ?: return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(start = readableGutter(), end = readableGutter(),
                top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + Dimens.xxl),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { FolviraHeader(app) }
            item {
                FolviraSection(stringResource(R.string.settings_appearance)) {
                    ThemeSelection(settings.themeMode, viewModel::setTheme)
                    FolviraToggle(stringResource(R.string.settings_amoled), stringResource(R.string.settings_amoled_desc),
                        Icons.Rounded.NightsStay, settings.amoled, viewModel::setAmoled, enabled = settings.themeMode.isDark())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        FolviraToggle(stringResource(R.string.settings_dynamic_color), stringResource(R.string.settings_dynamic_color_desc),
                            Icons.Rounded.Palette, settings.dynamicColor, viewModel::setDynamic)
                    }
                    FolviraAction(stringResource(R.string.settings_language),
                        if (currentLanguage.isEmpty()) stringResource(R.string.settings_language_system) else AppLocale.nativeName(currentLanguage),
                        Icons.Rounded.Language, onOpenLanguage, destination = true)
                }
            }
            item {
                FolviraSection(stringResource(R.string.settings_files)) {
                    FolviraToggle(stringResource(R.string.show_hidden_files), stringResource(R.string.settings_show_hidden_desc), Icons.Rounded.Visibility, settings.showHidden, viewModel::setHidden)
                    FolviraToggle(stringResource(R.string.settings_grid), stringResource(R.string.settings_grid_desc), Icons.Rounded.GridView, settings.gridView, viewModel::setGrid)
                    FolviraToggle(stringResource(R.string.settings_builtin_viewers), stringResource(R.string.settings_builtin_viewers_desc), Icons.Rounded.Preview, settings.builtInViewers, viewModel::setBuiltInViewers)
                    FolviraToggle(stringResource(R.string.settings_delete_permanently), stringResource(R.string.settings_delete_permanently_desc), Icons.Rounded.DeleteForever, settings.deletePermanently, viewModel::setDeletePermanently)
                    FolviraToggle(stringResource(R.string.settings_storage_history), stringResource(R.string.settings_storage_history_desc), Icons.Rounded.History, settings.storageHistory, viewModel::setStorageHistory)
                    FolviraToggle(stringResource(R.string.settings_cleanup_reminder), stringResource(R.string.settings_cleanup_reminder_desc), Icons.Rounded.CleaningServices, settings.cleanupReminder, viewModel::setCleanupReminder)
                }
            }
            item {
                FolviraSection(stringResource(R.string.settings_updates)) {
                    FolviraAction(stringResource(R.string.suite_github_updates), stringResource(R.string.settings_updates_subtitle),
                        Icons.Rounded.SystemUpdate, onOpenUpdates, destination = true)
                }
            }
            item {
                FolviraSection(stringResource(R.string.suite_diagnostics_privacy)) {
                    FolviraAction(stringResource(R.string.report_problem), stringResource(R.string.report_problem_desc), Icons.Rounded.Feedback,
                        { context.findActivity()?.let { SuiteReports.show(it, "KoalaSan/Folvira") } })
                    FolviraAction(stringResource(R.string.suite_privacy_title), stringResource(R.string.suite_privacy_subtitle), Icons.Rounded.PrivacyTip,
                        { open(FOLVIRA_PRIVACY) })
                }
            }
            item {
                FolviraSection(stringResource(R.string.settings_about)) {
                    FolviraAction(stringResource(R.string.about_title), stringResource(R.string.suite_about_subtitle, app.version),
                        Icons.Rounded.Info, onOpenAbout, destination = true)
                }
            }
        }
    }
}

@Composable
private fun ThemeSelection(selected: ThemeMode, select: (ThemeMode) -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceBright) {
        Column(Modifier.padding(16.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
            val choices = listOf(
                Triple(ThemeMode.SYSTEM, R.string.settings_theme_system, Icons.Rounded.Contrast),
                Triple(ThemeMode.LIGHT, R.string.settings_theme_light, Icons.Rounded.LightMode),
                Triple(ThemeMode.DARK, R.string.settings_theme_dark, Icons.Rounded.DarkMode)
            )
            for ((mode, title, icon) in choices) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected = selected == mode, role = Role.RadioButton, onClick = { select(mode) }),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(icon, null)
                    Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    RadioButton(selected = selected == mode, onClick = null)
                }
            }
        }
    }
}

// Compose may wrap the Activity when applying the app's selected locale.
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> if (baseContext === this) null else baseContext.findActivity()
    else -> null
}
