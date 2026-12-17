package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.AppInstallStatus
import com.example.data.model.DownloadState
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.UpdateBadgeRed
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

val LocalRichMotionEnabled = compositionLocalOf { true }

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedElementIfAvailable(key: String?): Modifier {
  if (key == null || !LocalRichMotionEnabled.current) return this
  val sharedScope = LocalSharedTransitionScope.current ?: return this
  val visibilityScope = LocalAnimatedVisibilityScope.current ?: return this
  return with(sharedScope) {
    this@sharedElementIfAvailable.sharedElement(
      state = rememberSharedContentState(key = key),
      animatedVisibilityScope = visibilityScope,
      boundsTransform = { _, _ ->
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
      },
    )
  }
}

@Composable
fun rememberSupportsRichMotion(): Boolean {
  val context = LocalContext.current
  return remember(context) {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val isLowRam = activityManager?.isLowRamDevice == true
    val animatorScale =
      runCatching {
        Settings.Global.getFloat(
          context.contentResolver,
          Settings.Global.ANIMATOR_DURATION_SCALE,
          1f,
        )
      }.getOrDefault(1f)
    !isLowRam && animatorScale > 0f
  }
}

fun supportsBackdropBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun rememberLiquidHazeState(): HazeState? {
  return if (supportsBackdropBlur()) {
    remember { HazeState() }
  } else {
    null
  }
}

fun Modifier.hazeSourceIfSupported(hazeState: HazeState?): Modifier {
  return if (supportsBackdropBlur() && hazeState != null) {
    this.haze(state = hazeState)
  } else {
    this
  }
}

fun Modifier.liquidGlassSurface(
  hazeState: HazeState?,
  palette: LiquidGlassPalette,
  blurRadius: Dp = 28.dp,
  elevated: Boolean = true,
): Modifier {
  val fallbackColor = if (elevated) palette.glassFillElevated else palette.glassFill
  return if (supportsBackdropBlur() && hazeState != null) {
    val tintColor =
      if (palette.isDark) Color(0xFF131D33).copy(alpha = 0.56f)
      else Color.White.copy(alpha = 0.58f)
    val style =
      HazeStyle(
        backgroundColor = fallbackColor,
        tint = HazeTint(tintColor),
        blurRadius = blurRadius,
        noiseFactor = 0.04f,
      )
    this.hazeChild(state = hazeState, style = style)
  } else {
    this.background(
      Brush.verticalGradient(
        colors =
          listOf(
            fallbackColor,
            fallbackColor.copy(alpha = (fallbackColor.alpha - 0.06f).coerceAtLeast(0.5f)),
          )
      )
    )
  }
}

@Composable
fun ApplyLiquidDialogBlur(radiusPx: Int = 64) {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
  val view = LocalView.current
  SideEffect {
    runCatching {
      val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
      dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
      val params = dialogWindow.attributes
      params.blurBehindRadius = radiusPx
      dialogWindow.attributes = params
    }
  }
}

@Composable
fun LiquidGlassBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(palette.backgroundBase, palette.backgroundSecondary),
          )
        )
        .drawWithCache {
          val w = size.width
          val h = size.height
          if (w <= 1f || h <= 1f) {
            onDrawBehind {}
          } else {
            val c1 = Offset(w * 0.15f, h * 0.12f)
            val r1 = (w * 0.85f).coerceAtLeast(1f)
            val b1 = Brush.radialGradient(listOf(palette.orbPrimary, Color.Transparent), c1, r1)

            val c2 = Offset(w * 0.88f, h * 0.35f)
            val r2 = (w * 0.75f).coerceAtLeast(1f)
            val b2 = Brush.radialGradient(listOf(palette.orbSecondary, Color.Transparent), c2, r2)

            val c3 = Offset(w * 0.35f, h * 0.88f)
            val r3 = (w * 0.80f).coerceAtLeast(1f)
            val b3 = Brush.radialGradient(listOf(palette.orbTertiary, Color.Transparent), c3, r3)

            onDrawBehind {
              drawCircle(brush = b1, center = c1, radius = r1)
              drawCircle(brush = b2, center = c2, radius = r2)
              drawCircle(brush = b3, center = c3, radius = r3)
            }
          }
        },
    content = content,
  )
}

