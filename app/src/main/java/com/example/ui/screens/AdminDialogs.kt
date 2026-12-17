package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CreatedDeveloperCredentials
import com.example.data.model.DevRequest
import com.example.data.model.StoreApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.AppStatusBadge
import com.example.ui.components.ApplyLiquidDialogBlur
import com.example.ui.components.formatTimestampVi
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.UpdateBadgeRed

@Composable
fun CreateDevAccountDialog(
  request: DevRequest,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onCreate: (email: String, password: String, onDone: (Boolean, String?) -> Unit) -> Unit,
) {
  var email by remember(request) { mutableStateOf(request.email) }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val palette = LocalLiquidGlassPalette.current
  AlertDialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    containerColor = palette.glassFillElevated,
    title = {
      ApplyLiquidDialogBlur()
      Text(
        text = "Tạo tài khoản nhà phát triển",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Người đăng ký: ${request.name}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "Tài khoản sẽ được tạo bằng phiên phụ để bạn không bị đăng xuất khỏi Admin.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email đăng nhập *") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          modifier = Modifier.fillMaxWidth().testTag("create_dev_email"),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("Mật khẩu khởi tạo (tối thiểu 6 ký tự) *") },
          singleLine = true,
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = "Hiện hoặc ẩn mật khẩu",
              )
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("create_dev_password"),
        )
        if (errorMsg != null) {
          Text(
            text = errorMsg!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            !email.contains("@") || email.isBlank() -> errorMsg = "Email không hợp lệ."
            password.length < 6 -> errorMsg = "Mật khẩu phải có ít nhất 6 ký tự."
            else -> {
              errorMsg = null
              onCreate(email.trim(), password) { ok, err ->
                if (!ok) errorMsg = err
              }
            }
          }
        },
        enabled = !isSaving,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 48.dp).testTag("create_dev_submit"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text("Tạo tài khoản")
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSaving,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Hủy")
      }
    },
  )
}

@Composable
fun CreatedCredentialsDialog(
  credentials: CreatedDeveloperCredentials,
  onCopied: () -> Unit,
  onDismiss: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val palette = LocalLiquidGlassPalette.current
  val shareText =
    "Tài khoản nhà phát triển PriStore:\nTên: ${credentials.name}\nEmail: ${credentials.email}\nMật khẩu: ${credentials.password}"

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.glassFillElevated,
    title = {
      ApplyLiquidDialogBlur()
      Text(
        text = "Đã tạo tài khoản thành công",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Hãy sao chép thông tin đăng nhập bên dưới để gửi cho ${credentials.name}:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(palette.pillTrack)
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Email: ${credentials.email}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Mật khẩu: ${credentials.password}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "UID: ${credentials.uid}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          clipboard.setText(AnnotatedString(shareText))
          onCopied()
        },
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 48.dp).testTag("copy_dev_credentials_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.ContentCopy,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Sao chép thông tin")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Đóng")
      }
    },
  )
}

@Composable
fun RejectAppDialog(
  app: StoreApp,
  onDismiss: () -> Unit,
  onConfirmReject: (String) -> Unit,
) {
  var reason by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  val palette = LocalLiquidGlassPalette.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.glassFillElevated,
    title = {
      ApplyLiquidDialogBlur()
      Text(
        text = "Từ chối ứng dụng",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Nhập lý do từ chối \"${app.name}\" để nhà phát triển biết cần chỉnh sửa gì:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("Lý do từ chối *") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("reject_reason_input"),
        )
        if (error != null) {
          Text(
            text = error!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (reason.isBlank()) {
            error = "Vui lòng nhập lý do từ chối."
          } else {
            onConfirmReject(reason.trim())
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = UpdateBadgeRed),
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_reject_button"),
      ) {
        Text("Từ chối")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Hủy")
      }
    },
  )
}

@Composable
fun PendingAppInspectDialog(
  app: StoreApp,
  loadSecureUrl: suspend (String) -> String,
  onDismiss: () -> Unit,
  onApprove: () -> Unit,
  onRequestReject: () -> Unit,
) {
  var apkUrl by remember(app.id) { mutableStateOf<String?>(null) }

  LaunchedEffect(app.id) {
    apkUrl = loadSecureUrl(app.id)
  }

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
          Modifier.widthIn(max = 660.dp)
            .fillMaxWidth()
            .heightIn(max = (maxHeight * 0.94f).coerceAtMost(700.dp))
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
          AppIconImage(
            iconUrl = app.icon,
            contentDescription = app.name,
            size = 56.dp,
            cornerRadius = 14.dp,
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = app.name,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${app.ownerName} • ${app.category}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          AppStatusBadge(status = app.status)
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          InspectLine("Package Name", app.packageName)
          InspectLine("Phiên bản", "v${app.versionName} (Code: ${app.versionCode})")
          InspectLine("Dung lượng", app.size)
          InspectLine("Ngày gửi", formatTimestampVi(app.ngayCapNhat))
          InspectLine("Owner UID", app.ownerUid)
          InspectLine(
            "Link tải APK",
            when (apkUrl) {
              null -> "Đang tải từ apps/${app.id}/secure/download…"
              "" -> "(Không tìm thấy link)"
              else -> apkUrl!!
            },
          )
          InspectLine("Ghi chú cập nhật", app.ghiChuCapNhat.ifBlank { "(Không có)" })
          InspectLine("Mô tả", app.description.ifBlank { "(Không có)" })
          if (app.screenshots.isNotEmpty()) {
            InspectLine("Ảnh màn hình (${app.screenshots.size})", app.screenshots.joinToString("\n"))
          }
        }

        Spacer(Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Đóng")
          }
          Spacer(Modifier.weight(1f))
          OutlinedButton(
            onClick = onRequestReject,
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UpdateBadgeRed),
            modifier = Modifier.heightIn(min = 48.dp).testTag("inspect_reject_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Từ chối")
          }
          Button(
            onClick = onApprove,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
            modifier = Modifier.heightIn(min = 48.dp).testTag("inspect_approve_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Duyệt", color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      }
      }
    }
  }
}

@Composable
private fun InspectLine(label: String, value: String) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
