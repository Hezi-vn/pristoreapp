package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Process
import android.util.Log
import com.example.data.firebase.FirebaseProvider
import kotlin.system.exitProcess

class PriStoreApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    installCrashHandler()
    try {
      FirebaseProvider.ensureInitialized(this)
    } catch (e: Exception) {
      Log.e(TAG, "Firebase initialization error", e)
    }
  }

  private fun installCrashHandler() {
    val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      try {
        val prefs = getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastCrash = prefs.getLong(KEY_LAST_CRASH_TIME, 0L)
        val stack = Log.getStackTraceString(throwable).take(6000)
        val summary = buildString {
          appendLine("Thiết bị: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
          appendLine("Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
          appendLine("Thread: ${thread.name}")
          appendLine("Lỗi: ${throwable::class.java.name}: ${throwable.message ?: "(không có mô tả)"}")
          appendLine()
          append(stack)
        }
        prefs.edit()
          .putLong(KEY_LAST_CRASH_TIME, now)
          .putString(KEY_LAST_CRASH_TEXT, summary)
          .commit()

        if (now - lastCrash > 3000L) {
          val intent =
            Intent(this, CrashActivity::class.java).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
              putExtra(CrashActivity.EXTRA_CRASH_TEXT, summary)
            }
          startActivity(intent)
          Process.killProcess(Process.myPid())
          exitProcess(10)
        }
      } catch (_: Exception) {
        // Bỏ qua và chuyển về handler mặc định của hệ thống
      }
      defaultHandler?.uncaughtException(thread, throwable)
    }
  }

  companion object {
    private const val TAG = "PriStoreApp"
    private const val CRASH_PREFS = "pristore_crash_prefs"
    private const val KEY_LAST_CRASH_TIME = "last_crash_ms"
    private const val KEY_LAST_CRASH_TEXT = "last_crash_text"
  }
}
