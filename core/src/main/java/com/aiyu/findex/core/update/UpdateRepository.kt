package com.aiyu.findex.core.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.PackageInfo
import java.security.MessageDigest
import java.net.URI
import android.net.Uri
import android.os.Build
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object ManualUpToDate : UpdateState
    data class Available(val release: Release, val apk: ReleaseAsset) : UpdateState
    data class Downloading(val release: Release, val progress: Float) : UpdateState
    data class Ready(val release: Release, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/**
 * The app updating itself from its own GitHub releases. Never installs silently: the last
 * screen is always Android's package installer.
 */
@Singleton
class UpdateRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val downloads = File(context.cacheDir, "updates")
    private val checkMutex = Mutex()
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    val installedName: String = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    private val installed = Version.parse(installedName)

    /** [manual] reports "up to date"; the launch check stays silent about it. */
    suspend fun check(channel: UpdateChannel, manual: Boolean = false): Unit = withContext(Dispatchers.IO) {
        if (manual) {
            checkMutex.withLock { performCheck(channel, true) }
        } else if (checkMutex.tryLock()) {
            try { performCheck(channel, false) } finally { checkMutex.unlock() }
        }
    }

    private fun performCheck(channel: UpdateChannel, manual: Boolean) {
        val current = _state.value
        if (current is UpdateState.Downloading || current is UpdateState.Ready ||
            (!manual && (current is UpdateState.ManualUpToDate || current is UpdateState.Checking || current is UpdateState.Failed))) return
        if (manual) _state.value = UpdateState.Checking
        val result = runCatching {
            val connection = (URL(Releases.API).openConnection() as HttpURLConnection).apply {
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 10_000
                readTimeout = 15_000
            }
            try {
                if (connection.responseCode !in 200..299) error("GitHub answered ${connection.responseCode}")
                val pick = Releases.pick(parse(connection.inputStream.bufferedReader().readText()), installed, channel)
                // A release whose Android job failed has no APK and is not an offer.
                val apk = pick?.let(Releases::apkFor)
                if (pick != null && apk != null) UpdateState.Available(pick, apk) else if (manual) UpdateState.ManualUpToDate else UpdateState.UpToDate
            } finally {
                connection.disconnect()
            }
        }.getOrElse { if (manual) UpdateState.Failed(it.message ?: "The update check failed") else return }
        if (_state.value !is UpdateState.Downloading && _state.value !is UpdateState.Ready) _state.value = result
    }

    internal fun parse(body: String): List<Release> {
        val array = JSONArray(body)
        return (0 until array.length()).mapNotNull { i ->
            val json = array.getJSONObject(i)
            if (json.optBoolean("draft")) return@mapNotNull null
            val version = Version.parse(json.optString("tag_name")) ?: return@mapNotNull null
            val assets = json.optJSONArray("assets") ?: JSONArray()
            Release(
                version, json.optString("name").ifBlank { json.optString("tag_name") }, json.optString("body"),
                (0 until assets.length()).map {
                    val a = assets.getJSONObject(it)
                    ReleaseAsset(a.optString("name"), a.optString("browser_download_url"), a.optLong("size"), a.optString("digest"))
                }
            )
        }
    }

    /** Streams the APK into the cache and reports progress through [state]. */
    suspend fun download(release: Release, asset: ReleaseAsset) = withContext(Dispatchers.IO) {
        runCatching {
            require(Releases.apkFor(release) == asset) { "Invalid Folvira release asset" }
            val manifestCode = verifyManifest(release, asset)
            downloads.mkdirs()
            downloads.listFiles()?.forEach { if (it.name != asset.name) it.delete() }
            val target = File(downloads, asset.name)
            val temporary = File(downloads, "${asset.name}.partial")
            if (target.exists()) {
                if (runCatching { verifyApk(target, release, asset, manifestCode) }.isSuccess) return@runCatching target
                target.delete()
            }
            _state.value = UpdateState.Downloading(release, 0f)
            val connection = openDownload(asset.url)
            try {
                if (connection.responseCode !in 200..299) error("The download failed (${connection.responseCode})")
                var written = 0L
                connection.inputStream.use { input ->
                    temporary.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            written += read
                            require(written <= asset.size) { "Download is larger than advertised" }
                            output.write(buffer, 0, read)
                            _state.value = UpdateState.Downloading(release, (written.toFloat() / asset.size).coerceIn(0f, 1f))
                        }
                    }
                }
                temporary.renameTo(target).also { require(it) { "Could not save update" } }
                verifyApk(target, release, asset, manifestCode)
                target
            } catch (e: Exception) {
                target.delete()
                throw e
            } finally {
                connection.disconnect()
                temporary.delete()
            }
        }.fold(
            onSuccess = { _state.value = UpdateState.Ready(release, it) },
            onFailure = { _state.value = UpdateState.Failed(it.message ?: "The download failed") }
        )
    }

    /** Follow only HTTPS GitHub/CDN redirects; never attach credentials. */
    private fun openDownload(initial: String): HttpURLConnection {
        var next = URI(initial)
        repeat(5) {
            require(next.scheme == "https" && next.userInfo == null && (next.port == -1 || next.port == 443) &&
                next.host in setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com", "github-releases.githubusercontent.com")) {
                "Unexpected update download host"
            }
            val connection = (next.toURL().openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = 30_000
            }
            if (connection.responseCode !in 300..399) return connection
            val location = try { connection.getHeaderField("Location") ?: error("Missing redirect") } finally { connection.disconnect() }
            next = next.resolve(location)
        }
        error("Too many download redirects")
    }

    /** Cross-check the suite release manifest when present. The APK digest and installed signer remain mandatory. */
    private fun verifyManifest(release: Release, apk: ReleaseAsset): Long? {
        val manifests = release.assets.filter { it.name == "update.json" }
        if (manifests.isEmpty()) return null
        require(manifests.size == 1) { "Ambiguous update manifest" }
        val manifest = manifests.single()
        require(manifest.url == apk.url.substringBeforeLast('/') + "/update.json" && manifest.size in 1..16_384L &&
            Regex("sha256:[0-9a-fA-F]{64}").matches(manifest.digest)) { "Invalid update manifest asset" }
        val connection = openDownload(manifest.url)
        val raw = try {
            require(connection.responseCode in 200..299) { "Update manifest unavailable" }
            connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(out.size() + n <= 16_384) { "Update manifest is too large" }
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            }
        } finally { connection.disconnect() }
        require(raw.size.toLong() == manifest.size) { "Update manifest length mismatch" }
        val actual = MessageDigest.getInstance("SHA-256").digest(raw).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        require(actual.equals(manifest.digest.removePrefix("sha256:"), ignoreCase = true)) { "Update manifest checksum mismatch" }
        val json = JSONObject(raw.toString(Charsets.UTF_8))
        val code = json.getLong("versionCode")
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val latestCode = versionCode(pm.getPackageInfo(context.packageName, 0))
        require(json.getString("packageName") == context.packageName &&
            Version.parse(json.getString("versionName")) == release.version &&
            json.getString("apkName") == apk.name && code > latestCode &&
            json.getString("sha256").equals(apk.digest.removePrefix("sha256:"), ignoreCase = true)) { "Update manifest does not describe this APK" }
        return code
    }

    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()

    @Suppress("DEPRECATION")
    private fun signingFlags(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
        PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<List<Byte>> =
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.signingInfo?.apkContentsSigners else info.signatures)
            ?.map { it.toByteArray().toList() }?.toSet().orEmpty()

    private fun verifyApk(file: File, release: Release, asset: ReleaseAsset, manifestCode: Long? = null) {
        require(file.length() == asset.size) { "Incomplete update" }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
        require(actual.equals(asset.digest.removePrefix("sha256:"), ignoreCase = true)) { "Update checksum mismatch" }
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val archive = pm.getPackageArchiveInfo(file.absolutePath, signingFlags()) ?: error("Invalid APK")
        @Suppress("DEPRECATION")
        val current = pm.getPackageInfo(context.packageName, signingFlags())
        require(archive.packageName == context.packageName) { "This update is for another application" }
        require(versionCode(archive) > versionCode(current) &&
            Version.parse(archive.versionName) == release.version &&
            (manifestCode == null || versionCode(archive) == manifestCode)) { "Update version mismatch" }
        val existing = signers(current)
        require(existing.isNotEmpty() && signers(archive) == existing) { "Update signature differs; your installed app and files remain intact" }
    }

    /** From API 26 "install unknown apps" is per-app and can only be granted in settings. */
    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun requestInstallPermission() {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** A session rather than ACTION_VIEW, so a failure such as a signing-key mismatch comes back as a reason. */
    suspend fun install(apk: File) = withContext(Dispatchers.IO) {
        runCatching {
            val ready = _state.value as? UpdateState.Ready ?: error("No verified update is ready")
            require(apk.canonicalFile == ready.file.canonicalFile) { "Unexpected APK" }
            val asset = Releases.apkFor(ready.release) ?: error("Invalid release asset")
            verifyApk(apk, ready.release, asset)
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
            }
            val id = installer.createSession(params)
            installer.openSession(id).use { session ->
                session.openWrite("folvira.apk", 0, apk.length()).use { sink ->
                    apk.inputStream().use { it.copyTo(sink) }
                    session.fsync(sink)
                }
                val status = PendingIntent.getBroadcast(
                    context, id,
                    Intent(context, UpdateInstallReceiver::class.java).setAction(UpdateInstallReceiver.ACTION).setPackage(context.packageName),
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                session.commit(status.intentSender)
            }
        }.onFailure { fail(it.message ?: "The install failed") }
    }

    fun fail(message: String) { _state.value = UpdateState.Failed(message) }
    fun dismiss() { _state.value = UpdateState.Idle }
}
