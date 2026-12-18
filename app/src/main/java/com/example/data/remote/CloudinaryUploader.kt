package com.example.data.remote

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.config.CloudinaryConfig
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import org.json.JSONObject

data class ValidatedImageInfo(
  val uri: Uri,
  val width: Int,
  val height: Int,
  val sizeBytes: Long,
  val mimeType: String,
  val fileName: String,
  val smallWarning: String? = null,
)

object CloudinaryUploader {
  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(90, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .build()
  }

  private val ALLOWED_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

  suspend fun validateImageUri(context: Context, uri: Uri): Result<ValidatedImageInfo> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        var fileName = "image.png"
        var reportedSizeBytes = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
              fileName = cursor.getString(nameIdx)
            }
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
              reportedSizeBytes = cursor.getLong(sizeIdx)
            }
          }
        }

        if (reportedSizeBytes > CloudinaryConfig.MAX_IMAGE_BYTES) {
          throw IllegalArgumentException("Dung lượng ảnh vượt quá 10 MB. Vui lòng chọn ảnh nhẹ hơn.")
        }

        val pendingDir = File(context.cacheDir, "cloudinary_pending").apply { mkdirs() }
        // Clean stale cached picks older than 2 hours
        val cutoffMs = System.currentTimeMillis() - 2 * 60 * 60 * 1000L
        pendingDir.listFiles()?.forEach { old ->
          if (old.lastModified() < cutoffMs) {
            runCatching { old.delete() }
          }
        }

        val safeExt = fileName.substringAfterLast('.', "").lowercase().takeIf { it in setOf("jpg", "jpeg", "png", "webp") } ?: "img"
        val cachedFile = File.createTempFile("pick_", ".$safeExt", pendingDir)
        var copiedBytes = 0L
        try {
          val inputStream =
            resolver.openInputStream(uri)
              ?: throw IllegalArgumentException("Không thể mở ảnh đã chọn.")
          inputStream.use { input ->
            FileOutputStream(cachedFile).use { out ->
              val buf = ByteArray(32 * 1024)
              while (true) {
                val read = input.read(buf)
                if (read == -1) break
                copiedBytes += read
                if (copiedBytes > CloudinaryConfig.MAX_IMAGE_BYTES) {
                  throw IllegalArgumentException("Dung lượng ảnh vượt quá 10 MB. Vui lòng chọn ảnh nhẹ hơn.")
                }
                out.write(buf, 0, read)
              }
              out.flush()
            }
          }

          if (copiedBytes <= 0L) {
            throw IllegalArgumentException("Không thể đọc tệp ảnh đã chọn.")
          }

          val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          // Note: BitmapFactory.decodeFile always returns null when inJustDecodeBounds = true.
          BitmapFactory.decodeFile(cachedFile.absolutePath, options)

          val detectedMime = (options.outMimeType ?: resolver.getType(uri) ?: "").lowercase()
          val extLower = fileName.substringAfterLast('.', "").lowercase()
          val isAllowedFormat =
            detectedMime in ALLOWED_MIMES ||
              (detectedMime.isEmpty() && extLower in setOf("jpg", "jpeg", "png", "webp"))

          if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw IllegalArgumentException("Không thể giải mã tệp ảnh đã chọn.")
          }
          if (!isAllowedFormat) {
            throw IllegalArgumentException("Chỉ hỗ trợ ảnh định dạng JPG, PNG hoặc WebP.")
          }

          val smallWarning =
            if (
              options.outWidth < CloudinaryConfig.MIN_RECOMMENDED_PX ||
                options.outHeight < CloudinaryConfig.MIN_RECOMMENDED_PX
            ) {
              "Ảnh hơi nhỏ, có thể bị mờ"
            } else null

          ValidatedImageInfo(
            uri = Uri.fromFile(cachedFile),
            width = options.outWidth,
            height = options.outHeight,
            sizeBytes = copiedBytes,
            mimeType = if (detectedMime in ALLOWED_MIMES) detectedMime else "image/png",
            fileName = fileName,
            smallWarning = smallWarning,
          )
        } catch (t: Throwable) {
          runCatching { cachedFile.delete() }
          throw t
        }
      }
    }

  suspend fun uploadUriToCloudinary(
    context: Context,
    info: ValidatedImageInfo,
    onProgress: (Float) -> Unit,
    onCallCreated: (Call) -> Unit,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      val ext =
        when (info.mimeType) {
          "image/jpeg", "image/jpg" -> "jpg"
          "image/webp" -> "webp"
          else -> "png"
        }
      val directLocalFile =
        if (info.uri.scheme == "file") info.uri.path?.let { File(it) }?.takeIf { it.exists() } else null
      if (directLocalFile != null) {
        return@withContext uploadFileToCloudinary(
          file = directLocalFile,
          fileName = info.fileName.ifBlank { "upload.$ext" },
          mimeType = info.mimeType,
          onProgress = onProgress,
          onCallCreated = onCallCreated,
        )
      }
      val tempFile = File.createTempFile("cld_upload_", ".$ext", context.cacheDir)
      try {
        context.contentResolver.openInputStream(info.uri)?.use { input ->
          FileOutputStream(tempFile).use { out ->
            input.copyTo(out, bufferSize = 32 * 1024)
          }
        } ?: return@withContext Result.failure(IllegalStateException("Không đọc được dữ liệu ảnh."))

        uploadFileToCloudinary(
          file = tempFile,
          fileName = info.fileName.ifBlank { "upload.$ext" },
          mimeType = info.mimeType,
          onProgress = onProgress,
          onCallCreated = onCallCreated,
        )
      } finally {
        runCatching { tempFile.delete() }
      }
    }

  suspend fun uploadFileToCloudinary(
    file: File,
    fileName: String,
    mimeType: String,
    onProgress: (Float) -> Unit,
    onCallCreated: (Call) -> Unit,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        if (!file.exists() || file.length() <= 0L) {
          throw IllegalStateException("Tệp ảnh trống, không thể tải lên.")
        }
        if (file.length() > CloudinaryConfig.MAX_IMAGE_BYTES) {
          throw IllegalArgumentException("Dung lượng ảnh vượt quá 10 MB.")
        }

        val mediaType = mimeType.toMediaType()
        val progressBody = ProgressFileRequestBody(file, mediaType, onProgress)

        val requestBody =
          MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", CloudinaryConfig.PRESET_IMAGES)
            .addFormDataPart("file", fileName, progressBody)
            .build()

        val request =
          Request.Builder()
            .url(CloudinaryConfig.UPLOAD_URL)
            .post(requestBody)
            .build()

        val call = client.newCall(request)
        onCallCreated(call)

        val response =
          try {
            call.execute()
          } catch (e: IOException) {
            if (call.isCanceled()) {
              throw UploadCancelledException()
            }
            throw IOException("Lỗi kết nối mạng khi tải ảnh lên Cloudinary.", e)
          }

        response.use { res ->
          val bodyText = res.body?.string().orEmpty()
          if (!res.isSuccessful) {
            val apiMsg =
              runCatching { JSONObject(bodyText).optJSONObject("error")?.optString("message") }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
            throw IOException(apiMsg ?: "Cloudinary trả về lỗi HTTP ${res.code}.")
          }
          val secureUrl =
            runCatching { JSONObject(bodyText).optString("secure_url") }.getOrNull().orEmpty()
          if (secureUrl.isBlank()) {
            throw IOException("Không nhận được đường dẫn secure_url từ Cloudinary.")
          }
          onProgress(1f)
          secureUrl
        }
      }
    }

  class UploadCancelledException : IOException("Đã hủy tải ảnh lên.")

  private class ProgressFileRequestBody(
    private val file: File,
    private val contentType: MediaType,
    private val onProgress: (Float) -> Unit,
  ) : RequestBody() {
    override fun contentType(): MediaType = contentType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
      val total = file.length().coerceAtLeast(1L)
      var uploaded = 0L
      var lastEmitMs = 0L
      file.source().use { source ->
        while (true) {
          val read = source.read(sink.buffer, 16 * 1024L)
          if (read == -1L) break
          uploaded += read
          sink.flush()
          val now = System.currentTimeMillis()
          if (now - lastEmitMs >= 80L || uploaded >= total) {
            lastEmitMs = now
            onProgress((uploaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
          }
        }
      }
    }
  }
}
