package com.kaogongbox.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class ReleaseInfo(
    val version: String,
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val sha256Hex: String?
)

data class ChangelogEntry(
    val version: String,
    val title: String,
    val date: String,
    val items: List<String>,
    val isFromRemote: Boolean = false
)

object UpdateVersionComparator {
    fun normalize(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    fun compare(a: String, b: String): Int {
        val aParts = normalize(a).split('.').map { it.toIntOrNull() ?: 0 }
        val bParts = normalize(b).split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(aParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun compareDesc(a: String, b: String): Int = compare(b, a)

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = normalize(remoteVersion).split('.').map { it.toIntOrNull() ?: 0 }
        if (remoteParts.isEmpty() || remoteParts.all { it == 0 }) return false
        return compare(remoteVersion, currentVersion) > 0
    }
}

object UpdateReleaseParser {
    private val datePrefixRegex = Regex("""^\d{4}-\d{2}-\d{2}""")

    fun parseLatestReleaseJson(rawJson: String): ReleaseInfo? {
        return runCatching {
            val root = MiniJsonReader(rawJson).parseValue() as? Map<*, *> ?: return null
            if (root["draft"] as? Boolean == true) return null
            val tagName = (root["tag_name"] as? String)?.trim().orEmpty()
            if (tagName.isBlank()) return null

            val assets = root["assets"] as? List<*> ?: return null
            var apkAsset: Map<*, *>? = null
            for (entry in assets) {
                val asset = entry as? Map<*, *> ?: continue
                val name = asset["name"] as? String ?: ""
                val url = asset["browser_download_url"] as? String ?: ""
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    apkAsset = asset
                    break
                }
            }
            if (apkAsset == null) return null

            val digestRaw = (apkAsset["digest"] as? String)?.trim().orEmpty()
            val sha256Hex = if (digestRaw.startsWith("sha256:", ignoreCase = true)) {
                digestRaw.substringAfter(':').trim().lowercase().takeIf { it.length == 64 }
            } else {
                null
            }

            val title = (root["name"] as? String)?.trim().orEmpty().ifBlank { tagName }
            val notes = (root["body"] as? String)?.trim().orEmpty()
            val htmlUrl = (root["html_url"] as? String)?.trim().orEmpty()
            val apkName = (apkAsset["name"] as? String)?.ifBlank { "kaogongbox-update.apk" } ?: "kaogongbox-update.apk"
            val apkUrl = (apkAsset["browser_download_url"] as? String).orEmpty()
            val sizeBytes = (apkAsset["size"] as? Number)?.toLong() ?: 0L

            ReleaseInfo(
                version = UpdateVersionComparator.normalize(tagName),
                tagName = tagName,
                title = title,
                notes = notes,
                htmlUrl = htmlUrl,
                apkName = apkName,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = sizeBytes,
                sha256Hex = sha256Hex
            )
        }.getOrNull()
    }

    fun parseReleaseListJson(rawJson: String): List<ChangelogEntry> {
        return runCatching {
            val list = MiniJsonReader(rawJson).parseValue() as? List<*> ?: return emptyList()
            val entries = mutableListOf<ChangelogEntry>()
            for (rawItem in list) {
                val item = rawItem as? Map<*, *> ?: continue
                if (item["draft"] as? Boolean == true || item["prerelease"] as? Boolean == true) continue
                val tagName = (item["tag_name"] as? String)?.trim().orEmpty()
                val version = UpdateVersionComparator.normalize(tagName)
                if (version.isBlank()) continue

                val rawName = (item["name"] as? String)?.trim().orEmpty()
                val title = cleanReleaseTitle(rawName, tagName, version)
                val rawDate = (item["published_at"] as? String)?.trim().orEmpty()
                    .ifBlank { (item["created_at"] as? String)?.trim().orEmpty() }
                val date = datePrefixRegex.find(rawDate)?.value.orEmpty()
                val body = (item["body"] as? String).orEmpty()
                val items = parseReleaseBodyItems(body)

                entries.add(
                    ChangelogEntry(
                        version = version,
                        title = title,
                        date = date,
                        items = items,
                        isFromRemote = true
                    )
                )
            }
            entries.sortedWith { a, b -> UpdateVersionComparator.compareDesc(a.version, b.version) }
        }.getOrDefault(emptyList())
    }

    private fun cleanReleaseTitle(rawName: String, tagName: String, version: String): String {
        if (rawName.isBlank()) return "版本 v$version"
        val cleaned = rawName
            .removePrefix(tagName)
            .removePrefix("v$version")
            .removePrefix("V$version")
            .removePrefix(version)
            .trimStart(' ', '—', '-', ':', '：', '·')
            .trim()
        return cleaned.ifBlank { "版本 v$version" }
    }

    private fun parseReleaseBodyItems(body: String): List<String> {
        val rawLines = body.lines().map { it.trim() }
        val bulletLines = mutableListOf<String>()
        val fallbackLines = mutableListOf<String>()
        for (line in rawLines) {
            if (line.isBlank() || line.startsWith("#") || line == "---" || line == "***") continue
            val isBullet = line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ")
            if (isBullet) {
                val stripped = line.drop(2).replace("**", "").trim()
                if (stripped.isNotBlank()) bulletLines.add(stripped)
            } else {
                val cleaned = line.replace("**", "").trim()
                if (cleaned.isNotBlank()) fallbackLines.add(cleaned)
            }
        }
        return when {
            bulletLines.isNotEmpty() -> bulletLines
            fallbackLines.isNotEmpty() -> fallbackLines
            else -> listOf("常规优化与体验改进")
        }
    }
}

object AppChangelog {
    val builtInEntries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "2.2.0",
            title = "应用版本新增更新记录",
            date = "2026-12-14",
            items = listOf(
                "反馈设置 → 应用版本新增「更新记录」，随时查看每个版本更新了什么",
                "离线内置全部历史版本日志，联网时自动同步并合并 GitHub 最新 Release 记录",
                "版本卡片标注「当前版本」与「有新版本」，发现新版时可一键跳转更新"
            )
        ),
        ChangelogEntry(
            version = "2.1.0",
            title = "消除顺序识别不熟项 · 真推导口诀 · 题目回看",
            date = "2026-12-14",
            items = listOf(
                "重写全部 38 组百化分与平方记忆法，改用凑 20 法、20 倒推 0.3、折半链、夹心中值法等真正可推导的心算技巧",
                "配错速记弹窗新增「大小区分」提示，直接对比误选与目标分母",
                "新增消除顺序与停顿感知：自动识别留到最后靠排除消掉或思考较久的生疏项，加入巩固队列并在结算页单独提醒",
                "成语与速算解析弹窗支持点击外部「回看本题」，底部新增「← 上一题 / 看解析 / 下一题 →」自由回看且自动暂停计时"
            )
        ),
        ChangelogEntry(
            version = "2.0.0",
            title = "5 款考公小游戏上线 · 应用内检查更新",
            date = "2026-12-14",
            items = listOf(
                "新增 4 款考公速记小游戏：平方立方消消乐、高频资料公式、高频易混成语、速算与倍数秒杀",
                "首页新增科目分类筛选（全部 / 资料 / 数量 / 言语），快速切换备考模块",
                "新增应用内检查更新：支持自动与手动检查 GitHub Releases、SHA-256 校验并调起系统安装器升级"
            )
        ),
        ChangelogEntry(
            version = "1.1.0",
            title = "打卡热力图 · 错题多推巩固 · 记忆口诀指导",
            date = "2026-12-14",
            items = listOf(
                "首页新增近 13 周马卡龙绿阶打卡热力图，统计连续打卡天数与累计局数，点击格子可查看当日完成局数",
                "新增错题多推巩固队列：配错自动再推 3 局、用提示再推 2 局，新局无失误逐局移出",
                "配错时即时弹出速记指导卡片，第一时间理清易混点"
            )
        ),
        ChangelogEntry(
            version = "1.0.0",
            title = "考公小盒 · 百化分消消乐首发",
            date = "2026-12-14",
            items = listOf(
                "上线「百化分消消乐」4×6 卡片配对游戏，覆盖 38 组高频整数与小数分母百化分",
                "支持全部混合、基础整数、高频小数、弱项巩固 4 种练习模式，随时可查完整对照表",
                "内置离线 PCM 合成木鱼与五声音阶音效、柔和震动反馈及马卡龙护眼配色"
            )
        )
    )

    fun merge(builtIn: List<ChangelogEntry>, remote: List<ChangelogEntry>): List<ChangelogEntry> {
        val mergedByVersion = linkedMapOf<String, ChangelogEntry>()
        for (entry in builtIn) {
            val norm = UpdateVersionComparator.normalize(entry.version)
            if (norm.isNotBlank() && !mergedByVersion.containsKey(norm)) {
                mergedByVersion[norm] = entry.copy(version = norm)
            }
        }
        for (entry in remote) {
            val norm = UpdateVersionComparator.normalize(entry.version)
            if (norm.isNotBlank() && !mergedByVersion.containsKey(norm)) {
                mergedByVersion[norm] = entry.copy(version = norm)
            }
        }
        return mergedByVersion.values.sortedWith { a, b ->
            UpdateVersionComparator.compareDesc(a.version, b.version)
        }
    }
}

