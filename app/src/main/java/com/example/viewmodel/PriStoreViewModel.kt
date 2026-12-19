package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.config.AdminConfig
import com.example.config.SelfUpdateConfig
import com.example.data.auth.AuthManager
import com.example.data.auth.authStateFlow
import com.example.data.model.AppInstallStatus
import com.example.data.model.AppStatusValues
import com.example.data.model.AppWithStatus
import com.example.data.model.CreatedDeveloperCredentials
import com.example.data.model.DevRequest
import com.example.data.model.DeveloperProfile
import com.example.data.model.DownloadState
import com.example.data.model.StoreApp
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.remote.GitHubSelfUpdateChecker
import com.example.data.remote.SelfUpdateCheckOutcome
import com.example.data.remote.SelfUpdateCheckState
import com.example.data.remote.SelfUpdateRelease
import com.example.data.repository.StoreAppRepository
import com.example.data.system.ApkDownloadManager
import com.example.data.system.InstalledAppChecker
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class PriStoreViewModel(
  private val repository: StoreAppRepository,
  private val auth: FirebaseAuth,
  private val installedChecker: InstalledAppChecker,
  private val downloadManager: ApkDownloadManager,
) : ViewModel() {

  private val _installedPackages =
    MutableStateFlow<Map<String, InstalledAppChecker.InstalledVersion>>(emptyMap())

  private val _retryTrigger = MutableStateFlow(0)

  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedCategory = MutableStateFlow<String?>(null)
  val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _pendingInstallPermissionApp = MutableStateFlow<StoreApp?>(null)
  val pendingInstallPermissionApp: StateFlow<StoreApp?> =
    _pendingInstallPermissionApp.asStateFlow()

  private val _adminSaving = MutableStateFlow(false)
  val adminSaving: StateFlow<Boolean> = _adminSaving.asStateFlow()

  private val _createdDevCredentials = MutableStateFlow<CreatedDeveloperCredentials?>(null)
  val createdDevCredentials: StateFlow<CreatedDeveloperCredentials?> =
    _createdDevCredentials.asStateFlow()

  private val _selfUpdateState = MutableStateFlow<SelfUpdateCheckState>(SelfUpdateCheckState.Idle)
  val selfUpdateState: StateFlow<SelfUpdateCheckState> = _selfUpdateState.asStateFlow()

  private val _dismissedSelfUpdateTag = MutableStateFlow<String?>(null)
  private var pendingSelfUpdateRelease: SelfUpdateRelease? = null

  val selfUpdateDownloadState: StateFlow<DownloadState> =
    downloadManager.downloadStates
      .map { it[SelfUpdateConfig.SELF_UPDATE_APP_ID] ?: DownloadState.Idle }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DownloadState.Idle,
      )

  val showSelfUpdatePrompt: StateFlow<SelfUpdateRelease?> =
    combine(_selfUpdateState, _dismissedSelfUpdateTag) { checkState, dismissedTag ->
      val release = (checkState as? SelfUpdateCheckState.UpdateAvailable)?.release
      if (release != null && release.tagName != dismissedTag) release else null
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = null,
    )

  val currentUser: StateFlow<FirebaseUser?> =
    auth.authStateFlow()
      .catch { emit(null) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = runCatching { auth.currentUser }.getOrNull(),
      )

  val developerProfile: StateFlow<DeveloperProfile?> =
    currentUser
      .flatMapLatest { user ->
        if (user == null || AdminConfig.isAdmin(user.uid)) flowOf(null)
        else repository.observeDeveloperProfile(user.uid).catch { emit(null) }
      }
      .catch { emit(null) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null,
      )

  val userRole: StateFlow<UserRole> =
    combine(currentUser, developerProfile) { user, devProfile ->
      when {
        user != null && AdminConfig.isAdmin(user.uid) -> UserRole.ADMIN
        user != null && devProfile != null -> UserRole.DEVELOPER
        else -> UserRole.USER
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue =
        if (AdminConfig.isAdmin(runCatching { auth.currentUser?.uid }.getOrNull())) {
          UserRole.ADMIN
        } else {
          UserRole.USER
        },
    )

  /**
   * Luồng cửa hàng công khai: chỉ truy vấn các app có status = "approved"
   */
  val appsState: StateFlow<UiState<List<AppWithStatus>>> =
    _retryTrigger
      .flatMapLatest {
        combine(
          repository.observeApprovedApps(),
          _installedPackages,
          downloadManager.downloadStates,
        ) { apps, installedMap, downloads ->
          val enriched =
            apps.map { app ->
              AppWithStatus(
                app = app,
                installStatus = installedChecker.resolveStatus(app, installedMap),
                downloadState = downloads[app.id] ?: DownloadState.Idle,
              )
            }
          UiState.Success(enriched) as UiState<List<AppWithStatus>>
        }.catch { error ->
          emit(UiState.Error(mapObserveError(error)))
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  /**
   * Luồng ứng dụng của nhà phát triển (whereEqualTo("ownerUid", uid))
   */
  val myAppsState: StateFlow<List<StoreApp>> =
    combine(currentUser, userRole) { user, role -> user to role }
      .flatMapLatest { (user, role) ->
        if (user != null && role == UserRole.DEVELOPER) {
          repository.observeMyApps(user.uid).catch { emit(emptyList()) }
        } else {
          flowOf(emptyList())
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  /**
   * Luồng toàn bộ ứng dụng dành riêng cho Admin (tất cả trạng thái)
   */
  val adminAppsState: StateFlow<List<StoreApp>> =
    userRole
      .flatMapLatest { role ->
        if (role == UserRole.ADMIN) {
          repository.observeAllAppsAdmin().catch { emit(emptyList()) }
        } else {
          flowOf(emptyList())
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val pendingApprovalApps: StateFlow<List<StoreApp>> =
    adminAppsState
      .map { list -> list.filter { it.status == AppStatusValues.PENDING } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val devRequestsState: StateFlow<List<DevRequest>> =
    userRole
      .flatMapLatest { role ->
        if (role == UserRole.ADMIN) {
          repository.observeDevRequests().catch { emit(emptyList()) }
        } else {
          flowOf(emptyList())
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  private var lastFailedMessages: Map<String, String> = emptyMap()

  init {
    refreshInstalledApps()
    checkForSelfUpdate(userInitiated = false)
    viewModelScope.launch {
      downloadManager.downloadStates.collect { states ->
        val currentFailed =
          states.mapNotNull { (id, state) ->
            (state as? DownloadState.Failed)?.let { id to it.message }
          }.toMap()
        currentFailed.forEach { (id, msg) ->
          if (lastFailedMessages[id] != msg) {
            _snackbarMessage.value = msg
          }
        }
        lastFailedMessages = currentFailed
      }
    }
    viewModelScope.launch {
      downloadManager.installSuccessEvents.collect {
        refreshInstalledApps()
        _snackbarMessage.value = "Cài đặt ứng dụng thành công."
      }
    }
  }

  fun checkForSelfUpdate(userInitiated: Boolean = true) {
    if (_selfUpdateState.value is SelfUpdateCheckState.Checking) return
    viewModelScope.launch {
      val previous = _selfUpdateState.value
      _selfUpdateState.value = SelfUpdateCheckState.Checking
      GitHubSelfUpdateChecker.checkForUpdate()
        .onSuccess { outcome ->
          when (outcome) {
            is SelfUpdateCheckOutcome.UpdateAvailable -> {
              _selfUpdateState.value = SelfUpdateCheckState.UpdateAvailable(outcome.release)
              if (userInitiated) {
                _dismissedSelfUpdateTag.value = null
              }
            }
            is SelfUpdateCheckOutcome.UpToDate -> {
              val remoteVer = outcome.latestRelease.versionName
              _selfUpdateState.value =
                SelfUpdateCheckState.UpToDate(
                  checkedAtMs = System.currentTimeMillis(),
                  latestRemoteVersion = remoteVer,
                )
              if (userInitiated) {
                _snackbarMessage.value =
                  "PriStore đang ở phiên bản mới nhất (máy: v${BuildConfig.VERSION_NAME}, GitHub: v$remoteVer)."
              }
            }
          }
        }
        .onFailure { err ->
          if (userInitiated) {
            val msg = err.localizedMessage ?: "Không thể kiểm tra cập nhật từ GitHub."
            _selfUpdateState.value = SelfUpdateCheckState.Error(msg)
            _snackbarMessage.value = msg
          } else {
            _selfUpdateState.value =
              if (previous is SelfUpdateCheckState.UpdateAvailable) previous
              else SelfUpdateCheckState.Idle
          }
        }
    }
  }

  fun dismissSelfUpdatePrompt(tagName: String) {
    _dismissedSelfUpdateTag.value = tagName
  }

  fun startSelfUpdate(release: SelfUpdateRelease) {
    _dismissedSelfUpdateTag.value = release.tagName
    val currentDl = selfUpdateDownloadState.value
    if (currentDl is DownloadState.Downloading || currentDl is DownloadState.Installing) return
    if (currentDl is DownloadState.Failed) {
      downloadManager.clearErrorOrReset(SelfUpdateConfig.SELF_UPDATE_APP_ID)
    }

    if (!downloadManager.canRequestPackageInstalls()) {
      pendingSelfUpdateRelease = release
      _pendingInstallPermissionApp.value =
        StoreApp(
          id = SelfUpdateConfig.SELF_UPDATE_APP_ID,
          name = "PriStore",
          packageName = BuildConfig.APPLICATION_ID,
          versionName = release.versionName,
          versionCode = release.versionCode ?: (BuildConfig.VERSION_CODE + 1L),
        )
      return
    }

    _snackbarMessage.value = "Đang tải bản cập nhật PriStore v${release.versionName}…"
    downloadManager.startDirectApkDownload(
      appId = SelfUpdateConfig.SELF_UPDATE_APP_ID,
      expectedPackageName = BuildConfig.APPLICATION_ID,
      minVersionCode = BuildConfig.VERSION_CODE.toLong(),
      fileName = release.apkFileName.ifBlank { "PriStore-${release.versionName}.apk" },
      apkUrl = release.apkDownloadUrl,
    )
  }

  fun refreshInstalledApps() {
    viewModelScope.launch {
      val scanned = withContext(Dispatchers.IO) { installedChecker.scanInstalledPackages() }
      _installedPackages.value = scanned
    }
  }

  fun pullToRefresh() {
    if (_isRefreshing.value) return
    viewModelScope.launch {
      _isRefreshing.value = true
      try {
        checkForSelfUpdate(userInitiated = false)
        val scanned = withContext(Dispatchers.IO) { installedChecker.scanInstalledPackages() }
        _installedPackages.value = scanned
        if (appsState.value is UiState.Error) {
          _retryTrigger.update { it + 1 }
        } else {
          val result = repository.refreshApprovedAppsFromServer()
          result.onFailure { err ->
            _snackbarMessage.value =
              mapFriendlyError(err, "Không thể làm mới từ máy chủ.")
          }
        }
      } finally {
        _isRefreshing.value = false
      }
    }
  }

  fun onSearchQueryChanged(query: String) {
    _searchQuery.value = query
  }

  fun onCategorySelected(category: String?) {
    _selectedCategory.value = category
  }

  fun onPrimaryActionClick(item: AppWithStatus) {
    val isAdmin = userRole.value == UserRole.ADMIN
    if (item.app.internal && !isAdmin) {
      _snackbarMessage.value = "Ứng dụng nội bộ chỉ dành cho quản trị viên."
      return
    }

    when (item.downloadState) {
      is DownloadState.Downloading,
      is DownloadState.Installing -> return
      is DownloadState.Failed -> downloadManager.clearErrorOrReset(item.app.id)
      DownloadState.Idle -> Unit
    }

    when (item.installStatus) {
      is AppInstallStatus.InstalledLatest -> {
        val launched = installedChecker.launchApp(item.app.packageName)
        if (!launched) {
          _snackbarMessage.value = "Không tìm thấy màn hình khởi chạy của ${item.app.name}."
        }
      }
      is AppInstallStatus.NotInstalled,
      is AppInstallStatus.UpdateAvailable -> {
        requestDownloadOrPermission(item.app)
      }
    }
  }

  fun onUninstallClick(app: StoreApp) {
    val launched = installedChecker.uninstallApp(app.packageName)
    if (!launched) {
      _snackbarMessage.value = "Không thể mở trình gỡ cài đặt cho ${app.name}."
    }
  }

  fun updateAllApps(items: List<AppWithStatus>) {
    val isAdmin = userRole.value == UserRole.ADMIN
    val eligible = items.filter { !it.app.internal || isAdmin }
    if (eligible.isEmpty()) {
      _snackbarMessage.value = "Không có bản cập nhật nào khả dụng cho tài khoản hiện tại."
      return
    }
    if (!downloadManager.canRequestPackageInstalls()) {
      _pendingInstallPermissionApp.value = eligible.first().app
      return
    }
    eligible.forEach { item ->
      if (item.downloadState is DownloadState.Idle || item.downloadState is DownloadState.Failed) {
        resolveUrlAndDownload(item.app)
      }
    }
    _snackbarMessage.value = "Đang tải ${eligible.size} bản cập nhật…"
  }

  private fun requestDownloadOrPermission(app: StoreApp) {
    if (!downloadManager.canRequestPackageInstalls()) {
      _pendingInstallPermissionApp.value = app
      return
    }
    resolveUrlAndDownload(app)
  }

  private fun resolveUrlAndDownload(app: StoreApp) {
    downloadManager.setResolvingUrl(app.id)
    viewModelScope.launch {
      repository
        .getSecureDownloadUrl(app.id)
        .onSuccess { url ->
          downloadManager.startDownload(app, url)
        }
        .onFailure { err ->
          val msg = mapFriendlyError(err, "Không thể lấy liên kết tải APK.")
          downloadManager.setFailed(app.id, msg)
          _snackbarMessage.value = msg
        }
    }
  }

  fun dismissInstallPermissionDialog() {
    _pendingInstallPermissionApp.value = null
    pendingSelfUpdateRelease = null
  }

  fun openUnknownSourcesSettings() = downloadManager.buildUnknownSourcesSettingsIntent()

  fun retryPendingDownloadIfPermitted() {
    val pending = _pendingInstallPermissionApp.value ?: return
    if (downloadManager.canRequestPackageInstalls()) {
      _pendingInstallPermissionApp.value = null
      if (pending.id == SelfUpdateConfig.SELF_UPDATE_APP_ID) {
        val release = pendingSelfUpdateRelease
        pendingSelfUpdateRelease = null
        if (release != null) {
          startSelfUpdate(release)
        }
      } else {
        resolveUrlAndDownload(pending)
      }
    }
  }

  fun signInWithEmail(email: String, password: String, onDone: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      val res = AuthManager.signInWithEmail(auth, email, password)
      res
        .onSuccess { user ->
          _snackbarMessage.value =
            if (AdminConfig.isAdmin(user.uid)) "Đăng nhập Quản trị viên thành công."
            else "Đăng nhập thành công."
          onDone(true, null)
        }
        .onFailure { err ->
          onDone(false, err.localizedMessage ?: "Đăng nhập thất bại.")
        }
    }
  }

  fun sendPasswordReset(email: String, onDone: (Boolean, String) -> Unit) {
    viewModelScope.launch {
      AuthManager.sendPasswordReset(auth, email)
        .onSuccess {
          val msg = "Đã gửi email đặt lại mật khẩu tới ${email.trim()}."
          _snackbarMessage.value = msg
          onDone(true, msg)
        }
        .onFailure { err ->
          onDone(false, err.localizedMessage ?: "Không thể gửi email đặt lại mật khẩu.")
        }
    }
  }

  fun submitDevRequest(
    name: String,
    email: String,
    appDescription: String,
    contactLink: String,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      repository
        .submitDevRequest(name, email, appDescription, contactLink)
        .onSuccess {
          _snackbarMessage.value = "Đã gửi yêu cầu làm nhà phát triển!"
          onDone(true, null)
        }
        .onFailure { err ->
          onDone(false, mapFriendlyError(err, "Không thể gửi yêu cầu."))
        }
    }
  }

  fun createDeveloperAccount(
    context: Context,
    request: DevRequest,
    email: String,
    password: String,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      _adminSaving.value = true
      try {
        val authRes = AuthManager.createDeveloperAuthAccount(context, email, password)
        authRes
          .onSuccess { newUid ->
            repository
              .completeDeveloperRegistration(
                requestId = request.id,
                developerUid = newUid,
                name = request.name,
                email = email.trim(),
              )
              .onSuccess {
                _createdDevCredentials.value =
                  CreatedDeveloperCredentials(
                    uid = newUid,
                    name = request.name,
                    email = email.trim(),
                    password = password,
                  )
                _snackbarMessage.value = "Đã tạo tài khoản nhà phát triển."
                onDone(true, null)
              }
              .onFailure { err ->
                onDone(false, mapFriendlyError(err, "Lỗi lưu hồ sơ nhà phát triển."))
              }
          }
          .onFailure { err ->
            onDone(false, mapFriendlyError(err, "Không thể tạo tài khoản Auth."))
          }
      } finally {
        _adminSaving.value = false
      }
    }
  }

  fun clearCreatedDevCredentials() {
    _createdDevCredentials.value = null
  }

  suspend fun loadSecureUrlForEdit(appId: String): String {
    return repository.getSecureDownloadUrl(appId).getOrElse { "" }
  }

  fun saveApp(app: StoreApp, apkUrl: String, isEdit: Boolean, onSuccess: () -> Unit) {
    if (_adminSaving.value) return
    val isAdmin = userRole.value == UserRole.ADMIN
    val devProfile = developerProfile.value
    viewModelScope.launch {
      _adminSaving.value = true
      try {
        repository
          .saveApp(
            app = app,
            apkUrl = apkUrl,
            isEdit = isEdit,
            isAdmin = isAdmin,
            developerProfile = devProfile,
          )
          .onSuccess {
            _snackbarMessage.value =
              when {
                isAdmin && isEdit -> "Đã cập nhật ${app.name}"
                isAdmin -> "Đã đăng ${app.name} lên PriStore"
                isEdit -> "Đã cập nhật ${app.name} (đã chuyển về Chờ duyệt)"
                else -> "Đã gửi ${app.name} để Admin duyệt"
              }
            onSuccess()
          }
          .onFailure { err ->
            _snackbarMessage.value = mapFriendlyError(err, "Không thể lưu ứng dụng.")
          }
      } finally {
        _adminSaving.value = false
      }
    }
  }

  fun approveApp(app: StoreApp) {
    viewModelScope.launch {
      repository
        .approveApp(app.id)
        .onSuccess { _snackbarMessage.value = "Đã duyệt ${app.name}." }
        .onFailure { err ->
          _snackbarMessage.value = mapFriendlyError(err, "Không thể duyệt ứng dụng.")
        }
    }
  }

  fun rejectApp(app: StoreApp, reason: String) {
    viewModelScope.launch {
      repository
        .rejectApp(app.id, reason)
        .onSuccess { _snackbarMessage.value = "Đã từ chối ${app.name}." }
        .onFailure { err ->
          _snackbarMessage.value = mapFriendlyError(err, "Không thể từ chối ứng dụng.")
        }
    }
  }

  fun deleteApp(app: StoreApp) {
    viewModelScope.launch {
      repository
        .deleteApp(app.id)
        .onSuccess { _snackbarMessage.value = "Đã xóa ${app.name}." }
        .onFailure { err ->
          _snackbarMessage.value = mapFriendlyError(err, "Không thể xóa ứng dụng.")
        }
    }
  }

  fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  private fun mapFriendlyError(error: Throwable?, fallback: String): String {
    if (error == null) return fallback
    val isPermissionDenied =
      generateSequence(error) { it.cause }.any { cause ->
        (cause is FirebaseFirestoreException &&
          cause.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) ||
          cause.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ||
          cause.message?.contains("Missing or insufficient permissions", ignoreCase = true) == true
      }
    return if (isPermissionDenied) {
      "Bạn không có quyền thực hiện thao tác này."
    } else {
      error.localizedMessage ?: fallback
    }
  }

  private fun mapObserveError(error: Throwable): String {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val rootError = firestoreError ?: error
    Log.w(TAG, "Lỗi khi tải danh sách ứng dụng", rootError)
    return mapFriendlyError(rootError, "Không thể tải danh sách ứng dụng.")
  }

  companion object {
    private const val TAG = "PriStoreVM"
  }
}
