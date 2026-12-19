package com.example.ui.components

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.ScreenshotOrientations
import com.example.ui.theme.LiquidGlassPalette
import com.example.util.ShareAndVideoUtils

@Composable
fun VideoTrailerCard(
  appName: String,
  videoUrl: String,
  fallbackImageUrl: String,
  palette: LiquidGlassPalette,
  cardHeight: Dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(22.dp)
  val interactionSource = remember { MutableInteractionSource() }
  val ytId = remember(videoUrl) { ShareAndVideoUtils.extractYouTubeVideoId(videoUrl) }
  val thumbUrl =
    remember(ytId, fallbackImageUrl) {
      ytId?.let { ShareAndVideoUtils.youTubeThumbnailUrl(it) } ?: fallbackImageUrl
    }
  val badgeLabel =
    when {
      ytId != null -> "YouTube • Giới thiệu"
      ShareAndVideoUtils.isDirectVideoUrl(videoUrl) -> "Video giới thiệu"
      else -> "Xem video"
    }
  val cardWidth = (cardHeight * 1.62f).coerceIn(220.dp, 360.dp)

  Box(
    modifier =
      modifier
        .width(cardWidth)
        .height(cardHeight)
        .bounceScale(interactionSource = interactionSource, pressedScale = 0.96f)
        .clip(shape)
        .background(Color(0xFF0B1220))
        .border(1.dp, palette.glassBorderTop, shape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = Color.White),
          onClick = onClick,
        )
        .testTag("detail_video_trailer_card"),
  ) {
    if (thumbUrl.isNotBlank()) {
      AsyncImage(
        model = thumbUrl,
        contentDescription = "Video giới thiệu $appName",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.linearGradient(
                listOf(palette.accentBlue, Color(0xFF1F3B73), Color(0xFF0B1220))
              )
            ),
      )
    }

    // Subtle dark scrim for play button legibility
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                Color.Black.copy(alpha = 0.18f),
                Color.Black.copy(alpha = 0.35f),
                Color.Black.copy(alpha = 0.62f),
              )
            )
          ),
    )

    // Top-left video pill badge
    Row(
      modifier =
        Modifier.align(Alignment.TopStart)
          .padding(10.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.56f))
          .border(0.8.dp, Color.White.copy(alpha = 0.32f), CircleShape)
          .padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Videocam,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = badgeLabel,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    // Center Play Button
    Box(
      modifier =
        Modifier.align(Alignment.Center)
          .size(60.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.24f))
          .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = "Phát video giới thiệu",
        tint = Color.White,
        modifier = Modifier.size(34.dp),
      )
    }

    Text(
      text = "Chạm để phát video",
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.92f),
      fontWeight = FontWeight.Medium,
      modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
    )
  }
}

@Composable
fun AdaptiveScreenshotCard(
  url: String,
  appName: String,
  orientationMode: String,
  palette: LiquidGlassPalette,
  cardHeight: Dp,
  sharedElementKey: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val normalizedMode = ScreenshotOrientations.normalize(orientationMode)
  var detectedLandscape by remember(url) { mutableStateOf<Boolean?>(null) }
  val isLandscape =
    when (normalizedMode) {
      ScreenshotOrientations.LANDSCAPE -> true
      ScreenshotOrientations.PORTRAIT -> false
      else -> detectedLandscape ?: false
    }
  val targetWidth =
    if (isLandscape) (cardHeight * 1.62f).coerceIn(220.dp, 360.dp)
    else (cardHeight * 0.58f).coerceIn(136.dp, 220.dp)
  val animatedWidth by
    animateDpAsState(
      targetValue = targetWidth,
      animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
      label = "screenshotWidth",
    )

  val shape = RoundedCornerShape(22.dp)
  val interactionSource = remember { MutableInteractionSource() }

  Box(
    modifier =
      modifier
        .width(animatedWidth)
        .height(cardHeight)
        .bounceScale(interactionSource = interactionSource, pressedScale = 0.965f)
        .clip(shape)
        .background(palette.glassFill)
        .border(1.dp, palette.glassBorderTop, shape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = palette.accentBlue),
          onClick = onClick,
        ),
  ) {
    AsyncImage(
      model = url,
      contentDescription = "Ảnh màn hình $appName",
      contentScale = ContentScale.Crop,
      onSuccess = { state ->
        val size = state.painter.intrinsicSize
        if (size.width > 0f && size.height > 0f) {
          detectedLandscape = size.width > size.height * 1.08f
        }
      },
      modifier =
        Modifier.fillMaxSize()
          .then(
            if (sharedElementKey != null) Modifier.sharedElementIfAvailable(sharedElementKey)
            else Modifier
          ),
    )
  }
}

@Composable
fun AppVideoPlayerDialog(
  appName: String,
  videoUrl: String,
  onDismiss: () -> Unit,
  onOpenExternal: () -> Unit,
) {
  val context = LocalContext.current
  var isBuffering by remember(videoUrl) { mutableStateOf(true) }
  var hasError by remember(videoUrl) { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    ApplyLiquidDialogBlur()
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.94f)),
      contentAlignment = Alignment.Center,
    ) {
      if (!hasError) {
        AndroidView(
          factory = { ctx ->
            VideoView(ctx).apply {
              val controller = MediaController(ctx)
              controller.setAnchorView(this)
              setMediaController(controller)
              setOnPreparedListener { mp ->
                isBuffering = false
                mp.isLooping = false
                start()
              }
              setOnErrorListener { _, _, _ ->
                isBuffering = false
                hasError = true
                true
              }
              setVideoURI(Uri.parse(videoUrl.trim()))
            }
          },
          modifier = Modifier.fillMaxWidth().padding(vertical = 72.dp),
        )
      } else {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Không thể phát trực tiếp video này trong ứng dụng.",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
          )
          Button(
            onClick = {
              onOpenExternal()
              onDismiss()
            },
            shape = CircleShape,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Mở bằng trình phát ngoài")
          }
        }
      }

      if (isBuffering && !hasError) {
        CircularProgressIndicator(color = Color.White)
      }

      // Top overlay bar
      Row(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Video: $appName",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
        IconButton(
          onClick = { ShareAndVideoUtils.openExternalVideo(context, videoUrl) },
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Mở video ở ứng dụng ngoài",
            tint = Color.White,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Đóng video",
            tint = Color.White,
          )
        }
      }
    }
  }
}
