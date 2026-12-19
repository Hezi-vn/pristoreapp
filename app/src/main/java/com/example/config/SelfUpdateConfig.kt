package com.example.config

object SelfUpdateConfig {
  const val GITHUB_OWNER = "Hezi-vn"
  const val GITHUB_REPO = "pristoreapp"

  const val RELEASES_LATEST_API =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
  const val RELEASES_LIST_API =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"
  const val RELEASES_WEB_URL =
    "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"

  const val SELF_UPDATE_APP_ID = "__pristore_self_update__"

  const val CURRENT_RELEASE_VERSION = "1.5.0"
  val CURRENT_RELEASE_NOTES =
    listOf(
      "Mục \"PriStore có gì mới?\" hiển thị ngay trong thẻ kiểm tra cập nhật",
      "Chia sẻ ứng dụng nhanh qua menu chia sẻ của Android",
      "Hỗ trợ tải và hiển thị ảnh màn hình ngang (tự nhận diện hoặc chọn Dọc / Ngang)",
      "Cho phép gắn link video giới thiệu (YouTube / MP4 trực tiếp) giống CH Play",
      "Bổ sung hiệu ứng chuyển động mượt mà cho danh sách, thẻ, tab quản trị và hộp thoại",
    )
}
