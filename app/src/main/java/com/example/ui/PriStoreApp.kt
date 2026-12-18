package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.AppInstallStatus
import com.example.data.model.AppWithStatus
import com.example.data.model.UiState
import com.example.data.remote.SelfUpdateCheckState
import com.example.data.repository.StoreAppRepository
import com.example.data.system.ApkDownloadManager
import com.example.data.system.InstalledAppChecker
import com.example.ui.components.FloatingLiquidNavigationRail
import com.example.ui.components.FloatingLiquidTabBar
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LocalAnimatedVisibilityScope
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.LocalSharedTransitionScope
import com.example.ui.components.PriStoreSelfUpdateDialog
import com.example.ui.components.StoreTabItem
import com.example.ui.components.UnknownSourcesPermissionDialog
import com.example.ui.components.hazeSourceIfSupported
import com.example.ui.components.rememberLiquidHazeState
import com.example.ui.components.rememberSupportsRichMotion
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.UpdatesScreen
import com.example.viewmodel.PriStoreViewModel

private object StoreTabRoutes {
  const val TODAY = "today"
  const val APPS = "apps"
  const val UPDATES = "updates"
  const val SEARCH = "search"
  const val ACCOUNT = "account"
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PriStoreApp() {
  val context = LocalContext.current
  val appContext = context.applicationContext
  val supportsRichMotion = rememberSupportsRichMotion()
  val appHazeState = rememberLiquidHazeState()

  val viewModel: PriStoreViewModel =
    viewModel(
      factory =
        viewModelFactory {
          initializer {
            val db = FirebaseProvider.getFirestore(appContext)
            val auth = FirebaseProvider.getAuth(appContext)
            PriStoreViewModel(
              repository = StoreAppRepository(db, auth),
              auth = auth,
              installedChecker = InstalledAppChecker(appContext),
              downloadManager = ApkDownloadManager(appContext),
            )
          }
        }
    )

  val lifecycleOwner = LocalLifecycleOwner.current
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val triggerActionWithNotificationCheck: (AppWithStatus) -> Unit = { item ->
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        item.installStatus !is AppInstallStatus.InstalledLatest &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    viewModel.onPrimaryActionClick(item)
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshInstalledApps()
        viewModel.retryPendingDownloadIfPermitted()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val appsState by viewModel.appsState.collectAsStateWithLifecycle()
  val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
  val userRole by viewModel.userRole.collectAsStateWithLifecycle()
  val developerProfile by viewModel.developerProfile.collectAsStateWithLifecycle()
  val myApps by viewModel.myAppsState.collectAsStateWithLifecycle()
  val adminApps by viewModel.adminAppsState.collectAsStateWithLifecycle()
  val pendingApprovalApps by viewModel.pendingApprovalApps.collectAsStateWithLifecycle()
  val devRequests by viewModel.devRequestsState.collectAsStateWithLifecycle()
  val createdDevCredentials by viewModel.createdDevCredentials.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
  val pendingPermissionApp by viewModel.pendingInstallPermissionApp.collectAsStateWithLifecycle()
  val isAdminSaving by viewModel.adminSaving.collectAsStateWithLifecycle()
  val selfUpdateState by viewModel.selfUpdateState.collectAsStateWithLifecycle()
  val selfUpdateDownloadState by viewModel.selfUpdateDownloadState.collectAsStateWithLifecycle()
  val showSelfUpdatePrompt by viewModel.showSelfUpdatePrompt.collectAsStateWithLifecycle()

  val isAdmin = userRole == com.example.data.model.UserRole.ADMIN

  var selectedTab by rememberSaveable { mutableStateOf(StoreTabRoutes.TODAY) }
  var selectedAppId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedTransitionPrefix by rememberSaveable { mutableStateOf("today_feat") }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  val allAppsList = (appsState as? UiState.Success)?.data ?: emptyList()
  val hasSelfUpdate = selfUpdateState is SelfUpdateCheckState.UpdateAvailable
  val updatesCount =
    allAppsList.count { it.installStatus is AppInstallStatus.UpdateAvailable } +
      if (hasSelfUpdate) 1 else 0
  val adminPendingCount = if (isAdmin) pendingApprovalApps.size else 0
  val selectedDetailItem =
    selectedAppId?.let { id -> allAppsList.firstOrNull { it.app.id == id } }

  val tabs =
    remember(updatesCount, adminPendingCount) {
      listOf(
        StoreTabItem(
          route = StoreTabRoutes.TODAY,
          label = "Hôm nay",
          selectedIcon = Icons.Rounded.Today,
          unselectedIcon = Icons.Outlined.Today,
        ),
        StoreTabItem(
          route = StoreTabRoutes.APPS,
          label = "Ứng dụng",
          selectedIcon = Icons.Rounded.Apps,
          unselectedIcon = Icons.Outlined.Apps,
        ),
        StoreTabItem(
          route = StoreTabRoutes.UPDATES,
          label = "Cập nhật",
          selectedIcon = Icons.Rounded.SystemUpdate,
          unselectedIcon = Icons.Outlined.SystemUpdate,
          badgeCount = updatesCount,
        ),
        StoreTabItem(
          route = StoreTabRoutes.SEARCH,
          label = "Tìm kiếm",
          selectedIcon = Icons.Rounded.Search,
          unselectedIcon = Icons.Outlined.Search,
        ),
        StoreTabItem(
          route = StoreTabRoutes.ACCOUNT,
          label = "Tài khoản",
          selectedIcon = Icons.Rounded.Person,
          unselectedIcon = Icons.Outlined.Person,
          badgeCount = adminPendingCount,
        ),
      )
    }

  val openAppDetail: (AppWithStatus, String) -> Unit = { item, prefix ->
    selectedTransitionPrefix = prefix
    selectedAppId = item.app.id
  }

  val storeContent: @Composable (SharedTransitionScope?) -> Unit = { sharedScope ->
    CompositionLocalProvider(
      LocalRichMotionEnabled provides supportsRichMotion,
      LocalSharedTransitionScope provides sharedScope,
    ) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp && (maxWidth > maxHeight || maxWidth >= 840.dp)
        val isExpandedSidebar = maxWidth >= 960.dp
        val tabBottomPadding = if (isWideScreen) 24.dp else 118.dp
        val railReserveWidth = if (isExpandedSidebar) 222.dp else 106.dp

        val saveableStateHolder = rememberSaveableStateHolder()
        val tabOrder = remember {
          listOf(
            StoreTabRoutes.TODAY,
            StoreTabRoutes.APPS,
            StoreTabRoutes.UPDATES,
            StoreTabRoutes.SEARCH,
            StoreTabRoutes.ACCOUNT,
          )
        }

        val activeTabScreen: @Composable (Modifier) -> Unit = { screenMod ->
          AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
              if (!supportsRichMotion) {
                fadeIn(tween(150)) togetherWith fadeOut(tween(120))
              } else {
                val springSlide =
                  spring<IntOffset>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                val springFloat =
                  spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                val oldIndex = tabOrder.indexOf(initialState)
                val newIndex = tabOrder.indexOf(targetState)
                val forward = newIndex >= oldIndex
                (slideInHorizontally(springSlide) { width ->
                  if (forward) (width * 0.06f).toInt() else -(width * 0.06f).toInt()
                } + fadeIn(springFloat)) togetherWith
                  (slideOutHorizontally(springSlide) { width ->
                    if (forward) -(width * 0.04f).toInt() else (width * 0.04f).toInt()
                  } + fadeOut(springFloat))
              }
            },
            label = "tabTransition",
            modifier = screenMod,
          ) { tabRoute ->
            saveableStateHolder.SaveableStateProvider(key = tabRoute) {
              when (tabRoute) {
                StoreTabRoutes.TODAY ->
                  TodayScreen(
                    appsState = appsState,
                    isAdmin = isAdmin,
                    isRefreshing = isRefreshing,
                    onRefresh = viewModel::pullToRefresh,
                    onAppClick = openAppDetail,
                    onActionClick = triggerActionWithNotificationCheck,
                    bottomContentPadding = tabBottomPadding,
                    modifier = Modifier.fillMaxSize(),
                  )
                StoreTabRoutes.APPS ->
                  AppsScreen(
                    appsState = appsState,
                    isAdmin = isAdmin,
                    selectedCategory = selectedCategory,
                    onSelectCategory = viewModel::onCategorySelected,
                    isRefreshing = isRefreshing,
                    onRefresh = viewModel::pullToRefresh,
                    onAppClick = openAppDetail,
                    onActionClick = triggerActionWithNotificationCheck,
                    bottomContentPadding = tabBottomPadding,
                    modifier = Modifier.fillMaxSize(),
                  )
                StoreTabRoutes.UPDATES ->
                  UpdatesScreen(
                    appsState = appsState,
                    isAdmin = isAdmin,
                    isRefreshing = isRefreshing,
                    selfUpdateState = selfUpdateState,
                    selfUpdateDownloadState = selfUpdateDownloadState,
                    onCheckSelfUpdate = { viewModel.checkForSelfUpdate(userInitiated = true) },
                    onStartSelfUpdate = viewModel::startSelfUpdate,
                    onRefresh = viewModel::pullToRefresh,
                    onUpdateAll = viewModel::updateAllApps,
                    onAppClick = openAppDetail,
                    onActionClick = triggerActionWithNotificationCheck,
                    bottomContentPadding = tabBottomPadding,
                    modifier = Modifier.fillMaxSize(),
                  )
                StoreTabRoutes.SEARCH ->
                  SearchScreen(
                    appsState = appsState,
                    isAdmin = isAdmin,
                    searchQuery = searchQuery,
                    onSearchQueryChanged = viewModel::onSearchQueryChanged,
                    onAppClick = openAppDetail,
                    onActionClick = triggerActionWithNotificationCheck,
                    bottomContentPadding = tabBottomPadding,
                    modifier = Modifier.fillMaxSize(),
                  )
                StoreTabRoutes.ACCOUNT ->
                  AccountScreen(
                    currentUser = currentUser,
                    userRole = userRole,
                    developerProfile = developerProfile,
                    myApps = myApps,
                    adminApps = adminApps,
                    pendingApps = pendingApprovalApps,
                    devRequests = devRequests,
                    createdDevCredentials = createdDevCredentials,
                    isSaving = isAdminSaving,
                    selfUpdateState = selfUpdateState,
                    selfUpdateDownloadState = selfUpdateDownloadState,
                    onCheckSelfUpdate = { viewModel.checkForSelfUpdate(userInitiated = true) },
                    onStartSelfUpdate = viewModel::startSelfUpdate,
                    onSignInEmail = viewModel::signInWithEmail,
                    onSendPasswordReset = viewModel::sendPasswordReset,
                    onSubmitDevRequest = viewModel::submitDevRequest,
                    onCreateDevAccount = { req, email, password, onDone ->
                      viewModel.createDeveloperAccount(context, req, email, password, onDone)
                    },
                    onClearCreatedCredentials = viewModel::clearCreatedDevCredentials,
                    onLoadSecureUrl = viewModel::loadSecureUrlForEdit,
                    onSaveApp = viewModel::saveApp,
                    onApproveApp = viewModel::approveApp,
                    onRejectApp = viewModel::rejectApp,
                    onDeleteApp = viewModel::deleteApp,
                    onShowMessage = viewModel::showMessage,
                    bottomContentPadding = tabBottomPadding,
                    modifier = Modifier.fillMaxSize(),
                  )
              }
            }
          }
        }

        val detailTransitionContent: @Composable (Modifier) -> Unit = { contentMod ->
          AnimatedContent(
            targetState = selectedDetailItem?.app?.id,
            transitionSpec = {
              if (!supportsRichMotion) {
                fadeIn(tween(150)) togetherWith fadeOut(tween(120))
              } else {
                val springSlide =
                  spring<IntOffset>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                val springFloat =
                  spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                val openingDetail = targetState != null
                if (openingDetail) {
                  (slideInHorizontally(springSlide) { (it * 0.14f).toInt() } +
                    scaleIn(initialScale = 0.96f, animationSpec = springFloat) +
                    fadeIn(springFloat)) togetherWith
                    (slideOutHorizontally(springSlide) { -(it * 0.05f).toInt() } +
                      fadeOut(springFloat))
                } else {
                  (slideInHorizontally(springSlide) { -(it * 0.05f).toInt() } +
                    fadeIn(springFloat)) togetherWith
                    (slideOutHorizontally(springSlide) { (it * 0.14f).toInt() } +
                      scaleOut(targetScale = 0.96f, animationSpec = springFloat) +
                      fadeOut(springFloat))
                }
              }
            },
            label = "detailTransition",
            modifier = contentMod,
          ) { detailId ->
            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
              val detailItem = detailId?.let { id -> allAppsList.firstOrNull { it.app.id == id } }
              if (detailItem != null) {
                AppDetailScreen(
                  item = detailItem,
                  isAdmin = isAdmin,
                  onBack = { selectedAppId = null },
                  onActionClick = { triggerActionWithNotificationCheck(detailItem) },
                  onUninstallClick = { viewModel.onUninstallClick(detailItem.app) },
                  transitionPrefix = selectedTransitionPrefix,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                activeTabScreen(Modifier.fillMaxSize())
              }
            }
          }
        }

        Box(modifier = Modifier.fillMaxSize()) {
          // Backdrop + scrolling content marked as Haze source
          Box(modifier = Modifier.fillMaxSize().hazeSourceIfSupported(appHazeState)) {
            LiquidGlassBackground {
              Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
              ) { _ ->
                if (isWideScreen) {
                  Row(modifier = Modifier.fillMaxSize()) {
                    Spacer(
                      modifier =
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                          )
                          .width(railReserveWidth)
                    )
                    detailTransitionContent(
                      Modifier.weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                    )
                  }
                } else {
                  detailTransitionContent(Modifier.fillMaxSize())
                }
              }
            }
          }

