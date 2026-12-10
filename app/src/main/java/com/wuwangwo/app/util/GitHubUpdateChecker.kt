package com.wuwangwo.app.util

import com.wuwangwo.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GitHubVersionInfo(
    val currentVersion: String,
    val latestVersion: String,
    val hasNewerVersion: Boolean,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val htmlPageUrl: String,
    val checkedViaChannel: String = "公益加速通道"
)

object GitHubUpdateChecker {

    const val REPO_OWNER = "xiaoyaoiii"
    const val REPO_NAME = "ForgetMeNest"
    const val REPO_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_WEB_URL = "$REPO_WEB_URL/releases"

    private const val API_LATEST_RELEASE = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val API_TAGS = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/tags"
    private const val API_RELEASE_DIR = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/contents/release"
    private const val RAW_CHANGELOG_URL = "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/main/CHANGELOG.md"

    val MIRROR_PREFIXES = listOf(
        "公益加速通道 1 (ghfast)" to "https://ghfast.top/",
        "公益加速通道 2 (gh-proxy)" to "https://gh-proxy.com/"
    )

    suspend fun checkLatestVersion(preferMirrorFirst: Boolean = true): Result<GitHubVersionInfo> =
        withContext(Dispatchers.IO) {
            val currentVer = BuildConfig.VERSION_NAME
            var mirrorCandidate: GitHubVersionInfo? = null
            var apiCandidate: GitHubVersionInfo? = null
            var lastErr = "请检查网络连接后重试"

            if (preferMirrorFirst) {
                checkViaChangelogMirrors(currentVer, useMirrorsFirst = true)
                    .onSuccess { mirrorCandidate = it }
                    .onFailure { lastErr = it.message ?: lastErr }

                // 尝试补充读取官方 Release API（若网络可达且有更新的 Release 附件则取最新者）
                checkViaGitHubOfficialApi(currentVer, fastTimeout = mirrorCandidate != null)
                    .onSuccess { apiCandidate = it }
                    .onFailure { if (mirrorCandidate == null) lastErr = it.message ?: lastErr }
            } else {
                checkViaGitHubOfficialApi(currentVer, fastTimeout = false)
                    .onSuccess { apiCandidate = it }
                    .onFailure { lastErr = it.message ?: lastErr }

                if (apiCandidate == null) {
                    checkViaChangelogMirrors(currentVer, useMirrorsFirst = true)
                        .onSuccess { mirrorCandidate = it }
                        .onFailure { lastErr = it.message ?: lastErr }
                }
            }

            val chosen = when {
                mirrorCandidate != null && apiCandidate != null -> {
                    val m = mirrorCandidate!!
                    val a = apiCandidate!!
                    if (isRemoteNewer(a.latestVersion, m.latestVersion)) a else m
                }
                mirrorCandidate != null -> mirrorCandidate
                apiCandidate != null -> apiCandidate
                else -> null
            }

            if (chosen != null) {
                Result.success(chosen)
            } else {
                Result.failure(Exception("版本检测失败：$lastErr"))
            }
        }

    /**
     * 通过国内公益加速通道读取仓库 CHANGELOG.md 解析最新版本号与更新日志，无需直连 api.github.com 也能秒速检测更新
     */
    private fun checkViaChangelogMirrors(
        currentVer: String,
        useMirrorsFirst: Boolean
    ): Result<GitHubVersionInfo> {
        val urls = buildList {
            if (useMirrorsFirst) {
                MIRROR_PREFIXES.forEach { (name, prefix) -> add(name to "$prefix$RAW_CHANGELOG_URL") }
                add("GitHub Raw 直连" to RAW_CHANGELOG_URL)
            } else {
                add("GitHub Raw 直连" to RAW_CHANGELOG_URL)
                MIRROR_PREFIXES.forEach { (name, prefix) -> add(name to "$prefix$RAW_CHANGELOG_URL") }
            }
        }

        var lastCode = 0
        for ((channelName, targetUrl) in urls) {
            val resp = runCatching { httpGet(targetUrl, timeoutMs = 6000) }.getOrNull() ?: continue
            lastCode = resp.code
            if (resp.code == 200 && resp.body.contains("## ")) {
                val parsed = parseLatestFromChangelog(resp.body, currentVer, channelName)
                if (parsed != null) return Result.success(parsed)
            }
        }
        return Result.failure(Exception("加速通道暂不可达 (HTTP $lastCode)"))
    }

    private fun parseLatestFromChangelog(
        markdown: String,
        currentVer: String,
        channelName: String
    ): GitHubVersionInfo? {
        val headerRegex = Regex("""^##\s+(V?\d+(?:\.\d+)*)(?:\s*\(([^)]*)\))?""", RegexOption.MULTILINE)
        val match = headerRegex.find(markdown) ?: return null
        val verTag = match.groupValues[1].trim().let {
            if (it.startsWith("v") || it.startsWith("V")) it else "V$it"
        }

        val startIdx = match.range.last + 1
        val nextMatch = headerRegex.find(markdown, startIdx)
        val notesRaw = if (nextMatch != null) {
            markdown.substring(startIdx, nextMatch.range.first)
        } else {
            markdown.substring(startIdx)
        }.trim().ifBlank { "勿忘窝 $verTag 版本更新" }

        val encodedApkName = URLEncoder.encode("勿忘窝-$verTag.apk", "UTF-8").replace("+", "%20")
        val canonicalApkUrl = "$REPO_WEB_URL/raw/main/release/$encodedApkName"

        return GitHubVersionInfo(
            currentVersion = currentVer,
            latestVersion = verTag,
            hasNewerVersion = isRemoteNewer(remote = verTag, current = currentVer),
            releaseTitle = "勿忘窝 $verTag",
            releaseNotes = notesRaw,
            apkDownloadUrl = canonicalApkUrl,
            htmlPageUrl = RELEASES_WEB_URL,
            checkedViaChannel = channelName
        )
    }

