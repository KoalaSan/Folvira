package com.aiyu.findex.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleasesTest {
    private val digest = "sha256:" + "a".repeat(64)
    private fun release(tag: String): Release {
        val version = tag.removePrefix("v")
        val apk = "Folvira-$version.apk"
        return Release(Version.parse(tag)!!, tag, "", listOf(ReleaseAsset(apk, "https://github.com/KoalaSan/Folvira/releases/download/$tag/$apk", 1, digest)))
    }
    @Test fun stableBeatsItsPreReleases() {
        assertTrue(Version.parse("1.0.0")!! > Version.parse("1.0.0-beta.9")!!)
        assertTrue(Version.parse("1.0.0-beta.1")!! > Version.parse("1.0.0-alpha.7")!!)
    }

    @Test fun unknownTagsAreSkipped() {
        assertNull(Version.parse("nightly"))
        assertNull(Version.parse("99999999999.0.0"))
    }

    @Test fun channelFiltersPreReleases() {
        val all = listOf(release("v1.1.0-alpha.1"), release("v1.0.1"))
        val installed = Version.parse("1.0.0")
        assertEquals("v1.0.1", Releases.pick(all, installed, UpdateChannel.STABLE)?.name)
        assertEquals("v1.1.0-alpha.1", Releases.pick(all, installed, UpdateChannel.ALPHA)?.name)
        assertNull(Releases.pick(all, Version.parse("2.0.0"), UpdateChannel.ALPHA))
        assertNull(Releases.pick(all, null, UpdateChannel.ALPHA))
    }
    @Test fun requiresDigestSameRepoAndExpectedName() {
        val r = release("v1.0.1")
        val a = r.assets.single()
        for (invalid in listOf(
            a.copy(digest = ""), a.copy(name = "../evil.apk"), a.copy(url = "https://evil.example/evil.apk"),
            a.copy(url = a.url.replace("KoalaSan/Folvira", "aiyu-ayaan/Findex")),
            a.copy(url = a.url.replace("v1.0.1", "v2.0.0")), a.copy(size = 0L)
        )) assertNull(Releases.apkFor(r.copy(assets = listOf(invalid))))
        assertEquals(a, Releases.apkFor(r))
    }
    @Test fun skipsNewestReleaseWhenThereIsNoUsableApk() {
        val new = release("v1.2.0").copy(assets = emptyList())
        val old = release("v1.1.0")
        assertEquals(old, Releases.pick(listOf(new, old), Version.parse("1.0.0"), UpdateChannel.STABLE))
    }
}
