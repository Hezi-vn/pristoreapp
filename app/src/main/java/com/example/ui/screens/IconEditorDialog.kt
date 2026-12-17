package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.config.CloudinaryConfig
import com.example.ui.components.ApplyLiquidDialogBlur
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlassPalette
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class IconBgMode {
  WHITE,
  BLACK,
  TRANSPARENT,
  CUSTOM,
}

@Composable
fun IconEditorDialog(
  sourceUri: Uri,
  smallWarning: String?,
  onDismiss: () -> Unit,
  onConfirmExportedFile: (File) -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()

  var sourceBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
  var loadError by remember(sourceUri) { mutableStateOf<String?>(null) }
  var isExporting by remember { mutableStateOf(false) }

  var zoom by remember { mutableFloatStateOf(1f) }
  var normOffsetX by remember { mutableFloatStateOf(0f) }
  var normOffsetY by remember { mutableFloatStateOf(0f) }
  var rotationDegrees by remember { mutableIntStateOf(0) }
  var brightness by remember { mutableFloatStateOf(0f) }
  var bgMode by remember { mutableStateOf(IconBgMode.WHITE) }
  var customHue by remember { mutableFloatStateOf(210f) }
  var customSat by remember { mutableFloatStateOf(0.85f) }
  var customLight by remember { mutableFloatStateOf(0.55f) }
  var showCustomColorPicker by remember { mutableStateOf(false) }
  var editorFramePx by remember { mutableFloatStateOf(1f) }

  val customColor = remember(customHue, customSat, customLight) {
    Color.hsl(customHue, customSat, customLight)
  }
  val activeBgColor: Color? =
    when (bgMode) {
      IconBgMode.WHITE -> Color.White
      IconBgMode.BLACK -> Color.Black
      IconBgMode.TRANSPARENT -> null
      IconBgMode.CUSTOM -> customColor
    }

  LaunchedEffect(sourceUri) {
    loadError = null
    sourceBitmap = null
    val loaded =
      withContext(Dispatchers.IO) {
        decodeSampledBitmapWithExif(context, sourceUri, maxDimension = 1600)
      }
    if (loaded == null) {
      loadError = "Không thể mở ảnh đã chọn."
    } else {
      sourceBitmap = loaded
    }
  }

  val resetEdits = {
    zoom = 1f
    normOffsetX = 0f
    normOffsetY = 0f
    rotationDegrees = 0
    brightness = 0f
    bgMode = IconBgMode.WHITE
  }

  Dialog(
    onDismissRequest = { if (!isExporting) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    ApplyLiquidDialogBlur()
    LiquidGlassBackground {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        // Header Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = CircleShape,
            color = palette.glassFillElevated,
            border = BorderStroke(1.dp, palette.glassBorderTop),
          ) {
            IconButton(
              onClick = { if (!isExporting) onDismiss() },
              modifier = Modifier.testTag("icon_editor_close"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Đóng trình chỉnh icon",
              )
            }
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Chỉnh icon",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            if (!smallWarning.isNullOrBlank()) {
              Text(
                text = smallWarning,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFF9500),
              )
            } else {
              Text(
                text = "Xuất PNG vuông 512×512",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Button(
            onClick = {
              val bmp = sourceBitmap ?: return@Button
              if (isExporting) return@Button
              isExporting = true
              scope.launch {
                val exported =
                  withContext(Dispatchers.IO) {
                    renderSquarePng512(
                      context = context,
                      source = bmp,
                      zoom = zoom,
                      normOffsetX = normOffsetX,
                      normOffsetY = normOffsetY,
                      rotationDegrees = rotationDegrees,
                      brightness = brightness,
                      backgroundColor = activeBgColor,
                    )
                  }
                isExporting = false
                if (exported != null) {
                  onConfirmExportedFile(exported)
                } else {
                  loadError = "Không thể xuất ảnh icon PNG."
                }
              }
            },
            enabled = sourceBitmap != null && !isExporting,
            shape = CircleShape,
            modifier = Modifier.heightIn(min = 48.dp).testTag("icon_editor_done"),
          ) {
            if (isExporting) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("Xong", fontWeight = FontWeight.Bold)
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        if (loadError != null) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LiquidGlassCard(shape = RoundedCornerShape(24.dp)) {
              Text(
                text = loadError!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        } else if (sourceBitmap == null) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        } else {
          val bmp = sourceBitmap!!
          val imageBmp = remember(bmp) { bmp.asImageBitmap() }

          BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 620.dp

            val previewSection: @Composable (Modifier) -> Unit = { secMod ->
              Row(
                modifier = secMod,
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                // Main interactive squircle preview frame + 3x3 grid + dimmed outside
                val frameModifier =
                  (if (isWide) Modifier.size(270.dp) else Modifier.weight(1f).widthIn(max = 260.dp))
                Box(
                  modifier =
                    frameModifier
                      .clip(RoundedCornerShape(18.dp))
                      .background(Color(0xFF0B1120))
                      .onSizeChanged { editorFramePx = it.width.toFloat().coerceAtLeast(1f) }
                      .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                          zoom = (zoom * gestureZoom).coerceIn(0.5f, 5f)
                          val side = editorFramePx.coerceAtLeast(1f)
                          normOffsetX = (normOffsetX + pan.x / side).coerceIn(-1.5f, 1.5f)
                          normOffsetY = (normOffsetY + pan.y / side).coerceIn(-1.5f, 1.5f)
                        }
                      },
                  contentAlignment = Alignment.Center,
                ) {
                  // Aspect-ratio 1:1 canvas inside
                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .heightIn(min = 180.dp)
                        .let { m ->
                          val sideDp =
                            with(androidx.compose.ui.platform.LocalDensity.current) {
                              editorFramePx.toDp()
                            }
                          if (editorFramePx > 1f) m.height(sideDp) else m.height(240.dp)
                        }
                  ) {
                    TransformedIconSurface(
                      imageBitmap = imageBmp,
                      srcWidth = bmp.width,
                      srcHeight = bmp.height,
                      zoom = zoom,
                      normOffsetX = normOffsetX,
                      normOffsetY = normOffsetY,
                      rotationDegrees = rotationDegrees,
                      brightness = brightness,
                      backgroundColor = activeBgColor,
                      modifier = Modifier.fillMaxSize(),
                    )

                    // Dim outside the iOS squircle (22% corner radius) + 3x3 grid inside
                    Canvas(modifier = Modifier.fillMaxSize()) {
                      val w = size.width
                      val h = size.height
                      val r = w * 0.22f
                      val outerPath =
                        Path().apply {
                          fillType = PathFillType.EvenOdd
                          addRect(Rect(0f, 0f, w, h))
                          addRoundRect(
                            RoundRect(
                              left = 0f,
                              top = 0f,
                              right = w,
                              bottom = h,
                              cornerRadius = CornerRadius(r, r),
                            )
                          )
                        }
                      drawPath(outerPath, color = Color.Black.copy(alpha = 0.56f))

                      // Faint 3x3 rule-of-thirds grid
                      val gridColor = Color.White.copy(alpha = 0.30f)
                      drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.dp.toPx())
                      drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1.dp.toPx())
                      drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.dp.toPx())
                      drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1.dp.toPx())

                      drawRoundRect(
                        color = Color.White.copy(alpha = 0.65f),
                        cornerRadius = CornerRadius(r, r),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                      )
                    }
                  }
                }

                // 3 small preview sizes: 96dp, 64dp, 40dp
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  MiniIconPreview(
                    sizeDp = 96.dp,
                    label = "96dp",
                    imageBitmap = imageBmp,
                    srcWidth = bmp.width,
                    srcHeight = bmp.height,
                    zoom = zoom,
                    normOffsetX = normOffsetX,
                    normOffsetY = normOffsetY,
                    rotationDegrees = rotationDegrees,
                    brightness = brightness,
                    backgroundColor = activeBgColor,
                    palette = palette,
                  )
                  MiniIconPreview(
                    sizeDp = 64.dp,
                    label = "64dp",
                    imageBitmap = imageBmp,
                    srcWidth = bmp.width,
                    srcHeight = bmp.height,
                    zoom = zoom,
                    normOffsetX = normOffsetX,
                    normOffsetY = normOffsetY,
                    rotationDegrees = rotationDegrees,
                    brightness = brightness,
                    backgroundColor = activeBgColor,
                    palette = palette,
                  )
                  MiniIconPreview(
                    sizeDp = 40.dp,
                    label = "40dp",
                    imageBitmap = imageBmp,
                    srcWidth = bmp.width,
                    srcHeight = bmp.height,
                    zoom = zoom,
                    normOffsetX = normOffsetX,
                    normOffsetY = normOffsetY,
                    rotationDegrees = rotationDegrees,
                    brightness = brightness,
                    backgroundColor = activeBgColor,
                    palette = palette,
                  )
                }
              }
            }

            val controlsSection: @Composable (Modifier) -> Unit = { ctrlMod ->
              LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                modifier = ctrlMod,
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  // Zoom slider
                  Column {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "Phóng to",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = String.format("%.1fx", zoom),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentBlue,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Slider(
                      value = zoom,
                      onValueChange = { zoom = it },
                      valueRange = 0.5f..5f,
                      modifier = Modifier.fillMaxWidth().testTag("icon_zoom_slider"),
                    )
                  }

                  // Brightness slider (-30 to +30)
                  Column {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "Độ sáng",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                      )
                      val bVal = brightness.roundToInt()
                      Text(
                        text = if (bVal > 0) "+$bVal" else "$bVal",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentBlue,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Slider(
                      value = brightness,
                      onValueChange = { brightness = it },
                      valueRange = -30f..30f,
                      modifier = Modifier.fillMaxWidth().testTag("icon_brightness_slider"),
                    )
                  }

                  // Background color selector
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = "Màu nền phần trống",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      BgSwatchItem(
                        label = "Trắng",
                        selected = bgMode == IconBgMode.WHITE,
                        color = Color.White,
                        isTransparent = false,
                        isCustom = false,
                        palette = palette,
                        onClick = { bgMode = IconBgMode.WHITE },
                      )
                      BgSwatchItem(
                        label = "Đen",
                        selected = bgMode == IconBgMode.BLACK,
                        color = Color.Black,
                        isTransparent = false,
                        isCustom = false,
                        palette = palette,
                        onClick = { bgMode = IconBgMode.BLACK },
                      )
                      BgSwatchItem(
                        label = "Trong suốt",
                        selected = bgMode == IconBgMode.TRANSPARENT,
                        color = Color.Transparent,
                        isTransparent = true,
                        isCustom = false,
                        palette = palette,
                        onClick = { bgMode = IconBgMode.TRANSPARENT },
                      )
                      BgSwatchItem(
                        label = "Tự chọn",
                        selected = bgMode == IconBgMode.CUSTOM,
                        color = customColor,
                        isTransparent = false,
                        isCustom = true,
                        palette = palette,
                        onClick = {
                          bgMode = IconBgMode.CUSTOM
                          showCustomColorPicker = true
                        },
                      )
                    }
                  }

                  // Rotate 90° and Reset buttons
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    OutlinedButton(
                      onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                      shape = CircleShape,
                      modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("icon_rotate_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Rotate90DegreesCw,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text("Xoay 90°")
                    }
                    OutlinedButton(
                      onClick = resetEdits,
                      shape = CircleShape,
                      modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("icon_reset_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text("Đặt lại")
                    }
                  }
                }
              }
            }

            if (isWide) {
              Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                previewSection(Modifier.weight(0.52f).fillMaxHeight())
                controlsSection(Modifier.weight(0.48f).fillMaxHeight())
              }
            } else {
              Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                previewSection(Modifier.fillMaxWidth())
                controlsSection(Modifier.weight(1f).fillMaxWidth())
              }
            }
          }
        }
      }

      if (showCustomColorPicker) {
        CustomColorPickerDialog(
          hue = customHue,
          saturation = customSat,
          lightness = customLight,
          onHueChange = { customHue = it },
          onSaturationChange = { customSat = it },
          onLightnessChange = { customLight = it },
          onDismiss = { showCustomColorPicker = false },
        )
      }
    }
  }
}

