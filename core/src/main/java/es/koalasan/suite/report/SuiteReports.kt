/* SPDX-License-Identifier: Apache-2.0 — KoalaSan Android suite diagnostic reports. */
package es.koalasan.suite.report

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.InputFilter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/** Local, bounded, privacy-safe diagnostics. No network, telemetry, token or account access. */
object SuiteReports {
    private const val PREFS = "suite_diagnostics_v1"
    private val once = AtomicBoolean(false)
    private const val GENERATION = "crash_generation"
    private const val OFFERED = "crash_offered_generation"
    private fun store(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun readCrashes(context: Context): JSONArray = runCatching {
        JSONArray(store(context).getString("crashes", "[]") ?: "[]")
    }.getOrDefault(JSONArray())
    private val repoName = Regex("KoalaSan/[A-Za-z0-9._-]+")
    private val codeName = Regex("[A-Za-z0-9_.$<>-]{1,140}")
    private fun text(context: Context, es: String, en: String): String = if (context.resources.configuration.locales[0].language == "es") es else en

    /** Keep only exception class + code frame names, never messages, Logcat or personal contents. */
    @JvmStatic fun install(context: Context) {
        if (!once.compareAndSet(false, true)) return
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler() ?: return
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                recordCrash(app, error)
            } catch (_: Throwable) {
                // Diagnostic logging must never prevent Android's normal crash handling.
            } finally { previous.uncaughtException(thread, error) }
        }
    }

    /** Capture only the bounded technical schema; the throwable message is never read. */
    @Synchronized internal fun recordCrash(context: Context, error: Throwable) {
        val prefs = store(context)
        val entries = readCrashes(context)
        val next = JSONArray()
        for (i in maxOf(0, entries.length() - 3) until entries.length()) entries.optJSONObject(i)?.let { next.put(it) }
        val trace = JSONArray()
        error.stackTrace.asSequence().take(12).forEach { frame ->
            if (codeName.matches(frame.className) && codeName.matches(frame.methodName)) {
                trace.put(JSONObject().put("class", frame.className).put("method", frame.methodName).put("line", frame.lineNumber.coerceAtLeast(-1)))
            }
        }
        val kind = error.javaClass.name.takeIf(codeName::matches) ?: "Throwable"
        next.put(JSONObject().put("kind", kind).put("minute", System.currentTimeMillis() / 60_000L).put("frames", trace))
        prefs.edit().putString("crashes", next.toString())
            .putLong(GENERATION, prefs.getLong(GENERATION, 0L) + 1L).commit()
    }

    /** Offer the latest crash after restart. A system/background dismissal never acknowledges it. */
    @JvmStatic fun offerPending(activity: Activity, repo: String, onDialog: (Dialog) -> Unit): Boolean {
        require(repoName.matches(repo))
        if (activity.isFinishing || activity.isDestroyed) return false
        val prefs = store(activity)
        val generation = prefs.getLong(GENERATION, 0L)
        if (!CrashOfferPolicy.pending(readCrashes(activity).length() > 0, generation, prefs.getLong(OFFERED, -1L))) return false
        val acknowledge = { prefs.edit().putLong(OFFERED, generation).commit() }
        val dialog = AlertDialog.Builder(activity)
            .setTitle(text(activity, "Folvira se cerró inesperadamente", "Folvira closed unexpectedly"))
            .setMessage(text(activity, "Se ha guardado un diagnóstico técnico en este dispositivo. No contiene nombres, rutas o contenido de archivos ni mensajes de la excepción. Puedes revisarlo, preparar un informe o dejarlo para más tarde. No se envía nada automáticamente.", "A technical diagnostic was saved on this device. It contains no filenames, file paths or contents, or exception messages. You can review it, prepare a report or leave it for later. Nothing is sent automatically."))
            .setNegativeButton(text(activity, "Más tarde", "Later")) { _, _ -> acknowledge() }
            .setNeutralButton(text(activity, "Ver historial", "View history")) { _, _ -> acknowledge(); history(activity, repo, onDialog) }
            .setPositiveButton(text(activity, "Preparar informe", "Prepare report")) { _, _ -> acknowledge(); show(activity, repo, onDialog) }
            .create()
        dialog.setOnCancelListener { acknowledge() }
        dialog.show()
        onDialog(dialog)
        return true
    }

    /** Only selected validated fields are shown. Never render raw stored JSON or free-form messages. */
    internal fun crashSummary(context: Context, limit: Int = 4, includeDates: Boolean = true): String = buildString {
        val data = readCrashes(context)
        for (i in maxOf(0, data.length() - limit) until data.length()) {
            val entry = data.optJSONObject(i) ?: continue
            val kind = entry.optString("kind").takeIf(codeName::matches) ?: continue
            if (isNotEmpty()) appendLine()
            if (includeDates) {
                val minute = entry.optLong("minute", 0L)
                if (minute in 1L..(System.currentTimeMillis()/60_000L + 60L)) {
                    appendLine(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(minute * 60_000L)))
                }
            }
            appendLine("Crash: $kind")
            val frames = entry.optJSONArray("frames") ?: continue
            for (n in 0 until minOf(frames.length(), 5)) {
                val f = frames.optJSONObject(n) ?: continue
                val cls = f.optString("class"); val method = f.optString("method")
                if (codeName.matches(cls) && codeName.matches(method)) appendLine("  $cls#$method:${f.optInt("line", -1)}")
            }
        }
    }

    private fun history(activity: Activity, repo: String, onDialog: (Dialog) -> Unit) {
        val summary = crashSummary(activity)
        val view = TextView(activity).apply {
            text = summary.ifBlank { SuiteReports.text(activity, "No hay fallos guardados.", "No saved crashes.") }
            setTextIsSelectable(true)
            setPadding(24,16,24,16)
        }
        val dialog = AlertDialog.Builder(activity).setTitle(text(activity, "Historial de fallos (local)", "Crash history (local)"))
            .setView(ScrollView(activity).apply { addView(view) })
            .setNegativeButton(text(activity, "Cerrar", "Close"), null)
            .setNeutralButton(text(activity, "Borrar historial", "Clear history")) { _, _ ->
                val confirm = AlertDialog.Builder(activity).setTitle(text(activity, "¿Borrar solo los diagnósticos?", "Clear diagnostics only?"))
                    .setMessage(text(activity, "Tus archivos, papelera, bóveda y ajustes no se modificarán.", "Your files, recycle bin, vault and settings will not change."))
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(text(activity, "Borrar", "Clear")) { _, _ ->
                        val prefs = store(activity)
                        prefs.edit().remove("crashes").putLong(OFFERED, prefs.getLong(GENERATION, 0L)).commit()
                    }.show()
                onDialog(confirm)
            }
            .setPositiveButton(text(activity, "Preparar informe", "Prepare report")) { _, _ -> show(activity, repo, onDialog) }
            .show()
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).isEnabled = summary.isNotBlank()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = summary.isNotBlank()
        onDialog(dialog)
    }

    /** Voluntary reporting; the user sees the exact report before opening a GitHub draft. */
    @JvmStatic fun show(activity: Activity, repo: String, onDialog: (Dialog) -> Unit = {}) {
        require(repoName.matches(repo))
        if (activity.isFinishing || activity.isDestroyed) return
        val dp = activity.resources.displayMetrics.density
        val layout = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((20 * dp).toInt(), (12 * dp).toInt(), (20 * dp).toInt(), (8 * dp).toInt())
        }
        val intro = TextView(activity).apply { text = SuiteReports.text(activity, "Describe el problema. No introduzcas contraseñas, nombres, rutas o contenido de archivos, direcciones de servidores ni texto privado.", "Describe the problem. Do not enter passwords, filenames, file paths or contents, server addresses or private typed text.") }
        layout.addView(intro)
        val categories = arrayOf(text(activity, "Cierre inesperado", "Crash"), text(activity, "Interfaz", "Interface"), text(activity, "Actualización", "Update"), text(activity, "Función", "Feature"), text(activity, "Rendimiento", "Performance"), text(activity, "Otro", "Other"))
        val category = Spinner(activity).apply { adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item, categories) }
        layout.addView(category)
        val details = EditText(activity).apply {
            hint = SuiteReports.text(activity, "¿Qué ha pasado? ¿Cómo se reproduce?", "What happened? How can it be reproduced?")
            setSingleLine(false); minLines = 3; maxLines = 6
            filters = arrayOf(InputFilter.LengthFilter(700))
        }
        layout.addView(details)
        val include = CheckBox(activity).apply {
            text = SuiteReports.text(activity, "Incluir fallos técnicos locales (opcional)", "Include local technical crash summaries (optional)")
            isChecked = false
        }
        layout.addView(include)
        val scroll = ScrollView(activity).apply { addView(layout) }
        val dialog = AlertDialog.Builder(activity).setTitle(text(activity, "Reportar un problema", "Report a problem"))
            .setView(scroll).setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(text(activity, "Historial de fallos", "Crash history")) { _, _ -> history(activity, repo, onDialog) }
            .setPositiveButton(text(activity, "Vista previa", "Preview")) { _, _ ->
                val type = categories[category.selectedItemPosition]
                preview(activity, repo, type, details.text.toString(), include.isChecked, onDialog)
            }.show()
        onDialog(dialog)
    }

    @Suppress("DEPRECATION") private fun preview(a: Activity, repo: String, type: String, description: String, include: Boolean, onDialog: (Dialog) -> Unit) {
        val appInfo = a.packageManager.getPackageInfo(a.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= 28) appInfo.longVersionCode else appInfo.versionCode.toLong()
        val name = a.packageManager.getApplicationLabel(a.applicationInfo).toString().take(80)
        val version = appInfo.versionName?.take(64) ?: "?"
        val title = "[$name $version] $type"
        val body = buildString {
            appendLine("## $type")
            appendLine(description.trim().ifEmpty { "(sin descripción / no description)" }.take(700))
            appendLine(); appendLine("## Diagnóstico / Diagnostics (v1)")
            appendLine("App: $name")
            appendLine("Paquete / package: ${a.packageName}")
            appendLine("Versión / version: $version ($code)")
            appendLine("Android API: ${Build.VERSION.SDK_INT}")
            if (include) {
                val summary = crashSummary(a, limit = 2, includeDates = false)
                if (summary.isNotBlank()) { appendLine(); appendLine(summary) }
            }
            appendLine(); appendLine("Report prepared voluntarily in the app. No Logcat, identifiers, private app data or exception messages collected.")
        }
        val content = TextView(a).apply { text = SuiteReports.text(a, "Si el repositorio es público, el informe también podrá ser público. Revisa y elimina cualquier dato privado antes de abrir GitHub. Tú decides si lo publicas.\n\n", "If the repository is public, the report may also be public. Review and remove private information before opening GitHub. You decide whether to publish it.\n\n") + body; setTextIsSelectable(true); setPadding(24,16,24,16) }
        val dialog = AlertDialog.Builder(a).setTitle(text(a, "Revisa el informe", "Review report"))
            .setView(ScrollView(a).apply { addView(content) })
            .setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(text(a, "Compartir texto", "Share text")) { _, _ ->
                a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "$title\n\n$body"), text(a, "Compartir diagnóstico", "Share diagnostics")))
            }
            .setPositiveButton(text(a, "Abrir informe en GitHub", "Open GitHub report")) { _, _ ->
                val parts = repo.split('/')
                val url = Uri.Builder().scheme("https").authority("github.com").appendPath(parts[0]).appendPath(parts[1]).appendPath("issues").appendPath("new").appendQueryParameter("title", title).appendQueryParameter("body", body.take(3500)).build()
                try { a.startActivity(Intent(Intent.ACTION_VIEW, url)) } catch (_: Exception) {
                    AlertDialog.Builder(a).setMessage(text(a, "No hay navegador disponible. Usa Compartir texto para exportar el informe.", "No browser available. Use Share text to export the report.")).setPositiveButton(android.R.string.ok, null).show()
                }
            }.show()
        onDialog(dialog)
    }
}
