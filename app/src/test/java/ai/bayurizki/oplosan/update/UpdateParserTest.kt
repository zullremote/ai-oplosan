package ai.bayurizki.oplosan.update

import ai.bayurizki.oplosan.data.UpdateDefaults
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class UpdateParserTest {

    private val fullReleaseJson = """
        {
          "tag_name": "v1.2.0",
          "name": "AI Oplosan v1.2.0",
          "body": "## Baru\n- Peningkatan pembaruan\n- Perbaikan bug",
          "html_url": "https://github.com/zullremote/ai-oplosan/releases/tag/v1.2.0",
          "assets": [
            {"name": "AI-Oplosan-1.2.0-debug.apk", "browser_download_url": "https://example.test/debug.apk", "size": 100},
            {"name": "AI-Oplosan-1.2.0-release.apk", "browser_download_url": "https://example.test/AI-Oplosan-1.2.0-release.apk", "size": 12345678},
            {"name": "checksums.txt", "browser_download_url": "https://example.test/checksums.txt", "size": 50}
          ]
        }
    """.trimIndent()

    @Test
    fun `parses tag, changelog and selects the release apk asset`() {
        val info = UpdateParser.parseRelease(fullReleaseJson)
        assertEquals("v1.2.0", info.tagName)
        assertEquals(SemVer(1, 2, 0), info.version)
        assertEquals("1.2.0", info.versionLabel)
        assertEquals("AI Oplosan v1.2.0", info.releaseName)
        assertTrue(info.changelog.contains("Peningkatan pembaruan"))
        assertEquals("https://github.com/zullremote/ai-oplosan/releases/tag/v1.2.0", info.htmlUrl)

        val asset = info.asset
        assertNotNull(asset)
        assertEquals("AI-Oplosan-1.2.0-release.apk", asset!!.name)
        assertEquals("https://example.test/AI-Oplosan-1.2.0-release.apk", asset.downloadUrl)
        assertEquals(12345678L, asset.sizeBytes)
    }

    @Test
    fun `ignores assets that do not end with -release apk`() {
        val assets = JSONArray(
            """[
              {"name":"AI-Oplosan-1.2.0-debug.apk","browser_download_url":"https://example.test/debug.apk","size":1},
              {"name":"AI-Oplosan-1.2.0-release.apk.sha256","browser_download_url":"https://example.test/sha","size":1},
              {"name":"AI-Oplosan-1.2.0-RELEASE.APK","browser_download_url":"https://example.test/upper.apk","size":1}
            ]"""
        )
        assertNull(UpdateParser.selectApkAsset(assets))
    }

    @Test
    fun `prefers the release apk asset matching the tag version when several exist`() {
        val assets = JSONArray(
            """[
              {"name":"AI-Oplosan-1.1.0-release.apk","browser_download_url":"https://example.test/old.apk","size":10},
              {"name":"AI-Oplosan-1.2.0-release.apk","browser_download_url":"https://example.test/new.apk","size":20}
            ]"""
        )
        val selected = UpdateParser.selectApkAsset(assets, "1.2.0")
        assertNotNull(selected)
        assertEquals("AI-Oplosan-1.2.0-release.apk", selected!!.name)
        assertEquals("https://example.test/new.apk", selected.downloadUrl)
        assertEquals("https://example.test/old.apk", UpdateParser.selectApkAsset(assets, "9.9.9")!!.downloadUrl)
    }

    @Test
    fun `release without assets yields null asset`() {
        val info = UpdateParser.parseRelease("""{"tag_name":"v2.0.0","body":"Catatan","assets":[]}""")
        assertEquals(SemVer(2, 0, 0), info.version)
        assertNull(info.asset)
        assertNull(info.htmlUrl.takeIf { it.isNotBlank() })
    }

    @Test
    fun `invalid JSON and missing tag produce UpdateException`() {
        try {
            UpdateParser.parseRelease("not-json")
            fail("Expected UpdateException")
        } catch (e: UpdateException) {
            assertTrue(e.message!!.contains("bukan JSON"))
        }
        try {
            UpdateParser.parseRelease("""{"message":"Not Found"}""")
            fail("Expected UpdateException")
        } catch (e: UpdateException) {
            assertTrue(e.message!!.contains("GitHub API: Not Found"))
        }
        try {
            UpdateParser.parseRelease("""{"tag_name":"rilis-terbaru"}""")
            fail("Expected UpdateException")
        } catch (e: UpdateException) {
            assertTrue(e.message!!.contains("tidak valid"))
        }
    }

    @Test
    fun `SemVer parses v prefix and suffixes and orders numerically`() {
        assertEquals(SemVer(1, 2, 0), SemVer.parse("v1.2.0"))
        assertEquals(SemVer(1, 10, 3), SemVer.parse(" 1.10.3 "))
        assertEquals(SemVer(2, 0, 0), SemVer.parse("2.0.0-rc.1"))
        assertEquals(SemVer(1, 1, 0), SemVer.parse("V1.1.0+build.7"))
        assertNull(SemVer.parse("1.2"))
        assertNull(SemVer.parse("v1.x.0"))
        assertNull(SemVer.parse("-1.0.0"))
        assertNull(SemVer.parse(null))

        assertTrue(SemVer.parse("1.10.0")!! > SemVer.parse("1.9.9")!!)
        assertTrue(SemVer.parse("2.0.0")!! > SemVer.parse("1.99.99")!!)
        assertEquals(0, SemVer.parse("1.1.0")!!.compareTo(SemVer.parse("v1.1.0")!!))
    }

    @Test
    fun `version comparison against installed 1_1_0`() {
        assertTrue(UpdateParser.isNewer("v1.2.0", "1.1.0"))
        assertTrue(UpdateParser.isNewer("1.1.1", "1.1.0"))
        assertTrue(UpdateParser.isNewer("2.0.0", "1.1.0"))
        assertFalse(UpdateParser.isNewer("v1.1.0", "1.1.0"))
        assertFalse(UpdateParser.isNewer("v1.0.9", "1.1.0"))
        assertFalse(UpdateParser.isNewer("bukan-versi", "1.1.0"))
    }

    @Test
    fun `default update endpoint points to the public ai-oplosan repository`() {
        assertEquals(
            "https://api.github.com/repos/zullremote/ai-oplosan/releases/latest",
            UpdateDefaults.DEFAULT_ENDPOINT
        )
        assertEquals("-release.apk", UpdateDefaults.APK_ASSET_SUFFIX)
    }
}
