package com.aiyu.findex.qa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.aiyu.findex.core.update.Release
import com.aiyu.findex.core.update.ReleaseAsset
import com.aiyu.findex.core.update.UpdateState
import com.aiyu.findex.core.update.Version
import com.aiyu.findex.ui.theme.FindexTheme
import com.aiyu.findex.ui.update.UpdateDialog
import kotlinx.coroutines.delay
import java.io.File

/** Debug-only screenshot fixture. It never calls a network client, downloads or installs an APK. */
class UpdateSheetFixtureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val asset = ReleaseAsset("Synthetic-preview.apk", "", 0L)
        val release = Release(Version.parse("0.1.2")!!, "Synthetic preview", "Synthetic validation notes. No real download or install.", listOf(asset))
        setContent {
            FindexTheme(darkTheme = true) {
                var state by remember { mutableStateOf<UpdateState>(UpdateState.Available(release, asset)) }
                var attempt by remember { mutableIntStateOf(0) }
                LaunchedEffect(state) {
                    if (state is UpdateState.Downloading) {
                        delay(4000)
                        state = if (attempt == 1) UpdateState.Failed("Synthetic validation: interrupted connection")
                        else UpdateState.Ready(release, File(cacheDir, "synthetic-preview-not-an-apk"))
                    }
                }
                UpdateDialog(
                    state = state, installed = "0.1.1", canInstall = true,
                    onInstall = { if (state is UpdateState.Available) { attempt++; state = UpdateState.Downloading(release, .42f) } },
                    onRetry = { state = UpdateState.Available(release, asset) },
                    onDismiss = { finish() }
                )
            }
        }
    }
}
