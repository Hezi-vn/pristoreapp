package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class AppCategoryItem(
  val name: String,
  val icon: ImageVector,
  val tintColor: Color,
)

object AppCategories {
  const val DEFAULT = "Công cụ"
  const val OTHER = "Khác"

  val ALL: List<AppCategoryItem> =
    listOf(
      AppCategoryItem("Trò chơi", Icons.Rounded.SportsEsports, Color(0xFF7B61FF)),
      AppCategoryItem("Mạng xã hội", Icons.Rounded.Forum, Color(0xFF0A84FF)),
      AppCategoryItem("Giải trí", Icons.Rounded.Movie, Color(0xFFFF375F)),
      AppCategoryItem("Công cụ", Icons.Rounded.Build, Color(0xFF5E5CE6)),
      AppCategoryItem("Năng suất", Icons.Rounded.Bolt, Color(0xFFFF9500)),
      AppCategoryItem("Giáo dục", Icons.Rounded.School, Color(0xFF30B0C7)),
      AppCategoryItem("Ảnh và video", Icons.Rounded.PhotoCamera, Color(0xFFFF2D55)),
      AppCategoryItem("Âm nhạc và âm thanh", Icons.Rounded.MusicNote, Color(0xFFFA2D48)),
      AppCategoryItem("Cá nhân hóa", Icons.Rounded.Palette, Color(0xFFAF52DE)),
      AppCategoryItem("Bảo mật và quyền riêng tư", Icons.Rounded.Shield, Color(0xFF28CD41)),
      AppCategoryItem("Sức khỏe và thể thao", Icons.Rounded.Favorite, Color(0xFFFF3B30)),
      AppCategoryItem("Tài chính", Icons.Rounded.AccountBalanceWallet, Color(0xFF00C7BE)),
      AppCategoryItem("Du lịch và bản đồ", Icons.Rounded.Explore, Color(0xFF32ADE6)),
      AppCategoryItem("Mua sắm", Icons.Rounded.ShoppingBag, Color(0xFFFF9F0A)),
      AppCategoryItem("Tin tức và sách", Icons.Rounded.MenuBook, Color(0xFF5856D6)),
      AppCategoryItem("Dành cho nhà phát triển", Icons.Rounded.Code, Color(0xFF007AFF)),
      AppCategoryItem("Khác", Icons.Rounded.Widgets, Color(0xFF64748B)),
    )

  val NAMES: List<String> = ALL.map { it.name }

  fun findByName(raw: String): AppCategoryItem {
    val normalized = normalizeOrDefault(raw)
    return ALL.firstOrNull { it.name == normalized } ?: ALL.last()
  }

  fun normalizeOrDefault(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return DEFAULT
    ALL.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }?.let { return it.name }
    if (trimmed.equals("Tiện ích", ignoreCase = true)) return DEFAULT
    return OTHER
  }
}
