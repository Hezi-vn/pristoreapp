package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

object AppStatusValues {
  const val PENDING = "pending"
  const val APPROVED = "approved"
  const val REJECTED = "rejected"
}

object ScreenshotOrientations {
  const val AUTO = "auto"
  const val PORTRAIT = "portrait"
  const val LANDSCAPE = "landscape"

  val ALL = listOf(AUTO, PORTRAIT, LANDSCAPE)

  fun normalize(raw: String): String =
    when (raw.trim().lowercase()) {
      PORTRAIT -> PORTRAIT
      LANDSCAPE -> LANDSCAPE
      else -> AUTO
    }
}

@Keep
@IgnoreExtraProperties
data class StoreApp(
  @DocumentId val id: String = "",
  val name: String = "",
  val icon: String = "",
  val screenshots: List<String> = emptyList(),
  val screenshotOrientation: String = ScreenshotOrientations.AUTO,
  val videoUrl: String = "",
  val description: String = "",
  val packageName: String = "",
  val versionCode: Long = 1L,
  val versionName: String = "1.0.0",
  val size: String = "",
  val category: String = AppCategories.DEFAULT,
  val ownerUid: String = "",
  val ownerName: String = "",
  val status: String = AppStatusValues.PENDING,
  val rejectReason: String = "",
  val internal: Boolean = false,
  val ngayCapNhat: Timestamp? = null,
  val ghiChuCapNhat: String = "",
  val noiBat: Boolean = false,
) {
  fun toFirestoreMap(
    resolvedOwnerUid: String,
    resolvedOwnerName: String,
    resolvedStatus: String,
    resolvedRejectReason: String,
    resolvedInternal: Boolean,
    includeVideoUrl: Boolean = videoUrl.isNotBlank(),
    includeScreenshotOrientation: Boolean =
      ScreenshotOrientations.normalize(screenshotOrientation) != ScreenshotOrientations.AUTO,
  ): Map<String, Any> {
    val map =
      mutableMapOf<String, Any>(
        "name" to name.trim(),
        "icon" to icon.trim(),
        "screenshots" to screenshots.map { it.trim() }.filter { it.isNotEmpty() }.take(12),
        "description" to description.trim(),
        "packageName" to packageName.trim(),
        "versionCode" to versionCode,
        "versionName" to versionName.trim(),
        "size" to size.trim(),
        "category" to category.trim(),
        "ownerUid" to resolvedOwnerUid,
        "ownerName" to resolvedOwnerName.trim(),
        "status" to resolvedStatus,
        "rejectReason" to resolvedRejectReason.trim(),
        "internal" to resolvedInternal,
        "ngayCapNhat" to FieldValue.serverTimestamp(),
        "ghiChuCapNhat" to ghiChuCapNhat.trim(),
        "noiBat" to noiBat,
      )
    if (includeVideoUrl) {
      map["videoUrl"] = videoUrl.trim()
    }
    if (includeScreenshotOrientation) {
      map["screenshotOrientation"] = ScreenshotOrientations.normalize(screenshotOrientation)
    }
    return map
  }
}
