package com.flowra.flowra

import com.flowra.flowra.core.update.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class AppUpdateManagerTest {

    @Test
    fun compareVersionsHandlesSemverCorrectly() {
        assertEquals(0, AppUpdateManager.compareVersions("1.0.0", "1.0.0"))
        assertEquals(0, AppUpdateManager.compareVersions("v1.0.0", "1.0.0"))
        assertEquals(1, AppUpdateManager.compareVersions("1.0.1", "1.0.0"))
        assertEquals(1, AppUpdateManager.compareVersions("1.1.0", "1.0.9"))
        assertEquals(1, AppUpdateManager.compareVersions("2.0.0", "1.9.9"))
        assertEquals(-1, AppUpdateManager.compareVersions("1.0.0", "1.0.1"))
    }

    @Test
    fun parseNewerReleaseJsonReturnsNewerStableApkAndSkipsDrafts() {
        val digestHex = "a".repeat(64)
        val json = """
            [
              {
                "tag_name": "v2.0.0-beta",
                "draft": false,
                "prerelease": true,
                "assets": [
                  {"name": "Flowraa-v2.0.0-beta.apk", "size": 1000, "browser_download_url": "https://example.com/beta.apk"}
                ]
              },
              {
                "tag_name": "v1.2.0",
                "draft": true,
                "prerelease": false,
                "assets": [
                  {"name": "Flowraa-v1.2.0.apk", "size": 1000, "browser_download_url": "https://example.com/draft.apk"}
                ]
              },
              {
                "tag_name": "v1.1.0",
                "draft": false,
                "prerelease": false,
                "published_at": "2027-01-10T08:00:00Z",
                "html_url": "https://github.com/Itzjay169/Flowraa_App/releases/tag/v1.1.0",
                "body": "SHA-256: $digestHex",
                "assets": [
                  {"name": "Flowraa-v1.1.0.aab", "size": 2000, "browser_download_url": "https://example.com/app.aab"},
                  {"name": "Flowraa-v1.1.0.apk", "size": 16139683, "browser_download_url": "https://example.com/Flowraa-v1.1.0.apk"}
                ]
              }
            ]
        """.trimIndent()

        val update = AppUpdateManager.parseNewerReleaseJson(json, "1.0.0")
        assertNotNull(update)
        assertEquals("1.1.0", update!!.version)
        assertEquals("Flowraa-v1.1.0.apk", update.apkFileName)
        assertEquals("2027-01-10", update.publishedDate)
        assertEquals(digestHex, update.sha256)
        assertEquals("15.4 MB", update.sizeMbLabel)

        val noUpdate = AppUpdateManager.parseNewerReleaseJson(json, "1.1.0")
        assertNull(noUpdate)
    }

    @Test
    fun extractSha256SupportsDigestPrefixAndBodyFallback() {
        val hex = "b".repeat(64)
        assertEquals(hex, AppUpdateManager.extractSha256("sha256:$hex", ""))
        assertEquals(hex, AppUpdateManager.extractSha256("", "Release checksum\nSHA-256: $hex"))
        assertEquals("", AppUpdateManager.extractSha256("", "No checksum here"))
    }
}
