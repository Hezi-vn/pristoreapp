package com.example.config

/**
 * Cấu hình Cloudinary unsigned upload (chỉ dùng upload preset công khai,
 * tuyệt đối không lưu API Key / Secret trong ứng dụng).
 */
object CloudinaryConfig {
  const val CLOUD_NAME = "y37tnnvr"
  const val PRESET_IMAGES = "PriStore"
  const val UPLOAD_URL = "https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload"

  const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L
  const val MIN_RECOMMENDED_PX = 256
  const val MAX_SCREENSHOTS = 8
  const val ICON_OUTPUT_SIZE_PX = 512
}
