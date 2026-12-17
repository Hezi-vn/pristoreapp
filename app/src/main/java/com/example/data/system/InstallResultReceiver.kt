package com.example.data.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class InstallSessionEvent(
  val appId: String,
  val status: Int,
  val statusMessage: String?,
)

object InstallResultBus {
  private val _events = MutableSharedFlow<InstallSessionEvent>(extraBufferCapacity = 32)
  val events: SharedFlow<InstallSessionEvent> = _events.asSharedFlow()

  fun emit(event: InstallSessionEvent) {
    _events.tryEmit(event)
  }
}

class InstallResultReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent == null) return
    val appId = intent.getStringExtra(EXTRA_APP_ID).orEmpty()
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
    val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

    if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
      val confirmIntent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
          @Suppress("DEPRECATION")
          intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
      if (confirmIntent != null) {
        confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(confirmIntent) }
          .onFailure { err ->
            if (appId.isNotEmpty()) {
              InstallResultBus.emit(
                InstallSessionEvent(
                  appId = appId,
                  status = PackageInstaller.STATUS_FAILURE,
                  statusMessage = err.localizedMessage ?: "Không thể mở hộp thoại xác nhận cài đặt.",
                )
              )
            }
          }
      }
      return
    }

    if (appId.isNotEmpty()) {
      InstallResultBus.emit(
        InstallSessionEvent(
          appId = appId,
          status = status,
          statusMessage = message,
        )
      )
    }
  }

  companion object {
    const val ACTION_INSTALL_RESULT = "com.example.data.system.ACTION_INSTALL_RESULT"
    const val EXTRA_APP_ID = "extra_app_id"
  }
}