          // Floating Liquid Glass Navigation (outside haze source so backdrop blur renders over content + orbs)
          if (isWideScreen) {
            FloatingLiquidNavigationRail(
              tabs = tabs,
              selectedRoute = selectedTab,
              onSelectTab = { route ->
                selectedAppId = null
                if (route == StoreTabRoutes.APPS && selectedTab == StoreTabRoutes.APPS) {
                  viewModel.onCategorySelected(null)
                }
                selectedTab = route
              },
              expanded = isExpandedSidebar,
              hazeState = appHazeState,
              modifier = Modifier.align(Alignment.CenterStart),
            )
          } else {
            AnimatedVisibility(
              visible = selectedDetailItem == null,
              enter =
                if (supportsRichMotion) {
                  slideInVertically(
                    spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                  ) { it } + fadeIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium))
                } else {
                  fadeIn(tween(150))
                },
              exit =
                if (supportsRichMotion) {
                  slideOutVertically(
                    spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                  ) { it } + fadeOut(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium))
                } else {
                  fadeOut(tween(120))
                },
              modifier = Modifier.align(Alignment.BottomCenter),
            ) {
              FloatingLiquidTabBar(
                tabs = tabs,
                selectedRoute = selectedTab,
                onSelectTab = { route ->
                  if (route == StoreTabRoutes.APPS && selectedTab == StoreTabRoutes.APPS) {
                    viewModel.onCategorySelected(null)
                  }
                  selectedTab = route
                },
                hazeState = appHazeState,
              )
            }
          }

          // Snackbar above floating glass navigation
          SnackbarHost(
            hostState = snackbarHostState,
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (selectedDetailItem == null && !isWideScreen) 84.dp else 16.dp),
          )
        }
      }
    }
  }

  if (supportsRichMotion) {
    SharedTransitionLayout {
      storeContent(this)
    }
  } else {
    storeContent(null)
  }

  if (pendingPermissionApp != null) {
    UnknownSourcesPermissionDialog(
      app = pendingPermissionApp!!,
      onOpenSettings = {
        context.startActivity(viewModel.openUnknownSourcesSettings())
      },
      onDismiss = viewModel::dismissInstallPermissionDialog,
    )
  } else if (showSelfUpdatePrompt != null) {
    val release = showSelfUpdatePrompt!!
    PriStoreSelfUpdateDialog(
      release = release,
      downloadState = selfUpdateDownloadState,
      onDismiss = { viewModel.dismissSelfUpdatePrompt(release.tagName) },
      onUpdateClick = { viewModel.startSelfUpdate(release) },
    )
  }
}
