package com.example.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.StoreApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.GlassSwitch

@Composable
fun AdminAppFormDialog(
  initialApp: StoreApp?,
  initialApkUrl: String = "",
  defaultOwnerName: String = "",
  allowInternalToggle: Boolean = true,
  isLoadingUrl: Boolean = false,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (StoreApp, apkUrl: String) -> Unit,
) {
  val isEdit = initialApp != null
  var name by remember(initialApp) { mutableStateOf(initialApp?.name ?: "") }
  var ownerName by remember(initialApp, defaultOwnerName) {
    mutableStateOf(initialApp?.ownerName?.ifBlank { defaultOwnerName } ?: defaultOwnerName)
  }
  var packageName by remember(initialApp) { mutableStateOf(initialApp?.packageName ?: "") }
  var versionCodeText by remember(initialApp) {
    mutableStateOf(initialApp?.versionCode?.toString() ?: "1")
  }
  var versionName by remember(initialApp) { mutableStateOf(initialApp?.versionName ?: "1.0.0") }
  var sizeText by remember(initialApp) { mutableStateOf(initialApp?.size ?: "") }
  var category by remember(initialApp) { mutableStateOf(initialApp?.category ?: "Tiện ích") }
  var icon by remember(initialApp) { mutableStateOf(initialApp?.icon ?: "") }
  var screenshotsText by remember(initialApp) {
    mutableStateOf(initialApp?.screenshots?.joinToString("\n") ?: "")
  }
  var apkUrl by remember(initialApp) { mutableStateOf(initialApkUrl) }
  var ghiChuCapNhat by remember(initialApp) {
    mutableStateOf(initialApp?.ghiChuCapNhat ?: "Phiên bản phát hành đầu tiên.")
  }
  var description by remember(initialApp) { mutableStateOf(initialApp?.description ?: "") }
  var noiBat by remember(initialApp) { mutableStateOf(initialApp?.noiBat ?: false) }
  var internal by remember(initialApp) { mutableStateOf(initialApp?.internal ?: false) }
  var formError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(initialApkUrl) {
    if (apkUrl.isBlank() && initialApkUrl.isNotBlank()) {
      apkUrl = initialApkUrl
    }
  }

  Dialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        modifier =
          Modifier.widthIn(max = 660.dp)
            .fillMaxWidth()
            .heightIn(max = (maxHeight * 0.94f).coerceAtMost(720.dp)),
      ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = if (isEdit) "Chỉnh sửa ứng dụng" else "Thêm ứng dụng mới",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconImage(
              iconUrl = icon.trim(),
              contentDescription = "Xem trước icon",
              size = 56.dp,
              cornerRadius = 14.dp,
            )
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
              value = icon,
              onValueChange = { icon = it },
              label = { Text("Link ảnh Icon (Cloudinary / Storage)") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("form_icon_url"),
            )
          }

          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Tên ứng dụng *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("form_app_name"),
          )

          OutlinedTextField(
            value = ownerName,
            onValueChange = { ownerName = it },
            label = { Text("Nhà phát triển *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("form_developer"),
          )

          OutlinedTextField(
            value = packageName,
            onValueChange = { packageName = it },
            label = { Text("Package Name * (vd: com.abc.game)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("form_package_name"),
          )

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = versionCodeText,
              onValueChange = { input ->
                versionCodeText = input.filter { it.isDigit() }
              },
              label = { Text("Version Code *") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f).testTag("form_version_code"),
            )
            OutlinedTextField(
              value = versionName,
              onValueChange = { versionName = it },
              label = { Text("Version Name *") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("form_version_name"),
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = sizeText,
              onValueChange = { sizeText = it },
              label = { Text("Dung lượng * (vd: 25 MB)") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("form_size"),
            )
            OutlinedTextField(
              value = category,
              onValueChange = { category = it },
              label = { Text("Danh mục *") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("form_category"),
            )
          }

          OutlinedTextField(
            value = apkUrl,
            onValueChange = { apkUrl = it },
            label = {
              Text(
                if (isLoadingUrl) "Đang tải link APK bảo mật…"
                else "Link tải APK trực tiếp * (https://...)"
              )
            },
            singleLine = true,
            trailingIcon =
              if (isLoadingUrl) {
                { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp) }
              } else null,
            modifier = Modifier.fillMaxWidth().testTag("form_apk_url"),
          )

          OutlinedTextField(
            value = ghiChuCapNhat,
            onValueChange = { ghiChuCapNhat = it },
            label = { Text("Ghi chú cập nhật (Có gì mới) *") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("form_whats_new"),
          )

          OutlinedTextField(
            value = screenshotsText,
            onValueChange = { screenshotsText = it },
            label = { Text("Link ảnh màn hình (mỗi dòng 1 URL)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("form_screenshots"),
          )

          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Mô tả chi tiết") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("form_description"),
          )

          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Nổi bật trên tab Hôm nay",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Hiển thị dạng thẻ lớn ở trang chủ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            GlassSwitch(
              checked = noiBat,
              onCheckedChange = { noiBat = it },
              testTag = "form_featured_switch",
            )
          }

          if (allowInternalToggle) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Nội bộ",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "Chỉ quản trị viên mới có thể tải về và cài đặt",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              GlassSwitch(
                checked = internal,
                onCheckedChange = { internal = it },
                testTag = "form_internal_switch",
              )
            }
          }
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
            enabled = !isSaving,
          ) {
            Text("Hủy")
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              val vCode = versionCodeText.toLongOrNull()
              val cleanPkg = packageName.trim()
              val cleanApk = apkUrl.trim()
              when {
                name.isBlank() -> formError = "Vui lòng nhập tên ứng dụng."
                ownerName.isBlank() -> formError = "Vui lòng nhập tên nhà phát triển."
                cleanPkg.length < 3 || !cleanPkg.contains(".") ->
                  formError = "Package Name phải đúng định dạng (ví dụ: com.abc.app)."
                vCode == null || vCode < 1L ->
                  formError = "Version Code phải là số nguyên lớn hơn 0."
                versionName.isBlank() -> formError = "Vui lòng nhập Version Name."
                sizeText.isBlank() -> formError = "Vui lòng nhập dung lượng APK."
                category.isBlank() -> formError = "Vui lòng nhập danh mục."
                !cleanApk.startsWith("http://") && !cleanApk.startsWith("https://") ->
                  formError = "Link tải APK phải bắt đầu bằng http:// hoặc https://."
                ghiChuCapNhat.isBlank() ->
                  formError = "Vui lòng nhập ghi chú cập nhật (Có gì mới)."
                else -> {
                  formError = null
                  val screenshotList =
                    screenshotsText
                      .lines()
                      .map { it.trim() }
                      .filter { it.startsWith("http://") || it.startsWith("https://") }
                      .take(12)
                  onSave(
                    (initialApp ?: StoreApp()).copy(
                      name = name.trim(),
                      ownerName = ownerName.trim(),
                      packageName = cleanPkg,
                      versionCode = vCode,
                      versionName = versionName.trim(),
                      size = sizeText.trim(),
                      category = category.trim(),
                      icon = icon.trim(),
                      screenshots = screenshotList,
                      ghiChuCapNhat = ghiChuCapNhat.trim(),
                      description = description.trim(),
                      noiBat = noiBat,
                      internal = if (allowInternalToggle) internal else false,
                    ),
                    cleanApk,
                  )
                }
              }
            },
            enabled = !isSaving && !isLoadingUrl,
            shape = CircleShape,
            modifier = Modifier.testTag("form_save_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Text(
                when {
                  isEdit -> "Lưu thay đổi"
                  allowInternalToggle -> "Đăng ứng dụng"
                  else -> "Gửi duyệt"
                }
              )
            }
          }
        }
      }
      }
    }
  }
}