@Composable
fun FloatingLiquidScrolledBar(
  visible: Boolean,
  title: String,
  hazeState: HazeState?,
  modifier: Modifier = Modifier,
  leadingContent: @Composable (() -> Unit)? = null,
  trailingContent: @Composable (() -> Unit)? = null,
) {
  val palette = LocalLiquidGlassPalette.current
  val borderGradient =
    remember(palette.glassBorderTop, palette.glassBorderBottom) {
      Brush.verticalGradient(listOf(palette.glassBorderTop, palette.glassBorderBottom))
    }

  AnimatedVisibility(
    visible = visible,
    enter =
      slideInVertically(
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        initialOffsetY = { -it },
      ) + fadeIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)),
    exit =
      slideOutVertically(
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        targetOffsetY = { -it },
      ) + fadeOut(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 14.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      val shape = CircleShape
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 840.dp)
            .shadow(
              elevation = 12.dp,
              shape = shape,
              ambientColor = palette.shadowColor,
              spotColor = palette.shadowColor,
            )
            .clip(shape)
            .liquidGlassSurface(
              hazeState = hazeState,
              palette = palette,
              blurRadius = 28.dp,
              elevated = true,
            )
            .drawWithCache {
              val h = size.height
              if (size.width <= 1f || h <= 1f) {
                onDrawBehind {}
              } else {
                val sheen =
                  Brush.verticalGradient(
                    colors = listOf(palette.specularSheen, Color.Transparent),
                    startY = 0f,
                    endY = h * 0.55f,
                  )
                onDrawBehind { drawRect(brush = sheen) }
              }
            }
            .border(1.dp, borderGradient, shape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (leadingContent != null) leadingContent()
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (trailingContent != null) trailingContent()
        }
      }
    }
  }
}

fun Modifier.bounceScale(
  interactionSource: MutableInteractionSource,
  enabled: Boolean = true,
  pressedScale: Float = 0.975f,
): Modifier = composed {
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (pressed && enabled) pressedScale else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "bounceScale",
    )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

@Composable
fun LiquidGlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(26.dp),
  elevated: Boolean = false,
  onClick: (() -> Unit)? = null,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  val interactionSource = remember { MutableInteractionSource() }
  val fillColor = if (elevated) palette.glassFillElevated else palette.glassFill
  val fillGradient =
    remember(fillColor) {
      Brush.verticalGradient(
        colors =
          listOf(
            fillColor,
            fillColor.copy(alpha = (fillColor.alpha - 0.08f).coerceAtLeast(0.4f)),
          )
      )
    }
  val borderGradient =
    remember(palette.glassBorderTop, palette.glassBorderBottom) {
      Brush.verticalGradient(
        colors = listOf(palette.glassBorderTop, palette.glassBorderBottom),
      )
    }

  val clickableModifier =
    if (onClick != null) {
      Modifier.bounceScale(interactionSource = interactionSource)
        .clip(shape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = palette.accentBlue),
          onClick = onClick,
        )
    } else {
      Modifier.clip(shape)
    }

  Box(
    modifier =
      modifier
        .shadow(
          elevation = if (elevated) 10.dp else 5.dp,
          shape = shape,
          ambientColor = palette.shadowColor,
          spotColor = palette.shadowColor,
        )
        .then(clickableModifier)
        .background(brush = fillGradient, shape = shape)
        .drawWithCache {
          val w = size.width
          val h = size.height
          if (w <= 1f || h <= 1f) {
            onDrawBehind {}
          } else {
            val sheenBrush =
              Brush.linearGradient(
                colors = listOf(palette.specularSheen, Color.Transparent),
                start = Offset.Zero,
                end = Offset(w * 0.65f, h * 0.45f),
              )
            onDrawBehind { drawRect(brush = sheenBrush) }
          }
        }
        .border(width = 1.dp, brush = borderGradient, shape = shape)
        .padding(contentPadding),
  ) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
      content()
    }
  }
}

@Composable
fun AppIconImage(
  iconUrl: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  size: Dp = 60.dp,
  cornerRadius: Dp = 16.dp,
) {
  val palette = LocalLiquidGlassPalette.current
  val context = LocalContext.current
  val shape = RoundedCornerShape(cornerRadius)
  var showFallback by remember(iconUrl) { mutableStateOf(iconUrl.isBlank()) }

  Box(
    modifier =
      modifier
        .size(size)
        .clip(shape)
        .background(palette.pillTrack)
        .border(0.8.dp, palette.glassBorderTop.copy(alpha = 0.7f), shape),
    contentAlignment = Alignment.Center,
  ) {
    if (iconUrl.isNotBlank() && !showFallback) {
      AsyncImage(
        model =
          remember(iconUrl, context) {
            ImageRequest.Builder(context)
              .data(iconUrl)
              .crossfade(160)
              .build()
          },
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        onError = { showFallback = true },
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.Apps,
        contentDescription = contentDescription,
        tint = palette.accentBlue,
        modifier = Modifier.size(size * 0.52f),
      )
    }
  }
}

