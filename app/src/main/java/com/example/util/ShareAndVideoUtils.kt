package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.config.SelfUpdateConfig
import com.example.data.model.StoreApp

object ShareAndVideoUtils {
  fun extractYouTubeVideoId(rawUrl: String): String? {
    val url = rawUrl.trim()
    if (url.isEmpty()) return null
    val patterns =
      listOf(
        Regex("""(?:youtube\.com/watch\?.*v=|youtu\.be/|youtube\.com/shorts/|youtube\.com/embed/)([a-zA-Z0-9_-]{11})"""),
        Regex("""youtube\.com/live/([a-zA-Z0-9_-]{11})"""),
      )
    for (pattern in patterns) {
      val id = pattern.find(url)?.groupValues?.getOrNull(1)
      if (!id.isNullOrBlank()) return id
    }
    return null
  }

  fun youTubeThumbnailUrl(videoId: String): String =
    "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

  fun isDirectVideoUrl(rawUrl: String): Boolean {
    val lower = rawUrl.trim().lowercase().substringBefore('?')
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
    return lower.endsWith(".mp4") ||
      lower.endsWith(".webm") ||
      lower.endsWith(".mov") ||
      lower.endsWith(".m3u8") ||
      lower.endsWith(".mkv") ||
      lower.contains("/video/upload/")
  }

  fun isValidVideoUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    return trimmed.startsWith("http://") || trimmed.startsWith("https://")
  }

  fun openExternalVideo(context: Context, rawUrl: String): Boolean {
    val clean = rawUrl.trim()
    if (!isValidVideoUrl(clean)) return false
    return runCatching {
      val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun shareApp(context: Context, app: StoreApp): Boolean {
    val text = buildString {
      append("Khám phá \"${app.name}\" trên PriStore!\n")
      append("Phiên bản: v${app.versionName}")
      if (app.size.isNotBlank()) append(" • ${app.size}")
      append("\nDanh mục: ${app.category}\n")
      if (app.description.isNotBlank()) {
        val snippet = app.description.trim().take(180)
        append("\n$snippet")
        if (app.description.trim().length > 180) append("…")
        append("\n")
      }
      if (app.videoUrl.isNotBlank()) {
        append("\nVideo giới thiệu: ${app.videoUrl.trim()}\n")
      }
      append("\nPackage: ${app.packageName}")
      append("\nTải PriStore: ${SelfUpdateConfig.RELEASES_WEB_URL}")
    }
    return runCatching {
      val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, "${app.name} trên PriStore")
          putExtra(Intent.EXTRA_TEXT, text)
        }
      val chooser = Intent.createChooser(sendIntent, "Chia sẻ ${app.name}")
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }
}