@Composable
private fun TransformedIconSurface(
  imageBitmap: androidx.compose.ui.graphics.ImageBitmap,
  srcWidth: Int,
  srcHeight: Int,
  zoom: Float,
  normOffsetX: Float,
  normOffsetY: Float,
  rotationDegrees: Int,
  brightness: Float,
  backgroundColor: Color?,
  modifier: Modifier = Modifier,
) {
  val colorFilter =
    remember(brightness) {
      if (brightness == 0f) null
      else {
        val delta = (brightness / 30f) * 76f
        ColorFilter.colorMatrix(
          ColorMatrix(
            floatArrayOf(
              1f, 0f, 0f, 0f, delta,
              0f, 1f, 0f, 0f, delta,
              0f, 0f, 1f, 0f, delta,
              0f, 0f, 0f, 1f, 0f,
            )
          )
        )
      }
    }

  BoxWithConstraints(
    modifier = modifier.clipToBounds(),
    contentAlignment = Alignment.Center,
  ) {
    val boxSizePx =
      with(androidx.compose.ui.platform.LocalDensity.current) {
        min(maxWidth.toPx(), maxHeight.toPx()).coerceAtLeast(1f)
      }

    if (backgroundColor == null) {
      CheckerboardBackground(modifier = Modifier.fillMaxSize())
    } else {
      Box(modifier = Modifier.fillMaxSize().background(backgroundColor))
    }

    Image(
      bitmap = imageBitmap,
      contentDescription = null,
      contentScale = ContentScale.Fit,
      colorFilter = colorFilter,
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          scaleX = zoom
          scaleY = zoom
          rotationZ = rotationDegrees.toFloat()
          translationX = normOffsetX * boxSizePx
          translationY = normOffsetY * boxSizePx
        },
    )
  }
}

