package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppInstallStatus
import com.example.data.model.AppWithStatus
import com.example.data.model.DownloadState
import com.example.data.model.UiState
import com.example.data.remote.SelfUpdateCheckState
import com.example.data.remote.SelfUpdateRelease
import com.example.ui.components.AppIconImage
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.FloatingLiquidScrolledBar
import com.example.ui.components.InternalAppBadge
import com.example.ui.components.LiquidGlassActionPill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.PriStoreSelfUpdateCard
import com.example.ui.components.StoreScreenHeader
import com.example.ui.components.UpdateGuideDialog
import com.example.ui.components.formatTimestampVi
import com.example.ui.components.hazeSourceIfSupported
import com.example.ui.components.rememberLiquidHazeState
import com.example.ui.components.sharedElementIfAvailable
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
  appsState: UiState<List<AppWithStatus>>,
  isAdmin: Boolean,
  isRefreshing: Boolean,
  selfUpdateState: SelfUpdateCheckState,
  selfUpdateDownloadState: DownloadState,
  onCheckSelfUpdate: () -> Unit,
  onStartSelfUpdate: (SelfUpdateRelease) -> Unit,
  onRefresh: () -> Unit,
  onUpdateAll: (List<AppWithStatus>) -> Unit,
  onAppClick: (AppWithStatus, String) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 116.dp,
) {
  var showUpdateGuide by remember { mutableStateOf(false) }
  val screenHazeState = rememberLiquidHazeState()
  val listState = rememberLazyListState()
  val richMotion = LocalRichMotionEnabled.current
  val showFloatingHeader by
    remember {
      derivedStateOf {
        listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 32
      }
    }

  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 560.dp
      val maxContentWidth = if (isWide) 1200.dp else 640.dp
      val columns = if (maxWidth >= 580.dp) 2 else 1

      when (appsState) {
        UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            item {
              StoreScreenHeader(
                title = "Cập nhật",
                subtitle = "Kiểm tra phiên bản",
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }
            item {
              EmptyGlassState(
                title = "Lỗi kiểm tra cập nhật",
                message = appsState.message,
                onRetry = onRefresh,
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }
          }
        }
        is UiState.Success -> {
          val updates =
            appsState.data.filter { it.installStatus is AppInstallStatus.UpdateAvailable }
          val hasSelfUpdate = selfUpdateState is SelfUpdateCheckState.UpdateAvailable
          val totalUpdateCount = updates.size + if (hasSelfUpdate) 1 else 0

          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSourceIfSupported(screenHazeState),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            item {
              StoreScreenHeader(
                title = "Cập nhật",
                subtitle =
                  if (totalUpdateCount == 0) "Đã kiểm tra thiết bị"
                  else "$totalUpdateCount bản cập nhật khả dụng",
                trailingContent = {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    IconButton(
                      onClick = { showUpdateGuide = true },
                      modifier = Modifier.testTag("updates_guide_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = "Hướng dẫn cập nhật app",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    if (updates.isNotEmpty()) {
                      Button(
                        onClick = { onUpdateAll(updates) },
                        shape = CircleShape,
                        colors =
                          ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                          ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("update_all_button"),
                      ) {
                        Text(
                          text = "Cập nhật tất cả",
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                },
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }

            item {
              PriStoreSelfUpdateCard(
                checkState = selfUpdateState,
                downloadState = selfUpdateDownloadState,
                onCheckClick = onCheckSelfUpdate,
                onUpdateClick = onStartSelfUpdate,
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }

            if (updates.isEmpty()) {
              item {
                LiquidGlassCard(
                  shape = RoundedCornerShape(26.dp),
                  modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = SuccessGreen,
                      modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                      text = "Mọi ứng dụng đều mới nhất",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                      text = "Kéo xuống để kiểm tra lại bản cập nhật mới từ PriStore.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                      onClick = { showUpdateGuide = true },
                      shape = CircleShape,
                      modifier =
                        Modifier.heightIn(min = 48.dp).testTag("empty_updates_guide_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text("Xem hướng dẫn cập nhật app")
                    }
                  }
                }
              }
            } else if (columns == 1) {
              items(updates, key = { "upd_${it.app.id}" }) { item ->
                UpdateItemCard(
                  item = item,
                  isAdmin = isAdmin,
                  onAppClick = { onAppClick(it, "updates") },
                  onActionClick = onActionClick,
                  modifier =
                    Modifier.fillMaxWidth().widthIn(max = maxContentWidth).let { mod ->
                      if (richMotion) {
                        mod.animateItem(
                          fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                          placementSpec =
                            spring<IntOffset>(
                              dampingRatio = 0.8f,
                              stiffness = Spring.StiffnessMediumLow,
                            ),
                          fadeOutSpec = spring(stiffness = Spring.StiffnessMedium),
                        )
                      } else mod
                    },
                )
              }
            } else {
              val rows = updates.chunked(columns)
              items(rows, key = { row -> "upd_row_${row.joinToString("_") { it.app.id }}" }) { row ->
                Row(
                  modifier =
                    Modifier.fillMaxWidth().widthIn(max = maxContentWidth).let { mod ->
                      if (richMotion) {
                        mod.animateItem(
                          fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                          placementSpec =
                            spring<IntOffset>(
                              dampingRatio = 0.8f,
                              stiffness = Spring.StiffnessMediumLow,
                            ),
                          fadeOutSpec = spring(stiffness = Spring.StiffnessMedium),
                        )
                      } else mod
                    },
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  row.forEach { item ->
                    UpdateItemCard(
                      item = item,
                      isAdmin = isAdmin,
                      onAppClick = { onAppClick(it, "updates") },
                      onActionClick = onActionClick,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                  }
                }
              }
            }
          }

          FloatingLiquidScrolledBar(
            visible = showFloatingHeader,
            title = "Cập nhật",
            hazeState = screenHazeState,
            trailingContent = {
              IconButton(
                onClick = { showUpdateGuide = true },
                modifier = Modifier.testTag("scrolled_updates_guide_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.HelpOutline,
                  contentDescription = "Hướng dẫn cập nhật app",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            },
            modifier = Modifier.align(Alignment.TopCenter),
          )
        }
      }
    }
  }

  if (showUpdateGuide) {
    UpdateGuideDialog(
      onDismiss = { showUpdateGuide = false },
      focusPublisherSection = isAdmin,
    )
  }
}

@Composable
private fun UpdateItemCard(
  item: AppWithStatus,
  isAdmin: Boolean,
  onAppClick: (AppWithStatus) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  modifier: Modifier = Modifier,
) {
  val status = item.installStatus as? AppInstallStatus.UpdateAvailable ?: return
  val app = item.app
  val isInternalBlocked = app.internal && !isAdmin
  LiquidGlassCard(
    onClick = { onAppClick(item) },
    shape = RoundedCornerShape(24.dp),
    modifier = modifier.testTag("update_card_${app.id}"),
  ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AppIconImage(
            iconUrl = app.icon,
            contentDescription = app.name,
            size = 58.dp,
            cornerRadius = 15.dp,
            modifier = Modifier.sharedElementIfAvailable("updates_icon_${app.id}"),
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = app.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              if (app.internal) {
                InternalAppBadge()
              }
            }
            Spacer(Modifier.height(2.dp))
            Text(
              text =
                "v${status.installedVersionName} (${status.installedVersionCode}) → v${app.versionName} (${app.versionCode})",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "${app.size} • ${formatTimestampVi(app.ngayCapNhat)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (!isInternalBlocked) {
            Spacer(Modifier.width(8.dp))
            LiquidGlassActionPill(
              installStatus = item.installStatus,
              downloadState = item.downloadState,
              onClick = { onActionClick(item) },
              testTag = "update_action_${app.id}",
            )
          }
        }

        if (isInternalBlocked) {
          Spacer(Modifier.height(6.dp))
          LiquidGlassActionPill(
            installStatus = item.installStatus,
            downloadState = item.downloadState,
            onClick = { onActionClick(item) },
            isInternalBlocked = true,
            testTag = "update_action_${app.id}",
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
        }

        if (app.ghiChuCapNhat.isNotBlank()) {
          Spacer(Modifier.height(10.dp))
          Text(
            text = "Có gì mới:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = app.ghiChuCapNhat,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
}
