package com.example

import android.Manifest
import com.example.data.AppUpdateDownloader
import com.example.data.DictionaryPackManager
import com.example.engine.ExpressionMediaCache
import com.example.ime.dropLastCodePoint
import com.example.voice.VoicePermissionActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LuminaDeepAuditRegressionTest {

    @Test
    fun dictionaryPackUrlValidationRejectsUnsafeAndTraversalUrls() {
        assertTrue(
            DictionaryPackManager.isAllowedPackUrl(
                "https://snowgemm.github.io/LuminaKey/dictionaries/vi_extended.txt"
            )
        )
        assertFalse(
            DictionaryPackManager.isAllowedPackUrl(
                "http://snowgemm.github.io/LuminaKey/dictionaries/vi_extended.txt"
            )
        )
        assertFalse(
            DictionaryPackManager.isAllowedPackUrl(
                "https://evil.example/LuminaKey/dictionaries/vi_extended.txt"
            )
        )
        assertFalse(
            DictionaryPackManager.isAllowedPackUrl(
                "https://snowgemm.github.io/LuminaKey/dictionaries/../../secret.txt"
            )
        )
        assertFalse(
            DictionaryPackManager.isAllowedPackUrl(
                "https://snowgemm.github.io/other/vi_extended.txt"
            )
        )
    }

    @Test
    fun updateDownloaderEnforcesTrustedHttpsHostsAndApkMagicHeader() {
        assertTrue(
            AppUpdateDownloader.isAllowedUpdateUrl(
                "https://github.com/snowgemm/LuminaKey/releases/download/v2.0/app-release.apk"
            )
        )
        assertTrue(
            AppUpdateDownloader.isAllowedUpdateUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345"
            )
        )
        assertFalse(
            AppUpdateDownloader.isAllowedUpdateUrl(
                "http://github.com/snowgemm/LuminaKey/releases/download/v2.0/app-release.apk"
            )
        )
        assertFalse(
            AppUpdateDownloader.isAllowedUpdateUrl(
                "https://evil.example.com/fake-update.apk"
            )
        )
        assertFalse(AppUpdateDownloader.isAllowedUpdateUrl("file:///sdcard/app.apk"))

        val validApk = File.createTempFile("lumina_valid_", ".apk")
        val htmlPage = File.createTempFile("lumina_html_", ".apk")
        try {
            validApk.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            htmlPage.writeText("<!DOCTYPE html><html><body>404 Not Found</body></html>")
            assertTrue(AppUpdateDownloader.hasValidApkMagic(validApk))
            assertFalse(AppUpdateDownloader.hasValidApkMagic(htmlPage))
        } finally {
            validApk.delete()
            htmlPage.delete()
        }
    }

    @Test
    fun expressionMediaUrlValidationEnforcesGoogleStaticCdnHttpsOnly() {
        assertTrue(
            ExpressionMediaCache.isAllowedMediaUrl(
                "https://www.gstatic.com/android/keyboard/emojikitchen/20201001/u1f602/u1f602_u1f525.png"
            )
        )
        assertTrue(
            ExpressionMediaCache.isAllowedMediaUrl(
                "https://fonts.gstatic.com/s/e/notoemoji/latest/1f602/512.gif"
            )
        )
        assertFalse(
            ExpressionMediaCache.isAllowedMediaUrl(
                "http://fonts.gstatic.com/s/e/notoemoji/latest/1f602/512.gif"
            )
        )
        assertFalse(
            ExpressionMediaCache.isAllowedMediaUrl(
                "https://example.com/evil.gif"
            )
        )
    }

    @Test
    fun voicePermissionActivityAllowsOnlyMicAndCamera() {
        assertTrue(VoicePermissionActivity.isAllowedPermission(Manifest.permission.RECORD_AUDIO))
        assertTrue(VoicePermissionActivity.isAllowedPermission(Manifest.permission.CAMERA))
        assertFalse(VoicePermissionActivity.isAllowedPermission(Manifest.permission.READ_CONTACTS))
        assertFalse(VoicePermissionActivity.isAllowedPermission(""))
    }

    @Test
    fun dropLastCodePointNeverSplitsUtf16SurrogatePairs() {
        assertEquals("", dropLastCodePoint(""))
        assertEquals("a", dropLastCodePoint("a😂"))
        assertEquals("", dropLastCodePoint("😂"))
        assertEquals("🔥", dropLastCodePoint("🔥🎉"))
        assertEquals("你", dropLastCodePoint("你好"))
        assertEquals("Việ", dropLastCodePoint("Việt"))
    }
}
