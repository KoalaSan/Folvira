package com.aiyu.findex

import android.content.Intent
import android.app.LocaleManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

/** Exercises the actual Home -> Settings navigation on a disposable debug emulator. */
@RunWith(AndroidJUnit4::class)
class FolviraSettingsFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    private val evidence = File(context.getExternalFilesDir(null), "suite-settings").apply { mkdirs() }

    private fun swipeDownPage() {
        device.swipe(device.displayWidth / 2, device.displayHeight * 4 / 5,
            device.displayWidth / 2, device.displayHeight / 4, 25)
        device.waitForIdle(1_000)
    }
    private fun toTop() {
        repeat(5) {
            device.swipe(device.displayWidth / 2, device.displayHeight / 4,
                device.displayWidth / 2, device.displayHeight * 4 / 5, 23)
            device.waitForIdle(800)
        }
    }
    private fun text(label: String, scroll: Boolean = true): UiObject2 {
        repeat(if (scroll) 12 else 1) {
            val pattern = Pattern.compile(Pattern.quote(label), Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
            val node = device.wait(Until.findObject(By.text(label)), 1_000)
                ?: device.findObject(By.text(Pattern.compile(".*" + pattern.pattern() + ".*", pattern.flags())))
            if (node != null && node.visibleBounds.height() > 0) return node
            if (scroll) swipeDownPage()
        }
        throw AssertionError("Missing visible text: $label")
    }
    private fun click(label: String) {
        text(label).click()
        device.waitForIdle(1_000)
    }
    private fun checked(label: String): Boolean {
        var node: UiObject2? = text(label)
        repeat(6) {
            val current = node ?: return@repeat
            if (current.isCheckable) return current.isChecked
            node = current.parent
        }
        throw AssertionError("No accessible checkable row: $label")
    }
    private fun snapshot(name: String) {
        device.waitForIdle(1_500)
        assertTrue(device.takeScreenshot(File(evidence, "$name.png")))
    }
    private fun openSettings(label: String) {
        val button = device.wait(Until.findObject(By.desc(label)), 15_000)
            ?: throw AssertionError("Home settings entry not found: $label")
        button.click()
        device.waitForIdle(1_500)
    }

    private fun waitForSafeUpdateClose(): UiObject2 {
        repeat(65) {
            // The currently published version is normally up to date; an offline check
            // may fail, and a later public release may be offered. Never install here.
            val safe = device.findObject(By.text(Pattern.compile("(?i)^(ok|cancel|later)$")))
            if (safe != null) return safe
            if (it == 2 || it == 20 || it == 40) snapshot("10-update-check-attempt-$it")
            if (it == 20 || it == 40) swipeDownPage()
            Thread.sleep(1000)
        }
        throw AssertionError("Manual update check did not produce its bottom panel")
    }

    @Test fun settingsAboutCreditsAndPersistentOptions() {
        assertTrue("Validation package only", context.packageName.endsWith(".debug"))
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        openSettings("Settings")
        text("Folvira", false); text("Version 0.1.1", false)
        click("Light")
        toTop(); snapshot("01-settings-light")

        val oldHidden = checked("Show hidden files")
        click("Show hidden files")
        assertNotEquals("Switch actually changes", oldHidden, checked("Show hidden files"))
        device.pressBack()
        openSettings("Settings")
        assertNotEquals("Switch persisted after navigation", oldHidden, checked("Show hidden files"))
        click("Show hidden files")
        assertEquals(oldHidden, checked("Show hidden files"))
        toTop(); click("Dark"); toTop(); snapshot("02-settings-dark")

        click("GitHub updates")
        text("Automatic updates", false)
        text("Check for updates")
        snapshot("09-updates-settings")
        val manualAction = device.wait(Until.findObject(By.res("folvira_check_updates")), 10_000)
            ?: throw AssertionError("Accessible manual update action is missing")
        assertTrue("Manual update action clickable", manualAction.isClickable)
        manualAction.click()
        val updateClose = waitForSafeUpdateClose()
        snapshot("10-update-check-result")
        updateClose.click()
        device.wait(Until.gone(By.text(Pattern.compile("(?i)^(ok|cancel|later)$"))), 10_000)
        device.waitForIdle(1_000)
        val updateBack = device.wait(Until.findObject(By.desc("Back")), 10_000)
            ?: throw AssertionError("Updates back action unavailable after closing the panel")
        updateBack.click()
        text("Settings", false)
        click("Report a problem")
        text("Preview", false)
        text("Crash history", false)
        device.pressBack()
        // Open the existing About route; no external links are opened by the test.
        click("About Folvira")
        text("Nicolás Rivas (@KoalaSan)", false)
        text("Open-source license")
        snapshot("03-about-dark")
        click("Acknowledgements")
        text("Findex · aiyu-ayaan", false)
        text("Apache-2.0")
        snapshot("04-original-credits")
        device.pressBack()
        device.pressBack()
        toTop()
        click("Language")
        click("Español")
        // On API 33+ locale changes recreate the activity asynchronously. Wait for the
        // actual per-app locale setting, then enter Settings again through Home.
        if (Build.VERSION.SDK_INT >= 33) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            var applied = false
            repeat(30) {
                val locales = localeManager.applicationLocales
                if (!locales.isEmpty && locales[0].language == "es") { applied = true; return@repeat }
                Thread.sleep(500)
            }
            assertTrue("Spanish locale actually applied", applied)
        }
        device.waitForIdle(3_000)
        context.startActivity(intent)
        openSettings("Ajustes")
        toTop()
        text("Ajustes", false); text("Apariencia")
        snapshot("05-ajustes-es")
        click("Acerca de Folvira")
        text("Nicolás Rivas (@KoalaSan)")
        snapshot("06-acerca-es")
    }
}
