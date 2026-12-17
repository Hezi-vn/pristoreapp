package com.example.data.system

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.model.DownloadState
import com.example.data.model.StoreApp
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

  private val activeJobs = mutableMapOf<String, Job>()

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
    val manager = downloadManager ?: run {
      updateState(app.id, DownloadState.Failed("Thiết bị không hỗ trợ DownloadManager."))
      return
    }
    val cleanUrl = apkUrl.trim()
    if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
      updateState(app.id, DownloadState.Failed("Liên kết tải APK không hợp lệ."))
      return
    }
    if (activeJobs[app.id]?.isActive == true) return

    val fileName = sanitizeFileName("${app.packageName}_${app.versionCode}.apk")
    val downloadsDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
    val targetFile =
      if (downloadsDir != null) File(downloadsDir, fileName)
      else File(appContext.cacheDir, fileName)
    if (targetFile.exists()) {
      targetFile.delete()
    }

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
              setDestinationUri(Uri.fromFile(targetFile))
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
          monitorDownload(manager, app.id, downloadId, targetFile)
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

  private suspend fun monitorDownload(
    manager: DownloadManager,
    appId: String,
    downloadId: Long,
    fallbackFile: File,
  ) {
    val query = DownloadManager.Query().setFilterById(downloadId)
    var finished = false
    while (!finished) {
      val cursor = manager.query(query)
      var status = -1
      var reason = 0
      var bytesDownloaded = 0L
      var bytesTotal = 0L
      cursor?.use { c ->
        if (c.moveToFirst()) {
          status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
          reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
          bytesDownloaded =
            c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
          bytesTotal = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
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
          updateState(appId, DownloadState.Installing)
          launchInstaller(manager, downloadId, fallbackFile, appId)
          delay(1200L)
          updateState(appId, DownloadState.Idle)
        }
        DownloadManager.STATUS_FAILED -> {
          finished = true
          updateState(appId, DownloadState.Failed(mapFailureReason(reason)))
        }
      }

      if (!finished) delay(300L)
    }
  }

  private suspend fun launchInstaller(
    manager: DownloadManager,
    downloadId: Long,
    fallbackFile: File,
    appId: String,
  ) {
    withContext(Dispatchers.Main) {
      try {
        val contentUri =
          if (fallbackFile.exists() && fallbackFile.length() > 0L) {
            FileProvider.getUriForFile(
              appContext,
              "${appContext.packageName}.fileprovider",
              fallbackFile,
            )
          } else {
            manager.getUriForDownloadedFile(downloadId)
              ?: FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                fallbackFile,
              )
          }

        val installIntent =
          Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        if (installIntent.resolveActivity(appContext.packageManager) != null) {
          appContext.startActivity(installIntent)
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

  private fun updateState(appId: String, state: DownloadState) {
    _downloadStates.update { current ->
      if (state is DownloadState.Idle) current - appId else current + (appId to state)
    }
  }

  private fun sanitizeFileName(raw: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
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
}
