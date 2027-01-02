package com.aiyu.findex

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.aiyu.findex.core.settings.AppLocale
import com.aiyu.findex.core.settings.SettingsRepository
import com.aiyu.findex.core.vault.VaultSession
import com.aiyu.findex.ui.FindexApp
import com.aiyu.findex.ui.navigation.LaunchRequests
import com.aiyu.findex.ui.util.hasStorageAccess
import com.aiyu.findex.ui.util.hasNotificationAccess
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import es.koalasan.suite.report.SuiteReports

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var vaultSession: VaultSession
    @Inject lateinit var settingsRepo: SettingsRepository
    private val crashDialogs = mutableListOf<Dialog>()
    private val crashOfferVisible = MutableStateFlow(false)
    private var crashCheck: Job? = null

    // Per activity: another app's "Open with" starts a fresh instance in its own task, and a shared state
    // would let an older Findex instance consume the request instead.
    private val externalIntents = MutableStateFlow<Intent?>(null)

    // Read on the main thread only, by the splash screen's pre-draw check.
    private var contentReady = false

    override fun attachBaseContext(base: Context) = super.attachBaseContext(AppLocale.wrap(base))

    override fun onCreate(savedInstanceState: Bundle?) {
        // Hold the system splash until real content is ready, instead of flashing an empty surface.
        installSplashScreen().apply {
            setKeepOnScreenCondition { !contentReady }
            setOnExitAnimationListener { provider ->
                // Leave as soon as content is ready; waiting out the 950ms logo animation held every start.
                val exit = AnimationUtils.loadInterpolator(this@MainActivity, R.interpolator.emphasized_accelerate)
                // The icon is its own surface on API 31+, so it does not inherit the parent's alpha.
                provider.iconView.animate()
                    .alpha(0f).scaleX(0.9f).scaleY(0.9f)
                    .setDuration(SPLASH_EXIT_MS)
                    .setInterpolator(exit)
                provider.view.animate()
                    .alpha(0f)
                    .setDuration(SPLASH_EXIT_MS)
                    .setInterpolator(exit)
                    .withEndAction { provider.remove() }
            }
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FindexApp(onReady = { contentReady = true }, externalIntents = externalIntents, crashOfferVisible = crashOfferVisible) }
        if (savedInstanceState == null) forwardFolder(intent)
    }

    override fun onPostResume() {
        super.onPostResume()
        crashCheck?.cancel()
        crashCheck = lifecycleScope.launch {
            // Wait for the real app content and existing permission onboarding. Never interrupt setup.
            repeat(60) { if (!contentReady) delay(50) }
            if (!contentReady || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
                isFinishing || isDestroyed || crashDialogs.isNotEmpty()) return@launch
            val settings = settingsRepo.settings.first()
            // Exactly the same eligibility as FindexNavigation's HomeRoute. Users with
            // pre-granted permissions may never have written onboarding_done.
            if (!hasStorageAccess() || (!settings.onboardingDone && !hasNotificationAccess())) return@launch
            SuiteReports.offerPending(this@MainActivity, "KoalaSan/Folvira") { dialog ->
                crashDialogs.add(dialog)
                crashOfferVisible.value = true
                dialog.setOnDismissListener {
                    crashDialogs.remove(dialog)
                    crashOfferVisible.value = crashDialogs.isNotEmpty()
                }
            }
        }
    }

    override fun onStop() {
        crashCheck?.cancel()
        // A system/background dismissal is not a user's acknowledgement.
        crashDialogs.toList().forEach { it.dismiss() }
        crashDialogs.clear()
        crashOfferVisible.value = false
        super.onStop()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        vaultSession.lockIfNotInExternalFlow()
    }

    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        super.onTopResumedActivityChanged(isTopResumedActivity)
        if (!isTopResumedActivity) vaultSession.lockIfNotInExternalFlow()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vaultSession.lockIfNotInExternalFlow()
        forwardFolder(intent)
    }

    /** Shortcuts, "Open with" and "Save to Findex" go to this activity's NavHost as is. */
    private fun forwardFolder(intent: Intent?) {
        val fromShortcut = intent?.hasExtra(LaunchRequests.EXTRA_FOLDER_PATH) == true || intent?.hasExtra(LaunchRequests.EXTRA_SCREEN) == true
        if (fromShortcut || intent?.action in EXTERNAL_ACTIONS) externalIntents.value = intent
    }

    private companion object {
        const val SPLASH_EXIT_MS = 200L // M3 emphasized accelerate exit duration
        val EXTERNAL_ACTIONS = setOf(LaunchRequests.ACTION_OPEN_PLAYER, Intent.ACTION_VIEW, Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)
    }
}
