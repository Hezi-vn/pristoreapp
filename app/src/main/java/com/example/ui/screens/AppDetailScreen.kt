package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.widget.Toast
import coil.compose.AsyncImage
import com.example.data.model.AppInstallStatus
import com.example.data.model.AppWithStatus
import com.example.data.model.DownloadState
import com.example.data.model.StoreApp
import com.example.ui.components.AdaptiveScreenshotCard
import com.example.ui.components.AppIconImage
import com.example.ui.components.AppVideoPlayerDialog
import com.example.ui.components.ApplyLiquidDialogBlur
import com.example.ui.components.FloatingLiquidScrolledBar
import com.example.ui.components.InternalAppBadge
import com.example.ui.components.LiquidGlassActionPill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.VideoTrailerCard
import com.example.ui.components.formatTimestampVi
import com.example.ui.components.hazeSourceIfSupported
import com.example.ui.components.rememberLiquidHazeState
import com.example.ui.components.sharedElementIfAvailable
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.util.ShareAndVideoUtils

@Composable
fun AppDetailScreen(
  item: AppWithStatus,
  isAdmin: Boolean,
  onBack: () -> Unit,
  onActionClick: () -> Unit,
  onUninstallClick: () -> Unit,
  transitionPrefix: String = "featured",
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val app = item.app
  val isInternalBlocked = app.internal && !isAdmin
  val palette = LocalLiquidGlassPalette.current
  val richMotion = LocalRichMotionEnabled.current
  val screenHazeState = rememberLiquidHazeState()
  var previewImageUrl by remember { mutableStateOf<String?>(null) }
  var playingVideoUrl by remember { mutableStateOf<String?>(null) }

  val hasMedia = app.videoUrl.isNotBlank() || app.screenshots.isNotEmpty()

  val onShareClick: () -> Unit = {
    val ok = ShareAndVideoUtils.shareApp(context, app)
    if (!ok) {
      Toast.makeText(context, "Không thể mở menu chia sẻ.", Toast.LENGTH_SHORT).show()
    }
  }

  val onVideoClick: () -> Unit = {
    val cleanUrl = app.videoUrl.trim()
    if (ShareAndVideoUtils.isDirectVideoUrl(cleanUrl)) {
      playingVideoUrl = cleanUrl
    } else if (!ShareAndVideoUtils.openExternalVideo(context, cleanUrl)) {
      Toast.makeText(context, "Không thể mở liên kết video giới thiệu.", Toast.LENGTH_SHORT).show()
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
      val isWideLayout = maxWidth >= 640.dp
      val screenshotHeight = if (maxHeight < 480.dp) 210.dp else 250.dp

      if (isWideLayout) {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
              .navigationBarsPadding()
              .padding(horizontal = 20.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          DetailTopBar(
            app = app,
            palette = palette,
            onBack = onBack,
            onShare = onShareClick,
            modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp),
          )
          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 1200.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            Column(
              modifier =
                Modifier.weight(0.43f)
                  .fillMaxHeight()
                  .verticalScroll(rememberScrollState())
                  .padding(bottom = 16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              DetailHeroCard(
                item = item,
                isInternalBlocked = isInternalBlocked,
                palette = palette,
                transitionPrefix = transitionPrefix,
                onActionClick = onActionClick,
                onUninstallClick = onUninstallClick,
                modifier = Modifier.fillMaxWidth(),
              )
              DetailTechnicalCard(
                app = app,
                palette = palette,
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Column(
              modifier =
                Modifier.weight(0.57f)
                  .fillMaxHeight()
                  .verticalScroll(rememberScrollState())
                  .padding(bottom = 16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              if (hasMedia) {
                DetailMediaSection(
                  app = app,
                  palette = palette,
                  transitionPrefix = transitionPrefix,
                  itemHeight = screenshotHeight,
                  onVideoClick = onVideoClick,
                  onPreview = { previewImageUrl = it },
                  modifier = Modifier.fillMaxWidth(),
                )
              }
              if (app.ghiChuCapNhat.isNotBlank()) {
                DetailWhatsNewCard(app = app, modifier = Modifier.fillMaxWidth())
              }
              DetailDescriptionCard(app = app, modifier = Modifier.fillMaxWidth())
            }
          }
        }
      } else {
        val listState = rememberLazyListState()
        val showFloatingHeader by
          remember {
            derivedStateOf {
              listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 32
            }
          }

        Box(modifier = Modifier.fillMaxSize()) {
          LazyColumn(
            state = listState,
            modifier =
              Modifier.fillMaxSize()
                .hazeSourceIfSupported(screenHazeState)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            item {
              DetailTopBar(
                app = app,
                palette = palette,
                onBack = onBack,
                onShare = onShareClick,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
              )
            }
            item {
              DetailHeroCard(
                item = item,
                isInternalBlocked = isInternalBlocked,
                palette = palette,
                transitionPrefix = transitionPrefix,
                onActionClick = onActionClick,
                onUninstallClick = onUninstallClick,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
              )
            }
            if (hasMedia) {
              item {
                DetailMediaSection(
                  app = app,
                  palette = palette,
                  transitionPrefix = transitionPrefix,
                  itemHeight = 250.dp,
                  onVideoClick = onVideoClick,
                  onPreview = { previewImageUrl = it },
                  modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                )
              }
            }
            if (app.ghiChuCapNhat.isNotBlank()) {
              item {
                DetailWhatsNewCard(
                  app = app,
                  modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                )
              }
            }
            item {
              DetailDescriptionCard(
                app = app,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
              )
            }
            item {
              DetailTechnicalCard(
                app = app,
                palette = palette,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
              )
            }
          }

          FloatingLiquidScrolledBar(
            visible = showFloatingHeader,
            title = app.name,
            hazeState = screenHazeState,
            leadingContent = {
              IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("detail_scrolled_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Quay lại",
                  tint = MaterialTheme.colorScheme.onSurface,
                )
              }
            },
            trailingContent = {
              IconButton(
                onClick = onShareClick,
                modifier = Modifier.testTag("detail_scrolled_share_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = "Chia sẻ ứng dụng",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            },
            modifier = Modifier.align(Alignment.TopCenter),
          )
        }
      }

      if (previewImageUrl != null) {
        var revealPreview by remember(previewImageUrl) { mutableStateOf(!richMotion) }
        LaunchedEffect(previewImageUrl) { revealPreview = true }
        val previewScale by
          animateFloatAsState(
            targetValue = if (revealPreview) 1f else 0.9f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "previewScale",
          )
        val previewAlpha by
          animateFloatAsState(
            targetValue = if (revealPreview) 1f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "previewAlpha",
          )

        Dialog(
          onDismissRequest = { previewImageUrl = null },
          properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
          ApplyLiquidDialogBlur()
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f * previewAlpha))
                .clickable { previewImageUrl = null },
            contentAlignment = Alignment.Center,
          ) {
            AsyncImage(
              model = previewImageUrl,
              contentDescription = "Xem ảnh màn hình",
              contentScale = ContentScale.Fit,
              modifier =
                Modifier.fillMaxSize()
                  .padding(20.dp)
                  .graphicsLayer {
                    scaleX = previewScale
                    scaleY = previewScale
                    alpha = previewAlpha
                  },
            )
            IconButton(
              onClick = { previewImageUrl = null },
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .statusBarsPadding()
                  .padding(16.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.2f)),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Đóng ảnh",
                tint = Color.White,
              )
            }
          }
        }
      }

      if (playingVideoUrl != null) {
        AppVideoPlayerDialog(
          appName = app.name,
          videoUrl = playingVideoUrl!!,
          onDismiss = { playingVideoUrl = null },
          onOpenExternal = {
            if (!ShareAndVideoUtils.openExternalVideo(context, playingVideoUrl!!)) {
              Toast.makeText(context, "Không thể mở trình phát video ngoài.", Toast.LENGTH_SHORT).show()
            }
          },
        )
      }
  }
}