@Composable
fun GlassSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String = "glass_switch",
) {
  val palette = LocalLiquidGlassPalette.current
  val interactionSource = remember { MutableInteractionSource() }
  val thumbFraction by
    animateFloatAsState(
      targetValue = if (checked) 1f else 0f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "glassSwitchThumb",
    )
  val trackColor by
    animateColorAsState(
      targetValue = if (checked) palette.accentBlue else palette.pillTrack,
      label = "glassSwitchTrack",
    )

  Box(
    modifier =
      modifier
        .testTag(testTag)
        .size(width = 58.dp, height = 48.dp)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          enabled = enabled,
          onClick = { onCheckedChange(!checked) },
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(width = 54.dp, height = 32.dp)
          .clip(CircleShape)
          .background(trackColor.copy(alpha = if (enabled) trackColor.alpha else 0.4f))
          .border(
            width = 1.dp,
            color =
              if (checked) Color.White.copy(alpha = 0.45f)
              else palette.glassBorderTop.copy(alpha = 0.85f),
            shape = CircleShape,
          )
          .padding(3.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      val maxOffset = 22.dp
      Box(
        modifier =
          Modifier.offset(x = maxOffset * thumbFraction)
            .size(26.dp)
            .shadow(elevation = 4.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.White, Color(0xFFEAF2FF)),
              )
            )
            .border(0.6.dp, Color.White, CircleShape)
      )
    }
  }
}

