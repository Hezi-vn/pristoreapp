package com.example.data.model

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface AppInstallStatus {
  data object NotInstalled : AppInstallStatus
  data class InstalledLatest(
    val installedVersionName: String,
    val installedVersionCode: Long,
  ) : AppInstallStatus
  data class UpdateAvailable(
    val installedVersionName: String,
    val installedVersionCode: Long,
  ) : AppInstallStatus
}

sealed interface DownloadState {
  data object Idle : DownloadState
  data class Downloading(
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : DownloadState
  data object Installing : DownloadState
  data class Failed(val message: String) : DownloadState
}

data class AppWithStatus(
  val app: StoreApp,
  val installStatus: AppInstallStatus,
  val downloadState: DownloadState = DownloadState.Idle,
)