@Composable
private fun DetailTopBar(
  app: StoreApp,
  palette: LiquidGlassPalette,
  onBack: () -> Unit,
  onShare: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.statusBarsPadding(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = CircleShape,
      color = palette.glassFillElevated,
      border = BorderStroke(1.dp, palette.glassBorderTop),
      shadowElevation = 8.dp,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("detail_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Quay lại",
          tint = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
    Spacer(Modifier.width(12.dp))
    Text(
      text = app.category,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.weight(1f),
    )
    if (app.internal) {
      InternalAppBadge()
      Spacer(Modifier.width(8.dp))
    }
    Surface(
      shape = CircleShape,
      color = palette.glassFillElevated,
      border = BorderStroke(1.dp, palette.glassBorderTop),
      shadowElevation = 8.dp,
    ) {
      IconButton(
        onClick = onShare,
        modifier = Modifier.testTag("detail_share_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Share,
          contentDescription = "Chia sẻ ứng dụng",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun DetailHeroCard(
  item: AppWithStatus,
  isInternalBlocked: Boolean,
  palette: LiquidGlassPalette,
  transitionPrefix: String,
  onActionClick: () -> Unit,
  onUninstallClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val app = item.app
  LiquidGlassCard(
    shape = RoundedCornerShape(28.dp),
    elevated = true,
    modifier =
      modifier.animateContentSize(
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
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
            size = 92.dp,
            cornerRadius = 22.dp,
            modifier = Modifier.sharedElementIfAvailable("${transitionPrefix}_icon_${app.id}"),
          )
          Spacer(Modifier.width(16.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = app.name,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = app.ownerName.ifBlank { "PriStore" },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(10.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (!isInternalBlocked && item.installStatus !is AppInstallStatus.NotInstalled) {
                Surface(
                  onClick = onUninstallClick,
                  shape = CircleShape,
                  color = Color.Transparent,
                  modifier = Modifier.height(48.dp).testTag("detail_uninstall_button"),
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(
                      modifier =
                        Modifier.height(34.dp)
                          .clip(CircleShape)
                          .background(com.example.ui.theme.UpdateBadgeRed.copy(alpha = 0.12f))
                          .border(
                            0.8.dp,
                            com.example.ui.theme.UpdateBadgeRed.copy(alpha = 0.45f),
                            CircleShape,
                          )
                          .padding(horizontal = 14.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = com.example.ui.theme.UpdateBadgeRed,
                        modifier = Modifier.size(15.dp),
                      )
                      Text(
                        text = "Gỡ cài đặt",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = com.example.ui.theme.UpdateBadgeRed,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
              LiquidGlassActionPill(
                installStatus = item.installStatus,
                downloadState = item.downloadState,
                onClick = onActionClick,
                emphasized = true,
                isInternalBlocked = isInternalBlocked,
                testTag = "detail_action_button",
              )
            }
            if (!isInternalBlocked && item.installStatus is AppInstallStatus.UpdateAvailable) {
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Đang cài v${item.installStatus.installedVersionName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (item.downloadState is DownloadState.Downloading) {
          Spacer(Modifier.height(14.dp))
          if (item.downloadState.totalBytes > 0L) {
            LinearProgressIndicator(
              progress = { item.downloadState.progress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            )
          } else {
            LinearProgressIndicator(
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            )
          }
        } else if (item.downloadState is DownloadState.Failed) {
          Spacer(Modifier.height(10.dp))
          Text(
            text = item.downloadState.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = palette.glassBorderBottom)
        Spacer(Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          MetaMetricItem(
            label = "PHIÊN BẢN",
            value = "v${app.versionName}",
            sub = "Mã ${app.versionCode}",
            modifier = Modifier.weight(1f),
          )
          MetaMetricItem(
            label = "DUNG LƯỢNG",
            value = app.size.ifBlank { "N/A" },
            sub = "Tệp APK",
            modifier = Modifier.weight(1f),
          )
          MetaMetricItem(
            label = "CẬP NHẬT",
            value = formatTimestampVi(app.ngayCapNhat),
            sub = app.category,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
}

@Composable
private fun DetailMediaSection(
  app: StoreApp,
  palette: LiquidGlassPalette,
  transitionPrefix: String,
  itemHeight: Dp,
  onVideoClick: () -> Unit,
  onPreview: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val sectionTitle =
    if (app.videoUrl.isNotBlank() && app.screenshots.isNotEmpty()) "Video & Ảnh màn hình"
    else if (app.videoUrl.isNotBlank()) "Video giới thiệu"
    else "Ảnh chụp màn hình"

  Column(modifier = modifier) {
    Text(
      text = sectionTitle,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(bottom = 10.dp),
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      if (app.videoUrl.isNotBlank()) {
        item(key = "video_trailer_${app.id}") {
          VideoTrailerCard(
            appName = app.name,
            videoUrl = app.videoUrl,
            fallbackImageUrl = app.screenshots.firstOrNull().orEmpty(),
            palette = palette,
            cardHeight = itemHeight,
            onClick = onVideoClick,
          )
        }
      }
      itemsIndexed(app.screenshots, key = { index, url -> "${index}_$url" }) { index, url ->
        AdaptiveScreenshotCard(
          url = url,
          appName = app.name,
          orientationMode = app.screenshotOrientation,
          palette = palette,
          cardHeight = itemHeight,
          sharedElementKey =
            if (index == 0) "${transitionPrefix}_hero_${app.id}" else null,
          onClick = { onPreview(url) },
        )
      }
    }
  }
}

@Composable
private fun DetailWhatsNewCard(
  app: StoreApp,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    shape = RoundedCornerShape(24.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Có gì mới",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Phiên bản ${app.versionName}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = app.ghiChuCapNhat,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun DetailDescriptionCard(
  app: StoreApp,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    shape = RoundedCornerShape(24.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "Mô tả",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = app.description.ifBlank { "Chưa có mô tả chi tiết cho ứng dụng này." },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun DetailTechnicalCard(
  app: StoreApp,
  palette: LiquidGlassPalette,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    shape = RoundedCornerShape(24.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "Thông tin kỹ thuật",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(6.dp))
      HorizontalDivider(color = palette.glassBorderBottom)
      Spacer(Modifier.height(8.dp))
      Text(
        text = "Package: ${app.packageName}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MetaMetricItem(
  label: String,
  value: String,
  sub: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = sub,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}