    private fun checkViaGitHubOfficialApi(
        currentVer: String,
        fastTimeout: Boolean
    ): Result<GitHubVersionInfo> {
        return try {
            val timeout = if (fastTimeout) 4500 else 7500

            // 1. 优先查询 GitHub Releases /latest
            val releaseResp = httpGet(API_LATEST_RELEASE, timeout)
            if (releaseResp.code == 200 && releaseResp.body.isNotBlank()) {
                val json = JSONObject(releaseResp.body)
                val tagName = json.optString("tag_name").ifBlank { json.optString("name") }
                val title = json.optString("name").ifBlank { "勿忘窝 $tagName" }
                val body = json.optString("body").ifBlank { "已在 GitHub 发布新版本 $tagName" }
                val htmlUrl = json.optString("html_url").ifBlank { RELEASES_WEB_URL }

                var apkUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                            break
                        }
                    }
                }
                if (apkUrl == null) {
                    apkUrl = findRepoReleaseFolderApkInfo(timeout)?.second
                }

                return Result.success(
                    GitHubVersionInfo(
                        currentVersion = currentVer,
                        latestVersion = tagName,
                        hasNewerVersion = isRemoteNewer(remote = tagName, current = currentVer),
                        releaseTitle = title,
                        releaseNotes = body.trim(),
                        apkDownloadUrl = apkUrl,
                        htmlPageUrl = htmlUrl,
                        checkedViaChannel = "GitHub 官方 API"
                    )
                )
            }

            // 2. 兜底检查仓库 release/ 目录与 Git Tags
            val folderApkInfo = findRepoReleaseFolderApkInfo(timeout)
            val tagsResp = httpGet(API_TAGS, timeout)
            var bestTag: String? = folderApkInfo?.first

            if (tagsResp.code == 200 && tagsResp.body.isNotBlank()) {
                val arr = JSONArray(tagsResp.body)
                for (i in 0 until arr.length()) {
                    val candidate = arr.getJSONObject(i).optString("name")
                    if (bestTag == null || isRemoteNewer(candidate, bestTag)) {
                        bestTag = candidate
                    }
                }
            }

            if (!bestTag.isNullOrBlank()) {
                return Result.success(
                    GitHubVersionInfo(
                        currentVersion = currentVer,
                        latestVersion = bestTag,
                        hasNewerVersion = isRemoteNewer(remote = bestTag, current = currentVer),
                        releaseTitle = "勿忘窝 $bestTag",
                        releaseNotes = "检测到 GitHub 仓库最新版本：$bestTag",
                        apkDownloadUrl = folderApkInfo?.second,
                        htmlPageUrl = "$REPO_WEB_URL/releases",
                        checkedViaChannel = "GitHub 官方 API"
                    )
                )
            }

            Result.failure(Exception("GitHub 官方接口 HTTP ${releaseResp.code}"))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "无法连接 GitHub 官方接口"))
        }
    }

    private fun findRepoReleaseFolderApkInfo(timeoutMs: Int): Pair<String, String>? {
        val dirResp = runCatching { httpGet(API_RELEASE_DIR, timeoutMs) }.getOrNull() ?: return null
        if (dirResp.code != 200 || dirResp.body.isBlank()) return null
        val arr = JSONArray(dirResp.body)
        var bestVer: String? = null
        var bestUrl: String? = null
        val verRegex = Regex("""(V?\d+\.\d+\.\d+)""", RegexOption.IGNORE_CASE)

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val name = item.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                val ver = verRegex.find(name)?.groupValues?.get(1) ?: BuildConfig.VERSION_NAME
                val dl = item.optString("download_url").takeIf { it.isNotBlank() } ?: continue
                if (bestVer == null || isRemoteNewer(ver, bestVer)) {
                    bestVer = ver
                    bestUrl = dl
                }
            }
        }
        return if (bestVer != null && bestUrl != null) bestVer to bestUrl else null
    }

    private data class HttpResp(val code: Int, val body: String)

    private fun httpGet(urlStr: String, timeoutMs: Int): HttpResp {
        val conn = (URL(encodeNonAsciiUrl(urlStr)).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/vnd.github+json, text/plain, */*")
            setRequestProperty("User-Agent", "ForgetMeNest-Android-App")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResp(code, text)
        } finally {
            conn.disconnect()
        }
    }

    fun encodeNonAsciiUrl(rawUrl: String): String {
        val sb = StringBuilder(rawUrl.length + 16)
        for (ch in rawUrl) {
            if (ch.code <= 127 && ch != ' ') {
                sb.append(ch)
            } else {
                sb.append(URLEncoder.encode(ch.toString(), "UTF-8").replace("+", "%20"))
            }
        }
        return sb.toString()
    }

    fun isRemoteNewer(remote: String, current: String): Boolean {
        val rParts = parseVersionNumbers(remote)
        val cParts = parseVersionNumbers(current)
        if (rParts.isEmpty() || cParts.isEmpty()) {
            return remote.trim() != current.trim() && remote.isNotBlank()
        }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv > cv) return true
            if (rv < cv) return false
        }
        return false
    }

    private fun parseVersionNumbers(ver: String): List<Int> {
        val cleaned = ver.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }
}
