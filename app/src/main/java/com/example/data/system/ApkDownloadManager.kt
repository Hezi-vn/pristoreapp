package com.example.data.system

import android.app.DownloadManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.data.model.DownloadState
import com.example.data.model.StoreApp
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ApkDownloadManager(context: Context) {
  private val appContext = context.applicationContext
  private val downloadManager: DownloadManager? =
    appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _downloadStates = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
  val downloadStates: StateFlow<Map<String, DownloadState>> = _downloadStates.asStateFlow()

  private val _installSuccessEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
  val installSuccessEvents: SharedFlow<String> = _installSuccessEvents.asSharedFlow()

  private val activeJobs = mutableMapOf<String, Job>()
  private val pendingInstallFiles = mutableMapOf<String, File>()
  private val directClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(90, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  init {
    scope.launch {
      InstallResultBus.events.collect { event ->
        val tempFile = pendingInstallFiles.remove(event.appId)
        runCatching { tempFile?.delete() }

        when (event.status) {
          PackageInstaller.STATUS_SUCCESS -> {
            updateState(event.appId, DownloadState.Idle)
            _installSuccessEvents.tryEmit(event.appId)
          }
          PackageInstaller.STATUS_FAILURE_ABORTED -> {
            updateState(event.appId, DownloadState.Idle)
          }
          else -> {
            updateState(
              event.appId,
              DownloadState.Failed(mapInstallSessionFailure(event.status, event.statusMessage)),
            )
          }
        }
      }
    }
  }

  fun canRequestPackageInstalls(): Boolean {
    return try {
      appContext.packageManager.canRequestPackageInstalls()
    } catch (_: Exception) {
      false
    }
  }

  fun buildUnknownSourcesSettingsIntent(): Intent {
    return Intent(
      Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
      Uri.parse("package:${appContext.packageName}"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun setResolvingUrl(appId: String) {
    updateState(appId, DownloadState.Downloading(0f, 0L, 0L))
  }

  fun setFailed(appId: String, message: String) {
    updateState(appId, DownloadState.Failed(message))
  }

  fun startDownload(app: StoreApp, apkUrl: String) {
    val cleanUrl = normalizeDirectUrl(apkUrl.trim())
    if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
      updateState(app.id, DownloadState.Failed("Liên kết tải APK không hợp lệ."))
      return
    }
    if (cleanUrl.contains("drive.google.com/drive/folders/", ignoreCase = true)) {
      updateState(
        app.id,
        DownloadState.Failed(
          "Link đang trỏ tới thư mục Google Drive. Vui lòng dán link chia sẻ trực tiếp của tệp .apk."
        ),
      )
      return
    }
    if (activeJobs[app.id]?.isActive == true) return

    val fileName = sanitizeFileName("${app.packageName}_${app.versionCode}.apk")
    val internalApkDir = File(appContext.cacheDir, "apks").apply { mkdirs() }
    val internalTargetFile = File(internalApkDir, fileName)
    if (internalTargetFile.exists()) internalTargetFile.delete()

    val driveFileId = extractGoogleDriveFileId(cleanUrl)
    if (driveFileId != null) {
      updateState(app.id, DownloadState.Downloading(0f, 0L, 0L))
      val job =
        scope.launch {
          try {
            downloadGoogleDriveApk(app.id, driveFileId, internalTargetFile)
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            if (internalTargetFile.exists()) internalTargetFile.delete()
            updateState(
              app.id,
              DownloadState.Failed(e.localizedMessage ?: "Không thể tải APK từ Google Drive."),
            )
          }
        }
      activeJobs[app.id] = job
      return
    }

    val manager = downloadManager ?: run {
      updateState(app.id, DownloadState.Failed("Thiết bị không hỗ trợ DownloadManager."))
      return
    }

    val downloadsDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
    val externalTargetFile =
      if (downloadsDir != null) File(downloadsDir, fileName)
      else File(internalApkDir, fileName)
    if (externalTargetFile.exists()) externalTargetFile.delete()

    val request =
      try {
        DownloadManager.Request(Uri.parse(cleanUrl))
          .setTitle("${app.name} v${app.versionName}")
          .setDescription("Đang tải gói cài đặt từ PriStore")
          .setMimeType("application/vnd.android.package-archive")
          .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
          .setAllowedOverMetered(true)
          .setAllowedOverRoaming(true)
          .apply {
            if (downloadsDir != null) {
              setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, fileName)
            } else {
              setDestinationUri(Uri.fromFile(externalTargetFile))
            }
          }
      } catch (e: Exception) {
        updateState(app.id, DownloadState.Failed(e.localizedMessage ?: "Không thể tạo yêu cầu tải."))
        return
      }

    val downloadId =
      try {
        manager.enqueue(request)
      } catch (e: Exception) {
        updateState(app.id, DownloadState.Failed(e.localizedMessage ?: "Không thể bắt đầu tải."))
        return
      }

    updateState(app.id, DownloadState.Downloading(0f, 0L, 0L))

    val job =
      scope.launch {
        try {
          monitorDownload(manager, app.id, downloadId, externalTargetFile, internalTargetFile)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          updateState(
            app.id,
            DownloadState.Failed(e.localizedMessage ?: "Lỗi trong quá trình tải APK."),
          )
        }
      }
    activeJobs[app.id] = job
  }

  fun clearErrorOrReset(appId: String) {
    updateState(appId, DownloadState.Idle)
  }

  fun startDirectApkDownload(
    appId: String,
    expectedPackageName: String,
    minVersionCode: Long,
    fileName: String,
    apkUrl: String,
  ) {
    val cleanUrl = normalizeDirectUrl(apkUrl.trim())
    if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
      updateState(appId, DownloadState.Failed("Liên kết tải bản cập nhật không hợp lệ."))
      return
    }
    if (activeJobs[appId]?.isActive == true) return

    val internalApkDir = File(appContext.cacheDir, "apks").apply { mkdirs() }
    val targetFile = File(internalApkDir, sanitizeFileName(fileName))
    if (targetFile.exists()) targetFile.delete()

    updateState(appId, DownloadState.Downloading(0f, 0L, 0L))
    val job =
      scope.launch {
        try {
          downloadDirectOkHttpApk(
            appId = appId,
            apkUrl = cleanUrl,
            targetFile = targetFile,
            expectedPackageName = expectedPackageName,
            minVersionCode = minVersionCode,
          )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          if (targetFile.exists()) targetFile.delete()
          updateState(
            appId,
            DownloadState.Failed(e.localizedMessage ?: "Không thể tải bản cập nhật từ GitHub."),
          )
        }
      }
    activeJobs[appId] = job
  }

  private suspend fun downloadDirectOkHttpApk(
    appId: String,
    apkUrl: String,
    targetFile: File,
    expectedPackageName: String,
    minVersionCode: Long,
  ) {
    val req =
      Request.Builder()
        .url(apkUrl)
        .header("User-Agent", "PriStore-Android")
        .build()
    val call = directClient.newCall(req)
    val response = call.execute()
    response.use { res ->
      if (!res.isSuccessful) {
        throw IllegalStateException("Không tải được tệp APK (HTTP ${res.code}).")
      }
      val body = res.body ?: throw IllegalStateException("Phản hồi tải APK bị rỗng.")
      val totalBytes = body.contentLength().coerceAtLeast(0L)
      targetFile.parentFile?.mkdirs()

      var downloaded = 0L
      BufferedInputStream(body.byteStream(), 16 * 1024).use { input ->
        val buffer = ByteArray(16 * 1024)
        val firstRead = input.read(buffer)
        if (firstRead < 2 || buffer[0] != 0x50.toByte() || buffer[1] != 0x4B.toByte()) {
          throw IllegalStateException("Tệp tải từ GitHub không phải định dạng .apk hợp lệ.")
        }

        var lastEmitMs = 0L
        FileOutputStream(targetFile).use { out ->
          out.write(buffer, 0, firstRead)
          downloaded += firstRead
          emitProgress(appId, downloaded, totalBytes)

          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            out.write(buffer, 0, read)
            downloaded += read
            val now = System.currentTimeMillis()
            if (now - lastEmitMs >= 120L) {
              lastEmitMs = now
              emitProgress(appId, downloaded, totalBytes)
            }
          }
          out.flush()
        }
      }

      if (totalBytes > 0L && downloaded < totalBytes) {
        throw IllegalStateException("Tải bản cập nhật bị gián đoạn. Vui lòng thử lại.")
      }
    }

    val validation = validateDownloadedApk(targetFile)
    if (validation.error != null) {
      if (targetFile.exists()) targetFile.delete()
      throw IllegalStateException(validation.error)
    }
    if (!validation.packageName.isNullOrBlank() && validation.packageName != expectedPackageName) {
      if (targetFile.exists()) targetFile.delete()
      throw IllegalStateException(
        "APK trên GitHub có package (${validation.packageName}) không khớp với PriStore ($expectedPackageName)."
      )
    }
    if (validation.versionCode in 1 until minVersionCode) {
      if (targetFile.exists()) targetFile.delete()
      throw IllegalStateException(
        "APK trên GitHub có versionCode (${validation.versionCode}) thấp hơn bản hiện tại ($minVersionCode)."
      )
    }

    updateState(appId, DownloadState.Installing)
    installApkViaSessionOrFallback(
      apkFile = targetFile,
      parsedPackageName = validation.packageName,
      appId = appId,
    )
  }

  private suspend fun downloadGoogleDriveApk(
    appId: String,
    fileId: String,
    targetFile: File,
  ) {
    val cookies = mutableMapOf<String, String>()
    val initialUrl =
      "https://drive.usercontent.google.com/download?id=$fileId&export=download&authuser=0&confirm=t"
    var conn = openConnectionFollowingRedirects(initialUrl, cookies)

    if (conn.responseCode !in 200..299) {
      val code = conn.responseCode
      conn.disconnect()
      throw IllegalStateException("Google Drive trả về mã lỗi HTTP $code.")
    }

    val contentType = conn.contentType?.lowercase().orEmpty()
    if (contentType.contains("text/html")) {
      val html = conn.inputStream.bufferedReader().use { it.readText().take(262_144) }
      conn.disconnect()

      val confirmedUrl =
        extractDriveConfirmUrlFromHtml(html, fileId)
          ?: throw IllegalStateException(mapDriveHtmlError(html))
      conn = openConnectionFollowingRedirects(confirmedUrl, cookies)
      if (conn.responseCode !in 200..299) {
        val code = conn.responseCode
        conn.disconnect()
        throw IllegalStateException("Google Drive trả về mã lỗi HTTP $code.")
      }
      val secondType = conn.contentType?.lowercase().orEmpty()
      if (secondType.contains("text/html")) {
        val secondHtml = conn.inputStream.bufferedReader().use { it.readText().take(262_144) }
        conn.disconnect()
        throw IllegalStateException(mapDriveHtmlError(secondHtml))
      }
    }

    val totalBytes = conn.contentLengthLong.coerceAtLeast(0L)
    targetFile.parentFile?.mkdirs()

    var downloaded = 0L
    BufferedInputStream(conn.inputStream, 16 * 1024).use { input ->
      val buffer = ByteArray(16 * 1024)
      val firstRead = input.read(buffer)
      if (firstRead < 2 || buffer[0] != 0x50.toByte() || buffer[1] != 0x4B.toByte()) {
        conn.disconnect()
        throw IllegalStateException(
          "Link Google Drive không trả về tệp APK hợp lệ. Hãy bật chia sẻ công khai \"Bất kỳ ai có đường liên kết\"."
        )
      }

      var lastEmitMs = 0L
      FileOutputStream(targetFile).use { out ->
        out.write(buffer, 0, firstRead)
        downloaded += firstRead
        emitProgress(appId, downloaded, totalBytes)

        while (true) {
          val read = input.read(buffer)
          if (read == -1) break
          out.write(buffer, 0, read)
          downloaded += read
          val now = System.currentTimeMillis()
          if (now - lastEmitMs >= 150L) {
            lastEmitMs = now
            emitProgress(appId, downloaded, totalBytes)
          }
        }
        out.flush()
      }
    }
    conn.disconnect()

    if (totalBytes > 0L && downloaded < totalBytes) {
      throw IllegalStateException(
        "Quá trình tải APK bị gián đoạn ($downloaded / $totalBytes bytes). Hãy thử lại."
      )
    }

    val validationResult = validateDownloadedApk(targetFile)
    if (validationResult.error != null) {
      throw IllegalStateException(validationResult.error)
    }

    updateState(appId, DownloadState.Installing)
    installApkViaSessionOrFallback(
      apkFile = targetFile,
      parsedPackageName = validationResult.packageName,
      appId = appId,
    )
  }

  private fun emitProgress(appId: String, downloaded: Long, totalBytes: Long) {
    val progress =
      if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    updateState(appId, DownloadState.Downloading(progress, downloaded, totalBytes))
  }

  private fun openConnectionFollowingRedirects(
    startUrl: String,
    cookies: MutableMap<String, String>,
  ): HttpURLConnection {
    var currentUrl = startUrl
    var redirects = 0
    while (redirects < 10) {
      val conn =
        (URL(currentUrl).openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = false
          connectTimeout = 20_000
          readTimeout = 60_000
          setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
          if (cookies.isNotEmpty()) {
            setRequestProperty("Cookie", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" })
          }
        }
      conn.headerFields["Set-Cookie"]?.forEach { header ->
        val pair = header.substringBefore(";").trim()
        val eq = pair.indexOf('=')
        if (eq > 0) {
          cookies[pair.substring(0, eq).trim()] = pair.substring(eq + 1).trim()
        }
      }
      val status = conn.responseCode
      if (
        status == HttpURLConnection.HTTP_MOVED_TEMP ||
          status == HttpURLConnection.HTTP_MOVED_PERM ||
          status == HttpURLConnection.HTTP_SEE_OTHER ||
          status == 307 ||
          status == 308
      ) {
        val location = conn.getHeaderField("Location")
        conn.disconnect()
        if (location.isNullOrBlank()) {
          throw IllegalStateException("Chuyển hướng Google Drive không hợp lệ.")
        }
        currentUrl = URL(URL(currentUrl), location).toString()
        redirects++
        continue
      }
      return conn
    }
    throw IllegalStateException("Quá nhiều chuyển hướng khi tải từ Google Drive.")
  }

  private fun extractDriveConfirmUrlFromHtml(html: String, fileId: String): String? {
    val formRegex = Regex("""<form[^>]*id=["']download-form["'][^>]*action=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    val formMatch = formRegex.find(html)
    if (formMatch != null) {
      val action = formMatch.groupValues[1].replace("&amp;", "&")
      val inputRegex =
        Regex(
          """<input[^>]*type=["']hidden["'][^>]*name=["']([^"']+)["'][^>]*value=["']([^"']*)["']""",
          RegexOption.IGNORE_CASE,
        )
      val params =
        inputRegex.findAll(html).map { match ->
          val k = URLEncoder.encode(match.groupValues[1], "UTF-8")
          val v = URLEncoder.encode(match.groupValues[2], "UTF-8")
          "$k=$v"
        }.toList()
      if (params.isNotEmpty()) {
        val separator = if (action.contains("?")) "&" else "?"
        return action + separator + params.joinToString("&")
      }
    }

    val linkRegex = Regex("""href=["']([^"']*export=download[^"']*confirm=[^"']+)["']""", RegexOption.IGNORE_CASE)
    val linkMatch = linkRegex.find(html)
    if (linkMatch != null) {
      val raw = linkMatch.groupValues[1].replace("&amp;", "&")
      return if (raw.startsWith("http")) raw else "https://drive.google.com$raw"
    }

    val confirmTokenRegex = Regex("""name=["']confirm["']\s+value=["']([^"']+)["']""")
    val token = confirmTokenRegex.find(html)?.groupValues?.getOrNull(1)
    val uuid = Regex("""name=["']uuid["']\s+value=["']([^"']+)["']""").find(html)?.groupValues?.getOrNull(1)
    if (!token.isNullOrBlank()) {
      return buildString {
        append("https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=")
        append(URLEncoder.encode(token, "UTF-8"))
        if (!uuid.isNullOrBlank()) {
          append("&uuid=").append(URLEncoder.encode(uuid, "UTF-8"))
        }
      }
    }
    return null
  }

  private fun mapDriveHtmlError(html: String): String {
    val lower = html.lowercase()
    return when {
      lower.contains("servicelogin") ||
        lower.contains("accounts.google.com") ||
        lower.contains("you need access") ||
        lower.contains("request access") ->
        "File Google Drive đang ở chế độ riêng tư. Hãy bật chia sẻ \"Bất kỳ ai có đường liên kết\"."
      lower.contains("too many users") || lower.contains("quota") ->
        "File Google Drive tạm thời vượt quá giới hạn lượt tải, hãy thử lại sau."
      else ->
        "Không thể tải file APK từ liên kết Google Drive này. Hãy kiểm tra lại đường dẫn."
    }
  }

  private suspend fun monitorDownload(
    manager: DownloadManager,
    appId: String,
    downloadId: Long,
    externalTargetFile: File,
    internalFallbackFile: File,
  ) {
    val query = DownloadManager.Query().setFilterById(downloadId)
    var finished = false
    while (!finished) {
      val cursor = manager.query(query)
      var status = -1
      var reason = 0
      var bytesDownloaded = 0L
      var bytesTotal = 0L
      var localUriStr: String? = null
      cursor?.use { c ->
        if (c.moveToFirst()) {
          status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
          reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
          bytesDownloaded =
            c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
          bytesTotal = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
          val uriIdx = c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
          if (uriIdx >= 0) localUriStr = c.getString(uriIdx)
        } else {
          finished = true
          updateState(appId, DownloadState.Idle)
          return
        }
      }

      when (status) {
        DownloadManager.STATUS_PENDING,
        DownloadManager.STATUS_PAUSED,
        DownloadManager.STATUS_RUNNING -> {
          val progress =
            if (bytesTotal > 0L) (bytesDownloaded.toFloat() / bytesTotal.toFloat()).coerceIn(0f, 1f)
            else 0f
          updateState(appId, DownloadState.Downloading(progress, bytesDownloaded, bytesTotal))
        }
        DownloadManager.STATUS_SUCCESSFUL -> {
          finished = true
          val localFile = resolvePlayableLocalFile(manager, downloadId, externalTargetFile, localUriStr, internalFallbackFile)
          if (localFile == null) {
            updateState(appId, DownloadState.Failed("Không thể đọc tệp APK sau khi tải xong."))
            return
          }

          val validation = validateDownloadedApk(localFile)
          if (validation.error != null) {
            if (localFile.exists()) localFile.delete()
            updateState(appId, DownloadState.Failed(validation.error))
            return
          }

          updateState(appId, DownloadState.Installing)
          installApkViaSessionOrFallback(
            apkFile = localFile,
            parsedPackageName = validation.packageName,
            appId = appId,
          )
        }
        DownloadManager.STATUS_FAILED -> {
          finished = true
          updateState(appId, DownloadState.Failed(mapFailureReason(reason)))
        }
      }

      if (!finished) delay(300L)
    }
  }

  private fun resolvePlayableLocalFile(
    manager: DownloadManager,
    downloadId: Long,
    externalTargetFile: File,
    localUriStr: String?,
    internalFallbackFile: File,
  ): File? {
    if (externalTargetFile.exists() && externalTargetFile.length() > 0L && externalTargetFile.canRead()) {
      return externalTargetFile
    }
    if (!localUriStr.isNullOrBlank()) {
      val path = Uri.parse(localUriStr).path
      if (!path.isNullOrBlank()) {
        val candidate = File(path)
        if (candidate.exists() && candidate.length() > 0L && candidate.canRead()) {
          return candidate
        }
      }
    }
    val dmUri = runCatching { manager.getUriForDownloadedFile(downloadId) }.getOrNull() ?: return null
    return runCatching {
      internalFallbackFile.parentFile?.mkdirs()
      appContext.contentResolver.openInputStream(dmUri)?.use { input ->
        FileOutputStream(internalFallbackFile).use { output ->
          input.copyTo(output, bufferSize = 32 * 1024)
        }
      }
      internalFallbackFile.takeIf { it.exists() && it.length() > 0L }
    }.getOrNull()
  }

  private data class ApkValidationResult(
    val packageName: String? = null,
    val versionCode: Long = 0L,
    val error: String? = null,
  )

  private fun validateDownloadedApk(file: File): ApkValidationResult {
    if (!file.exists() || file.length() < 100L) {
      return ApkValidationResult(error = "Tệp APK tải về bị rỗng hoặc không tồn tại.")
    }

    val header = ByteArray(256)
    val bytesRead =
      runCatching { FileInputStream(file).use { it.read(header) } }.getOrDefault(0)
    if (bytesRead < 4) {
      return ApkValidationResult(error = "Tệp tải về không đủ dữ liệu để cài đặt.")
    }

    if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
      val snippet = String(header, 0, bytesRead, Charsets.UTF_8).lowercase()
      val msg =
        if (snippet.contains("<html") || snippet.contains("<!doctype") || snippet.trimStart().startsWith("<")) {
          "Liên kết tải trả về trang web (HTML) chứ không phải file .apk trực tiếp. Hãy kiểm tra lại link."
        } else {
          "Tệp tải về không phải định dạng gói cài đặt .apk hợp lệ."
        }
      return ApkValidationResult(error = msg)
    }

    val zipCheckError =
      runCatching {
        ZipFile(file).use { zip ->
          when {
            zip.getEntry("AndroidManifest.xml") != null -> null
            zip.getEntry("base/manifest/AndroidManifest.xml") != null ->
              "Tệp tải về là gói Android App Bundle (.aab), cần xuất ra file .apk mới cài trực tiếp được."
            else ->
              "Tệp tải về là file nén (.zip/.apks/.xapk), không phải file .apk cài đặt đơn lẻ."
          }
        }
      }.getOrElse {
        "Tệp APK bị lỗi hoặc tải chưa hoàn chỉnh (không thể mở cấu trúc gói)."
      }
    if (zipCheckError != null) {
      return ApkValidationResult(error = zipCheckError)
    }

    val basicInfo =
      runCatching { appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0) }
        .getOrNull()
        ?: return ApkValidationResult(
          error =
            "Không thể phân tích gói APK. Tệp có thể bị hỏng hoặc không tương thích Android ${Build.VERSION.RELEASE}."
        )

    val minSdk = basicInfo.applicationInfo?.minSdkVersion ?: 1
    if (minSdk > Build.VERSION.SDK_INT) {
      return ApkValidationResult(
        error =
          "Ứng dụng này yêu cầu Android API $minSdk trở lên (thiết bị hiện tại là Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})."
      )
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val sigInfo =
        runCatching {
          appContext.packageManager
            .getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            ?.signingInfo
        }.getOrNull()
      if (sigInfo != null &&
        sigInfo.apkContentsSigners.isNullOrEmpty() &&
        sigInfo.signingCertificateHistory.isNullOrEmpty()
      ) {
        return ApkValidationResult(
          error = "Tệp APK chưa được ký chữ ký số (unsigned APK), Android không thể cài đặt."
        )
      }
    }

    return ApkValidationResult(
      packageName = basicInfo.packageName,
      versionCode = PackageInfoCompat.getLongVersionCode(basicInfo),
    )
  }

  private suspend fun installApkViaSessionOrFallback(
    apkFile: File,
    parsedPackageName: String?,
    appId: String,
  ) {
    try {
      val packageInstaller = appContext.packageManager.packageInstaller
      val params =
        PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
          if (!parsedPackageName.isNullOrBlank()) {
            setAppPackageName(parsedPackageName)
          }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
          }
        }

      val sessionId = packageInstaller.createSession(params)
      val session = packageInstaller.openSession(sessionId)
      try {
        session.openWrite("base.apk", 0, apkFile.length()).use { out ->
          FileInputStream(apkFile).use { input ->
            input.copyTo(out, bufferSize = 64 * 1024)
          }
          session.fsync(out)
        }
      } catch (e: Exception) {
        runCatching { session.abandon() }
        throw e
      }

      pendingInstallFiles[appId] = apkFile

      val callbackIntent =
        Intent(appContext, InstallResultReceiver::class.java).apply {
          action = InstallResultReceiver.ACTION_INSTALL_RESULT
          putExtra(InstallResultReceiver.EXTRA_APP_ID, appId)
        }
      val piFlags =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
          PendingIntent.FLAG_UPDATE_CURRENT
        }
      val pendingIntent =
        PendingIntent.getBroadcast(appContext, sessionId, callbackIntent, piFlags)
      session.commit(pendingIntent.intentSender)
      session.close()
    } catch (_: Exception) {
      pendingInstallFiles.remove(appId)
      launchFallbackIntentInstaller(apkFile, appId)
      delay(1200L)
      updateState(appId, DownloadState.Idle)
    }
  }

  private suspend fun launchFallbackIntentInstaller(apkFile: File, appId: String) {
    withContext(Dispatchers.Main) {
      try {
        val contentUri =
          FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile,
          )
        val viewIntent =
          Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("", contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        if (viewIntent.resolveActivity(appContext.packageManager) != null) {
          appContext.startActivity(viewIntent)
        } else {
          updateState(appId, DownloadState.Failed("Không tìm thấy trình cài đặt gói APK trên máy."))
        }
      } catch (e: Exception) {
        updateState(
          appId,
          DownloadState.Failed(e.localizedMessage ?: "Không thể mở trình cài đặt APK."),
        )
      }
    }
  }

  private fun mapInstallSessionFailure(status: Int, rawMessage: String?): String {
    val cleanRaw = rawMessage?.trim().orEmpty()
    return when (status) {
      PackageInstaller.STATUS_FAILURE_CONFLICT ->
        "Xung đột chữ ký hoặc gói ứng dụng với phiên bản đã cài sẵn. Hãy gỡ bản cũ rồi cài lại."
      PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
        "Gói APK không tương thích với thiết bị hoặc phiên bản Android này."
      PackageInstaller.STATUS_FAILURE_INVALID ->
        "Gói APK không hợp lệ hoặc bị hỏng${if (cleanRaw.isNotEmpty()) " ($cleanRaw)" else ""}."
      PackageInstaller.STATUS_FAILURE_STORAGE ->
        "Bộ nhớ thiết bị không đủ dung lượng để cài đặt."
      PackageInstaller.STATUS_FAILURE_BLOCKED ->
        "Hệ thống đã chặn cài đặt ứng dụng này${if (cleanRaw.isNotEmpty()) " ($cleanRaw)" else ""}."
      else ->
        cleanRaw.ifEmpty { "Cài đặt thất bại (mã $status)." }
    }
  }

  private fun updateState(appId: String, state: DownloadState) {
    _downloadStates.update { current ->
      if (state is DownloadState.Idle) current - appId else current + (appId to state)
    }
  }

  private fun sanitizeFileName(raw: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
  }

  private fun normalizeDirectUrl(url: String): String {
    if (url.contains("dropbox.com", ignoreCase = true) && url.contains("dl=0")) {
      return url.replace("dl=0", "dl=1")
    }
    return url
  }

  private fun mapFailureReason(reason: Int): String =
    when (reason) {
      DownloadManager.ERROR_CANNOT_RESUME -> "Không thể tiếp tục tải xuống."
      DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Không tìm thấy bộ nhớ lưu trữ."
      DownloadManager.ERROR_FILE_ERROR -> "Lỗi ghi tệp APK."
      DownloadManager.ERROR_HTTP_DATA_ERROR -> "Lỗi đường truyền máy chủ."
      DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Bộ nhớ thiết bị không đủ dung lượng."
      DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Quá nhiều chuyển hướng liên kết."
      DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Liên kết tải trả về mã lỗi HTTP."
      else -> "Tải xuống thất bại (mã $reason)."
    }

  companion object {
    fun extractGoogleDriveFileId(url: String): String? {
      val trimmed = url.trim()
      if (!trimmed.contains("drive.google.com", ignoreCase = true) &&
        !trimmed.contains("drive.usercontent.google.com", ignoreCase = true)
      ) {
        return null
      }
      val patterns =
        listOf(
          Regex("""/file/d/([a-zA-Z0-9_-]+)"""),
          Regex("""[?&]id=([a-zA-Z0-9_-]+)"""),
        )
      for (pattern in patterns) {
        val id = pattern.find(trimmed)?.groupValues?.getOrNull(1)
        if (!id.isNullOrBlank()) return id
      }
      return null
    }
  }
}