@Composable
fun InternalAppBadge(
  modifier: Modifier = Modifier,
  darkBackdrop: Boolean = false,
) {
  val bgColor =
    if (darkBackdrop) Color.Black.copy(alpha = 0.48f) else Color(0xFFFF9500).copy(alpha = 0.16f)
  val borderColor =
    if (darkBackdrop) Color.White.copy(alpha = 0.36f) else Color(0xFFFF9500).copy(alpha = 0.45f)
  val contentColor = if (darkBackdrop) Color(0xFFFFD60A) else Color(0xFFB25900)

  Row(
    modifier =
      modifier
        .clip(CircleShape)
        .background(bgColor)
        .border(0.8.dp, borderColor, CircleShape)
        .padding(horizontal = 9.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.Lock,
      contentDescription = null,
      tint = contentColor,
      modifier = Modifier.size(12.dp),
    )
    Text(
      text = "Nội bộ",
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      color = contentColor,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}

@Composable
fun AppStatusBadge(
  status: String,
  modifier: Modifier = Modifier,
) {
  val (label, color) =
    when (status) {
      "approved" -> "Đã duyệt" to Color(0xFF28A745)
      "rejected" -> "Bị từ chối" to UpdateBadgeRed
      else -> "Chờ duyệt" to Color(0xFFFF9500)
    }
  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(color.copy(alpha = 0.14f))
        .border(0.8.dp, color.copy(alpha = 0.45f), CircleShape)
        .padding(horizontal = 9.dp, vertical = 3.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      color = color,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}

@Composable
fun LiquidGlassActionPill(
  installStatus: AppInstallStatus,
  downloadState: DownloadState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  emphasized: Boolean = false,
  isInternalBlocked: Boolean = false,
  testTag: String = "action_pill_button",
) {
  val palette = LocalLiquidGlassPalette.current
  val interactionSource = remember { MutableInteractionSource() }

  if (isInternalBlocked) {
    Box(
      modifier = modifier.testTag(testTag).height(48.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier =
          Modifier.height(34.dp)
            .clip(CircleShape)
            .background(palette.glassFill)
            .border(0.8.dp, palette.glassBorderBottom, CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = "Chỉ dành cho quản trị viên",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    return
  }

  val label =
    when (downloadState) {
      is DownloadState.Downloading -> {
        val pct = (downloadState.progress * 100).toInt()
        if (downloadState.totalBytes > 0L) "$pct%" else "Đang tải"
      }
      is DownloadState.Installing -> "Đang cài…"
      is DownloadState.Failed -> "Thử lại"
      DownloadState.Idle ->
        when (installStatus) {
          AppInstallStatus.NotInstalled -> "Tải về"
          is AppInstallStatus.InstalledLatest -> "Mở"
          is AppInstallStatus.UpdateAvailable -> "Cập nhật"
        }
    }

  val isSolidBlue =
    emphasized ||
      installStatus is AppInstallStatus.UpdateAvailable ||
      downloadState is DownloadState.Failed

  val containerColor by
    animateColorAsState(
      targetValue =
        when {
          downloadState is DownloadState.Failed -> UpdateBadgeRed.copy(alpha = 0.16f)
          isSolidBlue -> palette.accentBlue
          else -> palette.pillTrack
        },
      label = "pillContainer",
    )

  val contentColor =
    when {
      downloadState is DownloadState.Failed -> UpdateBadgeRed
      isSolidBlue -> Color.White
      else -> palette.accentBlue
    }

  Surface(
    onClick = onClick,
    modifier =
      modifier
        .testTag(testTag)
        .bounceScale(interactionSource = interactionSource)
        .height(48.dp)
        .widthIn(min = 84.dp),
    shape = CircleShape,
    color = Color.Transparent,
    interactionSource = interactionSource,
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
      Box(
        modifier =
          Modifier.height(34.dp)
            .widthIn(min = 82.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(
              width = 0.8.dp,
              color =
                if (isSolidBlue) Color.White.copy(alpha = 0.35f)
                else palette.glassBorderTop.copy(alpha = 0.6f),
              shape = CircleShape,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
      ) {
        when (downloadState) {
          is DownloadState.Downloading -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (downloadState.totalBytes > 0L) {
                CircularProgressIndicator(
                  progress = { downloadState.progress },
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.2.dp,
                  color = contentColor,
                )
              } else {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.2.dp,
                  color = contentColor,
                )
              }
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
              )
            }
          }
          is DownloadState.Installing -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = contentColor,
              )
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
              )
            }
          }
          else -> {
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = contentColor,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

data class StoreTabItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val badgeCount: Int = 0,
)

@Composable
fun FloatingLiquidTabBar(
  tabs: List<StoreTabItem>,
  selectedRoute: String,
  onSelectTab: (String) -> Unit,
  hazeState: HazeState? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val borderGradient =
    remember(palette.glassBorderTop, palette.glassBorderBottom) {
      Brush.verticalGradient(
        colors = listOf(palette.glassBorderTop, palette.glassBorderBottom),
      )
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    val barShape = CircleShape
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 560.dp)
          .shadow(
            elevation = 16.dp,
            shape = barShape,
            ambientColor = palette.shadowColor,
            spotColor = palette.shadowColor,
          )
          .clip(barShape)
          .liquidGlassSurface(
            hazeState = hazeState,
            palette = palette,
            blurRadius = 28.dp,
            elevated = true,
          )
          .drawWithCache {
            val h = size.height
            if (size.width <= 1f || h <= 1f) {
              onDrawBehind {}
            } else {
              val sheen =
                Brush.verticalGradient(
                  colors = listOf(palette.specularSheen, Color.Transparent),
                  startY = 0f,
                  endY = h * 0.55f,
                )
              onDrawBehind { drawRect(brush = sheen) }
            }
          }
          .border(width = 1.dp, brush = borderGradient, shape = barShape),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        tabs.forEach { tab ->
          val selected = tab.route == selectedRoute
          val interactionSource = remember { MutableInteractionSource() }
          val scale by
            animateFloatAsState(
              targetValue = if (selected) 1.02f else 1f,
              animationSpec =
                spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
              label = "tabScale",
            )
          val pillColor by
            animateColorAsState(
              targetValue = if (selected) palette.pillTrack else Color.Transparent,
              animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
              label = "tabPillColor",
            )
          val tint by
            animateColorAsState(
              targetValue =
                if (selected) palette.accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
              animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
              label = "tabTint",
            )

          Box(
            modifier =
              Modifier.weight(1f)
                .testTag("tab_${tab.route}")
                .height(52.dp)
                .graphicsLayer {
                  scaleX = scale
                  scaleY = scale
                }
                .clip(CircleShape)
                .background(pillColor)
                .clickable(
                  interactionSource = interactionSource,
                  indication = ripple(color = palette.accentBlue),
                  onClick = { onSelectTab(tab.route) },
                ),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                  imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = null,
                  tint = tint,
                  modifier = Modifier.size(22.dp),
                )
                if (tab.badgeCount > 0) {
                  Box(
                    modifier =
                      Modifier.offset(x = 8.dp, y = (-5).dp)
                        .size(if (tab.badgeCount > 9) 20.dp else 18.dp)
                        .clip(CircleShape)
                        .background(UpdateBadgeRed)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = if (tab.badgeCount > 99) "99" else tab.badgeCount.toString(),
                      color = Color.White,
                      fontSize = 11.sp,
                      lineHeight = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                    )
                  }
                }
              }
              Spacer(Modifier.height(2.dp))
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun FloatingLiquidNavigationRail(
  tabs: List<StoreTabItem>,
  selectedRoute: String,
  onSelectTab: (String) -> Unit,
  expanded: Boolean,
  hazeState: HazeState? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val borderGradient =
    remember(palette.glassBorderTop, palette.glassBorderBottom) {
      Brush.verticalGradient(
        colors = listOf(palette.glassBorderTop, palette.glassBorderBottom),
      )
    }

  Box(
    modifier =
      modifier
        .fillMaxHeight()
        .windowInsetsPadding(
          WindowInsets.safeDrawing.only(
            WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom
          )
        )
        .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    val railShape = RoundedCornerShape(28.dp)
    Box(
      modifier =
        Modifier.fillMaxHeight()
          .width(if (expanded) 204.dp else 88.dp)
          .shadow(
            elevation = 16.dp,
            shape = railShape,
            ambientColor = palette.shadowColor,
            spotColor = palette.shadowColor,
          )
          .clip(railShape)
          .liquidGlassSurface(
            hazeState = hazeState,
            palette = palette,
            blurRadius = 28.dp,
            elevated = true,
          )
          .drawWithCache {
            val h = size.height
            if (size.width <= 1f || h <= 1f) {
              onDrawBehind {}
            } else {
              val sheen =
                Brush.verticalGradient(
                  colors = listOf(palette.specularSheen, Color.Transparent),
                  startY = 0f,
                  endY = h * 0.4f,
                )
              onDrawBehind { drawRect(brush = sheen) }
            }
          }
          .border(width = 1.dp, brush = borderGradient, shape = railShape),
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (expanded) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(palette.accentBlue.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = palette.accentBlue,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = "PriStore",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
          Spacer(Modifier.height(4.dp))
        }

        tabs.forEach { tab ->
          val selected = tab.route == selectedRoute
          val interactionSource = remember { MutableInteractionSource() }
          val scale by
            animateFloatAsState(
              targetValue = if (selected) 1.015f else 1f,
              animationSpec =
                spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
              label = "railScale",
            )
          val pillColor by
            animateColorAsState(
              targetValue = if (selected) palette.pillTrack else Color.Transparent,
              animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
              label = "railPillColor",
            )
          val tint by
            animateColorAsState(
              targetValue =
                if (selected) palette.accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
              animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
              label = "railTint",
            )

          if (expanded) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .testTag("tab_${tab.route}")
                  .height(48.dp)
                  .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                  }
                  .clip(CircleShape)
                  .background(pillColor)
                  .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = palette.accentBlue),
                    onClick = { onSelectTab(tab.route) },
                  )
                  .padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(12.dp))
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (tab.badgeCount > 0) {
                Box(
                  modifier =
                    Modifier.size(22.dp)
                      .clip(CircleShape)
                      .background(UpdateBadgeRed)
                      .border(1.dp, Color.White, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = if (tab.badgeCount > 99) "99" else tab.badgeCount.toString(),
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                  )
                }
              }
            }
          } else {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .testTag("tab_${tab.route}")
                  .height(54.dp)
                  .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                  }
                  .clip(RoundedCornerShape(18.dp))
                  .background(pillColor)
                  .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = palette.accentBlue),
                    onClick = { onSelectTab(tab.route) },
                  )
                  .padding(horizontal = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Box(contentAlignment = Alignment.TopEnd) {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                  )
                  if (tab.badgeCount > 0) {
                    Box(
                      modifier =
                        Modifier.offset(x = 8.dp, y = (-5).dp)
                          .size(if (tab.badgeCount > 9) 20.dp else 18.dp)
                          .clip(CircleShape)
                          .background(UpdateBadgeRed)
                          .border(1.dp, Color.White, CircleShape),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = if (tab.badgeCount > 99) "99" else tab.badgeCount.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                      )
                    }
                  }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                  text = tab.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = tint,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}
