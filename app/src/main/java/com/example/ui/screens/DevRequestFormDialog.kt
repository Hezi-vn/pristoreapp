package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.ApplyLiquidDialogBlur
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette

@Composable
fun DevRequestFormDialog(
  defaultEmail: String = "",
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (name: String, email: String, appDescription: String, contactLink: String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
  var appDescription by remember { mutableStateOf("") }
  var contactLink by remember { mutableStateOf("") }
  var formError by remember { mutableStateOf<String?>(null) }

  val palette = LocalLiquidGlassPalette.current

  Dialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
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
          Modifier.widthIn(max = 580.dp)
            .fillMaxWidth()
            .heightIn(max = (maxHeight * 0.94f).coerceAtMost(680.dp))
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
        Text(
          text = "Trở thành nhà phát triển",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Gửi thông tin để quản trị viên xem xét và cấp tài khoản đăng ứng dụng.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tên cá nhân / nhóm *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dev_req_name"),
          )
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email liên hệ *") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth().testTag("dev_req_email"),
          )
          OutlinedTextField(
            value = appDescription,
            onValueChange = { appDescription = it },
            label = { Text("Mô tả ứng dụng dự định đăng *") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("dev_req_desc"),
          )
          OutlinedTextField(
            value = contactLink,
            onValueChange = { contactLink = it },
            label = { Text("Link liên hệ (Zalo / Facebook) *") },
            placeholder = { Text("https://zalo.me/... hoặc https://fb.com/...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dev_req_contact"),
          )
        }

        if (formError != null) {
          Spacer(Modifier.height(8.dp))
          Text(
            text = formError!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        Spacer(Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(
            onClick = onDismiss,
            enabled = !isSubmitting,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Hủy")
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              when {
                name.isBlank() -> formError = "Vui lòng nhập tên cá nhân hoặc nhóm."
                !email.contains("@") || email.isBlank() -> formError = "Vui lòng nhập email hợp lệ."
                appDescription.isBlank() -> formError = "Vui lòng mô tả ứng dụng bạn định đăng."
                contactLink.isBlank() -> formError = "Vui lòng nhập link Zalo hoặc Facebook liên hệ."
                else -> {
                  formError = null
                  onSubmit(name.trim(), email.trim(), appDescription.trim(), contactLink.trim())
                }
              }
            },
            enabled = !isSubmitting,
            shape = CircleShape,
            modifier = Modifier.heightIn(min = 48.dp).testTag("dev_req_submit"),
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Text("Gửi yêu cầu")
            }
          }
        }
      }
      }
    }
  }
}
