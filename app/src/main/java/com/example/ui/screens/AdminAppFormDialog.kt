package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.config.CloudinaryConfig
import com.example.data.model.AppCategories
import com.example.data.model.ScreenshotOrientations
import com.example.data.model.StoreApp
import com.example.data.remote.CloudinaryUploader
import com.example.data.remote.ValidatedImageInfo
import com.example.ui.components.AppIconImage
import com.example.ui.components.ApplyLiquidDialogBlur
import com.example.ui.components.GlassSwitch
import com.example.ui.components.UpdateGuideDialog
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.UpdateBadgeRed
import com.example.util.ShareAndVideoUtils
import java.io.File
import java.util.UUID
import kotlinx.coroutines.launch
import okhttp3.Call

private data class ScreenshotUploadTask(
  val id: String = UUID.randomUUID().toString(),
  val info: ValidatedImageInfo,
  val progress: Float = 0f,
  val uploading: Boolean = true,
  val error: String? = null,
  val call: Call? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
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
  val context = LocalContext.current
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()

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
  var category by remember(initialApp) {
    mutableStateOf(AppCategories.normalizeOrDefault(initialApp?.category ?: ""))
  }
  var categoryExpanded by remember { mutableStateOf(false) }

  // Icon upload & editor states
  var icon by remember(initialApp) { mutableStateOf(initialApp?.icon ?: "") }
  var editingIconUri by remember { mutableStateOf<Uri?>(null) }
  var editingIconWarning by remember { mutableStateOf<String?>(null) }
  var iconSmallWarning by remember { mutableStateOf<String?>(null) }
  var pendingIconFile by remember { mutableStateOf<File?>(null) }
  var iconUploading by remember { mutableStateOf(false) }
  var iconUploadProgress by remember { mutableFloatStateOf(0f) }
  var iconUploadError by remember { mutableStateOf<String?>(null) }
  var iconUploadCall by remember { mutableStateOf<Call?>(null) }

  // Screenshots upload & reorder states (max 8)
  val screenshotUrls = remember(initialApp) {
    mutableStateListOf<String>().apply {
      addAll(initialApp?.screenshots?.take(CloudinaryConfig.MAX_SCREENSHOTS) ?: emptyList())
    }
  }
  var screenshotOrientation by remember(initialApp) {
    mutableStateOf(
      ScreenshotOrientations.normalize(initialApp?.screenshotOrientation ?: ScreenshotOrientations.AUTO)
    )
  }
  var videoUrl by remember(initialApp) { mutableStateOf(initialApp?.videoUrl ?: "") }
  val screenshotTasks = remember { mutableStateListOf<ScreenshotUploadTask>() }
  var screenshotError by remember { mutableStateOf<String?>(null) }
  var screenshotSmallWarning by remember { mutableStateOf<String?>(null) }

  var apkUrl by remember(initialApp) { mutableStateOf(initialApkUrl) }
  var ghiChuCapNhat by remember(initialApp) {
    mutableStateOf(initialApp?.ghiChuCapNhat ?: "Phiên bản phát hành đầu tiên.")
  }
  var description by remember(initialApp) { mutableStateOf(initialApp?.description ?: "") }
  var noiBat by remember(initialApp) { mutableStateOf(initialApp?.noiBat ?: false) }
  var internal by remember(initialApp) { mutableStateOf(initialApp?.internal ?: false) }
  var formError by remember { mutableStateOf<String?>(null) }
  var showUpdateGuide by remember { mutableStateOf(false) }

  LaunchedEffect(initialApkUrl) {
    if (apkUrl.isBlank() && initialApkUrl.isNotBlank()) {
      apkUrl = initialApkUrl
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      iconUploadCall?.cancel()
      screenshotTasks.forEach { it.call?.cancel() }
      pendingIconFile?.let { runCatching { it.delete() } }
    }
  }

  val startIconUpload: (File) -> Unit = { file ->
    pendingIconFile = file
    iconUploading = true
    iconUploadProgress = 0f
    iconUploadError = null
    scope.launch {
      val result =
        CloudinaryUploader.uploadFileToCloudinary(
          file = file,
          fileName = "icon_${System.currentTimeMillis()}.png",
          mimeType = "image/png",
          onProgress = { progress -> iconUploadProgress = progress },
          onCallCreated = { call -> iconUploadCall = call },
        )
      iconUploadCall = null
      iconUploading = false
      result
        .onSuccess { secureUrl ->
          icon = secureUrl
          runCatching { file.delete() }
          pendingIconFile = null
          iconUploadError = null
        }
        .onFailure { err ->
          if (err is CloudinaryUploader.UploadCancelledException) {
            iconUploadError = "Đã hủy tải icon."
          } else {
            iconUploadError = err.localizedMessage ?: "Lỗi mạng khi tải icon lên Cloudinary."
          }
        }
    }
  }

  val startScreenshotUpload: (ScreenshotUploadTask) -> Unit = { task ->
    scope.launch {
      val res =
        CloudinaryUploader.uploadUriToCloudinary(
          context = context,
          info = task.info,
          onProgress = { p ->
            val idx = screenshotTasks.indexOfFirst { it.id == task.id }
            if (idx >= 0) {
              screenshotTasks[idx] = screenshotTasks[idx].copy(progress = p)
            }
          },
          onCallCreated = { call ->
            val idx = screenshotTasks.indexOfFirst { it.id == task.id }
            if (idx >= 0) {
              screenshotTasks[idx] = screenshotTasks[idx].copy(call = call)
            }
          },
        )

      val idx = screenshotTasks.indexOfFirst { it.id == task.id }
      res
        .onSuccess { url ->
          if (idx >= 0) screenshotTasks.removeAt(idx)
          if (screenshotUrls.size < CloudinaryConfig.MAX_SCREENSHOTS) {
            screenshotUrls.add(url)
          }
        }
        .onFailure { err ->
          if (idx >= 0) {
            if (err is CloudinaryUploader.UploadCancelledException) {
              screenshotTasks.removeAt(idx)
            } else {
              screenshotTasks[idx] =
                screenshotTasks[idx].copy(
                  uploading = false,
                  call = null,
                  error = err.localizedMessage ?: "Lỗi tải ảnh lên Cloudinary.",
                )
            }
          }
        }
    }
  }

  val iconPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri == null) return@rememberLauncherForActivityResult
      scope.launch {
        iconUploadError = null
        CloudinaryUploader.validateImageUri(context, uri)
          .onSuccess { validated ->
            editingIconWarning = validated.smallWarning
            iconSmallWarning = validated.smallWarning
            editingIconUri = validated.uri
          }
          .onFailure { err ->
            iconUploadError = err.localizedMessage ?: "Ảnh icon không hợp lệ."
          }
      }
    }

  val screenshotsPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      if (uris.isEmpty()) return@rememberLauncherForActivityResult
      scope.launch {
        screenshotError = null
        val remaining =
          (CloudinaryConfig.MAX_SCREENSHOTS - screenshotUrls.size - screenshotTasks.size)
            .coerceAtLeast(0)
        if (remaining == 0) {
          screenshotError = "Đã đạt tối đa ${CloudinaryConfig.MAX_SCREENSHOTS} ảnh màn hình."
          return@launch
        }
        if (uris.size > remaining) {
          screenshotError = "Chỉ lấy thêm $remaining ảnh để đủ tối đa ${CloudinaryConfig.MAX_SCREENSHOTS} ảnh."
        }
        uris.take(remaining).forEach { uri ->
          CloudinaryUploader.validateImageUri(context, uri)
            .onSuccess { validated ->
              if (validated.smallWarning != null) {
                screenshotSmallWarning = validated.smallWarning
              }
              val task = ScreenshotUploadTask(info = validated)
              screenshotTasks.add(task)
              startScreenshotUpload(task)
            }
            .onFailure { err ->
              screenshotError = err.localizedMessage ?: "Có ảnh không hợp lệ (chỉ jpg/png/webp <= 10MB)."
            }
        }
      }
    }

  val anyImageUploading = iconUploading || screenshotTasks.any { it.uploading }

  Dialog(
    onDismissRequest = { if (!isSaving && !anyImageUploading) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    ApplyLiquidDialogBlur()
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      val shape = RoundedCornerShape(28.dp)
      Box(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .heightIn(max = (maxHeight * 0.94f).coerceAtMost(760.dp))
            .shadow(
              elevation = 18.dp,
              shape = shape,
              ambientColor = palette.shadowColor,
              spotColor = palette.shadowColor,
            )
            .clip(shape)
            .liquidGlassSurface(
              hazeState = null,
              palette = palette,
              elevated = true,
            )
            .border(
              width = 1.dp,
              brush = Brush.verticalGradient(listOf(palette.glassBorderTop, palette.glassBorderBottom)),
              shape = shape,
            ),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (isEdit) "Chỉnh sửa ứng dụng" else "Thêm ứng dụng mới",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = { showUpdateGuide = true },
              modifier = Modifier.heightIn(min = 48.dp).testTag("form_update_guide_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.HelpOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("Hướng dẫn")
            }
          }
          Spacer(Modifier.height(10.dp))

          Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // ICON SECTION (SAF -> Chỉnh icon -> Cloudinary)
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(20.dp))
                  .background(palette.pillTrack.copy(alpha = 0.55f))
                  .border(0.8.dp, palette.glassBorderTop, RoundedCornerShape(20.dp))
                  .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                AppIconImage(
                  iconUrl = icon.trim(),
                  contentDescription = "Xem trước icon",
                  size = 64.dp,
                  cornerRadius = 15.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Icon ứng dụng (1 ảnh vuông)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      if (icon.isBlank()) "JPG/PNG/WebP tối đa 10 MB"
                      else "Đã sẵn sàng đường dẫn Cloudinary",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                OutlinedButton(
                  onClick = { iconPickerLauncher.launch(arrayOf("image/*")) },
                  enabled = !iconUploading && !isSaving,
                  shape = CircleShape,
                  modifier = Modifier.heightIn(min = 48.dp).testTag("form_pick_icon_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Chọn ảnh")
                }
              }

              if (!iconSmallWarning.isNullOrBlank()) {
                Text(
                  text = iconSmallWarning!!,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFF9500),
                )
              }

              if (iconUploading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  LinearProgressIndicator(
                    progress = { iconUploadProgress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "Đang tải icon lên Cloudinary… ${(iconUploadProgress * 100).toInt()}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.accentBlue,
                    )
                    TextButton(
                      onClick = { iconUploadCall?.cancel() },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Text("Hủy", color = UpdateBadgeRed)
                    }
                  }
                }
              }

              if (iconUploadError != null) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = iconUploadError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                  )
                  if (pendingIconFile?.exists() == true) {
                    TextButton(
                      onClick = { startIconUpload(pendingIconFile!!) },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(4.dp))
                      Text("Thử lại")
                    }
                  }
                }
              }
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

            OutlinedTextField(
              value = sizeText,
              onValueChange = { sizeText = it },
              label = { Text("Dung lượng * (vd: 25 MB)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("form_size"),
            )

            val selectedCategoryItem = remember(category) { AppCategories.findByName(category) }
            ExposedDropdownMenuBox(
              expanded = categoryExpanded,
              onExpandedChange = { categoryExpanded = !categoryExpanded },
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedTextField(
                value = selectedCategoryItem.name,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text("Danh mục *") },
                leadingIcon = {
                  Box(
                    modifier =
                      Modifier.size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(selectedCategoryItem.tintColor.copy(alpha = 0.16f))
                        .border(
                          0.8.dp,
                          selectedCategoryItem.tintColor.copy(alpha = 0.35f),
                          RoundedCornerShape(9.dp),
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = selectedCategoryItem.icon,
                      contentDescription = null,
                      tint = selectedCategoryItem.tintColor,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                },
                trailingIcon = {
                  ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier =
                  Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("form_category"),
              )

              ExposedDropdownMenu(
                expanded = categoryExpanded,
                onDismissRequest = { categoryExpanded = false },
                modifier = Modifier.heightIn(max = 320.dp),
              ) {
                AppCategories.ALL.forEachIndexed { index, item ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = item.name,
                        fontWeight = if (item.name == category) FontWeight.Bold else FontWeight.Normal,
                      )
                    },
                    leadingIcon = {
                      Box(
                        modifier =
                          Modifier.size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(item.tintColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = item.icon,
                          contentDescription = null,
                          tint = item.tintColor,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    },
                    onClick = {
                      category = item.name
                      categoryExpanded = false
                    },
                    modifier = Modifier.testTag("form_category_option_$index"),
                  )
                }
              }
            }

            OutlinedTextField(
              value = apkUrl,
              onValueChange = { apkUrl = it },
              label = {
                Text(
                  if (isLoadingUrl) "Đang tải link APK bảo mật…"
                  else "Link tải APK hoặc Google Drive * (https://...)"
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

            // SCREENSHOTS SECTION (Max 8, Cloudinary SAF upload, drag-to-reorder, tap-to-delete)
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(20.dp))
                  .background(palette.pillTrack.copy(alpha = 0.55f))
                  .border(0.8.dp, palette.glassBorderTop, RoundedCornerShape(20.dp))
                  .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Ảnh màn hình (${screenshotUrls.size}/${CloudinaryConfig.MAX_SCREENSHOTS})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Hỗ trợ ảnh dọc & ngang • Nhấn giữ kéo đổi thứ tự • Bấm × để xóa",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                OutlinedButton(
                  onClick = { screenshotsPickerLauncher.launch(arrayOf("image/*")) },
                  enabled =
                    (screenshotUrls.size + screenshotTasks.size) < CloudinaryConfig.MAX_SCREENSHOTS &&
                      !isSaving,
                  shape = CircleShape,
                  modifier = Modifier.heightIn(min = 48.dp).testTag("form_pick_screenshots_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Chọn ảnh")
                }
              }

              // Screenshot orientation segmented selector
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(CircleShape)
                    .background(palette.glassFill)
                    .border(0.8.dp, palette.glassBorderBottom, CircleShape)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                val options =
                  listOf(
                    ScreenshotOrientations.AUTO to "Tự động",
                    ScreenshotOrientations.PORTRAIT to "Ảnh dọc",
                    ScreenshotOrientations.LANDSCAPE to "Ảnh ngang",
                  )
                options.forEach { (mode, label) ->
                  val selected = screenshotOrientation == mode
                  val bgColor by
                    animateColorAsState(
                      targetValue = if (selected) palette.accentBlue else Color.Transparent,
                      animationSpec = spring(stiffness = Spring.StiffnessMedium),
                      label = "orientBg_$mode",
                    )
                  val textColor by
                    animateColorAsState(
                      targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                      animationSpec = spring(stiffness = Spring.StiffnessMedium),
                      label = "orientText_$mode",
                    )
                  Box(
                    modifier =
                      Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable { screenshotOrientation = mode }
                        .testTag("form_orientation_$mode"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = textColor,
                      maxLines = 1,
                    )
                  }
                }
              }

              if (!screenshotSmallWarning.isNullOrBlank()) {
                Text(
                  text = screenshotSmallWarning!!,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFF9500),
                )
              }

              if (screenshotError != null) {
                Text(
                  text = screenshotError!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }

              screenshotTasks.forEach { task ->
                Column(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .background(palette.glassFill)
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = task.info.fileName,
                      style = MaterialTheme.typography.labelMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (task.uploading) {
                      TextButton(
                        onClick = { task.call?.cancel() },
                        modifier = Modifier.heightIn(min = 48.dp),
                      ) {
                        Text("Hủy", color = UpdateBadgeRed)
                      }
                    } else if (task.error != null) {
                      TextButton(
                        onClick = {
                          val idx = screenshotTasks.indexOfFirst { it.id == task.id }
                          if (idx >= 0) {
                            val retried = task.copy(uploading = true, progress = 0f, error = null)
                            screenshotTasks[idx] = retried
                            startScreenshotUpload(retried)
                          }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                      ) {
                        Text("Thử lại")
                      }
                      IconButton(
                        onClick = { screenshotTasks.removeAll { it.id == task.id } },
                      ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Xóa tác vụ")
                      }
                    }
                  }
                  if (task.uploading) {
                    LinearProgressIndicator(
                      progress = { task.progress },
                      modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    )
                  } else if (task.error != null) {
                    Text(
                      text = task.error,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }

              if (screenshotUrls.isNotEmpty()) {
                ReorderableScreenshotStrip(
                  urls = screenshotUrls,
                  orientationMode = screenshotOrientation,
                  onSwap = { from, to ->
                    if (from in screenshotUrls.indices && to in screenshotUrls.indices && from != to) {
                      val item = screenshotUrls.removeAt(from)
                      screenshotUrls.add(to, item)
                    }
                  },
                  onRemove = { index ->
                    if (index in screenshotUrls.indices) {
                      screenshotUrls.removeAt(index)
                    }
                  },
                )
              }
            }

            // VIDEO TRAILER SECTION (optional, like Google Play)
            val ytPreviewId = remember(videoUrl) { ShareAndVideoUtils.extractYouTubeVideoId(videoUrl) }
            val isDirectVideo = remember(videoUrl) { ShareAndVideoUtils.isDirectVideoUrl(videoUrl) }
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .animateContentSize(
                    spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                  )
                  .clip(RoundedCornerShape(20.dp))
                  .background(palette.pillTrack.copy(alpha = 0.45f))
                  .border(0.8.dp, palette.glassBorderTop, RoundedCornerShape(20.dp))
                  .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Videocam,
                  contentDescription = null,
                  tint = palette.accentBlue,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Video giới thiệu (tùy chọn)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                label = { Text("Link YouTube hoặc MP4 trực tiếp") },
                placeholder = { Text("https://youtu.be/... hoặc https://.../video.mp4") },
                singleLine = true,
                trailingIcon =
                  if (videoUrl.isNotEmpty()) {
                    {
                      IconButton(onClick = { videoUrl = "" }) {
                        Icon(
                          imageVector = Icons.Rounded.Close,
                          contentDescription = "Xóa link video",
                        )
                      }
                    }
                  } else null,
                modifier = Modifier.fillMaxWidth().testTag("form_video_url"),
              )
              if (videoUrl.isNotBlank()) {
                when {
                  ytPreviewId != null -> {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      AsyncImage(
                        model = ShareAndVideoUtils.youTubeThumbnailUrl(ytPreviewId),
                        contentDescription = "Ảnh thu nhỏ video YouTube",
                        contentScale = ContentScale.Crop,
                        modifier =
                          Modifier.width(96.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, palette.glassBorderTop, RoundedCornerShape(10.dp)),
                      )
                      Text(
                        text = "Đã nhận diện video YouTube hợp lệ",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentBlue,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                  isDirectVideo -> {
                    Text(
                      text = "Đã nhận diện video trực tiếp (phát ngay trong PriStore)",
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.accentBlue,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  !ShareAndVideoUtils.isValidVideoUrl(videoUrl) -> {
                    Text(
                      text = "Link video phải bắt đầu bằng http:// hoặc https://",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                  else -> {
                    Text(
                      text = "Video sẽ mở bằng trình duyệt hoặc ứng dụng ngoài khi bấm phát",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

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
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = onDismiss,
              enabled = !isSaving && !anyImageUploading,
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text("Hủy")
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = {
                val vCode = versionCodeText.toLongOrNull()
                val cleanPkg = packageName.trim()
                val cleanApk = apkUrl.trim()
                val cleanVideo = videoUrl.trim()
                when {
                  anyImageUploading ->
                    formError = "Vui lòng đợi quá trình tải ảnh lên Cloudinary hoàn tất."
                  name.isBlank() -> formError = "Vui lòng nhập tên ứng dụng."
                  ownerName.isBlank() -> formError = "Vui lòng nhập tên nhà phát triển."
                  cleanPkg.length < 3 || !cleanPkg.contains(".") ->
                    formError = "Package Name phải đúng định dạng (ví dụ: com.abc.app)."
                  vCode == null || vCode < 1L ->
                    formError = "Version Code phải là số nguyên lớn hơn 0."
                  versionName.isBlank() -> formError = "Vui lòng nhập Version Name."
                  sizeText.isBlank() -> formError = "Vui lòng nhập dung lượng APK."
                  category !in AppCategories.NAMES ->
                    formError = "Vui lòng chọn danh mục trong danh sách."
                  !cleanApk.startsWith("http://") && !cleanApk.startsWith("https://") ->
                    formError = "Link tải APK phải bắt đầu bằng http:// hoặc https://."
                  cleanVideo.isNotEmpty() && !ShareAndVideoUtils.isValidVideoUrl(cleanVideo) ->
                    formError = "Link video giới thiệu phải bắt đầu bằng http:// hoặc https://."
                  ghiChuCapNhat.isBlank() ->
                    formError = "Vui lòng nhập ghi chú cập nhật (Có gì mới)."
                  else -> {
                    formError = null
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
                        screenshots = screenshotUrls.take(CloudinaryConfig.MAX_SCREENSHOTS),
                        screenshotOrientation = screenshotOrientation,
                        videoUrl = cleanVideo,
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
              enabled = !isSaving && !isLoadingUrl && !anyImageUploading,
              shape = CircleShape,
              modifier = Modifier.heightIn(min = 48.dp).testTag("form_save_button"),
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

  if (editingIconUri != null) {
    IconEditorDialog(
      sourceUri = editingIconUri!!,
      smallWarning = editingIconWarning,
      onDismiss = { editingIconUri = null },
      onConfirmExportedFile = { pngFile ->
        editingIconUri = null
        startIconUpload(pngFile)
      },
    )
  }

  if (showUpdateGuide) {
    UpdateGuideDialog(
      onDismiss = { showUpdateGuide = false },
      focusPublisherSection = true,
    )
  }
}

@Composable
private fun ReorderableScreenshotStrip(
  urls: List<String>,
  orientationMode: String,
  onSwap: (from: Int, to: Int) -> Unit,
  onRemove: (index: Int) -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  val density = LocalDensity.current
  val isForcedLandscape = orientationMode == ScreenshotOrientations.LANDSCAPE
  val isForcedPortrait = orientationMode == ScreenshotOrientations.PORTRAIT
  val baseHeight = if (isForcedLandscape) 94.dp else 132.dp
  val defaultCardWidth = if (isForcedLandscape) 156.dp else 88.dp
  val spacing = 10.dp
  val stepPx = with(density) { (defaultCardWidth + spacing).toPx() }

  var draggingIndex by remember { mutableIntStateOf(-1) }
  var dragOffsetX by remember { mutableFloatStateOf(0f) }

  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(spacing),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    urls.forEachIndexed { index, url ->
      val isDragging = draggingIndex == index
      var detectedLandscape by remember(url) { mutableStateOf<Boolean?>(null) }
      val showWide =
        when {
          isForcedLandscape -> true
          isForcedPortrait -> false
          else -> detectedLandscape ?: false
        }
      val targetWidth = if (showWide) 156.dp else 88.dp
      val targetHeight = if (showWide && !isForcedLandscape) 94.dp else baseHeight
      val animatedWidth by
        animateDpAsState(
          targetValue = targetWidth,
          animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
          label = "stripWidth_$index",
        )
      val animatedHeight by
        animateDpAsState(
          targetValue = targetHeight,
          animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
          label = "stripHeight_$index",
        )

      Box(
        modifier =
          Modifier.zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
              translationX = if (isDragging) dragOffsetX else 0f
              scaleX = if (isDragging) 1.05f else 1f
              scaleY = if (isDragging) 1.05f else 1f
            }
            .width(animatedWidth)
            .height(animatedHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassFill)
            .border(
              width = if (isDragging) 2.dp else 1.dp,
              color = if (isDragging) palette.accentBlue else palette.glassBorderTop,
              shape = RoundedCornerShape(16.dp),
            )
            .pointerInput(urls.size, index, stepPx) {
              detectDragGesturesAfterLongPress(
                onDragStart = {
                  draggingIndex = index
                  dragOffsetX = 0f
                },
                onDragCancel = {
                  draggingIndex = -1
                  dragOffsetX = 0f
                },
                onDragEnd = {
                  draggingIndex = -1
                  dragOffsetX = 0f
                },
                onDrag = { change, dragAmount ->
                  change.consume()
                  dragOffsetX += dragAmount.x
                  val current = draggingIndex
                  if (current >= 0) {
                    if (dragOffsetX > stepPx * 0.55f && current < urls.lastIndex) {
                      onSwap(current, current + 1)
                      draggingIndex = current + 1
                      dragOffsetX -= stepPx
                    } else if (dragOffsetX < -stepPx * 0.55f && current > 0) {
                      onSwap(current, current - 1)
                      draggingIndex = current - 1
                      dragOffsetX += stepPx
                    }
                  }
                },
              )
            },
      ) {
        AsyncImage(
          model = url,
          contentDescription = "Ảnh màn hình ${index + 1}",
          contentScale = ContentScale.Crop,
          onSuccess = { state ->
            val size = state.painter.intrinsicSize
            if (size.width > 0f && size.height > 0f) {
              detectedLandscape = size.width > size.height * 1.08f
            }
          },
          modifier = Modifier.fillMaxSize(),
        )

        Box(
          modifier =
            Modifier.align(Alignment.BottomStart)
              .padding(6.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.55f))
              .padding(horizontal = 7.dp, vertical = 2.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.DragIndicator,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = "${index + 1}",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        IconButton(
          onClick = { onRemove(index) },
          modifier = Modifier.align(Alignment.TopEnd),
        ) {
          Box(
            modifier =
              Modifier.size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f))
                .border(0.8.dp, Color.White.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Xóa ảnh màn hình ${index + 1}",
              tint = Color.White,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }
    }
  }
}
