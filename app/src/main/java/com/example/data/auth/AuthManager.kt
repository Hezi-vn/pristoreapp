package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.data.firebase.FirebaseProvider
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

object AuthManager {
  private const val TAG = "PriStoreAuth"
  private const val SECONDARY_APP_NAME = "PriStoreSecondaryDevAuth"

  fun signInWithGoogle(
    context: Context,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val activity = context.findActivity() ?: run {
      onError("Không tìm thấy Activity để mở đăng nhập Google.")
      return
    }
    val clientId = FirebaseProvider.getWebClientIdOrNull(context) ?: run {
      onError(
        "Chưa cấu hình Google Sign-In (thiếu Web Client ID trong google-services.json). Hãy bật Google Sign-In và thêm SHA-1 trong Firebase Console."
      )
      return
    }

    val credentialManager = CredentialManager.create(context)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
      try {
        val credential = credentialManager.getCredential(activity, request).credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
          val auth = FirebaseProvider.getAuth(context)
          auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
          onSuccess()
        } else {
          onError("Loại thông tin đăng nhập không hợp lệ.")
        }
      } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google Sign-In cancelled: ${e.message}", e)
        onCancelled()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Google Sign-In failed", e)
        onError(e.localizedMessage ?: "Đăng nhập Google thất bại.")
      }
    }
  }

  suspend fun signInWithEmail(
    auth: FirebaseAuth,
    email: String,
    password: String,
  ): Result<FirebaseUser> {
    return try {
      require(email.trim().isNotEmpty()) { "Vui lòng nhập email." }
      require(password.isNotEmpty()) { "Vui lòng nhập mật khẩu." }
      val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
      val user = result.user ?: error("Không lấy được thông tin tài khoản.")
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun sendPasswordReset(auth: FirebaseAuth, email: String): Result<Unit> {
    return try {
      val cleanEmail = email.trim()
      require(cleanEmail.isNotEmpty() && cleanEmail.contains("@")) {
        "Vui lòng nhập email hợp lệ để khôi phục mật khẩu."
      }
      auth.sendPasswordResetEmail(cleanEmail).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  /**
   * Tạo tài khoản Firebase Auth mới bằng FirebaseApp phụ (secondary instance)
   * để KHÔNG làm Admin hiện tại bị đăng xuất khỏi phiên chính.
   */
  suspend fun createDeveloperAuthAccount(
    context: Context,
    email: String,
    password: String,
  ): Result<String> {
    return try {
      val cleanEmail = email.trim()
      require(cleanEmail.contains("@")) { "Email không hợp lệ." }
      require(password.length >= 6) { "Mật khẩu phải từ 6 ký tự trở lên." }

      val appContext = context.applicationContext
      val primaryApp = FirebaseProvider.ensureInitialized(appContext)
      val secondaryApp =
        FirebaseApp.getApps(appContext).firstOrNull { it.name == SECONDARY_APP_NAME }
          ?: FirebaseApp.initializeApp(appContext, primaryApp.options, SECONDARY_APP_NAME)

      val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
      try {
        val result = secondaryAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val uid = result.user?.uid ?: error("Không lấy được UID sau khi tạo tài khoản.")
        secondaryAuth.signOut()
        Result.success(uid)
      } finally {
        try {
          secondaryAuth.signOut()
        } catch (_: Exception) {}
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun signOut(context: Context, scope: CoroutineScope, onComplete: () -> Unit = {}) {
    val credentialManager = CredentialManager.create(context)
    scope.launch {
      withContext(NonCancellable) {
        try {
          credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
          Log.w(TAG, "Failed to clear credential state: ${e.message}")
        } finally {
          runCatching { FirebaseProvider.getAuth(context).signOut() }
          onComplete()
        }
      }
    }
  }
}
