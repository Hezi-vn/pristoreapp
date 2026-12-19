package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategories
import com.example.data.model.AppCategoryItem
import com.example.data.model.AppWithStatus
import com.example.data.model.UiState
import com.example.ui.components.AppIconImage
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.FeaturedAppCard
import com.example.ui.components.FloatingLiquidScrolledBar
import com.example.ui.components.InternalAppBadge
import com.example.ui.components.LiquidGlassActionPill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.StoreAppRowCard
import com.example.ui.components.StoreScreenHeader
import com.example.ui.components.hazeSourceIfSupported
import com.example.ui.components.rememberLiquidHazeState
import com.example.ui.components.sharedElementIfAvailable
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlassPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
  appsState: UiState<List<AppWithStatus>>,
  isAdmin: Boolean,
  selectedCategory: String?,
  onSelectCategory: (String?) -> Unit,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onAppClick: (AppWithStatus, String) -> Unit,
  onActionClick: (AppWithStatus) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 116.dp,
) {
  val palette = LocalLiquidGlassPalette.current
  val richMotion = LocalRichMotionEnabled.current

  if (selectedCategory != null) {
    BackHandler { onSelectCategory(null) }
  }

  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 560.dp
      val maxContentWidth = if (isWide) 1200.dp else 640.dp
      val categoryColumns =
        when {
          maxWidth >= 920.dp -> 4
          maxWidth >= 560.dp -> 3
          else -> 2
        }
      val appColumns =
        when {
          maxWidth >= 980.dp -> 3
          maxWidth >= 560.dp -> 2
          else -> 1
        }
      val heroBannerWidth = if (isWide) 356.dp else (maxWidth - 48.dp).coerceAtLeast(260.dp)
      val shelfColumnWidth = if (isWide) 330.dp else (maxWidth - 52.dp).coerceAtLeast(250.dp)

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
                subtitle = "App Store",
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
          val countByCategory = remember(allApps) {
            allApps.groupingBy { AppCategories.normalizeOrDefault(it.app.category) }.eachCount()
          }

          AnimatedContent(
            targetState = selectedCategory,
            transitionSpec = {
              if (!richMotion) {
                fadeIn(tween(150)) togetherWith fadeOut(tween(120))
              } else {
                val springSlide =
                  spring<IntOffset>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                val springFloat =
                  spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                val openingCategory = targetState != null
                if (openingCategory) {
                  (slideInHorizontally(springSlide) { it / 6 } + fadeIn(springFloat)) togetherWith
                    (slideOutHorizontally(springSlide) { -it / 10 } + fadeOut(springFloat))
                } else {
                  (slideInHorizontally(springSlide) { -it / 10 } + fadeIn(springFloat)) togetherWith
                    (slideOutHorizontally(springSlide) { it / 6 } + fadeOut(springFloat))
                }
              }
            },
            label = "appsCategorySwitch",
          ) { activeCategory ->
            if (activeCategory == null) {
              val featuredApps = remember(allApps) {
                allApps.filter { it.app.noiBat }.ifEmpty { allApps.take(4) }
              }
              val shelfColumns = remember(allApps) { allApps.take(12).chunked(3) }
              val categoryRows = remember(categoryColumns) {
                AppCategories.ALL.chunked(categoryColumns)
              }
              val screenHazeState = rememberLiquidHazeState()
              val listState = rememberLazyListState()
              val showFloatingHeader by
                remember {
                  derivedStateOf {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 32
                  }
                }

              Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                  state = listState,
                  modifier = Modifier.fillMaxSize().hazeSourceIfSupported(screenHazeState),
                  contentPadding =
                    PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
                  verticalArrangement = Arrangement.spacedBy(16.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  item {
                    StoreScreenHeader(
                      title = "Ứng dụng",
                      subtitle = "Khám phá & Danh mục",
                      modifier = Modifier.widthIn(max = maxContentWidth),
                    )
                  }

                  // 1. App Store Editorial Featured Carousel
                  if (featuredApps.isNotEmpty()) {
                    item {
                      Column(modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth)) {
                        Text(
                          text = "Đáng chú ý",
                          style = MaterialTheme.typography.titleLarge,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onBackground,
                          modifier = Modifier.padding(bottom = 10.dp),
                        )
                        LazyRow(
                          horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                          items(featuredApps, key = { "apps_hero_${it.app.id}" }) { item ->
                            FeaturedAppCard(
                              item = item,
                              isAdmin = isAdmin,
                              onCardClick = { onAppClick(item, "apps_hero") },
                              onActionClick = { onActionClick(item) },
                              heroHeight = 256.dp,
                              transitionPrefix = "apps_hero",
                              modifier =
                                Modifier.width(heroBannerWidth).let { mod ->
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
                        }
                      }
                    }
                  }

                  // 2. App Store Multi-row Ranked / Compact Shelf
                  if (shelfColumns.isNotEmpty()) {
                    item {
                      Column(modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth)) {
                        Text(
                          text = "Mới & Phổ biến",
                          style = MaterialTheme.typography.titleLarge,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onBackground,
                          modifier = Modifier.padding(bottom = 10.dp),
                        )
                        LazyRow(
                          horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                          items(
                            shelfColumns.indices.toList(),
                            key = { colIdx -> "shelf_col_$colIdx" },
                          ) { colIdx ->
                            val columnItems = shelfColumns[colIdx]
                            LiquidGlassCard(
                              shape = RoundedCornerShape(24.dp),
                              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                              modifier = Modifier.width(shelfColumnWidth),
                            ) {
                              Column(modifier = Modifier.fillMaxWidth()) {
                                columnItems.forEachIndexed { rowIdx, item ->
                                  val rank = colIdx * 3 + rowIdx + 1
                                  AppStoreCompactShelfRow(
                                    rank = rank,
                                    item = item,
                                    isAdmin = isAdmin,
                                    onCardClick = { onAppClick(item, "apps_shelf") },
                                    onActionClick = { onActionClick(item) },
                                  )
                                  if (rowIdx < columnItems.lastIndex) {
                                    HorizontalDivider(
                                      color = palette.glassBorderBottom.copy(alpha = 0.6f),
                                      modifier =
                                        Modifier.padding(start = 66.dp, top = 6.dp, bottom = 6.dp),
                                    )
                                  }
                                }
                              }
                            }
                          }
                        }
                      }
                    }
                  }

                  // 3. Frosted Glass SF-Symbols Categories Grid
                  item {
                    Row(
                      modifier =
                        Modifier.fillMaxWidth().widthIn(max = maxContentWidth).padding(top = 4.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.Bottom,
                    ) {
                      Text(
                        text = "Danh mục hàng đầu",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                      )
                      Text(
                        text = "${AppCategories.ALL.size} mục",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentBlue,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }

                  items(
                    categoryRows,
                    key = { row -> "cat_grid_${row.joinToString("_") { it.name }}" },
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
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      row.forEach { category ->
                        CategoryGridTile(
                          category = category,
                          appCount = countByCategory[category.name] ?: 0,
                          palette = palette,
                          onClick = { onSelectCategory(category.name) },
                          modifier = Modifier.weight(1f),
                        )
                      }
                      repeat(categoryColumns - row.size) {
                        Spacer(Modifier.weight(1f))
                      }
                    }
                  }
                }

                FloatingLiquidScrolledBar(
                  visible = showFloatingHeader,
                  title = "Ứng dụng",
                  hazeState = screenHazeState,
                  modifier = Modifier.align(Alignment.TopCenter),
                )
              }
            } else {
              val activeItem = remember(activeCategory) { AppCategories.findByName(activeCategory) }
              val filteredApps = remember(allApps, activeItem.name) {
                allApps.filter {
                  AppCategories.normalizeOrDefault(it.app.category) == activeItem.name
                }
              }
              val catHazeState = rememberLiquidHazeState()
              val catListState = rememberLazyListState()
              val showCatFloatingHeader by
                remember {
                  derivedStateOf {
                    catListState.firstVisibleItemIndex > 0 ||
                      catListState.firstVisibleItemScrollOffset > 32
                  }
                }

              Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                  state = catListState,
                  modifier = Modifier.fillMaxSize().hazeSourceIfSupported(catHazeState),
                  contentPadding =
                    PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  item {
                    CategoryDetailTopBar(
                      category = activeItem,
                      appCount = filteredApps.size,
                      palette = palette,
                      onBack = { onSelectCategory(null) },
                      modifier = Modifier.fillMaxWidth().widthIn(max = maxContentWidth),
                    )
                  }

                  if (filteredApps.isEmpty()) {
                    item {
                      EmptyGlassState(
                        title = "Chưa có ứng dụng trong mục ${activeItem.name}",
                        message = "Kéo xuống để làm mới hoặc quay lại chọn danh mục khác.",
                        onRetry = { onSelectCategory(null) },
                        modifier = Modifier.widthIn(max = maxContentWidth),
                      )
                    }
                  } else if (appColumns == 1) {
                    items(
                      filteredApps,
                      key = { "cat_${activeItem.name}_${it.app.id}" },
                    ) { item ->
                      StoreAppRowCard(
                        item = item,
                        isAdmin = isAdmin,
                        onClick = { onAppClick(item, "apps_cat") },
                        onActionClick = { onActionClick(item) },
                        transitionPrefix = "apps_cat",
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
                    val rows = filteredApps.chunked(appColumns)
                    items(
                      rows,
                      key = { row ->
                        "cat_${activeItem.name}_row_${row.joinToString("_") { it.app.id }}"
                      },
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
                            onClick = { onAppClick(item, "apps_cat") },
                            onActionClick = { onActionClick(item) },
                            transitionPrefix = "apps_cat",
                            modifier = Modifier.weight(1f),
                          )
                        }
                        repeat(appColumns - row.size) {
                          Spacer(Modifier.weight(1f))
                        }
                      }
                    }
                  }
                }

                FloatingLiquidScrolledBar(
                  visible = showCatFloatingHeader,
                  title = activeItem.name,
                  hazeState = catHazeState,
                  leadingContent = {
                    IconButton(
                      onClick = { onSelectCategory(null) },
                      modifier = Modifier.testTag("category_scrolled_back_button"),
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại danh mục",
                        tint = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  },
                  modifier = Modifier.align(Alignment.TopCenter),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AppStoreCompactShelfRow(
  rank: Int,
  item: AppWithStatus,
  isAdmin: Boolean,
  onCardClick: () -> Unit,
  onActionClick: () -> Unit,
) {
  val app = item.app
  val isInternalBlocked = app.internal && !isAdmin
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 54.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onCardClick)
        .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    AppIconImage(
      iconUrl = app.icon,
      contentDescription = app.name,
      size = 54.dp,
      cornerRadius = 13.dp,
      modifier = Modifier.sharedElementIfAvailable("apps_shelf_icon_${app.id}"),
    )
    Spacer(Modifier.width(10.dp))
    Text(
      text = "$rank",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(20.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = app.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        if (app.internal) {
          InternalAppBadge()
        }
      }
      Text(
        text = app.category,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (!isInternalBlocked) {
      Spacer(Modifier.width(6.dp))
      LiquidGlassActionPill(
        installStatus = item.installStatus,
        downloadState = item.downloadState,
        onClick = onActionClick,
        testTag = "shelf_action_${app.id}",
      )
    }
  }
}

@Composable
private fun CategoryGridTile(
  category: AppCategoryItem,
  appCount: Int,
  palette: LiquidGlassPalette,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    onClick = onClick,
    shape = RoundedCornerShape(24.dp),
    elevated = true,
    contentPadding = PaddingValues(14.dp),
    modifier = modifier.testTag("category_tile_${category.name}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      CategorySymbolGlassBadge(
        category = category,
        palette = palette,
        badgeSize = 50.dp,
        iconSize = 26.dp,
        cornerRadius = 15.dp,
      )
      Spacer(Modifier.height(12.dp))
      Text(
        text = category.name,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        minLines = 2,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = if (appCount > 0) "$appCount ứng dụng" else "Chưa có app",
        style = MaterialTheme.typography.labelSmall,
        color =
          if (appCount > 0) palette.accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = if (appCount > 0) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CategorySymbolGlassBadge(
  category: AppCategoryItem,
  palette: LiquidGlassPalette,
  badgeSize: Dp,
  iconSize: Dp,
  cornerRadius: Dp,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .size(badgeSize)
        .clip(shape)
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                category.tintColor.copy(alpha = 0.24f),
                palette.glassFillElevated.copy(alpha = 0.82f),
              )
          )
        )
        .border(
          width = 1.dp,
          brush =
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = 0.72f),
                  category.tintColor.copy(alpha = 0.28f),
                )
            ),
          shape = shape,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = category.icon,
      contentDescription = null,
      tint = category.tintColor,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
private fun CategoryDetailTopBar(
  category: AppCategoryItem,
  appCount: Int,
  palette: LiquidGlassPalette,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.statusBarsPadding().padding(top = 10.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = CircleShape,
      color = palette.glassFillElevated,
      border = BorderStroke(1.dp, palette.glassBorderTop),
      shadowElevation = 8.dp,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("category_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Quay lại danh mục",
          tint = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
    Spacer(Modifier.width(12.dp))
    CategorySymbolGlassBadge(
      category = category,
      palette = palette,
      badgeSize = 42.dp,
      iconSize = 22.dp,
      cornerRadius = 13.dp,
    )
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = category.name,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "$appCount ứng dụng",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
