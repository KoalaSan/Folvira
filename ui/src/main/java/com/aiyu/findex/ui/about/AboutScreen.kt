package com.aiyu.findex.ui.about

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aiyu.findex.ui.R
import com.aiyu.findex.ui.components.*
import com.aiyu.findex.ui.theme.Dimens

private const val UPSTREAM_REPO = "https://github.com/aiyu-ayaan/Findex"
private const val UPSTREAM_AUTHOR = "https://github.com/aiyu-ayaan"
private const val UPSTREAM_PORTFOLIO = "https://aiyu.co.in"

private data class Library(val name: String, val url: String, val license: String = "Apache-2.0")

/** Keep in sync with gradle/libs.versions.toml. */
private val libraries = listOf(
    Library("Kotlin", "https://github.com/JetBrains/kotlin"),
    Library("kotlinx.coroutines", "https://github.com/Kotlin/kotlinx.coroutines"),
    Library("kotlinx.serialization", "https://github.com/Kotlin/kotlinx.serialization"),
    Library("Jetpack Compose", "https://developer.android.com/jetpack/compose"),
    Library("Material 3 for Compose", "https://developer.android.com/jetpack/androidx/releases/compose-material3"),
    Library("AndroidX Core, Lifecycle, Activity, Navigation, DataStore, Room, WorkManager, SplashScreen", "https://developer.android.com/jetpack/androidx"),
    Library("Hilt", "https://github.com/google/dagger"),
    Library("Coil", "https://github.com/coil-kt/coil"),
    Library("Findex (upstream)", "https://github.com/aiyu-ayaan/Findex"),
    Library("AndroidX Media3", "https://github.com/androidx/media"),
    Library("Zip4j", "https://github.com/srikanth-lingala/zip4j"),
    Library("Apache Commons Compress", "https://commons.apache.org/proper/commons-compress/"),
    Library("XZ for Java", "https://tukaani.org/xz/java.html", "0BSD"),
    Library("7-Zip-JBinding-4Android", "https://github.com/omicronapps/7-Zip-JBinding-4Android", "LGPL-2.1"),
    Library("smbj", "https://github.com/hierynomus/smbj"),
    Library("JSch", "https://github.com/mwiede/jsch", "BSD-3-Clause"),
    Library("Apache Commons Net", "https://commons.apache.org/proper/commons-net/"),
    Library("NanoHTTPD (Share this phone web server)", "https://github.com/NanoHttpd/nanohttpd", "BSD-3-Clause"),
)

@Composable
fun AboutScreen(onBack: () -> Unit, onOpenAcknowledgements: () -> Unit) {
    val app = installedFolvira()
    val open = rememberFolviraLink()
    AboutScaffold(R.string.about_title, onBack) {
        item { FolviraHeader(app) }
        item {
            FolviraSection(stringResource(R.string.about_section_developer)) {
                FolviraInfo(stringResource(R.string.suite_maintainer_name), stringResource(R.string.suite_maintainer_role), Icons.Rounded.Person)
                FolviraAction(stringResource(R.string.about_github), "github.com/KoalaSan", Icons.Rounded.Code, { open(FOLVIRA_PROFILE) })
            }
        }
        item {
            FolviraSection(stringResource(R.string.about_section_app)) {
                FolviraAction(stringResource(R.string.about_source_code), "github.com/KoalaSan/Folvira", Icons.Rounded.Code, { open(FOLVIRA_REPO) })
                FolviraAction(stringResource(R.string.suite_release_notes), "GitHub Releases", Icons.Rounded.SystemUpdate, { open("$FOLVIRA_REPO/releases") })
                FolviraAction(stringResource(R.string.suite_privacy_title), stringResource(R.string.suite_privacy_subtitle), Icons.Rounded.PrivacyTip, { open(FOLVIRA_PRIVACY) })
            }
        }
        item {
            FolviraSection(stringResource(R.string.about_section_open_source)) {
                FolviraAction(stringResource(R.string.suite_license), "Apache-2.0", Icons.Rounded.Description, { open(FOLVIRA_LICENSE) })
                FolviraAction(stringResource(R.string.about_acknowledgements), stringResource(R.string.suite_credits_subtitle), Icons.Rounded.Description, onOpenAcknowledgements, destination = true)
            }
        }
    }
}

@Composable
fun AcknowledgementsScreen(onBack: () -> Unit) {
    val open = rememberFolviraLink()
    AboutScaffold(R.string.about_acknowledgements, onBack) {
        item {
            FolviraSection(stringResource(R.string.suite_original_project)) {
                FolviraInfo("Findex · aiyu-ayaan", stringResource(R.string.suite_upstream_role), Icons.Rounded.Person)
                FolviraAction("Findex", "github.com/aiyu-ayaan/Findex", Icons.Rounded.Code, { open(UPSTREAM_REPO) })
                FolviraAction(stringResource(R.string.about_github), "github.com/aiyu-ayaan", Icons.Rounded.Code, { open(UPSTREAM_AUTHOR) })
                FolviraAction(stringResource(R.string.about_portfolio), "aiyu.co.in", Icons.Rounded.Language, { open(UPSTREAM_PORTFOLIO) })
                FolviraAction(stringResource(R.string.suite_license), "Apache-2.0", Icons.Rounded.Description, { open(FOLVIRA_LICENSE) })
                FolviraAction(stringResource(R.string.suite_source_attribution), stringResource(R.string.suite_credits_subtitle), Icons.Rounded.Description, { open("$FOLVIRA_REPO/blob/master/docs/UPSTREAM.md") })
            }
        }
        item {
            FolviraSection(stringResource(R.string.about_section_open_source)) {
                for (lib in libraries) {
                    FolviraAction(lib.name, "${lib.license} · ${lib.url.removePrefix("https://")}", Icons.Rounded.Description, { open(lib.url) })
                }
            }
        }
    }
}

@Composable
private fun AboutScaffold(@StringRes title: Int, onBack: () -> Unit, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back)) } }
        )
    }) { padding ->
        LazyColumn(contentPadding = PaddingValues(start = readableGutter(), end = readableGutter(),
            top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + Dimens.xxl),
            verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}
