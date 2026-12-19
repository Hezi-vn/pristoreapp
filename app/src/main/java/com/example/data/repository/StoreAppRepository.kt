package com.example.data.repository

import com.example.config.AdminConfig
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppCategories
import com.example.data.model.AppStatusValues
import com.example.data.model.DevRequest
import com.example.data.model.DeveloperProfile
import com.example.data.model.ScreenshotOrientations
import com.example.data.model.StoreApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoreAppRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
) {
  /** Người dùng thường: chỉ truy vấn các app đã duyệt (whereEqualTo("status", "approved")) */
  fun observeApprovedApps(): Flow<List<StoreApp>> =
    db.collection(COLLECTION_APPS)
      .whereEqualTo("status", AppStatusValues.APPROVED)
      .snapshots()
      .map { snapshot -> parseStoreApps(snapshot) }
      .catch { error ->
        logAndRethrowStreamError(error, OperationType.LIST, COLLECTION_APPS)
      }

  /** Nhà phát triển: chỉ truy vấn app do chính mình đăng (whereEqualTo("ownerUid", uid)) */
  fun observeMyApps(ownerUid: String): Flow<List<StoreApp>> =
    db.collection(COLLECTION_APPS)
      .whereEqualTo("ownerUid", ownerUid)
      .snapshots()
      .map { snapshot -> parseStoreApps(snapshot) }
      .catch { error ->
        logAndRethrowStreamError(error, OperationType.LIST, COLLECTION_APPS)
      }

  /** Admin: truy vấn tất cả app (bao gồm pending, rejected, approved, internal) */
  fun observeAllAppsAdmin(): Flow<List<StoreApp>> =
    db.collection(COLLECTION_APPS)
      .snapshots()
      .map { snapshot -> parseStoreApps(snapshot) }
      .catch { error ->
        logAndRethrowStreamError(error, OperationType.LIST, COLLECTION_APPS)
      }

  fun observeDeveloperProfile(uid: String): Flow<DeveloperProfile?> =
    db.collection(COLLECTION_DEVELOPERS)
      .document(uid)
      .snapshots()
      .map { snap ->
        if (snap.exists()) parseDeveloperProfile(snap) else null
      }
      .catch { error ->
        val firestoreError = unwrapFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
          emit(null)
        } else {
          logAndRethrowStreamError(error, OperationType.GET, "$COLLECTION_DEVELOPERS/$uid")
        }
      }

  fun observeDevRequests(): Flow<List<DevRequest>> =
    db.collection(COLLECTION_DEV_REQUESTS)
      .snapshots()
      .map { snapshot -> parseDevRequests(snapshot) }
      .catch { error ->
        logAndRethrowStreamError(error, OperationType.LIST, COLLECTION_DEV_REQUESTS)
      }

  suspend fun refreshApprovedAppsFromServer(): Result<List<StoreApp>> {
    return try {
      val query = db.collection(COLLECTION_APPS).whereEqualTo("status", AppStatusValues.APPROVED)
      val snapshot =
        try {
          query.get(Source.SERVER).await()
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          query.get().await()
        }
      Result.success(parseStoreApps(snapshot))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, COLLECTION_APPS)
      Result.failure(e)
    }
  }

  /**
   * Đọc link tải APK từ apps/{appId}/secure/download theo yêu cầu (on-demand),
   * chỉ gọi khi người dùng có quyền tải hoặc Admin/Owner đang xem.
   */
  suspend fun getSecureDownloadUrl(appId: String): Result<String> {
    val path = "$COLLECTION_APPS/$appId/secure/download"
    return try {
      require(appId.isNotBlank()) { "Thiếu mã ứng dụng." }
      val snap = db.collection(COLLECTION_APPS).document(appId)
        .collection("secure").document("download")
        .get()
        .await()
      val url = snap.getString("url")?.trim().orEmpty()
      if (url.isBlank()) {
        Result.failure(IllegalStateException("Chưa có liên kết tải APK cho ứng dụng này."))
      } else {
        Result.success(url)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  suspend fun saveApp(
    app: StoreApp,
    apkUrl: String,
    isEdit: Boolean,
    isAdmin: Boolean,
    developerProfile: DeveloperProfile?,
  ): Result<String> {
    return try {
      val uid = auth.currentUser?.uid
        ?: throw IllegalStateException("Bạn cần đăng nhập để thực hiện thao tác này.")
      validateAppInput(app, apkUrl)

      val resolvedOwnerUid =
        if (isEdit && isAdmin && app.ownerUid.isNotBlank()) app.ownerUid else uid
      val resolvedOwnerName =
        when {
          app.ownerName.isNotBlank() -> app.ownerName.trim()
          developerProfile != null && developerProfile.name.isNotBlank() -> developerProfile.name
          else -> "Quản trị viên"
        }
      val resolvedStatus =
        if (isAdmin) AppStatusValues.APPROVED else AppStatusValues.PENDING
      val resolvedInternal = if (isAdmin) app.internal else false
      val resolvedRejectReason = if (isAdmin) "" else ""

      val normalizedOrientation = ScreenshotOrientations.normalize(app.screenshotOrientation)
      val payload =
        app.toFirestoreMap(
          resolvedOwnerUid = resolvedOwnerUid,
          resolvedOwnerName = resolvedOwnerName,
          resolvedStatus = resolvedStatus,
          resolvedRejectReason = resolvedRejectReason,
          resolvedInternal = resolvedInternal,
          includeVideoUrl = app.videoUrl.isNotBlank() || isEdit,
          includeScreenshotOrientation =
            normalizedOrientation != ScreenshotOrientations.AUTO || isEdit,
        )

      val docRef =
        if (isEdit && app.id.isNotBlank()) {
          val ref = db.collection(COLLECTION_APPS).document(app.id)
          val existingSnap = runCatching { ref.get().await() }.getOrNull()
          val cleanPayload = payload.toMutableMap()
          if (app.videoUrl.isBlank() && existingSnap?.contains("videoUrl") != true) {
            cleanPayload.remove("videoUrl")
          }
          if (
            normalizedOrientation == ScreenshotOrientations.AUTO &&
              existingSnap?.contains("screenshotOrientation") != true
          ) {
            cleanPayload.remove("screenshotOrientation")
          }
          ref.update(cleanPayload).await()
          ref
        } else {
          db.collection(COLLECTION_APPS).document().also {
            it.set(payload).await()
          }
        }

      // Lưu link tải APK tách riêng ở apps/{id}/secure/download
      val downloadPayload =
        mapOf(
          "url" to apkUrl.trim(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.collection("secure").document("download").set(downloadPayload).await()

      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, COLLECTION_APPS)
      Result.failure(e)
    }
  }

  suspend fun approveApp(appId: String): Result<Unit> {
    val path = "$COLLECTION_APPS/$appId"
    return try {
      requireAdminUid()
      require(appId.isNotBlank()) { "Thiếu mã ứng dụng." }
      db.collection(COLLECTION_APPS).document(appId)
        .update(
          mapOf(
            "status" to AppStatusValues.APPROVED,
            "rejectReason" to "",
            "ngayCapNhat" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun rejectApp(appId: String, reason: String): Result<Unit> {
    val path = "$COLLECTION_APPS/$appId"
    return try {
      requireAdminUid()
      require(appId.isNotBlank()) { "Thiếu mã ứng dụng." }
      val cleanReason = reason.trim()
      require(cleanReason.isNotEmpty()) { "Vui lòng nhập lý do từ chối." }
      db.collection(COLLECTION_APPS).document(appId)
        .update(
          mapOf(
            "status" to AppStatusValues.REJECTED,
            "rejectReason" to cleanReason,
            "ngayCapNhat" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteApp(appId: String): Result<Unit> {
    val docPath = "$COLLECTION_APPS/$appId"
    return try {
      require(appId.isNotBlank()) { "Thiếu mã định danh ứng dụng." }
      val docRef = db.collection(COLLECTION_APPS).document(appId)
      try {
        docRef.collection("secure").document("download").delete().await()
      } catch (_: Exception) {
        // Bỏ qua nếu document secure/download chưa tồn tại
      }
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun submitDevRequest(
    name: String,
    email: String,
    appDescription: String,
    contactLink: String,
  ): Result<Unit> {
    return try {
      require(name.trim().length in 1..120) { "Vui lòng nhập tên hoặc tên nhóm." }
      require(email.trim().contains("@") && email.trim().length <= 180) {
        "Email liên hệ không hợp lệ."
      }
      require(appDescription.trim().length in 1..2000) {
        "Vui lòng mô tả ứng dụng dự định đăng."
      }
      require(contactLink.trim().length in 1..500) {
        "Vui lòng nhập liên kết Zalo hoặc Facebook."
      }
      val payload =
        mapOf(
          "name" to name.trim(),
          "email" to email.trim(),
          "appDescription" to appDescription.trim(),
          "contactLink" to contactLink.trim(),
          "status" to "pending",
          "createdAt" to FieldValue.serverTimestamp(),
        )
      db.collection(COLLECTION_DEV_REQUESTS).document().set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, COLLECTION_DEV_REQUESTS)
      Result.failure(e)
    }
  }

  suspend fun completeDeveloperRegistration(
    requestId: String,
    developerUid: String,
    name: String,
    email: String,
  ): Result<Unit> {
    return try {
      requireAdminUid()
      require(developerUid.isNotBlank()) { "Thiếu UID tài khoản." }
      val devPayload =
        mapOf(
          "name" to name.trim(),
          "email" to email.trim(),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      db.collection(COLLECTION_DEVELOPERS).document(developerUid).set(devPayload).await()

      if (requestId.isNotBlank()) {
        db.collection(COLLECTION_DEV_REQUESTS).document(requestId)
          .update(
            mapOf(
              "status" to "processed",
              "processedAt" to FieldValue.serverTimestamp(),
              "developerUid" to developerUid,
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_DEVELOPERS/$developerUid")
      Result.failure(e)
    }
  }

  private fun requireAdminUid(): String {
    val user = auth.currentUser
      ?: throw IllegalStateException("Bạn cần đăng nhập tài khoản Quản trị viên.")
    if (!AdminConfig.isAdmin(user.uid)) {
      throw SecurityException("Tài khoản này không có quyền Quản trị viên.")
    }
    return user.uid
  }

  private fun validateAppInput(app: StoreApp, apkUrl: String) {
    require(app.name.trim().length in 1..120) { "Tên ứng dụng phải từ 1 đến 120 ký tự." }
    require(app.ownerName.trim().length in 1..120) {
      "Tên nhà phát triển phải từ 1 đến 120 ký tự."
    }
    require(app.packageName.trim().length in 3..200) {
      "Package name không hợp lệ (ví dụ: com.abc.app)."
    }
    require(app.versionCode >= 1L) { "Version Code phải là số nguyên lớn hơn 0." }
    require(app.versionName.trim().length in 1..40) { "Version Name không được để trống." }
    require(app.size.trim().length in 1..40) { "Dung lượng không được để trống." }
    require(app.category.trim() in AppCategories.NAMES) {
      "Vui lòng chọn danh mục hợp lệ trong danh sách."
    }
    require(apkUrl.trim().startsWith("http://") || apkUrl.trim().startsWith("https://")) {
      "Link tải APK phải bắt đầu bằng http:// hoặc https://."
    }
    val cleanVideo = app.videoUrl.trim()
    if (cleanVideo.isNotEmpty()) {
      require(
        (cleanVideo.startsWith("http://") || cleanVideo.startsWith("https://")) &&
          cleanVideo.length <= 1000
      ) {
        "Link video giới thiệu phải bắt đầu bằng http:// hoặc https://."
      }
    }
    require(app.ghiChuCapNhat.trim().length in 1..2000) {
      "Ghi chú cập nhật (Có gì mới) là bắt buộc."
    }
  }

  private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
    generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()

  private fun logAndRethrowStreamError(
    error: Throwable,
    operationType: OperationType,
    path: String,
  ): Nothing {
    val firestoreError = unwrapFirestoreError(error)
    if (firestoreError == null && error is CancellationException) throw error
    handleFirestoreError(firestoreError ?: error, operationType, path)
    throw error
  }

  private fun parseStoreApps(snapshot: QuerySnapshot): List<StoreApp> =
    snapshot.documents
      .mapNotNull { doc -> parseSingleApp(doc) }
      .sortedByDescending { it.ngayCapNhat ?: Timestamp(0, 0) }

  private fun parseSingleApp(doc: DocumentSnapshot): StoreApp? =
    runCatching {
      val rawScreenshots = doc.get("screenshots")
      val screenshots =
        when (rawScreenshots) {
          is List<*> -> rawScreenshots.filterIsInstance<String>().map { it.trim() }.filter { it.isNotEmpty() }
          is String -> rawScreenshots.lines().map { it.trim() }.filter { it.isNotEmpty() }
          else -> emptyList()
        }

      val versionCode =
        when (val rawCode = doc.get("versionCode")) {
          is Number -> rawCode.toLong()
          is String -> rawCode.trim().toLongOrNull() ?: 1L
          else -> 1L
        }

      val internal =
        when (val rawInternal = doc.get("internal")) {
          is Boolean -> rawInternal
          is String -> rawInternal.equals("true", ignoreCase = true)
          else -> false
        }

      val noiBat =
        when (val rawNoiBat = doc.get("noiBat")) {
          is Boolean -> rawNoiBat
          is String -> rawNoiBat.equals("true", ignoreCase = true)
          else -> false
        }

      val updatedAt =
        runCatching {
          doc.getTimestamp("ngayCapNhat", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.getOrNull()

      StoreApp(
        id = doc.id,
        name = doc.safeString("name", "ten"),
        icon = doc.safeString("icon", "iconUrl"),
        screenshots = screenshots,
        screenshotOrientation =
          ScreenshotOrientations.normalize(doc.safeString("screenshotOrientation")),
        videoUrl = doc.safeString("videoUrl", "trailerUrl"),
        description = doc.safeString("description", "moTa"),
        packageName = doc.safeString("packageName"),
        versionCode = versionCode,
        versionName = doc.safeString("versionName").ifBlank { "1.0.0" },
        size = doc.safeString("size", "dungLuong"),
        category = AppCategories.normalizeOrDefault(doc.safeString("category", "danhMuc")),
        ownerUid = doc.safeString("ownerUid"),
        ownerName = doc.safeString("ownerName", "nhaPhatTrien"),
        status = doc.safeString("status").ifBlank { AppStatusValues.PENDING },
        rejectReason = doc.safeString("rejectReason"),
        internal = internal,
        ngayCapNhat = updatedAt,
        ghiChuCapNhat = doc.safeString("ghiChuCapNhat"),
        noiBat = noiBat,
      )
    }.getOrNull()

  private fun parseDeveloperProfile(doc: DocumentSnapshot): DeveloperProfile? =
    runCatching {
      DeveloperProfile(
        uid = doc.id,
        name = doc.safeString("name"),
        email = doc.safeString("email"),
        createdAt = runCatching {
          doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.getOrNull(),
      )
    }.getOrNull()

  private fun parseDevRequests(snapshot: QuerySnapshot): List<DevRequest> =
    snapshot.documents
      .mapNotNull { doc ->
        runCatching {
          DevRequest(
            id = doc.id,
            name = doc.safeString("name"),
            email = doc.safeString("email"),
            appDescription = doc.safeString("appDescription"),
            contactLink = doc.safeString("contactLink"),
            status = doc.safeString("status").ifBlank { "pending" },
            createdAt = runCatching {
              doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrNull(),
            processedAt = runCatching {
              doc.getTimestamp("processedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrNull(),
            developerUid = doc.safeString("developerUid"),
          )
        }.getOrNull()
      }
      .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

  private fun DocumentSnapshot.safeString(vararg keys: String): String {
    for (key in keys) {
      val value = get(key)
      if (value is String && value.isNotEmpty()) return value
    }
    return ""
  }

  companion object {
    const val COLLECTION_APPS = "apps"
    const val COLLECTION_DEVELOPERS = "developers"
    const val COLLECTION_DEV_REQUESTS = "devRequests"
  }
}
