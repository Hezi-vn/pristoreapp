package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppWithStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.FloatingLiquidScrolledBar
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.StoreAppRowCard
import com.example.ui.components.StoreScreenHeader
import com.example.ui.components.hazeSourceIfSupported
import com.example.ui.components.rememberLiquidHazeState
import com.example.ui.theme.LocalLiquidGlassPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
  appsState: UiState<List<AppWithStatus>>,
  isAdmin: Boolean,
  searchQuery: String,
  onSearchQueryChanged: (String) -> Unit,
  onAppClick: (AppWithStatus, String) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 116.dp,
) {
  val palette = LocalLiquidGlassPalette.current
  val allApps = (appsState as? UiState.Success)?.data ?: emptyList()
  val screenHazeState = rememberLiquidHazeState()
  val listState = rememberLazyListState()
  val richMotion = LocalRichMotionEnabled.current
  val showFloatingHeader by
    remember {
      derivedStateOf {
        listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 32
      }
    }

  val results = remember(allApps, searchQuery) {
    val q = searchQuery.trim()
    if (q.isEmpty()) allApps
    else {
      allApps.filter { item ->
        val app = item.app
        app.name.contains(q, ignoreCase = true) ||
          app.ownerName.contains(q, ignoreCase = true) ||
          app.category.contains(q, ignoreCase = true) ||
          app.packageName.contains(q, ignoreCase = true) ||
          app.description.contains(q, ignoreCase = true)
      }
    }
  }

  val suggestions = remember(allApps) {
    val active = allApps.map { it.app.category.trim() }.filter { it.isNotEmpty() }.distinct()
    (active + com.example.data.model.AppCategories.NAMES).distinct().take(6)
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 560.dp
    val maxContentWidth = if (isWide) 1200.dp else 640.dp
    val columns =
      when {
        maxWidth >= 980.dp -> 3
        maxWidth >= 560.dp -> 2
        else -> 1
      }

    Box(modifier = Modifier.fillMaxSize()) {
      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().hazeSourceIfSupported(screenHazeState),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          StoreScreenHeader(
            title = "Tìm kiếm",
            subtitle = "PriStore",
            modifier = Modifier.widthIn(max = maxContentWidth),
          )
        }

        item {
          LiquidGlassCard(
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
          ) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = onSearchQueryChanged,
              modifier = Modifier.fillMaxWidth().testTag("search_input"),
              placeholder = {
                Text(
                  text = "Tìm tên ứng dụng, nhà phát triển, danh mục…",
                  maxLines = 1,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Search,
                  contentDescription = null,
                  tint = palette.accentBlue,
                )
              },
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(
                    onClick = { onSearchQueryChanged("") },
                    modifier = Modifier.testTag("search_clear_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Xóa từ khóa",
                    )
                  }
                }
              },
              singleLine = true,
              shape = CircleShape,
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = Color.Transparent,
                  unfocusedBorderColor = Color.Transparent,
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent,
                ),
            )
          }
        }

        if (searchQuery.isBlank() && suggestions.isNotEmpty()) {
          item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth)) {
              Text(
                text = "Gợi ý danh mục",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp),
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                suggestions.forEach { tag ->
                  AssistChip(
                    onClick = { onSearchQueryChanged(tag) },
                    label = { Text(tag) },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp),
                  )
                }
              }
            }
          }
        }

        if (results.isEmpty()) {
          item {
            EmptyGlassState(
              title = "Không tìm thấy kết quả",
              message =
                if (searchQuery.isBlank()) "Chưa có ứng dụng nào trong cửa hàng."
                else "Không có ứng dụng nào khớp với \"$searchQuery\".",
              modifier = Modifier.widthIn(max = maxContentWidth),
            )
          }
        } else if (columns == 1) {
          items(results, key = { "search_${it.app.id}" }) { item ->
            StoreAppRowCard(
              item = item,
              isAdmin = isAdmin,
              onClick = { onAppClick(item, "search") },
              onActionClick = { onActionClick(item) },
              transitionPrefix = "search",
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
          val rows = results.chunked(columns)
          items(rows, key = { row -> "search_row_${row.joinToString("_") { it.app.id }}" }) { row ->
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
                  onClick = { onAppClick(item, "search") },
                  onActionClick = { onActionClick(item) },
                  transitionPrefix = "search",
                  modifier = Modifier.weight(1f),
                )
              }
              repeat(columns - row.size) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }

      FloatingLiquidScrolledBar(
        visible = showFloatingHeader,
        title = if (searchQuery.isBlank()) "Tìm kiếm" else "Tìm: $searchQuery",
        hazeState = screenHazeState,
        modifier = Modifier.align(Alignment.TopCenter),
      )
    }
  }
}
