package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppWithStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.StoreAppRowCard
import com.example.ui.components.StoreScreenHeader
import com.example.ui.theme.LocalLiquidGlassPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AppsScreen(
  appsState: UiState<List<AppWithStatus>>,
  isAdmin: Boolean,
  selectedCategory: String,
  onSelectCategory: (String) -> Unit,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onAppClick: (AppWithStatus) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  sharedTransitionScope: SharedTransitionScope,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 112.dp,
) {
  val palette = LocalLiquidGlassPalette.current

  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 560.dp
      val maxContentWidth = if (isWide) 1200.dp else 640.dp
      val columns =
        when {
          maxWidth >= 980.dp -> 3
          maxWidth >= 560.dp -> 2
          else -> 1
        }

      when (appsState) {
        UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            item {
              StoreScreenHeader(
                title = "Ứng dụng",
                subtitle = "Danh mục",
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }
            item {
              EmptyGlassState(
                title = "Không thể tải danh mục",
                message = appsState.message,
                onRetry = onRefresh,
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }
          }
        }
        is UiState.Success -> {
          val allApps = appsState.data
          val categories = remember(allApps) {
            listOf("Tất cả") + allApps.map { it.app.category.trim() }.filter { it.isNotEmpty() }.distinct()
          }
          val filtered = remember(allApps, selectedCategory) {
            if (selectedCategory == "Tất cả") allApps
            else allApps.filter { it.app.category.equals(selectedCategory, ignoreCase = true) }
          }
          val grouped = remember(filtered) {
            filtered.groupBy { it.app.category.ifBlank { "Khác" } }
          }

          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            item {
              StoreScreenHeader(
                title = "Ứng dụng",
                subtitle = "Khám phá theo danh mục",
                modifier = Modifier.widthIn(max = maxContentWidth),
              )
            }

            item {
              LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(categories, key = { it }) { category ->
                  val active = category == selectedCategory
                  FilterChip(
                    selected = active,
                    onClick = { onSelectCategory(category) },
                    label = {
                      Text(
                        text = category,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                      )
                    },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("category_chip_$category"),
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentBlue,
                        selectedLabelColor = Color.White,
                        containerColor = palette.glassFill,
                      ),
                  )
                }
              }
            }

            if (filtered.isEmpty()) {
              item {
                EmptyGlassState(
                  title = "Chưa có ứng dụng trong mục này",
                  message = "Hãy chọn danh mục khác hoặc kéo xuống để làm mới.",
                  modifier = Modifier.widthIn(max = maxContentWidth),
                )
              }
            } else {
              grouped.forEach { (categoryName, categoryApps) ->
                item(key = "header_$categoryName") {
                  Text(
                    text = categoryName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier =
                      Modifier.fillMaxWidth().widthIn(max = maxContentWidth).padding(top = 6.dp),
                  )
                }
                if (columns == 1) {
                  items(categoryApps, key = { "cat_${categoryName}_${it.app.id}" }) { item ->
                    StoreAppRowCard(
                      item = item,
                      isAdmin = isAdmin,
                      sharedTransitionScope = sharedTransitionScope,
                      animatedVisibilityScope = animatedVisibilityScope,
                      onClick = { onAppClick(item) },
                      onActionClick = { onActionClick(item) },
                      modifier = Modifier.widthIn(max = maxContentWidth),
                    )
                  }
                } else {
                  val rows = categoryApps.chunked(columns)
                  items(
                    rows,
                    key = { row -> "cat_${categoryName}_row_${row.joinToString("_") { it.app.id }}" },
                  ) { row ->
                    Row(
                      modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                      horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                      row.forEach { item ->
                        StoreAppRowCard(
                          item = item,
                          isAdmin = isAdmin,
                          sharedTransitionScope = sharedTransitionScope,
                          animatedVisibilityScope = animatedVisibilityScope,
                          onClick = { onAppClick(item) },
                          onActionClick = { onActionClick(item) },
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
            }
          }
        }
      }
    }
  }
}
