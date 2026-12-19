package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.data.model.AppStatusValues
import com.example.data.model.DevRequest
import com.example.data.model.DeveloperProfile
import com.example.data.model.StoreApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.AppStatusBadge
import com.example.ui.components.InternalAppBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.formatTimestampVi
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.UpdateBadgeRed

enum class AdminSubTab(val label: String) {
  MANAGE("Quản lý app"),
  PENDING("Chờ duyệt"),
  REQUESTS("Yêu cầu Dev"),
}

fun LazyListScope.developerMyAppsSection(
  developerProfile: DeveloperProfile?,
  myApps: List<StoreApp>,
  palette: LiquidGlassPalette,
  onAddApp: () -> Unit,
  onEditApp: (StoreApp) -> Unit,
  onDeleteApp: (StoreApp) -> Unit,
  onOpenUpdateGuide: () -> Unit,
  maxCardWidth: Dp = 640.dp,
) {
  item {
    LiquidGlassCard(
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      modifier = Modifier.fillMaxWidth().widthIn(max = maxCardWidth).testTag("developer_section"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Ứng dụng của tôi",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              "${developerProfile?.name?.ifBlank { "Nhà phát triển" } ?: "Nhà phát triển"} • ${myApps.size} ứng dụng",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onOpenUpdateGuide,
          modifier = Modifier.testTag("dev_update_guide_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.HelpOutline,
            contentDescription = "Hướng dẫn cập nhật app",
            tint = palette.accentBlue,
          )
        }
        Button(
          onClick = onAddApp,
          shape = CircleShape,
          modifier = Modifier.heightIn(min = 48.dp).testTag("dev_add_app_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Đăng app")
        }
      }
    }
  }

  if (myApps.isEmpty()) {
    item {
      LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().widthIn(max = maxCardWidth),
      ) {
        Text(
          text = "Bạn chưa đăng ứng dụng nào. Nhấn \"Đăng app\" để gửi ứng dụng chờ Admin duyệt.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  } else {
    items(myApps, key = { "my_${it.id}" }) { app ->
      val richMotion = LocalRichMotionEnabled.current
      LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = maxCardWidth)
            .let { mod ->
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
              } else {
                mod
              }
            },
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AppIconImage(
              iconUrl = app.icon,
              contentDescription = app.name,
              size = 48.dp,
              cornerRadius = 12.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = app.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                AppStatusBadge(status = app.status)
              }
              Text(
                text = "${app.packageName} • v${app.versionName} (${app.versionCode})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { onEditApp(app) },
              modifier = Modifier.testTag("dev_edit_${app.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Sửa ${app.name}",
                tint = palette.accentBlue,
              )
            }
            IconButton(
              onClick = { onDeleteApp(app) },
              modifier = Modifier.testTag("dev_delete_${app.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Xóa ${app.name}",
                tint = UpdateBadgeRed,
              )
            }
          }
          if (app.status == AppStatusValues.REJECTED && app.rejectReason.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(UpdateBadgeRed.copy(alpha = 0.10f))
                  .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = "Lý do từ chối: ${app.rejectReason}",
                style = MaterialTheme.typography.bodySmall,
                color = UpdateBadgeRed,
              )
            }
          }
        }
      }
    }
  }
}

