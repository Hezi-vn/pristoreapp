package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppInstallStatus
import com.example.data.model.AppWithStatus
import com.example.data.model.DownloadState
import com.example.data.model.UiState
import com.example.ui.components.AppIconImage
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.InternalAppBadge
import com.example.ui.components.LiquidGlassActionPill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StoreScreenHeader
import com.example.ui.components.formatTimestampVi
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun UpdatesScreen(
  appsState: UiState<List<AppWithStatus>>,
  isAdmin: Boolean,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onUpdateAll: (List<AppWithStatus>) -> Unit,
  onAppClick: (AppWithStatus) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  sharedTransitionScope: SharedTransitionScope,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 112.dp,
) {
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

          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            item {
              StoreScreenHeader(
                title = "Cập nhật",
                subtitle =
                  if (updates.isEmpty()) "Đã kiểm tra thiết bị"
                  else "${updates.size} bản cập nhật khả dụng",
                trailingContent =
                  if (updates.isNotEmpty()) {
                    {
                      Button(
                        onClick = { onUpdateAll(updates) },
                        shape = CircleShape,
                        colors =
                          ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                          ),
                        modifier = Modifier.testTag("update_all_button"),
                      ) {
                        Text(
                          text = "Cập nhật tất cả",
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  } else null,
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
                  }
                }
              }
            } else if (columns == 1) {
              items(updates, key = { "upd_${it.app.id}" }) { item ->
                UpdateItemCard(
                  item = item,
                  isAdmin = isAdmin,
                  onAppClick = onAppClick,
                  onActionClick = onActionClick,
                  sharedTransitionScope = sharedTransitionScope,
                  animatedVisibilityScope = animatedVisibilityScope,
                  modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                )
              }
            } else {
              val rows = updates.chunked(columns)
              items(rows, key = { row -> "upd_row_${row.joinToString("_") { it.app.id }}" }) { row ->
                Row(
                  modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  row.forEach { item ->
                    UpdateItemCard(
                      item = item,
                      isAdmin = isAdmin,
                      onAppClick = onAppClick,
                      onActionClick = onActionClick,
                      sharedTransitionScope = sharedTransitionScope,
                      animatedVisibilityScope = animatedVisibilityScope,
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
        }
      }
    }
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun UpdateItemCard(
  item: AppWithStatus,
  isAdmin: Boolean,
  onAppClick: (AppWithStatus) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  sharedTransitionScope: SharedTransitionScope,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier = Modifier,
) {
  val status = item.installStatus as? AppInstallStatus.UpdateAvailable ?: return
  val app = item.app
  val isInternalBlocked = app.internal && !isAdmin
  with(sharedTransitionScope) {
    LiquidGlassCard(
      onClick = { onAppClick(item) },
      shape = RoundedCornerShape(24.dp),
      modifier =
        modifier
          .testTag("update_card_${app.id}")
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
            size = 58.dp,
            cornerRadius = 15.dp,
            modifier =
              Modifier.sharedElement(
                state = rememberSharedContentState(key = "icon_${app.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
              ),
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
}
