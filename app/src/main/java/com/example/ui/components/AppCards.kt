package com.example.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppWithStatus
import com.example.data.model.DownloadState
import com.example.data.model.StoreApp
import com.example.ui.theme.LocalLiquidGlassPalette
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun formatTimestampVi(timestamp: Timestamp?): String {
  if (timestamp == null) return "Vừa xong"
  val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("vi-VN"))
  return formatter.format(timestamp.toDate())
}

@Composable
fun StoreScreenHeader(
  title: String,
  subtitle: String? = null,
  trailingContent: @Composable (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp, bottom = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Bottom,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle.uppercase(Locale.forLanguageTag("vi-VN")),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(2.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }
    if (trailingContent != null) {
      trailingContent()
    }
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FeaturedAppCard(
  item: AppWithStatus,
  isAdmin: Boolean,
  sharedTransitionScope: SharedTransitionScope,
  animatedVisibilityScope: AnimatedVisibilityScope,
  onCardClick: () -> Unit,
  onActionClick: () -> Unit,
  modifier: Modifier = Modifier,
  heroHeight: androidx.compose.ui.unit.Dp = 340.dp,
) {
  val palette = LocalLiquidGlassPalette.current
  val app = item.app
  val heroImage = app.screenshots.firstOrNull() ?: app.icon
  val isInternalBlocked = app.internal && !isAdmin

  with(sharedTransitionScope) {
    LiquidGlassCard(
      onClick = onCardClick,
      shape = RoundedCornerShape(30.dp),
      elevated = true,
      contentPadding = PaddingValues(0.dp),
      modifier =
        modifier
          .fillMaxWidth()
          .testTag("featured_card_${app.id}")
          .sharedBounds(
            sharedContentState = rememberSharedContentState(key = "card_${app.id}"),
            animatedVisibilityScope = animatedVisibilityScope,
          ),
    ) {
      Box(modifier = Modifier.fillMaxWidth().height(heroHeight)) {
        if (heroImage.isNotBlank()) {
          AsyncImage(
            model = heroImage,
            contentDescription = app.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.linearGradient(
                    colors = listOf(palette.accentBlue, Color(0xFF32ADE6), Color(0xFF5E5CE6))
                  )
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Apps,
              contentDescription = null,
              tint = Color.White.copy(alpha = 0.25f),
              modifier = Modifier.size(110.dp),
            )
          }
        }

        // Top badges row
        Row(
          modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
                .border(0.8.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
          ) {
            Text(
              text = "${app.category.uppercase(Locale.forLanguageTag("vi-VN"))} • NỔI BẬT",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
          if (app.internal) {
            InternalAppBadge(darkBackdrop = true)
          }
        }

        // Bottom liquid glass info overlay
        Column(
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      Color.Black.copy(alpha = 0.65f),
                      Color.Black.copy(alpha = 0.86f),
                    )
                )
              )
              .padding(18.dp)
        ) {
          Text(
            text = app.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
              Modifier.sharedElement(
                state = rememberSharedContentState(key = "title_${app.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
              ),
          )
          if (app.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = app.description,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.84f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AppIconImage(
              iconUrl = app.icon,
              contentDescription = app.name,
              size = 52.dp,
              cornerRadius = 14.dp,
              modifier =
                Modifier.sharedElement(
                  state = rememberSharedContentState(key = "icon_${app.id}"),
                  animatedVisibilityScope = animatedVisibilityScope,
                ),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = app.ownerName.ifBlank { "PriStore" },
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "v${app.versionName} • ${app.size}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
              )
            }
            if (!isInternalBlocked) {
              Spacer(Modifier.width(8.dp))
              LiquidGlassActionPill(
                installStatus = item.installStatus,
                downloadState = item.downloadState,
                onClick = onActionClick,
                emphasized = true,
                testTag = "featured_action_${app.id}",
              )
            }
          }
          if (isInternalBlocked) {
            Spacer(Modifier.height(8.dp))
            LiquidGlassActionPill(
              installStatus = item.installStatus,
              downloadState = item.downloadState,
              onClick = onActionClick,
              isInternalBlocked = true,
              testTag = "featured_action_${app.id}",
            )
          }
          if (item.downloadState is DownloadState.Downloading && item.downloadState.totalBytes > 0L) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
              progress = { item.downloadState.progress },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
              color = palette.accentBlue,
              trackColor = Color.White.copy(alpha = 0.25f),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun StoreAppRowCard(
  item: AppWithStatus,
  isAdmin: Boolean,
  sharedTransitionScope: SharedTransitionScope,
  animatedVisibilityScope: AnimatedVisibilityScope,
  onClick: () -> Unit,
  onActionClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val app = item.app
  val isInternalBlocked = app.internal && !isAdmin

  with(sharedTransitionScope) {
    LiquidGlassCard(
      onClick = onClick,
      shape = RoundedCornerShape(22.dp),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      modifier =
        modifier
          .fillMaxWidth()
          .testTag("app_card_${app.id}")
          .sharedBounds(
            sharedContentState = rememberSharedContentState(key = "card_${app.id}"),
            animatedVisibilityScope = animatedVisibilityScope,
          ),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AppIconImage(
            iconUrl = app.icon,
            contentDescription = app.name,
            size = 62.dp,
            cornerRadius = 16.dp,
            modifier =
              Modifier.sharedElement(
                state = rememberSharedContentState(key = "icon_${app.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
              ),
          )
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = app.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                  Modifier.weight(1f, fill = false)
                    .sharedElement(
                      state = rememberSharedContentState(key = "title_${app.id}"),
                      animatedVisibilityScope = animatedVisibilityScope,
                    ),
              )
              if (app.internal) {
                InternalAppBadge()
              }
            }
            Spacer(Modifier.height(2.dp))
            Text(
              text = "${app.category} • ${app.ownerName.ifBlank { "PriStore" }}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = "v${app.versionName} • ${app.size}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
            )
          }
          if (!isInternalBlocked) {
            Spacer(Modifier.width(10.dp))
            LiquidGlassActionPill(
              installStatus = item.installStatus,
              downloadState = item.downloadState,
              onClick = onActionClick,
              testTag = "row_action_${app.id}",
            )
          }
        }
        if (isInternalBlocked) {
          Spacer(Modifier.height(6.dp))
          LiquidGlassActionPill(
            installStatus = item.installStatus,
            downloadState = item.downloadState,
            onClick = onActionClick,
            isInternalBlocked = true,
            testTag = "row_action_${app.id}",
          )
        }
        if (item.downloadState is DownloadState.Downloading) {
          Spacer(Modifier.height(10.dp))
          if (item.downloadState.totalBytes > 0L) {
            LinearProgressIndicator(
              progress = { item.downloadState.progress },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
            )
          } else {
            LinearProgressIndicator(
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
            )
          }
        } else if (item.downloadState is DownloadState.Failed) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = item.downloadState.message,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
fun EmptyGlassState(
  title: String,
  message: String,
  modifier: Modifier = Modifier,
  onRetry: (() -> Unit)? = null,
) {
  LiquidGlassCard(
    shape = RoundedCornerShape(26.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.CloudOff,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
      Spacer(Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (onRetry != null) {
        Spacer(Modifier.height(16.dp))
        Button(
          onClick = onRetry,
          shape = CircleShape,
          modifier = Modifier.testTag("retry_button"),
        ) {
          Text("Thử lại")
        }
      }
    }
  }
}

@Composable
fun UnknownSourcesPermissionDialog(
  app: StoreApp,
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Security,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp),
      )
    },
    title = {
      Text(
        text = "Cấp quyền cài đặt ứng dụng",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text =
          "Để tải và cài đặt ${app.name} từ PriStore, bạn cần bật tùy chọn \"Cho phép từ nguồn này\" (Cho phép cài ứng dụng không rõ nguồn gốc) trong Cài đặt ở lần đầu tiên.",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onOpenSettings,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.testTag("open_install_permission_button"),
      ) {
        Text("Đi tới Cài đặt")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Để sau")
      }
    },
  )
}
