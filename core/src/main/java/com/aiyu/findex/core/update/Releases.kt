package com.aiyu.findex.core.update

import java.net.URI

/** Which builds a device is willing to be offered. */
enum class UpdateChannel(val stage: Int) {
    STABLE(Version.STABLE),
    BETA(Version.BETA),
    ALPHA(Version.ALPHA);

    /** A channel takes its own builds and everything steadier. */
    fun accepts(version: Version): Boolean = version.stage >= stage

    companion object {
        /** An alpha install defaults to alphas, otherwise it would be stranded until its version is released. */
        fun forVersion(versionName: String): UpdateChannel = when (Version.parse(versionName)?.stage) {
            Version.ALPHA -> ALPHA
            Version.BETA -> BETA
            else -> STABLE
        }
    }
}

/** Only the shapes release.yml produces: `1.2.3`, `1.2.3-alpha.4`, `1.2.3-beta.4`, optional leading `v`. */
data class Version(val major: Int, val minor: Int, val patch: Int, val stage: Int, val stageNumber: Int) : Comparable<Version> {

    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch }, { it.stage }, { it.stageNumber })

    companion object {
        const val ALPHA = 0
        const val BETA = 1
        const val STABLE = 2

        private val PATTERN = Regex("""^v?(\d{1,9})\.(\d{1,9})\.(\d{1,9})(?:-(alpha|beta)\.(\d{1,9}))?$""", RegexOption.IGNORE_CASE)

        fun parse(text: String?): Version? {
            val (major, minor, patch, label, number) = PATTERN.matchEntire(text?.trim().orEmpty())?.destructured ?: return null
            return Version(
                major.toInt(), minor.toInt(), patch.toInt(),
                stage = when (label.lowercase()) {
                    "alpha" -> ALPHA
                    "beta" -> BETA
                    else -> STABLE
                },
                // A stable release must beat `-beta.9` of the same numbers.
                stageNumber = number.toIntOrNull() ?: Int.MAX_VALUE
            )
        }
    }
}

data class ReleaseAsset(val name: String, val url: String, val size: Long, val digest: String = "")

data class Release(val version: Version, val name: String, val notes: String, val assets: List<ReleaseAsset>)

object Releases {
    const val REPOSITORY = "KoalaSan/Folvira"
    const val API = "https://api.github.com/repos/$REPOSITORY/releases?per_page=30"

    /** Newest release on [channel] that beats [installed], by version and never by publish date. */
    fun pick(releases: List<Release>, installed: Version?, channel: UpdateChannel): Release? =
        releases
            .filter { channel.accepts(it.version) && (installed != null && it.version > installed) && apkFor(it) != null }
            .maxByOrNull { it.version }

    /** CI publishes one universal Folvira-<version>.apk with a GitHub SHA-256 digest. */
    fun apkFor(release: Release): ReleaseAsset? = release.assets.firstOrNull { asset ->
        safeAsset(asset) && Version.parse(asset.name.removePrefix("Folvira-").removeSuffix(".apk")) == release.version
    }

    private fun safeAsset(asset: ReleaseAsset): Boolean {
        if (!Regex("""Folvira-\d{1,9}\.\d{1,9}\.\d{1,9}(?:-(?:alpha|beta)\.\d{1,9})?\.apk""").matches(asset.name)
            || asset.size !in 1..536_870_912L
            || !Regex("sha256:[0-9a-fA-F]{64}").matches(asset.digest)) return false
        val uri = runCatching { URI(asset.url) }.getOrNull() ?: return false
        return uri.scheme == "https" && uri.host == "github.com" && uri.userInfo == null &&
            uri.rawQuery == null && uri.fragment == null && uri.port == -1 &&
            uri.path.startsWith("/$REPOSITORY/releases/download/") &&
            uri.path.substringAfterLast('/') == asset.name &&
            Version.parse(uri.path.substringBeforeLast('/').substringAfterLast('/')) ==
                Version.parse(asset.name.removePrefix("Folvira-").removeSuffix(".apk"))
    }
}
