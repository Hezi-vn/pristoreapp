package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.config.SelfUpdateConfig
import com.example.data.model.DownloadState
import com.example.data.remote.SelfUpdateCheckState
import com.example.data.remote.SelfUpdateRelease
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.SuccessGreen

@Composable
fun PriStoreSelfUpdateCard(
  checkState: SelfUpdateCheckState,
  downloadState: DownloadState,
  onCheckClick: () -> Unit,
  onUpdateClick: (SelfUpdateRelease) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val richMotion = LocalRichMotionEnabled.current
  val availableRelease = (checkState as? SelfUpdateCheckState.UpdateAvailable)?.release
  val isChecking = checkState is SelfUpdateCheckState.Checking
  val isDownloading = downloadState is DownloadState.Downloading
  val isInstalling = downloadState is DownloadState.Installing
  var whatsNewExpanded by rememberSaveable { mutableStateOf(true) }
  val chevronRotation by
    animateFloatAsState(
      targetValue = if (whatsNewExpanded) 180f else 0f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
      label = "whatsNewChevron",
    )

  LiquidGlassCard(
    shape = RoundedCornerShape(24.dp),
    elevated = availableRelease != null,
    modifier = modifier.fillMaxWidth().testTag("pristore_self_update_card"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .then(
            if (richMotion) {
              Modifier.animateContentSize(
                animationSpec =
                  spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
              )
            } else Modifier
          )
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_pristore_logo),
          contentDescription = "Logo PriStore",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .border(1.dp, palette.glassBorderTop, RoundedCornerShape(14.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          if (availableRelease != null) {
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                  .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                text = "BẢN CẬP NHẬT PRISTORE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = "PriStore v${availableRelease.versionName}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val sizeLabel =
              if (availableRelease.apkSizeBytes > 0L) " • ${formatSelfUpdateBytes(availableRelease.apkSizeBytes)}"
              else ""
            Text(
              text = "Hiện tại: v${BuildConfig.VERSION_NAME}$sizeLabel",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Text(
              text = "PriStore v${BuildConfig.VERSION_NAME}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            val statusText =
              when (checkState) {
                SelfUpdateCheckState.Checking -> "Đang kiểm tra bản mới trên GitHub…"
                is SelfUpdateCheckState.UpToDate ->
                  if (!checkState.latestRemoteVersion.isNullOrBlank()) {
                    "Đang dùng bản mới nhất (GitHub: v${checkState.latestRemoteVersion})"
                  } else {
                    "Đang dùng phiên bản mới nhất"
                  }
                is SelfUpdateCheckState.Error -> checkState.message
                else -> "Tự động cập nhật qua GitHub Releases"
              }
            val statusColor =
              when (checkState) {
                is SelfUpdateCheckState.UpToDate -> SuccessGreen
                is SelfUpdateCheckState.Error -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              }
            Text(
              text = statusText,
              style = MaterialTheme.typography.bodySmall,
              color = statusColor,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (availableRelease == null) {
          Spacer(Modifier.width(8.dp))
          OutlinedButton(
            onClick = onCheckClick,
            enabled = !isChecking,
            shape = CircleShape,
            modifier = Modifier.heightIn(min = 48.dp).testTag("check_pristore_update_button"),
          ) {
            if (isChecking) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("Kiểm tra", fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      if (availableRelease != null) {
        if (availableRelease.changelog.isNotBlank()) {
          Spacer(Modifier.height(10.dp))
          Text(
            text = "Ghi chú phát hành:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = availableRelease.changelog,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (downloadState is DownloadState.Downloading) {
          Spacer(Modifier.height(10.dp))
          if (downloadState.totalBytes > 0L) {
            LinearProgressIndicator(
              progress = { downloadState.progress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text =
                "Đang tải ${(downloadState.progress * 100).toInt()}% (${formatSelfUpdateBytes(downloadState.downloadedBytes)} / ${formatSelfUpdateBytes(downloadState.totalBytes)})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          } else {
            LinearProgressIndicator(
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            )
          }
        } else if (downloadState is DownloadState.Failed) {
          Spacer(Modifier.height(8.dp))
          Text(
            text = downloadState.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        Spacer(Modifier.height(12.dp))
        Button(
          onClick = { onUpdateClick(availableRelease) },
          enabled = !isDownloading && !isInstalling,
          shape = CircleShape,
          modifier =
            Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("install_pristore_update_button"),
        ) {
          if (isDownloading || isInstalling) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isInstalling) "Đang mở trình cài đặt…" else "Đang tải bản cập nhật…",
              fontWeight = FontWeight.Bold,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.SystemUpdate,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text =
                if (downloadState is DownloadState.Failed) "Thử tải lại"
                else "Cập nhật PriStore ngay",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // PriStore What's New? section inside the update-check card
      Spacer(Modifier.height(12.dp))
      HorizontalDivider(color = palette.glassBorderBottom.copy(alpha = 0.7f))
      Spacer(Modifier.height(4.dp))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { whatsNewExpanded = !whatsNewExpanded }
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("pristore_whats_new_toggle"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(28.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(palette.accentBlue.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = palette.accentBlue,
            modifier = Modifier.size(16.dp),
          )
        }
        Spacer(Modifier.width(8.dp))
        Text(
          text = "PriStore có gì mới? (v${SelfUpdateConfig.CURRENT_RELEASE_VERSION})",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.Rounded.ExpandMore,
          contentDescription = if (whatsNewExpanded) "Thu gọn ghi chú" else "Mở rộng ghi chú",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp).rotate(chevronRotation),
        )
      }

      AnimatedVisibility(
        visible = whatsNewExpanded,
        enter =
          if (richMotion) {
            expandVertically(
              spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(spring(stiffness = Spring.StiffnessMedium))
          } else {
            fadeIn()
          },
        exit =
          if (richMotion) {
            shrinkVertically(
              spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
            ) + fadeOut(spring(stiffness = Spring.StiffnessMedium))
          } else {
            fadeOut()
          },
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(palette.pillTrack.copy(alpha = 0.45f))
              .border(0.6.dp, palette.glassBorderTop.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SelfUpdateConfig.CURRENT_RELEASE_NOTES.forEach { note ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
            ) {
              Box(
                modifier =
                  Modifier.padding(top = 6.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(palette.accentBlue)
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun PriStoreSelfUpdateDialog(
  release: SelfUpdateRelease,
  downloadState: DownloadState,
  onDismiss: () -> Unit,
  onUpdateClick: () -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  val isBusy = downloadState is DownloadState.Downloading || downloadState is DownloadState.Installing

  Dialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    ApplyLiquidDialogBlur()
    val dialogShape = RoundedCornerShape(28.dp)
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(18.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.widthIn(max = 460.dp)
            .fillMaxWidth()
            .heightIn(max = (maxHeight * 0.85f).coerceAtMost(560.dp))
            .shadow(
              elevation = 18.dp,
              shape = dialogShape,
              ambientColor = palette.shadowColor,
              spotColor = palette.shadowColor,
            )
            .clip(dialogShape)
            .liquidGlassSurface(
              hazeState = null,
              palette = palette,
              elevated = true,
            )
            .border(
              width = 1.dp,
              brush = Brush.verticalGradient(listOf(palette.glassBorderTop, palette.glassBorderBottom)),
              shape = dialogShape,
            ),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = R.drawable.ic_pristore_logo),
              contentDescription = "Logo PriStore",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(52.dp)
                  .clip(RoundedCornerShape(15.dp))
                  .border(1.dp, palette.glassBorderTop, RoundedCornerShape(15.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Đã có PriStore mới",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              val sizeText =
                if (release.apkSizeBytes > 0L) " • ${formatSelfUpdateBytes(release.apkSizeBytes)}"
                else ""
              Text(
                text = "v${BuildConfig.VERSION_NAME} → v${release.versionName}$sizeText",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          if (release.changelog.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
              text = "Nội dung cập nhật:",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Column(
              modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            ) {
              Text(
                text = release.changelog,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(Modifier.height(18.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(
              onClick = onDismiss,
              enabled = !isBusy,
              modifier = Modifier.heightIn(min = 48.dp).testTag("self_update_later_button"),
            ) {
              Text("Để sau")
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onUpdateClick,
              enabled = !isBusy,
              shape = CircleShape,
              modifier = Modifier.heightIn(min = 48.dp).testTag("self_update_confirm_button"),
            ) {
              Text("Cập nhật ngay", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

private fun formatSelfUpdateBytes(bytes: Long): String {
  if (bytes <= 0L) return "0 MB"
  val mb = bytes.toDouble() / (1024.0 * 1024.0)
  return if (mb >= 1.0) String.format("%.1f MB", mb)
  else String.format("%d KB", (bytes / 1024L).coerceAtLeast(1L))
}
