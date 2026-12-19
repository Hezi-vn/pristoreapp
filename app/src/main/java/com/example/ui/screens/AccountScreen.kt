package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.config.AdminConfig
import com.example.data.auth.AuthManager
import com.example.data.model.CreatedDeveloperCredentials
import com.example.data.model.DevRequest
import com.example.data.model.DeveloperProfile
import com.example.data.model.DownloadState
import com.example.data.model.StoreApp
import com.example.data.model.UserRole
import com.example.data.remote.SelfUpdateCheckState
import com.example.data.remote.SelfUpdateRelease
import com.example.ui.components.ApplyLiquidDialogBlur
import com.example.ui.components.FloatingLiquidScrolledBar
import com.example.ui.components.LocalRichMotionEnabled
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PriStoreSelfUpdateCard
import com.example.ui.components.StoreScreenHeader
import com.example.ui.components.UpdateGuideDialog
import com.example.ui.components.hazeSourceIfSupported
import com.example.ui.components.rememberLiquidHazeState
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.UpdateBadgeRed
import com.google.firebase.auth.FirebaseUser

@Composable
fun AccountScreen(
  currentUser: FirebaseUser?,
  userRole: UserRole,
  developerProfile: DeveloperProfile?,
  myApps: List<StoreApp>,
  adminApps: List<StoreApp>,
  pendingApps: List<StoreApp>,
  devRequests: List<DevRequest>,
  createdDevCredentials: CreatedDeveloperCredentials?,
  isSaving: Boolean,
  selfUpdateState: SelfUpdateCheckState,
  selfUpdateDownloadState: DownloadState,
  onCheckSelfUpdate: () -> Unit,
  onStartSelfUpdate: (SelfUpdateRelease) -> Unit,
  onSignInEmail: (email: String, password: String, onDone: (Boolean, String?) -> Unit) -> Unit,
  onSendPasswordReset: (email: String, onDone: (Boolean, String) -> Unit) -> Unit,
  onSubmitDevRequest:
    (name: String, email: String, appDescription: String, contactLink: String, onDone: (Boolean, String?) -> Unit) -> Unit,
  onCreateDevAccount:
    (DevRequest, email: String, password: String, onDone: (Boolean, String?) -> Unit) -> Unit,
  onClearCreatedCredentials: () -> Unit,
  onLoadSecureUrl: suspend (String) -> String,
  onSaveApp: (StoreApp, apkUrl: String, isEdit: Boolean, onSuccess: () -> Unit) -> Unit,
  onApproveApp: (StoreApp) -> Unit,
  onRejectApp: (StoreApp, reason: String) -> Unit,
  onDeleteApp: (StoreApp) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
  bottomContentPadding: Dp = 112.dp,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val clipboard = LocalClipboardManager.current
  val palette = LocalLiquidGlassPalette.current

  var isGoogleLoading by remember { mutableStateOf(false) }
  var showEmailLoginForm by remember { mutableStateOf(false) }
  var loginEmail by remember { mutableStateOf("") }
  var loginPassword by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var emailLoginLoading by remember { mutableStateOf(false) }
  var emailLoginError by remember { mutableStateOf<String?>(null) }

  var showDevRequestDialog by remember { mutableStateOf(false) }
  var devRequestSubmitting by remember { mutableStateOf(false) }

  var adminSubTab by rememberSaveable { mutableStateOf(AdminSubTab.MANAGE) }
  var showAppForm by remember { mutableStateOf(false) }
  var editingApp by remember { mutableStateOf<StoreApp?>(null) }
  var editingApkUrl by remember { mutableStateOf("") }
  var isLoadingEditingUrl by remember { mutableStateOf(false) }
  var pendingDeleteApp by remember { mutableStateOf<StoreApp?>(null) }

  var inspectingPendingApp by remember { mutableStateOf<StoreApp?>(null) }
  var rejectingApp by remember { mutableStateOf<StoreApp?>(null) }
  var creatingDevForRequest by remember { mutableStateOf<DevRequest?>(null) }
  var showUpdateGuide by remember { mutableStateOf(false) }

  LaunchedEffect(showAppForm, editingApp?.id) {
    val target = editingApp
    if (showAppForm && target != null) {
      isLoadingEditingUrl = true
      editingApkUrl = onLoadSecureUrl(target.id)
      isLoadingEditingUrl = false
    } else if (!showAppForm) {
      editingApkUrl = ""
      isLoadingEditingUrl = false
    }
  }

  val roleSubtitle =
    when (userRole) {
      UserRole.ADMIN -> "Quản trị viên PriStore"
      UserRole.DEVELOPER -> "Nhà phát triển PriStore"
      UserRole.USER -> "Hồ sơ & Đăng ký"
    }

  val profileCardContent: @Composable (Modifier) -> Unit = { cardMod ->
    AccountProfileCard(
      currentUser = currentUser,
      userRole = userRole,
      developerProfile = developerProfile,
      palette = palette,
      isGoogleLoading = isGoogleLoading,
      showEmailLoginForm = showEmailLoginForm,
      loginEmail = loginEmail,
      loginPassword = loginPassword,
      passwordVisible = passwordVisible,
      emailLoginLoading = emailLoginLoading,
      emailLoginError = emailLoginError,
      onToggleEmailForm = { showEmailLoginForm = !showEmailLoginForm },
      onLoginEmailChange = { loginEmail = it },
      onLoginPasswordChange = { loginPassword = it },
      onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
      onGoogleSignIn = {
        isGoogleLoading = true
        AuthManager.signInWithGoogle(
          context = context,
          scope = scope,
          onSuccess = {
            isGoogleLoading = false
            onShowMessage("Đăng nhập Google thành công.")
          },
          onCancelled = { isGoogleLoading = false },
          onError = { msg ->
            isGoogleLoading = false
            onShowMessage(msg)
          },
        )
      },
      onForgotPassword = {
        if (loginEmail.isBlank() || !loginEmail.contains("@")) {
          emailLoginError = "Hãy nhập email của bạn để nhận liên kết đặt lại mật khẩu."
        } else {
          emailLoginError = null
          onSendPasswordReset(loginEmail) { ok, msg ->
            if (!ok) emailLoginError = msg
          }
        }
      },
      onEmailSignIn = {
        emailLoginLoading = true
        emailLoginError = null
        onSignInEmail(loginEmail, loginPassword) { ok, errMsg ->
          emailLoginLoading = false
          if (ok) {
            loginPassword = ""
            showEmailLoginForm = false
          } else {
            emailLoginError = errMsg
          }
        }
      },
      onCopyUid = { uid ->
        clipboard.setText(AnnotatedString(uid))
        onShowMessage("Đã sao chép UID")
      },
      onSignOut = {
        AuthManager.signOut(context, scope) {
          onShowMessage("Đã đăng xuất.")
        }
      },
      modifier = cardMod,
    )
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWideLayout = maxWidth >= 620.dp
    val screenHazeState = rememberLiquidHazeState()

    if (isWideLayout) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        StoreScreenHeader(
          title = "Tài khoản",
          subtitle = roleSubtitle,
          modifier = Modifier.fillMaxWidth().widthIn(max = 1200.dp),
        )
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 1200.dp),
          horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          Column(
            modifier =
              Modifier.weight(0.42f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            profileCardContent(Modifier.fillMaxWidth())
            PriStoreSelfUpdateCard(
              checkState = selfUpdateState,
              downloadState = selfUpdateDownloadState,
              onCheckClick = onCheckSelfUpdate,
              onUpdateClick = onStartSelfUpdate,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          LazyColumn(
            modifier = Modifier.weight(0.58f).fillMaxHeight(),
            contentPadding = PaddingValues(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (userRole == UserRole.USER) {
              item {
                BecomeDeveloperCard(
                  palette = palette,
                  onBecomeDeveloperClick = { showDevRequestDialog = true },
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }

            if (userRole == UserRole.DEVELOPER) {
              developerMyAppsSection(
                developerProfile = developerProfile,
                myApps = myApps,
                palette = palette,
                onAddApp = {
                  editingApp = null
                  showAppForm = true
                },
                onEditApp = { app ->
                  editingApp = app
                  showAppForm = true
                },
                onDeleteApp = { pendingDeleteApp = it },
                onOpenUpdateGuide = { showUpdateGuide = true },
                maxCardWidth = 1200.dp,
              )
            }

            if (userRole == UserRole.ADMIN) {
              adminManagementSection(
                selectedTab = adminSubTab,
                onSelectTab = { adminSubTab = it },
                allApps = adminApps,
                pendingApps = pendingApps,
                devRequests = devRequests,
                palette = palette,
                onAddApp = {
                  editingApp = null
                  showAppForm = true
                },
                onEditApp = { app ->
                  editingApp = app
                  showAppForm = true
                },
                onDeleteApp = { pendingDeleteApp = it },
                onInspectPending = { inspectingPendingApp = it },
                onApprovePending = onApproveApp,
                onRejectPending = { rejectingApp = it },
                onCreateDevAccount = { creatingDevForRequest = it },
                onOpenUpdateGuide = { showUpdateGuide = true },
                maxCardWidth = 1200.dp,
              )
            }
          }
        }
      }
    } else {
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
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
          verticalArrangement = Arrangement.spacedBy(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          item {
            StoreScreenHeader(
              title = "Tài khoản",
              subtitle = roleSubtitle,
              modifier = Modifier.widthIn(max = 640.dp),
            )
          }

        item {
          profileCardContent(Modifier.fillMaxWidth().widthIn(max = 640.dp))
        }

        item {
          PriStoreSelfUpdateCard(
            checkState = selfUpdateState,
            downloadState = selfUpdateDownloadState,
            onCheckClick = onCheckSelfUpdate,
            onUpdateClick = onStartSelfUpdate,
            modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
          )
        }

        if (userRole == UserRole.USER) {
          item {
            BecomeDeveloperCard(
              palette = palette,
              onBecomeDeveloperClick = { showDevRequestDialog = true },
              modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
            )
          }
        }

        if (userRole == UserRole.DEVELOPER) {
          developerMyAppsSection(
            developerProfile = developerProfile,
            myApps = myApps,
            palette = palette,
            onAddApp = {
              editingApp = null
              showAppForm = true
            },
            onEditApp = { app ->
              editingApp = app
              showAppForm = true
            },
            onDeleteApp = { pendingDeleteApp = it },
            onOpenUpdateGuide = { showUpdateGuide = true },
          )
        }

        if (userRole == UserRole.ADMIN) {
          adminManagementSection(
            selectedTab = adminSubTab,
            onSelectTab = { adminSubTab = it },
            allApps = adminApps,
            pendingApps = pendingApps,
            devRequests = devRequests,
            palette = palette,
            onAddApp = {
              editingApp = null
              showAppForm = true
            },
            onEditApp = { app ->
              editingApp = app
              showAppForm = true
            },
            onDeleteApp = { pendingDeleteApp = it },
            onInspectPending = { inspectingPendingApp = it },
            onApprovePending = onApproveApp,
            onRejectPending = { rejectingApp = it },
            onCreateDevAccount = { creatingDevForRequest = it },
            onOpenUpdateGuide = { showUpdateGuide = true },
          )
        }
      }
        FloatingLiquidScrolledBar(
          visible = showFloatingHeader,
          title = "Tài khoản",
          hazeState = screenHazeState,
          modifier = Modifier.align(Alignment.TopCenter),
        )
      }
    }
  }

  if (showDevRequestDialog) {
    DevRequestFormDialog(
      defaultEmail = currentUser?.email ?: "",
      isSubmitting = devRequestSubmitting,
      onDismiss = { showDevRequestDialog = false },
      onSubmit = { name, email, appDesc, contactLink ->
        devRequestSubmitting = true
        onSubmitDevRequest(name, email, appDesc, contactLink) { ok, err ->
          devRequestSubmitting = false
          if (ok) {
            showDevRequestDialog = false
          } else {
            onShowMessage(err ?: "Không thể gửi yêu cầu.")
          }
        }
      },
    )
  }

  if (showAppForm) {
    AdminAppFormDialog(
      initialApp = editingApp,
      initialApkUrl = editingApkUrl,
      defaultOwnerName =
        if (userRole == UserRole.DEVELOPER) developerProfile?.name ?: "" else "PriStore Admin",
      allowInternalToggle = userRole == UserRole.ADMIN,
      isLoadingUrl = isLoadingEditingUrl,
      isSaving = isSaving,
      onDismiss = { showAppForm = false },
      onSave = { updatedApp, apkUrl ->
        onSaveApp(updatedApp, apkUrl, editingApp != null) {
          showAppForm = false
          editingApp = null
        }
      },
    )
  }

  if (inspectingPendingApp != null) {
    val target = inspectingPendingApp!!
    PendingAppInspectDialog(
      app = target,
      loadSecureUrl = onLoadSecureUrl,
      onDismiss = { inspectingPendingApp = null },
      onApprove = {
        onApproveApp(target)
        inspectingPendingApp = null
      },
      onRequestReject = {
        inspectingPendingApp = null
        rejectingApp = target
      },
    )
  }

  if (rejectingApp != null) {
    val target = rejectingApp!!
    RejectAppDialog(
      app = target,
      onDismiss = { rejectingApp = null },
      onConfirmReject = { reason ->
        onRejectApp(target, reason)
        rejectingApp = null
      },
    )
  }

  if (creatingDevForRequest != null) {
    val req = creatingDevForRequest!!
    CreateDevAccountDialog(
      request = req,
      isSaving = isSaving,
      onDismiss = { creatingDevForRequest = null },
      onCreate = { email, password, onDone ->
        onCreateDevAccount(req, email, password) { ok, err ->
          if (ok) creatingDevForRequest = null
          onDone(ok, err)
        }
      },
    )
  }

  if (createdDevCredentials != null) {
    CreatedCredentialsDialog(
      credentials = createdDevCredentials,
      onCopied = { onShowMessage("Đã sao chép thông tin tài khoản nhà phát triển.") },
      onDismiss = onClearCreatedCredentials,
    )
  }

  if (pendingDeleteApp != null) {
    val target = pendingDeleteApp!!
    AlertDialog(
      onDismissRequest = { pendingDeleteApp = null },
      containerColor = palette.glassFillElevated,
      title = {
        ApplyLiquidDialogBlur()
        Text("Xác nhận xóa ứng dụng", fontWeight = FontWeight.Bold)
      },
      text = {
        Text(
          "Bạn có chắc muốn xóa \"${target.name}\" khỏi PriStore không? Hành động này không thể hoàn tác."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteApp(target)
            pendingDeleteApp = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = UpdateBadgeRed),
          shape = CircleShape,
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text("Xóa")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingDeleteApp = null },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text("Hủy")
        }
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
private fun AccountProfileCard(
  currentUser: FirebaseUser?,
  userRole: UserRole,
  developerProfile: DeveloperProfile?,
  palette: LiquidGlassPalette,
  isGoogleLoading: Boolean,
  showEmailLoginForm: Boolean,
  loginEmail: String,
  loginPassword: String,
  passwordVisible: Boolean,
  emailLoginLoading: Boolean,
  emailLoginError: String?,
  onToggleEmailForm: () -> Unit,
  onLoginEmailChange: (String) -> Unit,
  onLoginPasswordChange: (String) -> Unit,
  onTogglePasswordVisibility: () -> Unit,
  onGoogleSignIn: () -> Unit,
  onForgotPassword: () -> Unit,
  onEmailSignIn: () -> Unit,
  onCopyUid: (String) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val richMotion = LocalRichMotionEnabled.current
  LiquidGlassCard(
    shape = RoundedCornerShape(26.dp),
    elevated = true,
    modifier = modifier,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .let { mod ->
            if (richMotion) {
              mod.animateContentSize(
                animationSpec =
                  spring<IntSize>(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMediumLow,
                  )
              )
            } else {
              mod
            }
          }
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
          painter = painterResource(id = R.drawable.ic_pristore_logo),
          contentDescription = "Logo PriStore",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(58.dp)
              .clip(RoundedCornerShape(16.dp))
              .border(1.dp, palette.glassBorderTop, RoundedCornerShape(16.dp)),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          if (currentUser == null) {
            Text(
              text = "Chế độ khách",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Bạn có thể xem và tải ứng dụng tự do mà không cần đăng nhập.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            val emailPrefixName =
              currentUser.email
                ?.substringBefore("@")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text =
                  developerProfile?.name?.ifBlank { null }
                    ?: currentUser.displayName?.ifBlank { null }
                    ?: emailPrefixName
                    ?: "Người dùng",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              if (userRole != UserRole.USER) {
                Box(
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(palette.accentBlue.copy(alpha = 0.16f))
                      .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = if (userRole == UserRole.ADMIN) "Admin" else "Developer",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentBlue,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
            Text(
              text = currentUser.email ?: currentUser.uid,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(Modifier.height(16.dp))

      if (currentUser == null) {
        Button(
          onClick = onGoogleSignIn,
          enabled = !isGoogleLoading,
          shape = CircleShape,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_signin_button"),
        ) {
          if (isGoogleLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = Color.White,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Person,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Đăng nhập bằng Google", fontWeight = FontWeight.Bold)
          }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
          onClick = onToggleEmailForm,
          shape = CircleShape,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("toggle_admin_login"),
        ) {
          Icon(
            imageVector = Icons.Rounded.AdminPanelSettings,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Đăng nhập Nhà phát triển / Admin")
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector =
              if (showEmailLoginForm) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
          )
        }

        AnimatedVisibility(visible = showEmailLoginForm) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = loginEmail,
              onValueChange = onLoginEmailChange,
              label = { Text("Email (Admin / Nhà phát triển)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              modifier = Modifier.fillMaxWidth().testTag("admin_email_input"),
            )
            OutlinedTextField(
              value = loginPassword,
              onValueChange = onLoginPasswordChange,
              label = { Text("Mật khẩu") },
              singleLine = true,
              visualTransformation =
                if (passwordVisible) VisualTransformation.None
                else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = onTogglePasswordVisibility) {
                  Icon(
                    imageVector =
                      if (passwordVisible) Icons.Rounded.VisibilityOff
                      else Icons.Rounded.Visibility,
                    contentDescription = "Hiện hoặc ẩn mật khẩu",
                  )
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("admin_password_input"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              TextButton(
                onClick = onForgotPassword,
                modifier = Modifier.heightIn(min = 48.dp).testTag("forgot_password_button"),
              ) {
                Text("Quên mật khẩu?")
              }
            }
            if (emailLoginError != null) {
              Text(
                text = emailLoginError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
            Button(
              onClick = onEmailSignIn,
              enabled = !emailLoginLoading,
              shape = CircleShape,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_login_submit"),
            ) {
              if (emailLoginLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = Color.White,
                )
              } else {
                Text("Đăng nhập", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      } else {
        val isAdminUser =
          userRole == UserRole.ADMIN || AdminConfig.isAdmin(currentUser.uid)
        val showDebugUid = BuildConfig.DEBUG || isAdminUser

        if (showDebugUid) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.pillTrack)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "UID: ${currentUser.uid}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { onCopyUid(currentUser.uid) },
              modifier = Modifier.testTag("copy_uid_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Sao chép UID",
                modifier = Modifier.size(18.dp),
              )
            }
          }

          if (BuildConfig.DEBUG && userRole == UserRole.USER && !AdminConfig.isConfigured()) {
            Spacer(Modifier.height(8.dp))
            Text(
              text =
                "Chưa kích hoạt ADMIN_UID: nếu đây là tài khoản quản trị, hãy sao chép UID ở trên để cập nhật AdminConfig.kt & firestore.rules nhằm mở quyền Đăng app.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Spacer(Modifier.height(12.dp))
        }

        OutlinedButton(
          onClick = onSignOut,
          shape = CircleShape,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Logout,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Đăng xuất")
        }
      }
    }
  }
}

@Composable
private fun BecomeDeveloperCard(
  palette: LiquidGlassPalette,
  onBecomeDeveloperClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    shape = RoundedCornerShape(24.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.Code,
          contentDescription = null,
          tint = palette.accentBlue,
          modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Trở thành nhà phát triển",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Đăng ký tài khoản để gửi và phát hành ứng dụng của bạn trên PriStore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(Modifier.height(12.dp))
      Button(
        onClick = onBecomeDeveloperClick,
        shape = CircleShape,
        modifier =
          Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("become_developer_button"),
      ) {
        Text("Gửi đơn đăng ký ngay", fontWeight = FontWeight.Bold)
      }
    }
  }
}