@Composable
private fun MiniIconPreview(
  sizeDp: Dp,
  label: String,
  imageBitmap: androidx.compose.ui.graphics.ImageBitmap,
  srcWidth: Int,
  srcHeight: Int,
  zoom: Float,
  normOffsetX: Float,
  normOffsetY: Float,
  rotationDegrees: Int,
  brightness: Float,
  backgroundColor: Color?,
  palette: LiquidGlassPalette,
) {
  val corner = sizeDp * 0.22f
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier =
        Modifier.size(sizeDp)
          .clip(RoundedCornerShape(corner))
          .border(1.dp, palette.glassBorderTop, RoundedCornerShape(corner)),
    ) {
      TransformedIconSurface(
        imageBitmap = imageBitmap,
        srcWidth = srcWidth,
        srcHeight = srcHeight,
        zoom = zoom,
        normOffsetX = normOffsetX,
        normOffsetY = normOffsetY,
        rotationDegrees = rotationDegrees,
        brightness = brightness,
        backgroundColor = backgroundColor,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Spacer(Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun CheckerboardBackground(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val cell = 8.dp.toPx()
    val cols = (size.width / cell).toInt() + 1
    val rows = (size.height / cell).toInt() + 1
    val light = Color(0xFFF1F5F9)
    val dark = Color(0xFFCBD5E1)
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        drawRect(
          color = if ((r + c) % 2 == 0) light else dark,
          topLeft = Offset(c * cell, r * cell),
          size = Size(cell, cell),
        )
      }
    }
  }
}

