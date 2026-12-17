package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.border
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlassPalette

@Composable
fun UpdateGuideDialog(
  onDismiss: () -> Unit,
  focusPublisherSection: Boolean = true,
) {
  val palette = LocalLiquidGlassPalette.current

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    ApplyLiquidDialogBlur()
    val dialogShape = RoundedCornerShape(28.dp)
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.widthIn(max = 620.dp)
            .fillMaxWidth()
            .heightIn(max = (maxHeight * 0.92f).coerceAtMost(720.dp))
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
            )
            .testTag("update_guide_dialog"),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(palette.accentBlue.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.HelpOutline,
                contentDescription = null,
                tint = palette.accentBlue,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Hướng dẫn cập nhật app",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Quy trình phát hành bản mới & cài đặt trên PriStore",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("close_update_guide_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Đóng hướng dẫn",
              )
            }
          }

          Spacer(Modifier.height(12.dp))
          HorizontalDivider()
          Spacer(Modifier.height(12.dp))

          Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (focusPublisherSection) {
              PublisherGuideCard(palette = palette)
              UserUpdateGuideCard(palette = palette)
            } else {
              UserUpdateGuideCard(palette = palette)
              PublisherGuideCard(palette = palette)
            }
          }

          Spacer(Modifier.height(16.dp))
          Button(
            onClick = onDismiss,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("update_guide_done_button"),
          ) {
            Text("Đã hiểu", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun PublisherGuideCard(palette: LiquidGlassPalette) {
  GuideSectionBox(
    icon = Icons.Rounded.UploadFile,
    title = "Dành cho Admin / Nhà phát triển (Đăng bản mới)",
    palette = palette,
  ) {
    GuideStepRow(
      step = "1",
      title = "Mở mục Sửa ứng dụng",
      body = "Vào tab Tài khoản → Quản lý app (hoặc Ứng dụng của tôi), bấm biểu tượng cây bút (Sửa) ở app muốn cập nhật.",
      palette = palette,
    )
    GuideStepRow(
      step = "2",
      title = "Tăng Version Code lớn hơn bản cũ",
      body = "Ví dụ bản cũ là Version Code 1 → đổi thành 2. PriStore dựa vào số này để báo có bản cập nhật cho người dùng.",
      palette = palette,
    )
    GuideStepRow(
      step = "3",
      title = "Cập nhật thông tin & link APK mới",
      body = "Sửa Version Name (VD: 1.0.1), Dung lượng, Ghi chú cập nhật (Có gì mới) và dán link tải tệp .apk mới (Google Drive hoặc link trực tiếp).",
      palette = palette,
    )
    GuideStepRow(
      step = "4",
      title = "Lưu ý quan trọng về APK",
      body = "File APK mới bắt buộc phải giữ nguyên Package Name và ký bằng cùng một keystore với bản cũ để cài đè không bị lỗi xung đột.",
      palette = palette,
    )
    GuideStepRow(
      step = "5",
      title = "Lưu & Phát hành",
      body = "Bấm Lưu thay đổi. Tài khoản Admin sẽ cập nhật lên cửa hàng ngay; tài khoản Developer sẽ chuyển về Chờ duyệt để Admin phê duyệt.",
      palette = palette,
    )
  }
}

@Composable
private fun UserUpdateGuideCard(palette: LiquidGlassPalette) {
  GuideSectionBox(
    icon = Icons.Rounded.SystemUpdate,
    title = "Dành cho người dùng (Cài bản cập nhật)",
    palette = palette,
  ) {
    GuideStepRow(
      step = "1",
      title = "Kiểm tra bản mới ở tab Cập nhật",
      body = "Khi app trên máy có Version Code nhỏ hơn trên PriStore, tab Cập nhật sẽ hiện chấm đỏ kèm nút Cập nhật hoặc Cập nhật tất cả.",
      palette = palette,
    )
    GuideStepRow(
      step = "2",
      title = "Xác nhận cài đặt trên Android",
      body = "Nếu ứng dụng được cài qua PriStore trên Android 12+, bản cập nhật có thể tự cài nhanh gọn hơn. Một số máy hoặc Android 11 trở xuống vẫn hiện hộp thoại xác nhận hệ thống.",
      palette = palette,
    )
    GuideStepRow(
      step = "3",
      title = "Xử lý khi gặp lỗi xung đột bản cũ",
      body = "Nếu bản cũ trước đây cài từ nguồn khác chữ ký số, hãy mở trang chi tiết app trên PriStore → bấm Gỡ cài đặt rồi tải lại bản mới.",
      palette = palette,
    )
  }
}

@Composable
private fun GuideSectionBox(
  icon: ImageVector,
  title: String,
  palette: LiquidGlassPalette,
  content: @Composable () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(palette.pillTrack.copy(alpha = 0.7f))
        .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = palette.accentBlue,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    content()
  }
}

@Composable
private fun GuideStepRow(
  step: String,
  title: String,
  body: String,
  palette: LiquidGlassPalette,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier.size(22.dp).clip(CircleShape).background(palette.accentBlue),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = step,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
