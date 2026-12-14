package com.kaogongbox.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun versionComparatorHandlesSemverAndPrefixesProperly() {
        assertTrue(UpdateVersionComparator.isNewer("v2.1.0", "2.0.0"))
        assertTrue(UpdateVersionComparator.isNewer("2.0.1", "2.0.0"))
        assertTrue(UpdateVersionComparator.isNewer("2.10.0", "2.2.0"))
        assertTrue(UpdateVersionComparator.isNewer("2.1", "2.0.5"))

        assertFalse(UpdateVersionComparator.isNewer("2.0.0", "v2.0.0"))
        assertFalse(UpdateVersionComparator.isNewer("1.9.9", "2.0.0"))
        assertFalse(UpdateVersionComparator.isNewer("v2.0.0-beta1", "2.0.0"))
        assertFalse(UpdateVersionComparator.isNewer("", "2.0.0"))
    }

    @Test
    fun releaseParserExtractsApkAssetAndSha256() {
        val sampleJson = """
            {
              "tag_name": "v2.1.0",
              "name": "v2.1.0 — 新版本",
              "draft": false,
              "html_url": "https://github.com/ByteJuno/kaogongbox/releases/tag/v2.1.0",
              "body": "- 新增内容A\n- 修复问题B",
              "assets": [
                {
                  "name": "notes.txt",
                  "size": 120,
                  "browser_download_url": "https://example.com/notes.txt"
                },
                {
                  "name": "kaogongbox-v2.1.0.apk",
                  "size": 8200000,
                  "digest": "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
                  "browser_download_url": "https://github.com/ByteJuno/kaogongbox/releases/download/v2.1.0/kaogongbox-v2.1.0.apk"
                }
              ]
            }
        """.trimIndent()

        val info = UpdateReleaseParser.parseLatestReleaseJson(sampleJson)
        assertNotNull(info)
        assertEquals("2.1.0", info!!.version)
        assertEquals("v2.1.0", info.tagName)
        assertEquals("kaogongbox-v2.1.0.apk", info.apkName)
        assertEquals(8200000L, info.apkSizeBytes)
        assertEquals(
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            info.sha256Hex
        )
        assertTrue(info.notes.contains("新增内容A"))
    }

    @Test
    fun releaseParserReturnsNullWhenNoApkAssetExists() {
        val noApkJson = """
            {
              "tag_name": "v2.1.0",
              "draft": false,
              "assets": [
                {
                  "name": "source.zip",
                  "size": 1000,
                  "browser_download_url": "https://example.com/source.zip"
                }
              ]
            }
        """.trimIndent()

        assertNull(UpdateReleaseParser.parseLatestReleaseJson(noApkJson))
    }
}
