package com.example

import com.example.data.UpdateCheckResult
import com.example.data.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdateCheckerTest {

    @Test
    fun semVerAndPreReleaseOrderingIsAccurate() {
        assertTrue(UpdateChecker.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(UpdateChecker.isNewerVersion("1.1.0", "1.1.0-beta.1"))
        assertTrue(UpdateChecker.isNewerVersion("1.1.0-beta.2", "1.1.0-beta.1"))
        assertTrue(UpdateChecker.isNewerVersion("1.1.0-rc.1", "1.1.0-beta.9"))
        assertFalse(UpdateChecker.isNewerVersion("1.1.0-beta.1", "1.1.0"))
        assertFalse(UpdateChecker.isNewerVersion("v1.1.0", "1.1.0"))
        assertFalse(UpdateChecker.isNewerVersion("1.0.9", "1.1.0"))
    }

    @Test
    fun parseReleasesJsonExtractsReleaseApkAndHonorsPreReleaseFlag() {
        val json = """
            [
              {
                "tag_name": "v1.2.0-beta.1",
                "name": "LuminaKey v1.2.0 Beta 1",
                "body": "Test beta build",
                "prerelease": true,
                "draft": false,
                "published_at": "2026-12-20T10:00:00Z",
                "html_url": "https://github.com/snowgemm/LuminaKey/releases/tag/v1.2.0-beta.1",
                "assets": [
                  {
                    "name": "LuminaKey-v1.2.0-beta.1-release.apk",
                    "browser_download_url": "https://github.com/snowgemm/LuminaKey/releases/download/v1.2.0-beta.1/LuminaKey-v1.2.0-beta.1-release.apk",
                    "size": 15728640
                  }
                ]
              },
              {
                "tag_name": "v1.1.0",
                "name": "LuminaKey v1.1.0",
                "body": "Stable release",
                "prerelease": false,
                "draft": false,
                "published_at": "2026-12-18T10:00:00Z",
                "html_url": "https://github.com/snowgemm/LuminaKey/releases/tag/v1.1.0",
                "assets": []
              }
            ]
        """.trimIndent()

        // Including pre-releases should pick v1.2.0-beta.1 with APK asset
        val withPre = UpdateChecker.parseReleasesJson(
            body = json,
            repoSlug = "snowgemm/LuminaKey",
            currentVersion = "1.1.0",
            includePreReleases = true
        )
        assertTrue(withPre is UpdateCheckResult.UpdateAvailable)
        val avail = withPre as UpdateCheckResult.UpdateAvailable
        assertEquals("1.2.0-beta.1", avail.latestVersion)
        assertTrue(avail.isPreRelease)
        assertEquals("LuminaKey-v1.2.0-beta.1-release.apk", avail.apkFileName)
        assertEquals(15728640L, avail.apkSizeBytes)

        // Excluding pre-releases should see only v1.1.0 -> UpToDate
        val stableOnly = UpdateChecker.parseReleasesJson(
            body = json,
            repoSlug = "snowgemm/LuminaKey",
            currentVersion = "1.1.0",
            includePreReleases = false
        )
        assertTrue(stableOnly is UpdateCheckResult.UpToDate)
    }

    @Test
    fun parseTagsFallbackJsonDetectsNewerGitTag() {
        val tagsJson = """
            [
              { "name": "v1.0.0" },
              { "name": "v1.3.0" }
            ]
        """.trimIndent()

        val result = UpdateChecker.parseTagsFallbackJson(
            body = tagsJson,
            repoSlug = "snowgemm/LuminaKey",
            currentVersion = "1.1.0"
        )
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        assertEquals("1.3.0", (result as UpdateCheckResult.UpdateAvailable).latestVersion)
    }
}
