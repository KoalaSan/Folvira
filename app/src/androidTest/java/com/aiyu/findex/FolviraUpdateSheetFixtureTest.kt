package com.aiyu.findex

import android.app.LocaleManager
import android.content.Intent
import android.os.Build
import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.aiyu.findex.qa.UpdateSheetFixtureActivity
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Debug-only synthetic panels: verifies actual bottom-sheet composition and click paths, not APK verification. */
@RunWith(AndroidJUnit4::class)
class FolviraUpdateSheetFixtureTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val evidence = File(context.getExternalFilesDir(null), "suite-settings").apply { mkdirs() }
    private fun has(label: String) = device.wait(Until.hasObject(By.textContains(label)), 12_000)
    private fun click(label: String) {
        val target = device.wait(Until.findObject(By.text(label)), 10_000)
            ?: throw AssertionError("Missing sheet action: $label")
        target.click()
    }
    private fun snapshot(name: String) { assertTrue(device.takeScreenshot(File(evidence, "$name.png"))) }
    private fun scroll(down: Boolean) {
        val top = device.displayHeight * 4 / 10
        val bottom = device.displayHeight * 8 / 10
        device.swipe(device.displayWidth/2, if (down) bottom else top, device.displayWidth/2, if (down) top else bottom, 25)
        device.waitForIdle(800)
    }

    @Test fun availableDownloadingFailureRetryAndReadyPanels() {
        assertTrue(context.packageName.endsWith(".debug"))
        if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("en")
        context.startActivity(Intent(context, UpdateSheetFixtureActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertTrue(has("Update available"))
        assertTrue(has("0.1.1"))
        assertTrue(has("0.1.2"))
        snapshot("11-update-available-fixture")
        if (!device.hasObject(By.textContains("Synthetic validation notes"))) scroll(true)
        assertTrue(has("Synthetic validation notes"))
        if (!device.hasObject(By.text("Update now"))) scroll(false)
        click("Update now")
        assertTrue(has("Downloading update"))
        snapshot("12-update-progress-fixture")
        assertTrue(has("Synthetic validation: interrupted connection"))
        snapshot("13-update-retry-fixture")
        click("Retry")
        assertTrue(has("Update available"))
        click("Update now")
        assertTrue(has("Update verified"))
        assertTrue(has("Install"))
        snapshot("14-update-ready-fixture")
        // The fixture uses no real downloader or installer; dismiss without installation.
        click("Later")
    }
}
