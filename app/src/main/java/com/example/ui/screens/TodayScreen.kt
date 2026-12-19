package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppWithStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.FeaturedAppCard
import com.example.ui.components.FloatingLiquidScrolledBar
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.StoreAppRowCard
import com.example.ui.components.StoreScreenHeader
import com.example.ui.components.hazeSourceIfSupported
import com.example.ui.components.rememberLiquidHazeState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
  appsState: UiState<List<AppWithStatus>>,
  isAdmin: Boolean,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onAppClick: (AppWithStatus, String) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 116.dp,
) {
  val todayText =
    SimpleDateFormat("EEEE, d 'tháng' M", Locale.forLanguageTag("vi-VN")).format(Date())
  val screenHazeState = rememberLiquidHazeState()
  val listState = rememberLazyListState()
  val richMotion = LocalRichMotionEnabled.current
  val showFloatingHeader by
    remember {
      derivedStateOf {
        listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 32
      }
    }

  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 560.dp
      val maxContentWidth = if (isWide) 1200.dp else 640.dp
      val gridColumns =
        when {
          maxWidth >= 980.dp -> 3
          maxWidth >= 560.dp -> 2
          else -> 1
        }
      val featuredColumns = if (maxWidth >= 560.dp) 2 else 1

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().hazeSourceIfSupported(screenHazeState),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          StoreScreenHeader(
            title = "Hôm nay",
            subtitle = todayText,
            modifier = Modifier.widthIn(max = maxContentWidth),
          )
        }

        when (appsState) {
          UiState.Loading -> {
            item {
              Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator()
              }
            }
          }
          is UiState.Error -> {
            item {
              EmptyGlassState(
                title = "Không thể tải cửa hàng",
                message = appsState.message,
                onRetry = onRefresh,
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }
          }
          is UiState.Success -> {
            val allApps = appsState.data
            if (allApps.isEmpty()) {
              item {
                EmptyGlassState(
                  title = "Chưa có ứng dụng nào",
                  message = "Quản trị viên chưa đăng ứng dụng lên PriStore. Kéo xuống để làm mới.",
                  modifier = Modifier.widthIn(max = maxContentWidth),
                )
              }
            } else {
              val featured = allApps.filter { it.app.noiBat }.ifEmpty { allApps.take(2) }
              val recent = allApps.filterNot { item -> featured.any { it.app.id == item.app.id } }

              if (featuredColumns == 1) {
                items(featured, key = { "featured_${it.app.id}" }) { item ->
                  FeaturedAppCard(
                    item = item,
                    isAdmin = isAdmin,
                    onCardClick = { onAppClick(item, "today_feat") },
                    onActionClick = { onActionClick(item) },
                    transitionPrefix = "today_feat",
                    modifier =
                      Modifier.widthIn(max = maxContentWidth).let { mod ->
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
                        } else mod
                      },
                  )
                }
              } else {
                val featuredRows = featured.chunked(featuredColumns)
                items(
                  featuredRows,
                  key = { row -> "featured_row_${row.joinToString("_") { it.app.id }}" },
                ) { row ->
                  Row(
                    modifier =
                      Modifier.fillMaxWidth().widthIn(max = maxContentWidth).let { mod ->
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
                        } else mod
                      },
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                  ) {
                    row.forEach { item ->
                      FeaturedAppCard(
                        item = item,
                        isAdmin = isAdmin,
                        onCardClick = { onAppClick(item, "today_feat") },
                        onActionClick = { onActionClick(item) },
                        heroHeight = 264.dp,
                        transitionPrefix = "today_feat",
                        modifier = Modifier.weight(1f),
                      )
                    }
                    repeat(featuredColumns - row.size) {
                      Spacer(Modifier.weight(1f))
                    }
                  }
                }
              }

              if (recent.isNotEmpty()) {
                item {
                  Text(
                    text = "Mới phát hành & cập nhật",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier =
                      Modifier.fillMaxWidth().widthIn(max = maxContentWidth).padding(top = 6.dp),
                  )
                }
                if (gridColumns == 1) {
                  items(recent, key = { "recent_${it.app.id}" }) { item ->
                    StoreAppRowCard(
                      item = item,
                      isAdmin = isAdmin,
                      onClick = { onAppClick(item, "today_row") },
                      onActionClick = { onActionClick(item) },
                      transitionPrefix = "today_row",
                      modifier =
                        Modifier.widthIn(max = maxContentWidth).let { mod ->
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
                          } else mod
                        },
                    )
                  }
                } else {
                  val recentRows = recent.chunked(gridColumns)
                  items(
                    recentRows,
                    key = { row -> "recent_row_${row.joinToString("_") { it.app.id }}" },
                  ) { row ->
                    Row(
                      modifier =
                        Modifier.fillMaxWidth().widthIn(max = maxContentWidth).let { mod ->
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
                          } else mod
                        },
                      horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                      row.forEach { item ->
                        StoreAppRowCard(
                          item = item,
                          isAdmin = isAdmin,
                          onClick = { onAppClick(item, "today_row") },
                          onActionClick = { onActionClick(item) },
                          transitionPrefix = "today_row",
                          modifier = Modifier.weight(1f),
                        )
                      }
                      repeat(gridColumns - row.size) {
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

      FloatingLiquidScrolledBar(
        visible = showFloatingHeader,
        title = "Hôm nay",
        hazeState = screenHazeState,
        modifier = Modifier.align(Alignment.TopCenter),
      )
    }
  }
}