private class MiniJsonReader(private val text: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWs()
        if (idx >= text.length) error("Unexpected EOF")
        return when (val ch = text[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected char: $ch")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        idx++ // '{'
        val map = linkedMapOf<String, Any?>()
        skipWs()
        if (idx < text.length && text[idx] == '}') {
            idx++
            return map
        }
        while (idx < text.length) {
            skipWs()
            val key = parseString()
            skipWs()
            if (idx >= text.length || text[idx] != ':') error("Expected ':'")
            idx++
            val value = parseValue()
            map[key] = value
            skipWs()
            if (idx < text.length && text[idx] == ',') {
                idx++
            } else if (idx < text.length && text[idx] == '}') {
                idx++
                return map
            } else {
                error("Malformed object")
            }
        }
        error("Unterminated object")
    }

    private fun parseArray(): List<Any?> {
        idx++ // '['
        val list = mutableListOf<Any?>()
        skipWs()
        if (idx < text.length && text[idx] == ']') {
            idx++
            return list
        }
        while (idx < text.length) {
            list.add(parseValue())
            skipWs()
            if (idx < text.length && text[idx] == ',') {
                idx++
            } else if (idx < text.length && text[idx] == ']') {
                idx++
                return list
            } else {
                error("Malformed array")
            }
        }
        error("Unterminated array")
    }

    private fun parseString(): String {
        if (text[idx] != '"') error("Expected '\"'")
        idx++
        val sb = StringBuilder()
        while (idx < text.length) {
            val ch = text[idx++]
            if (ch == '"') return sb.toString()
            if (ch == '\\') {
                if (idx >= text.length) error("Bad escape")
                when (val esc = text[idx++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        val hex = text.substring(idx, (idx + 4).coerceAtMost(text.length))
                        sb.append(hex.toInt(16).toChar())
                        idx += 4
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(ch)
            }
        }
        error("Unterminated string")
    }

    private fun parseBoolean(): Boolean {
        return if (text.startsWith("true", idx)) {
            idx += 4
            true
        } else if (text.startsWith("false", idx)) {
            idx += 5
            false
        } else {
            error("Invalid boolean")
        }
    }

    private fun parseNull(): Any? {
        if (text.startsWith("null", idx)) {
            idx += 4
            return null
        }
        error("Invalid null")
    }

    private fun parseNumber(): Number {
        val start = idx
        if (text[idx] == '-') idx++
        while (idx < text.length && text[idx] in '0'..'9') idx++
        var isDouble = false
        if (idx < text.length && text[idx] == '.') {
            isDouble = true
            idx++
            while (idx < text.length && text[idx] in '0'..'9') idx++
        }
        if (idx < text.length && (text[idx] == 'e' || text[idx] == 'E')) {
            isDouble = true
            idx++
            if (idx < text.length && (text[idx] == '+' || text[idx] == '-')) idx++
            while (idx < text.length && text[idx] in '0'..'9') idx++
        }
        val numStr = text.substring(start, idx)
        return if (isDouble) numStr.toDouble() else numStr.toLong()
    }

    private fun skipWs() {
        while (idx < text.length && text[idx].isWhitespace()) idx++
    }
}

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val currentVersion: String) : UpdateUiState()
    data class Available(val release: ReleaseInfo, val currentVersion: String) : UpdateUiState()
    data class Downloading(
        val release: ReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState()
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean = false
    ) : UpdateUiState()
    data class Error(val message: String, val release: ReleaseInfo? = null) : UpdateUiState()
}

/**
 * Checks GitHub Releases (`ByteJuno/kaogongbox`), downloads the APK with redirect & SHA-256 verification,
 * and launches the system package installer via FileProvider.
 */
object AppUpdater {
    const val LATEST_RELEASE_API = "https://api.github.com/repos/ByteJuno/kaogongbox/releases/latest"
    const val RELEASES_LIST_API = "https://api.github.com/repos/ByteJuno/kaogongbox/releases?per_page=20"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val changelogExecutor = Executors.newSingleThreadExecutor()
    private val downloadCancelled = AtomicBoolean(false)
    private var hasRunStartupCheck = false

    var currentVersionName by mutableStateOf("2.2.0")
        private set

    var availableRelease by mutableStateOf<ReleaseInfo?>(null)
        private set

    var showUpdateDialog by mutableStateOf(false)
        private set

    var uiState by mutableStateOf<UpdateUiState>(UpdateUiState.Idle)
        private set

    var lastManualCheckMessage by mutableStateOf<String?>(null)
        private set

    var changelogEntries by mutableStateOf(AppChangelog.builtInEntries)
        private set

    var isLoadingChangelog by mutableStateOf(false)
        private set

    var changelogSyncHint by mutableStateOf<String?>(null)
        private set

    fun init(context: Context) {
        val pkgName = context.packageName
        val ver = runCatching {
            @Suppress("DEPRECATION")
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    pkgName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                context.packageManager.getPackageInfo(pkgName, 0)
            }
            info.versionName ?: "2.2.0"
        }.getOrDefault("2.2.0")
        currentVersionName = UpdateVersionComparator.normalize(ver)
    }

    fun refreshChangelog() {
        if (isLoadingChangelog) return
        isLoadingChangelog = true
        changelogSyncHint = "同步远端记录中..."

        changelogExecutor.execute {
            val result = runCatching {
                val jsonText = fetchText(RELEASES_LIST_API)
                UpdateReleaseParser.parseReleaseListJson(jsonText)
            }

            mainHandler.post {
                isLoadingChangelog = false
                val remote = result.getOrNull()
                if (result.isSuccess && !remote.isNullOrEmpty()) {
                    changelogEntries = AppChangelog.merge(AppChangelog.builtInEntries, remote)
                    changelogSyncHint = "已同步最新记录"
                } else {
                    changelogSyncHint = "离线内置记录"
                }
            }
        }
    }

    fun checkOnceOnStartup(context: Context) {
        if (hasRunStartupCheck) return
        hasRunStartupCheck = true
        checkForUpdate(context, silent = true)
    }

    fun checkForUpdate(context: Context, silent: Boolean) {
        if (uiState is UpdateUiState.Checking || uiState is UpdateUiState.Downloading) return
        val appContext = context.applicationContext
        if (!silent) {
            lastManualCheckMessage = null
            uiState = UpdateUiState.Checking
        }

        executor.execute {
            val result = runCatching {
                val jsonText = fetchText(LATEST_RELEASE_API)
                UpdateReleaseParser.parseLatestReleaseJson(jsonText)
            }

            mainHandler.post {
                val release = result.getOrNull()
                if (result.isFailure || release == null) {
                    if (silent) {
                        if (uiState is UpdateUiState.Checking) uiState = UpdateUiState.Idle
                    } else {
                        lastManualCheckMessage = "检查更新失败，请确认网络畅通后重试"
                        uiState = UpdateUiState.Idle
                    }
                    return@post
                }

                if (UpdateVersionComparator.isNewer(release.version, currentVersionName)) {
                    availableRelease = release
                    lastManualCheckMessage = "发现新版本 v${release.version}"
                    uiState = UpdateUiState.Available(release, currentVersionName)
                    val dismissedVersion = BoxStorage.getDismissedUpdateVersion()
                    if (!silent || dismissedVersion != release.version) {
                        showUpdateDialog = true
                    }
                } else {
                    availableRelease = null
                    if (!silent) {
                        lastManualCheckMessage = "当前已是最新版本 v$currentVersionName"
                        uiState = UpdateUiState.UpToDate(currentVersionName)
                    } else if (uiState is UpdateUiState.Checking) {
                        uiState = UpdateUiState.Idle
                    }
                }
            }
        }
    }

    fun openDialogForAvailable() {
        val release = availableRelease ?: return
        if (uiState !is UpdateUiState.Downloading && uiState !is UpdateUiState.ReadyToInstall) {
            uiState = UpdateUiState.Available(release, currentVersionName)
        }
        showUpdateDialog = true
    }

    fun dismissForLater() {
        availableRelease?.let { BoxStorage.setDismissedUpdateVersion(it.version) }
        showUpdateDialog = false
    }

    fun cancelDownload() {
        downloadCancelled.set(true)
        val release = availableRelease
        uiState = if (release != null) {
            UpdateUiState.Available(release, currentVersionName)
        } else {
            UpdateUiState.Idle
        }
    }

    fun startDownload(context: Context, release: ReleaseInfo) {
        if (uiState is UpdateUiState.Downloading) return
        val appContext = context.applicationContext
        downloadCancelled.set(false)
        uiState = UpdateUiState.Downloading(release, 0L, release.apkSizeBytes)

        executor.execute {
            val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val safeName = release.apkName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val partFile = File(updatesDir, "$safeName.part")
            val finalFile = File(updatesDir, safeName)

            val downloadResult = runCatching {
                val conn = openConnectionFollowingRedirects(release.apkDownloadUrl)
                try {
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                    val digest = if (release.sha256Hex != null) MessageDigest.getInstance("SHA-256") else null
                    var downloaded = 0L
                    var lastReportAt = 0L

                    conn.inputStream.use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                if (downloadCancelled.get()) {
                                    throw InterruptedException("Download cancelled")
                                }
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                digest?.update(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastReportAt >= 100L) {
                                    lastReportAt = now
                                    val snapshotBytes = downloaded
                                    mainHandler.post {
                                        if (!downloadCancelled.get()) {
                                            uiState = UpdateUiState.Downloading(release, snapshotBytes, totalBytes)
                                        }
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    if (digest != null && release.sha256Hex != null) {
                        val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                        if (!actualHex.equals(release.sha256Hex, ignoreCase = true)) {
                            partFile.delete()
                            error("安装包校验失败，请重试或通过浏览器下载")
                        }
                    }

                    if (finalFile.exists()) finalFile.delete()
                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }
                    finalFile
                } finally {
                    conn.disconnect()
                }
            }

            mainHandler.post {
                if (downloadCancelled.get()) {
                    runCatching { partFile.delete() }
                    return@post
                }
                val file = downloadResult.getOrNull()
                if (file == null) {
                    val msg = downloadResult.exceptionOrNull()?.message ?: "下载失败，请检查网络或用浏览器下载"
                    uiState = UpdateUiState.Error(msg, release)
                    return@post
                }
                val launched = installApk(appContext, file)
                uiState = UpdateUiState.ReadyToInstall(
                    release = release,
                    apkFile = file,
                    needsInstallPermission = !launched
                )
            }
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            runCatching {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
            }
            return false
        }

        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openInBrowser(context: Context, url: String) {
        if (url.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun fetchText(urlString: String): String {
        val conn = openConnectionFollowingRedirects(urlString, accept = "application/vnd.github+json")
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(
        startUrl: String,
        accept: String = "*/*"
    ): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 6000
                readTimeout = 10000
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "KaoGongBox-Android/$currentVersionName")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("Empty redirect location")
                currentUrl = URL(URL(currentUrl), location).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                error("HTTP $code")
            }
        }
        error("Too many redirects")
    }
}
