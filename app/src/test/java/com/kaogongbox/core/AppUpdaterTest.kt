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

    @Test
    fun versionComparatorSortsDescendingProperly() {
        val versions = listOf("1.0.0", "2.2.0", "1.1.0", "2.10.0", "2.1.0")
        val sorted = versions.sortedWith { a, b -> UpdateVersionComparator.compareDesc(a, b) }
        assertEquals(listOf("2.10.0", "2.2.0", "2.1.0", "1.1.0", "1.0.0"), sorted)
    }

    @Test
    fun releaseListParserSkipsDraftsAndParsesBulletsAndDates() {
        val rawArray = """
            [
              {
                "tag_name": "v2.4.0",
                "name": "v2.4.0 — 草稿版本",
                "draft": true,
                "prerelease": false,
                "published_at": "2026-12-20T08:00:00Z",
                "body": "- 不应被解析"
              },
              {
                "tag_name": "v2.3.0",
                "name": "v2.3.0 — 新增夜间模式",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-18T10:30:00Z",
                "body": "## 更新内容\n- **护眼深色模式**：支持夜间记忆\n* 优化错题回顾流畅度\n\n---"
              },
              {
                "tag_name": "v1.0.0",
                "name": "v1.0.0 — 首发",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-14T02:10:51Z",
                "body": "- 百化分消消乐首发"
              }
            ]
        """.trimIndent()

        val parsed = UpdateReleaseParser.parseReleaseListJson(rawArray)
        assertEquals(2, parsed.size)
        assertEquals("2.3.0", parsed[0].version)
        assertEquals("新增夜间模式", parsed[0].title)
        assertEquals("2026-12-18", parsed[0].date)
        assertEquals(listOf("护眼深色模式：支持夜间记忆", "优化错题回顾流畅度"), parsed[0].items)

        assertEquals("1.0.0", parsed[1].version)
        assertEquals("2026-12-14", parsed[1].date)
    }

    @Test
    fun changelogMergePreservesBuiltInAndPrependsNewerRemoteVersions() {
        val remote = listOf(
            ChangelogEntry(
                version = "2.3.0",
                title = "远端新版特性",
                date = "2026-12-18",
                items = listOf("远端新增功能"),
                isFromRemote = true
            ),
            ChangelogEntry(
                version = "2.1.0",
                title = "远端重复版本标题",
                date = "2026-12-14",
                items = listOf("不应覆盖内置精简版"),
                isFromRemote = true
            )
        )

        val merged = AppChangelog.merge(AppChangelog.builtInEntries, remote)
        assertEquals("2.3.0", merged.first().version)
        assertEquals("远端新版特性", merged.first().title)
        assertEquals(1, merged.count { it.version == "2.1.0" })
        val builtIn21 = merged.first { it.version == "2.1.0" }
        assertFalse(builtIn21.isFromRemote)
        assertEquals("2.2.0", merged[1].version)
    }

    @Test
    fun builtInChangelogContainsExpectedVersionsInDescendingOrder() {
        val entries = AppChangelog.builtInEntries
        assertEquals(listOf("2.2.0", "2.1.0", "2.0.0", "1.1.0", "1.0.0"), entries.map { it.version })
        entries.forEach { entry ->
            assertTrue("Missing title for ${entry.version}", entry.title.isNotBlank())
            assertTrue("Missing date for ${entry.version}", entry.date.matches(Regex("""^\d{4}-\d{2}-\d{2}$""")))
            assertTrue("Missing items for ${entry.version}", entry.items.isNotEmpty())
        }
    }
}
