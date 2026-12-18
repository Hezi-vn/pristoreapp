package com.example.data.remote

import com.example.BuildConfig
import com.example.config.SelfUpdateConfig
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class SelfUpdateRelease(
  val tagName: String,
  val versionName: String,
  val versionCode: Long?,
  val releaseTitle: String,
  val changelog: String,
  val apkDownloadUrl: String,
  val apkFileName: String,
  val apkSizeBytes: Long,
  val releasePageUrl: String,
  val publishedAt: String,
)

sealed interface SelfUpdateCheckState {
  data object Idle : SelfUpdateCheckState

  data object Checking : SelfUpdateCheckState

  data class UpToDate(val checkedAtMs: Long) : SelfUpdateCheckState

  data class UpdateAvailable(val release: SelfUpdateRelease) : SelfUpdateCheckState

  data class Error(val message: String) : SelfUpdateCheckState
}

object GitHubSelfUpdateChecker {
  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()
  }

  suspend fun checkForUpdate(
    currentVersionName: String = BuildConfig.VERSION_NAME,
    currentVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
  ): Result<SelfUpdateRelease?> =
    withContext(Dispatchers.IO) {
      runCatching {
        val releaseJson =
          fetchLatestReleaseWithApk()
            ?: return@runCatching null

        val parsed = parseRelease(releaseJson) ?: return@runCatching null
        val isNewer =
          isRemoteVersionNewer(
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
            remoteVersionName = parsed.versionName,
            remoteVersionCode = parsed.versionCode,
          )
        if (isNewer) parsed else null
      }
    }

  private fun fetchLatestReleaseWithApk(): JSONObject? {
    val latestReq =
      Request.Builder()
        .url(SelfUpdateConfig.RELEASES_LATEST_API)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "PriStore-Android/${BuildConfig.VERSION_NAME}")
        .header("Cache-Control", "no-cache")
        .build()

    val latestResp =
      try {
        client.newCall(latestReq).execute()
      } catch (e: IOException) {
        throw IOException("Không thể kết nối tới GitHub để kiểm tra cập nhật.", e)
      }

    latestResp.use { res ->
      if (res.isSuccessful) {
        val body = res.body?.string().orEmpty()
        val json = runCatching { JSONObject(body) }.getOrNull()
        if (json != null && !json.optBoolean("draft", false) && selectApkAsset(json) != null) {
          return json
        }
      } else if (res.code == 403 || res.code == 429) {
        throw IOException("GitHub tạm giới hạn lượt kiểm tra, vui lòng thử lại sau ít phút.")
      } else if (res.code != 404) {
        throw IOException("GitHub trả về mã lỗi HTTP ${res.code}.")
      }
    }

    // Fallback to recent releases list (handles prereleases or releases where latest tag lacked an APK)
    val listReq =
      Request.Builder()
        .url(SelfUpdateConfig.RELEASES_LIST_API)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "PriStore-Android/${BuildConfig.VERSION_NAME}")
        .header("Cache-Control", "no-cache")
        .build()

    val listResp =
      try {
        client.newCall(listReq).execute()
      } catch (e: IOException) {
        throw IOException("Không thể kết nối tới GitHub để kiểm tra cập nhật.", e)
      }

    listResp.use { res ->
      if (res.code == 404) return null
      if (res.code == 403 || res.code == 429) {
        throw IOException("GitHub tạm giới hạn lượt kiểm tra, vui lòng thử lại sau ít phút.")
      }
      if (!res.isSuccessful) {
        throw IOException("GitHub trả về mã lỗi HTTP ${res.code}.")
      }
      val arr = runCatching { JSONArray(res.body?.string().orEmpty()) }.getOrNull() ?: return null
      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        if (item.optBoolean("draft", false)) continue
        if (selectApkAsset(item) != null) {
          return item
        }
      }
      return null
    }
  }

  private fun selectApkAsset(release: JSONObject): JSONObject? {
    val assets = release.optJSONArray("assets") ?: return null
    val candidates = mutableListOf<JSONObject>()
    for (i in 0 until assets.length()) {
      val asset = assets.optJSONObject(i) ?: continue
      val name = asset.optString("name", "")
      val url = asset.optString("browser_download_url", "")
      if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("http")) {
        candidates.add(asset)
      }
    }
    if (candidates.isEmpty()) return null
    return candidates.firstOrNull {
      val n = it.optString("name", "").lowercase()
      n.contains("release") || !n.contains("debug")
    } ?: candidates.first()
  }

  private fun parseRelease(release: JSONObject): SelfUpdateRelease? {
    val asset = selectApkAsset(release) ?: return null
    val tagName = release.optString("tag_name", "").trim()
    val apkName = asset.optString("name", "PriStore.apk").trim()
    val apkUrl = asset.optString("browser_download_url", "").trim()
    if (apkUrl.isBlank()) return null

    val bodyText = release.optString("body", "").trim()
    val titleText = release.optString("name", "").trim().ifBlank { tagName }
    val versionName = extractVersionName(tagName, apkName, titleText)
    val versionCode = extractVersionCode(tagName, bodyText, apkName)

    return SelfUpdateRelease(
      tagName = tagName.ifBlank { versionName },
      versionName = versionName,
      versionCode = versionCode,
      releaseTitle = titleText.ifBlank { "PriStore $versionName" },
      changelog = bodyText,
      apkDownloadUrl = apkUrl,
      apkFileName = apkName,
      apkSizeBytes = asset.optLong("size", 0L).coerceAtLeast(0L),
      releasePageUrl = release.optString("html_url", SelfUpdateConfig.RELEASES_WEB_URL),
      publishedAt = release.optString("published_at", ""),
    )
  }

  internal fun extractVersionName(tagName: String, apkName: String, title: String): String {
    val semverRegex = Regex("""(\d+(?:\.\d+){1,3})""")
    val fromTag = semverRegex.find(tagName)?.groupValues?.getOrNull(1)
    if (!fromTag.isNullOrBlank()) return fromTag

    val fromApk = semverRegex.find(apkName)?.groupValues?.getOrNull(1)
    if (!fromApk.isNullOrBlank()) return fromApk

    val fromTitle = semverRegex.find(title)?.groupValues?.getOrNull(1)
    if (!fromTitle.isNullOrBlank()) return fromTitle

    return tagName.removePrefix("v").removePrefix("V").ifBlank { "1.0.0" }
  }

  internal fun extractVersionCode(tagName: String, body: String, apkName: String): Long? {
    Regex("""\+(\d+)""").find(tagName)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { return it }
    Regex("""(?:versionCode|build)\s*[:=#]?\s*(\d+)""", RegexOption.IGNORE_CASE)
      .find(body)
      ?.groupValues
      ?.getOrNull(1)
      ?.toLongOrNull()
      ?.let { return it }
    Regex("""(?:vc|build)[_-]?(\d+)""", RegexOption.IGNORE_CASE)
      .find(apkName)
      ?.groupValues
      ?.getOrNull(1)
      ?.toLongOrNull()
      ?.let { return it }
    return null
  }

  internal fun isRemoteVersionNewer(
    currentVersionName: String,
    currentVersionCode: Long,
    remoteVersionName: String,
    remoteVersionCode: Long?,
  ): Boolean {
    if (remoteVersionCode != null) {
      if (remoteVersionCode > currentVersionCode) return true
      if (remoteVersionCode < currentVersionCode) return false
    }
    val cmp = compareSemVer(remoteVersionName, currentVersionName)
    if (cmp != 0) return cmp > 0

    // Fallback when tag uses a plain integer like "v2" or "2"
    val remoteSingleNumber = remoteVersionName.trim().toLongOrNull()
    if (remoteSingleNumber != null && remoteSingleNumber > currentVersionCode) {
      return true
    }
    return false
  }

  private fun compareSemVer(a: String, b: String): Int {
    val partsA = parseNumericSegments(a)
    val partsB = parseNumericSegments(b)
    val maxLen = maxOf(partsA.size, partsB.size)
    if (maxLen == 0) return 0
    for (i in 0 until maxLen) {
      val va = partsA.getOrElse(i) { 0L }
      val vb = partsB.getOrElse(i) { 0L }
      if (va != vb) return va.compareTo(vb)
    }
    return 0
  }

  private fun parseNumericSegments(raw: String): List<Long> {
    val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore('+').substringBefore('-')
    return clean.split('.').mapNotNull { it.trim().toLongOrNull() }
  }
}
