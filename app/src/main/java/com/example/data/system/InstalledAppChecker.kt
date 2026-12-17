package com.example.data.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.example.data.model.AppInstallStatus
import com.example.data.model.StoreApp

class InstalledAppChecker(context: Context) {
  private val appContext = context.applicationContext
  private val packageManager: PackageManager = appContext.packageManager

  data class InstalledVersion(
    val versionName: String,
    val versionCode: Long,
  )

  fun scanInstalledPackages(): Map<String, InstalledVersion> {
    val packages: List<PackageInfo> = try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        packageManager.getInstalledPackages(0)
      }
    } catch (_: Exception) {
      emptyList()
    }
    return packages.associate { info ->
      info.packageName to InstalledVersion(
        versionName = info.versionName ?: "1.0",
        versionCode = PackageInfoCompat.getLongVersionCode(info),
      )
    }
  }

  fun resolveStatus(
    app: StoreApp,
    installedMap: Map<String, InstalledVersion>,
  ): AppInstallStatus {
    val pkg = app.packageName.trim()
    if (pkg.isEmpty()) return AppInstallStatus.NotInstalled
    val installed = installedMap[pkg] ?: getSinglePackageVersion(pkg) ?: return AppInstallStatus.NotInstalled
    return if (installed.versionCode < app.versionCode) {
      AppInstallStatus.UpdateAvailable(
        installedVersionName = installed.versionName,
        installedVersionCode = installed.versionCode,
      )
    } else {
      AppInstallStatus.InstalledLatest(
        installedVersionName = installed.versionName,
        installedVersionCode = installed.versionCode,
      )
    }
  }

  private fun getSinglePackageVersion(packageName: String): InstalledVersion? {
    return try {
      val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
      }
      InstalledVersion(
        versionName = info.versionName ?: "1.0",
        versionCode = PackageInfoCompat.getLongVersionCode(info),
      )
    } catch (_: PackageManager.NameNotFoundException) {
      null
    } catch (_: Exception) {
      null
    }
  }

  fun launchApp(packageName: String): Boolean {
    return try {
      val intent = packageManager.getLaunchIntentForPackage(packageName.trim()) ?: return false
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      appContext.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun uninstallApp(packageName: String): Boolean {
    val cleanPkg = packageName.trim()
    if (cleanPkg.isEmpty()) return false
    return try {
      val intent =
        Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:$cleanPkg")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      appContext.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }
}
