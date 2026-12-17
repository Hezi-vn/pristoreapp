package com.example.config

/**
 * Cấu hình quyền Quản trị viên (Admin).
 * Hãy thay thế giá trị ADMIN_UID bằng UID của tài khoản Admin trong Firebase Authentication
 * (Email/Mật khẩu) và cập nhật trùng khớp trong firestore.rules.
 */
object AdminConfig {
  const val ADMIN_UID = "mn9nWtT4gcX61XTcfILdM7TGDtw1"

  fun isConfigured(): Boolean =
    ADMIN_UID.isNotBlank() && ADMIN_UID != "REPLACE_WITH_YOUR_ADMIN_UID"

  fun isAdmin(uid: String?): Boolean {
    if (uid.isNullOrBlank()) return false
    return uid == ADMIN_UID
  }
}