fun LazyListScope.adminManagementSection(
  selectedTab: AdminSubTab,
  onSelectTab: (AdminSubTab) -> Unit,
  allApps: List<StoreApp>,
  pendingApps: List<StoreApp>,
  devRequests: List<DevRequest>,
  palette: LiquidGlassPalette,
  onAddApp: () -> Unit,
  onEditApp: (StoreApp) -> Unit,
  onDeleteApp: (StoreApp) -> Unit,
  onInspectPending: (StoreApp) -> Unit,
  onApprovePending: (StoreApp) -> Unit,
  onRejectPending: (StoreApp) -> Unit,
  onCreateDevAccount: (DevRequest) -> Unit,
  onOpenUpdateGuide: () -> Unit,
  maxCardWidth: Dp = 640.dp,
) {
  val pendingRequestsCount = devRequests.count { it.status == "pending" }

  item {
    LiquidGlassCard(
      shape = RoundedCornerShape(24.dp),
      elevated = true,
      modifier = Modifier.fillMaxWidth().widthIn(max = maxCardWidth).testTag("admin_section"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Khu vực Quản trị",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${allApps.size} ứng dụng • ${pendingApps.size} chờ duyệt",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onOpenUpdateGuide,
            modifier = Modifier.testTag("admin_update_guide_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.HelpOutline,
              contentDescription = "Hướng dẫn cập nhật app",
              tint = palette.accentBlue,
            )
          }
          Button(
            onClick = onAddApp,
            shape = CircleShape,
            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_app_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Thêm app")
          }
        }

        Spacer(Modifier.height(14.dp))

        // Liquid glass segmented pill tabs for Admin
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(CircleShape)
              .background(palette.pillTrack)
              .border(0.8.dp, palette.glassBorderBottom, CircleShape)
              .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          val richMotion = LocalRichMotionEnabled.current
          AdminSubTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val badge =
              when (tab) {
                AdminSubTab.MANAGE -> 0
                AdminSubTab.PENDING -> pendingApps.size
                AdminSubTab.REQUESTS -> pendingRequestsCount
              }
            val bgColor by
              animateColorAsState(
                targetValue = if (selected) palette.accentBlue else Color.Transparent,
                animationSpec =
                  if (richMotion) spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                  else snap(),
                label = "adminTabBg_${tab.name}",
              )
            val textColor by
              animateColorAsState(
                targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                animationSpec =
                  if (richMotion) spring(stiffness = Spring.StiffnessMedium) else snap(),
                label = "adminTabText_${tab.name}",
              )
            Box(
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .height(44.dp)
                  .clip(CircleShape)
                  .background(bgColor)
                  .clickable { onSelectTab(tab) }
                  .testTag("admin_tab_${tab.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(
                  text = tab.label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = textColor,
                  maxLines = 1,
                )
                if (badge > 0) {
                  Box(
                    modifier =
                      Modifier.size(20.dp)
                        .clip(CircleShape)
                        .background(UpdateBadgeRed)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = if (badge > 99) "99" else badge.toString(),
                      color = Color.White,
                      fontSize = 11.sp,
                      lineHeight = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  when (selectedTab) {
    AdminSubTab.MANAGE -> {
      if (allApps.isEmpty()) {
        item {
          LiquidGlassCard(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = maxCardWidth),
          ) {
            Text(
              text = "Chưa có ứng dụng nào trong hệ thống.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(allApps, key = { "admin_${it.id}" }) { app ->
          val richMotion = LocalRichMotionEnabled.current
          LiquidGlassCard(
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = maxCardWidth)
                .let { mod ->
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
                  } else {
                    mod
                  }
                },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AppIconImage(
                iconUrl = app.icon,
                contentDescription = app.name,
                size = 48.dp,
                cornerRadius = 12.dp,
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleSmall,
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
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  AppStatusBadge(status = app.status)
                  Text(
                    text = "v${app.versionName} (${app.versionCode})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
              }
              IconButton(
                onClick = { onEditApp(app) },
                modifier = Modifier.testTag("admin_edit_${app.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Sửa ${app.name}",
                  tint = palette.accentBlue,
                )
              }
              IconButton(
                onClick = { onDeleteApp(app) },
                modifier = Modifier.testTag("admin_delete_${app.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Xóa ${app.name}",
                  tint = UpdateBadgeRed,
                )
              }
            }
          }
        }
      }
    }

    AdminSubTab.PENDING -> {
      if (pendingApps.isEmpty()) {
        item {
          LiquidGlassCard(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = maxCardWidth),
          ) {
            Text(
              text = "Không có ứng dụng nào đang chờ duyệt.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(pendingApps, key = { "pending_${it.id}" }) { app ->
          val richMotion = LocalRichMotionEnabled.current
          LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = maxCardWidth)
                .let { mod ->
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
                  } else {
                    mod
                  }
                },
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(
                  iconUrl = app.icon,
                  contentDescription = app.name,
                  size = 54.dp,
                  cornerRadius = 14.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${app.ownerName} • ${app.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentBlue,
                  )
                  Text(
                    text = "${app.packageName} • v${app.versionName} • ${app.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onInspectPending(app) },
                  modifier = Modifier.testTag("inspect_pending_${app.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = "Xem chi tiết ${app.name}",
                    tint = palette.accentBlue,
                  )
                }
              }
              if (app.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                  text = app.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { onInspectPending(app) },
                  shape = CircleShape,
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Text("Xem đầy đủ")
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                  onClick = { onRejectPending(app) },
                  shape = CircleShape,
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = UpdateBadgeRed),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("reject_app_${app.id}"),
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Từ chối")
                }
                Button(
                  onClick = { onApprovePending(app) },
                  shape = CircleShape,
                  colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("approve_app_${app.id}"),
                ) {
                  Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Duyệt", color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }

    AdminSubTab.REQUESTS -> {
      if (devRequests.isEmpty()) {
        item {
          LiquidGlassCard(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = maxCardWidth),
          ) {
            Text(
              text = "Chưa có yêu cầu làm nhà phát triển nào.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(devRequests, key = { "req_${it.id}" }) { req ->
          val isProcessed = req.status != "pending"
          val richMotion = LocalRichMotionEnabled.current
          LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = maxCardWidth)
                .let { mod ->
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
                  } else {
                    mod
                  }
                },
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = req.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = req.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentBlue,
                  )
                }
                Box(
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(
                        if (isProcessed) SuccessGreen.copy(alpha = 0.14f)
                        else Color(0xFFFF9500).copy(alpha = 0.14f)
                      )
                      .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = if (isProcessed) "Đã xử lý" else "Chờ xử lý",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isProcessed) SuccessGreen else Color(0xFFFF9500),
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Ứng dụng dự định đăng: ${req.appDescription}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Liên hệ: ${req.contactLink} • ${formatTimestampVi(req.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!isProcessed) {
                Spacer(Modifier.height(10.dp))
                Button(
                  onClick = { onCreateDevAccount(req) },
                  shape = CircleShape,
                  modifier =
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_dev_btn_${req.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Tạo tài khoản", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}
