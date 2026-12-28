package com.example.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val htmlUrl: String,
    val isApkAsset: Boolean,
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class NoUpdate(val currentVersion: String, val latestTag: String?) : UpdateCheckResult
    data class UpdateAvailable(val info: UpdateInfo, val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String, val isNotFound: Boolean = false) : UpdateCheckResult
}

object GitHubUpdateChecker {
    private const val PREFS_NAME = "queen_kiosko_prefs"
    private const val KEY_GITHUB_REPO = "github_update_repo"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.\\-]+/[A-Za-z0-9_.\\-]+$")

    fun currentVersionName(): String = BuildConfig.VERSION_NAME

    fun isValidRepoSlug(value: String): Boolean = REPO_SLUG_REGEX.matches(value.trim())

    fun normalizeRepoSlug(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        return trimmed
    }

    fun getConfiguredRepo(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_GITHUB_REPO, null)?.trim().orEmpty()
        if (saved.isNotEmpty()) return saved
        return context.getString(R.string.github_update_repo).trim()
    }

    fun saveConfiguredRepo(context: Context, rawRepo: String): String {
        val normalized = normalizeRepoSlug(rawRepo)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GITHUB_REPO, normalized).apply()
        return normalized
    }

    suspend fun checkForUpdate(
        context: Context,
        repoOverride: String? = null,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = currentVersionName()
        val repoSlug = normalizeRepoSlug(repoOverride ?: getConfiguredRepo(context))
        if (repoSlug.isEmpty()) {
            return@withContext UpdateCheckResult.NotConfigured
        }
        if (!isValidRepoSlug(repoSlug)) {
            return@withContext UpdateCheckResult.Error(
                context.getString(R.string.update_error_invalid_repo)
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val apiUrl = URL("https://api.github.com/repos/$repoSlug/releases/latest")
            connection = (apiUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "QueenKiosko-Android/$currentVersion")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.Error(
                    message = context.getString(R.string.update_error_not_found, repoSlug),
                    isNotFound = true,
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    context.getString(R.string.update_error_http, code)
                )
            }

            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val json = JSONObject(body)

            val tagName = json.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.NoUpdate(
                    currentVersion = currentVersion,
                    latestTag = null,
                )
            }

            val cleanRemoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
            val releaseTitle = json.optString("name").trim().ifEmpty { tagName }
            val releaseNotes = json.optString("body").trim().take(1200)
            val htmlUrl = json.optString("html_url").trim()

            var apkDownloadUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name").lowercase()
                    val downloadUrl = asset.optString("browser_download_url").trim()
                    if (name.endsWith(".apk") && downloadUrl.startsWith("https://")) {
                        apkDownloadUrl = downloadUrl
                        break
                    }
                }
            }

            val safeHtmlUrl = htmlUrl.takeIf { it.startsWith("https://") }.orEmpty()
            val finalDownloadUrl = apkDownloadUrl ?: safeHtmlUrl

            if (isNewerVersion(remoteVersion = tagName, currentVersion = currentVersion) &&
                finalDownloadUrl.startsWith("https://")
            ) {
                UpdateCheckResult.UpdateAvailable(
                    info = UpdateInfo(
                        versionName = cleanRemoteVersion,
                        tagName = tagName,
                        releaseTitle = releaseTitle,
                        releaseNotes = releaseNotes,
                        downloadUrl = finalDownloadUrl,
                        htmlUrl = safeHtmlUrl,
                        isApkAsset = apkDownloadUrl != null,
                    ),
                    currentVersion = currentVersion,
                )
            } else {
                UpdateCheckResult.NoUpdate(
                    currentVersion = currentVersion,
                    latestTag = tagName,
                )
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?.let { context.getString(R.string.update_error_network_detail, it) }
                    ?: context.getString(R.string.update_error_network)
            )
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Compares numeric dot-separated version segments (e.g. "v1.2.0" vs "1.1").
     */
    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = extractVersionParts(remoteVersion)
        val currentParts = extractVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun extractVersionParts(raw: String): List<Int> {
        val stripped = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return stripped.split('.')
            .mapNotNull { part -> part.trim().takeWhile { it.isDigit() }.toIntOrNull() }
    }

    /**
     * Opens an HTTPS GitHub Release or APK URL in the system browser using zero-permission ACTION_VIEW.
     */
    fun openUrlExternally(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://")) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