@Composable
private fun BgSwatchItem(
  label: String,
  selected: Boolean,
  color: Color,
  isTransparent: Boolean,
  isCustom: Boolean,
  palette: LiquidGlassPalette,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .semantics(mergeDescendants = true) { contentDescription = "Nền: $label" }
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 4.dp, vertical = 4.dp),
  ) {
    Box(
      modifier =
        Modifier.size(40.dp)
          .clip(CircleShape)
          .border(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) palette.accentBlue else palette.glassBorderBottom,
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (isTransparent) {
        CheckerboardBackground(modifier = Modifier.fillMaxSize())
      } else {
        Box(modifier = Modifier.fillMaxSize().background(color))
      }
      if (isCustom) {
        Icon(
          imageVector = Icons.Rounded.Palette,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(Modifier.height(3.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) palette.accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
    )
  }
}

@Composable
private fun CustomColorPickerDialog(
  hue: Float,
  saturation: Float,
  lightness: Float,
  onHueChange: (Float) -> Unit,
  onSaturationChange: (Float) -> Unit,
  onLightnessChange: (Float) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  val previewColor = Color.hsl(hue, saturation, lightness)
  val presets =
    listOf(
      Color(0xFF007AFF),
      Color(0xFF5856D6),
      Color(0xFFAF52DE),
      Color(0xFFFF2D55),
      Color(0xFFFF9500),
      Color(0xFF28CD41),
      Color(0xFF00C7BE),
      Color(0xFF1E293B),
    )

  Dialog(onDismissRequest = onDismiss) {
    ApplyLiquidDialogBlur()
    LiquidGlassCard(shape = RoundedCornerShape(26.dp), elevated = true) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(previewColor)
                .border(1.dp, palette.glassBorderTop, RoundedCornerShape(10.dp))
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Chọn màu nền",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          presets.forEachIndexed { idx, preset ->
            Box(
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .semantics { contentDescription = "Chọn màu nền gợi ý ${idx + 1}" }
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(preset)
                  .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                  .clickable {
                    val hsl = FloatArray(3)
                    androidx.core.graphics.ColorUtils.colorToHSL(preset.toArgb(), hsl)
                    onHueChange(hsl[0])
                    onSaturationChange(hsl[1])
                    onLightnessChange(hsl[2])
                  }
            )
          }
        }

        Text("Tông màu", style = MaterialTheme.typography.labelSmall)
        Slider(value = hue, onValueChange = onHueChange, valueRange = 0f..360f)

        Text("Độ bão hòa", style = MaterialTheme.typography.labelSmall)
        Slider(value = saturation, onValueChange = onSaturationChange, valueRange = 0f..1f)

        Text("Độ sáng nền", style = MaterialTheme.typography.labelSmall)
        Slider(value = lightness, onValueChange = onLightnessChange, valueRange = 0.05f..0.95f)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Xong", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

private fun decodeSampledBitmapWithExif(
  context: Context,
  uri: Uri,
  maxDimension: Int,
): Bitmap? {
  return runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (
      bounds.outWidth / sampleSize > maxDimension ||
        bounds.outHeight / sampleSize > maxDimension
    ) {
      sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val rawBitmap =
      resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        ?: return null

    val orientation =
      runCatching {
        resolver.openInputStream(uri)?.use { stream ->
          ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        }
      }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val matrix = AndroidMatrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      else -> return rawBitmap
    }
    val rotated =
      Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
    if (rotated !== rawBitmap) rawBitmap.recycle()
    rotated
  }.getOrNull()
}

private fun renderSquarePng512(
  context: Context,
  source: Bitmap,
  zoom: Float,
  normOffsetX: Float,
  normOffsetY: Float,
  rotationDegrees: Int,
  brightness: Float,
  backgroundColor: Color?,
): File? {
  return runCatching {
    val size = CloudinaryConfig.ICON_OUTPUT_SIZE_PX
    val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)

    if (backgroundColor != null) {
      canvas.drawColor(backgroundColor.toArgb())
    }

    val fitScale = min(size.toFloat() / source.width.toFloat(), size.toFloat() / source.height.toFloat())
    val matrix = AndroidMatrix().apply {
      postTranslate(-source.width / 2f, -source.height / 2f)
      postRotate(rotationDegrees.toFloat())
      postScale(fitScale * zoom, fitScale * zoom)
      postTranslate(size / 2f + normOffsetX * size, size / 2f + normOffsetY * size)
    }

    val paint =
      AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG).apply {
        if (brightness != 0f) {
          val delta = (brightness / 30f) * 76f
          colorFilter =
            ColorMatrixColorFilter(
              AndroidColorMatrix(
                floatArrayOf(
                  1f, 0f, 0f, 0f, delta,
                  0f, 1f, 0f, 0f, delta,
                  0f, 0f, 1f, 0f, delta,
                  0f, 0f, 0f, 1f, 0f,
                )
              )
            )
        }
      }

    canvas.drawBitmap(source, matrix, paint)

    val outFile = File.createTempFile("pristore_icon_512_", ".png", context.cacheDir)
    FileOutputStream(outFile).use { stream ->
      output.compress(Bitmap.CompressFormat.PNG, 100, stream)
      stream.flush()
    }
    output.recycle()
    outFile
  }.getOrNull()
}
