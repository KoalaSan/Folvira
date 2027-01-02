/* SPDX-License-Identifier: Apache-2.0 */
package com.aiyu.findex.ui.components

import android.content.pm.ApplicationInfo
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.drawable.toBitmap
import com.aiyu.findex.core.update.UpdateChannel
import com.aiyu.findex.ui.R

internal const val FOLVIRA_REPO = "https://github.com/KoalaSan/Folvira"
internal const val FOLVIRA_PROFILE = "https://github.com/KoalaSan"
internal const val FOLVIRA_PRIVACY = "$FOLVIRA_REPO/blob/master/docs/PRIVACIDAD.md"
internal const val FOLVIRA_LICENSE = "$FOLVIRA_REPO/blob/master/LICENSE"

internal data class InstalledFolvira(val version: String, val build: Long, val debug: Boolean)

@Composable
internal fun installedFolvira(): InstalledFolvira {
    val context = LocalContext.current
    return remember(context) {
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        InstalledFolvira(info?.versionName.orEmpty(), info?.let(PackageInfoCompat::getLongVersionCode) ?: 0L,
            (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0)
    }
}

@Composable
internal fun folviraChannelLabel(app: InstalledFolvira): String = stringResource(
    if (app.debug) R.string.suite_debug_build else when (UpdateChannel.forVersion(app.version)) {
        UpdateChannel.STABLE -> R.string.channel_stable
        UpdateChannel.BETA -> R.string.channel_beta
        UpdateChannel.ALPHA -> R.string.channel_alpha
    }
)

@Composable
internal fun FolviraHeader(app: InstalledFolvira) {
    val context = LocalContext.current
    val icon = remember(context) {
        runCatching { context.packageManager.getApplicationIcon(context.applicationInfo).toBitmap(112, 112).asImageBitmap() }.getOrNull()
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(Modifier.size(56.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(contentAlignment = Alignment.Center) {
                    if (icon == null) Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(32.dp))
                    else Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(48.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                Text(stringResource(R.string.suite_app_purpose), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.about_version_build, app.version, app.build), style = MaterialTheme.typography.labelLarge)
                Text(folviraChannelLabel(app), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
internal fun FolviraSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() })
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
        }
    }
}

@Composable
internal fun FolviraAction(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit, destination: Boolean = false, enabled: Boolean = true, modifier: Modifier = Modifier) =
    FolviraRow(title, subtitle, icon, modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick), enabled) {
        if (destination) Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }

@Composable
internal fun FolviraInfo(title: String, subtitle: String, icon: ImageVector) =
    FolviraRow(title, subtitle, icon)

@Composable
internal fun FolviraToggle(title: String, subtitle: String, icon: ImageVector, checked: Boolean,
    onChange: (Boolean) -> Unit, enabled: Boolean = true) =
    FolviraRow(title, subtitle, icon, Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange), enabled) {
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }

@Composable
private fun FolviraRow(
    title: String, subtitle: String, icon: ImageVector, modifier: Modifier = Modifier,
    enabled: Boolean = true, trailing: @Composable (() -> Unit)? = null
) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceBright) {
        Row(
            modifier.then(Modifier.fillMaxWidth()).heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(Modifier.size(40.dp).alpha(if (enabled) 1f else .38f), shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, modifier = Modifier.size(24.dp)) }
            }
            Column(Modifier.weight(1f).alpha(if (enabled) 1f else .38f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            trailing?.invoke()
        }
    }
}

@Composable
internal fun rememberFolviraLink(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) { { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }; Unit } }
}
