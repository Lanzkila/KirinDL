package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateReleaseSelectionTest {
    private fun release(
        tag: String,
        preRelease: Boolean = false,
        draft: Boolean = false,
        publishedAt: String = "2026-12-26T00:00:00Z",
    ) = UpdateUtil.Release(
        tagName = tag,
        name = tag,
        draft = draft,
        preRelease = preRelease,
        publishedAt = publishedAt,
    )

    @Test
    fun automaticUpdateRequiresAnHttpsApkAsset() {
        val releaseWithoutAssets = release("v3.2.9")
        val checksumOnly =
            releaseWithoutAssets.copy(
                assets =
                    listOf(
                        UpdateUtil.ReleaseAsset(
                            name = "SHA256SUMS.txt",
                            browserDownloadUrl = "https://example.com/SHA256SUMS.txt",
                        ),
                    ),
            )
        val releaseWithApk =
            releaseWithoutAssets.copy(
                assets =
                    listOf(
                        UpdateUtil.ReleaseAsset(
                            name = "KirinDL-3.2.9-universal.apk",
                            browserDownloadUrl = "https://example.com/KirinDL-3.2.9-universal.apk",
                        ),
                    ),
            )

        assertFalse(UpdateUtil.run { releaseWithoutAssets.hasDownloadableApk() })
        assertFalse(UpdateUtil.run { checksumOnly.hasDownloadableApk() })
        assertTrue(UpdateUtil.run { releaseWithApk.hasDownloadableApk() })
    }

    @Test
    fun stableChannelExcludesPreReleaseAndDraftBuilds() {
        val stable = release("v3.2.7")
        val newerPreRelease = release("v3.2.7.2", preRelease = true)
        val draft = release("v3.2.8", draft = true)

        val selected = UpdateUtil.selectLatestReleaseForChannel(
            listOf(stable, newerPreRelease, draft),
            STABLE,
        )

        assertEquals(stable, selected)
    }

    @Test
    fun preReleaseChannelCanSelectTheNewestStableOrPreReleaseBuild() {
        val stable = release("v3.2.7")
        val preReleaseOne = release("v3.2.7.1", preRelease = true)
        val preReleaseTwo = release("v3.2.7.2", preRelease = true)
        val draft = release("v3.2.8", preRelease = true, draft = true)

        val selected = UpdateUtil.selectLatestReleaseForChannel(
            listOf(stable, preReleaseOne, preReleaseTwo, draft),
            PRE_RELEASE,
        )

        assertEquals(preReleaseTwo, selected)
    }

    @Test
    fun currentReleaseNotesIncludeTheInstalledPreReleaseVersion() {
        val olderStable = release("v3.2.7")
        val installedPreRelease = release(
            "v3.2.7.1",
            preRelease = true,
            publishedAt = "2026-12-25T10:00:00Z",
        )
        val newerPreRelease = release("v3.2.7.2", preRelease = true)

        val selected = UpdateUtil.selectCurrentReleaseForNotes(
            listOf(olderStable, installedPreRelease, newerPreRelease),
            "3.2.7.1",
        )

        assertEquals(installedPreRelease, selected)
    }

    @Test
    fun releaseHistoryKeepsStableAndPreReleaseChannelsSeparateThroughV328() {
        val stable328 = release("v3.2.8")
        val newerStable = release("v3.2.9.1")
        val stable327 = release("v3.2.7")
        val preRelease328 = release("v3.2.8-devpatch2", preRelease = true)
        val preRelease327 = release("v3.2.7.2", preRelease = true)
        val tooNewPreRelease = release("v3.2.9-devpatch1", preRelease = true)
        val draft = release("v3.2.6", draft = true)

        val history = UpdateUtil.selectReleaseHistory(
            listOf(
                stable327,
                preRelease327,
                newerStable,
                preRelease328,
                stable328,
                tooNewPreRelease,
                draft,
            ),
        )

        assertEquals(
            listOf("v3.2.8", "v3.2.7"),
            history.stable.map { it.tagName },
        )
        assertEquals(
            listOf("v3.2.8-devpatch2", "v3.2.7.2"),
            history.preRelease.map { it.tagName },
        )
    }

    @Test
    fun releaseHistoryIgnoresInvalidTagsAndUsesTheRequestedMaximum() {
        val older = release("v3.1.0")
        val maximum = release("v3.2.8")
        val newer = release("v3.2.8.1")
        val invalid = release("release-notes")
        val draft = release("v3.2.7", draft = true)

        val history = UpdateUtil.selectReleaseHistory(
            listOf(older, maximum, newer, invalid, draft),
            maxVersionName = "3.2.8",
        )

        assertEquals(
            listOf("v3.2.8", "v3.1.0"),
            history.stable.map { it.tagName },
        )
        assertTrue(history.preRelease.isEmpty())
    }

    @Test
    fun currentReleaseNotesIgnoreDraftAndInvalidVersions() {
        val draft = release("v3.2.7.1", preRelease = true, draft = true)
        val invalid = release("release-notes", preRelease = true)

        val selected = UpdateUtil.selectCurrentReleaseForNotes(
            listOf(draft, invalid),
            "3.2.7.1",
        )

        assertNull(selected)
    }
}
