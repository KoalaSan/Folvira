package com.aiyu.findex

import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

/** Local synthetic technical history on a fresh debug emulator; does not read or write files managed by Folvira. */
@RunWith(AndroidJUnit4::class)
class FolviraCrashFlowTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val prefs = context.getSharedPreferences("suite_diagnostics_v1", Context.MODE_PRIVATE)
    private val evidence = File(context.getExternalFilesDir(null), "suite-settings").apply { mkdirs() }

    private fun capture(generation: Long) {
        val frame = JSONObject().put("class", "SyntheticFixture").put("method", "testFrame").put("line", 11)
        val entry = JSONObject().put("kind", "SyntheticError").put("minute", System.currentTimeMillis() / 60_000L)
            .put("frames", JSONArray().put(frame))
        prefs.edit().putString("crashes", JSONArray().put(entry).toString())
            .putLong("crash_generation", generation).commit()
    }
    private fun launch() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
    }
    private fun restart() { device.pressHome(); device.waitForIdle(1_000); launch() }
    private fun click(label: String) {
        val target = device.wait(Until.findObject(By.text(Pattern.compile("^"+Pattern.quote(label)+"$", Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE))), 15_000)
            ?: throw AssertionError("Missing action: $label")
        val clickable = if (target.isClickable) target else target.parent
        check(clickable != null && clickable.isClickable) { "Action not clickable: $label" }
        clickable.click()
        device.waitForIdle(1_000)
    }
    private fun has(label: String) = device.wait(Until.hasObject(By.textContains(label)), 15_000)
    private fun snapshot(name: String) { assertTrue(device.takeScreenshot(File(evidence, "$name.png"))) }

    @Test fun pendingCrashAfterReopenHistoryAndExplicitClear() {
        assertTrue(context.packageName.endsWith(".debug"))
        if (Build.VERSION.SDK_INT >= 33) {
            val manager = context.getSystemService(LocaleManager::class.java)
            manager.applicationLocales = LocaleList.forLanguageTags("en")
            repeat(20) { if (manager.applicationLocales.isEmpty || manager.applicationLocales[0].language != "en") Thread.sleep(250) }
            assertEquals("en", manager.applicationLocales[0].language)
        }
        val saved = prefs.all.toMap()
        try {
            prefs.edit().clear().commit()
            capture(1L)
            launch()
            val firstOffer = has("Folvira closed unexpectedly")
            snapshot(if (firstOffer) "07-crash-offer" else "07-crash-offer-missing")
            assertTrue("A captured synthetic crash must be offered by actual MainActivity after reopen", firstOffer)
            click("Later")
            assertTrue("Later closes the actual offer", device.wait(Until.gone(By.text("Folvira closed unexpectedly")), 10_000))
            repeat(20) { if (prefs.getLong("crash_offered_generation", -1L) != 1L) Thread.sleep(250) }
            assertEquals(1L, prefs.getLong("crash_offered_generation", -1L))
            assertTrue(prefs.getString("crashes", "")!!.contains("SyntheticFixture"))
            restart()
            assertFalse("Acknowledged generation not prompted again", device.wait(Until.hasObject(By.text("Folvira closed unexpectedly")), 5_000))
            capture(2L)
            restart()
            assertTrue("New crash generation is offered", has("Folvira closed unexpectedly"))
            click("View history")
            assertTrue(has("SyntheticFixture#testFrame:11"))
            snapshot("08-crash-history")
            click("Clear history")
            assertTrue(has("Clear diagnostics only?"))
            click("Clear")
            repeat(20) { if (prefs.getString("crashes", null) != null) Thread.sleep(250) }
            assertNull("Only diagnostic history removed", prefs.getString("crashes", null))
            restart()
            assertFalse("Cleared history not reoffered", device.wait(Until.hasObject(By.text("Folvira closed unexpectedly")), 5_000))
        } finally {
            val edit = prefs.edit().clear()
            for ((key, value) in saved) when (value) {
                is String -> edit.putString(key, value)
                is Long -> edit.putLong(key, value)
                is Int -> edit.putInt(key, value)
                is Boolean -> edit.putBoolean(key, value)
                is Float -> edit.putFloat(key, value)
            }
            edit.commit()
        }
    }
}
