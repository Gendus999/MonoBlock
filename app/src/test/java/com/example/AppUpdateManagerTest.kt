package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.blockblast.update.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateManagerTest {

    @Test
    fun isAllowedGitHubUrl_acceptsTrustedHttpsHosts() {
        assertTrue(
            AppUpdateManager.isAllowedGitHubUrl(
                "https://raw.githubusercontent.com/user/monoblock/main/release/version.json"
            )
        )
        assertTrue(
            AppUpdateManager.isAllowedGitHubUrl(
                "https://github.com/user/monoblock/releases/latest/download/MonoBlock.apk"
            )
        )
        assertTrue(
            AppUpdateManager.isAllowedGitHubUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345"
            )
        )
        assertTrue(
            AppUpdateManager.isAllowedGitHubUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/12345"
            )
        )
    }

    @Test
    fun isAllowedGitHubUrl_rejectsInsecureOrUntrustedUrls() {
        assertFalse(
            AppUpdateManager.isAllowedGitHubUrl(
                "http://raw.githubusercontent.com/user/monoblock/main/release/version.json"
            )
        )
        assertFalse(
            AppUpdateManager.isAllowedGitHubUrl(
                "https://evil.example.com/release/MonoBlock.apk"
            )
        )
        assertFalse(
            AppUpdateManager.isAllowedGitHubUrl(
                "https://github.com.evil.example/user/repo/MonoBlock.apk"
            )
        )
        assertFalse(AppUpdateManager.isAllowedGitHubUrl("not a url"))
        assertFalse(AppUpdateManager.isAllowedGitHubUrl(""))
    }

    @Test
    fun parseUpdateManifest_parsesValidManifest() {
        val json = """
            {
              "versionCode": 3,
              "versionName": "1.2",
              "apkUrl": "https://raw.githubusercontent.com/user/monoblock/main/release/MonoBlock.apk",
              "notes": "Bug fixes and improvements."
            }
        """.trimIndent()

        val info = AppUpdateManager.parseUpdateManifest(json)
        assertNotNull(info)
        assertEquals(3, info?.versionCode)
        assertEquals("1.2", info?.versionName)
        assertEquals(
            "https://raw.githubusercontent.com/user/monoblock/main/release/MonoBlock.apk",
            info?.apkUrl
        )
        assertEquals("Bug fixes and improvements.", info?.notes)
    }

    @Test
    fun parseUpdateManifest_rejectsInvalidOrIncompleteJson() {
        assertNull(AppUpdateManager.parseUpdateManifest("{not valid json"))
        assertNull(
            AppUpdateManager.parseUpdateManifest(
                """{"versionCode": 0, "versionName": "1.0", "apkUrl": "https://github.com/a/b"}"""
            )
        )
        assertNull(
            AppUpdateManager.parseUpdateManifest(
                """{"versionCode": 2, "versionName": "", "apkUrl": "https://github.com/a/b"}"""
            )
        )
        assertNull(
            AppUpdateManager.parseUpdateManifest(
                """{"versionCode": 2, "versionName": "1.1"}"""
            )
        )
    }

    @Test
    fun isValidApkFile_checksZipMagicBytes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val validApk = File.createTempFile("valid_apk", ".apk", context.cacheDir)
        val htmlFile = File.createTempFile("not_apk", ".apk", context.cacheDir)
        val missingFile = File(context.cacheDir, "does_not_exist_${System.nanoTime()}.apk")

        try {
            validApk.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            htmlFile.writeText("<html>404 Not Found</html>")

            assertTrue(AppUpdateManager.isValidApkFile(validApk))
            assertFalse(AppUpdateManager.isValidApkFile(htmlFile))
            assertFalse(AppUpdateManager.isValidApkFile(missingFile))
        } finally {
            validApk.delete()
            htmlFile.delete()
        }
    }

    @Test
    fun isConfigured_detectsPlaceholderUrl() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val placeholderManager = AppUpdateManager(
            context = context,
            versionManifestUrl = "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/YOUR_REPO_NAME/main/release/version.json",
            currentVersionCode = 2
        )
        val realManager = AppUpdateManager(
            context = context,
            versionManifestUrl = "https://raw.githubusercontent.com/exampleuser/monoblock/main/release/version.json",
            currentVersionCode = 2
        )

        assertFalse(placeholderManager.isConfigured())
        assertTrue(realManager.isConfigured())
    }
}
