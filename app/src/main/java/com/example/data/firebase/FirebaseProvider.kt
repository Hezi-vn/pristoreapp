package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONObject

object FirebaseProvider {
  private const val TAG = "FirebaseProvider"
  private const val FALLBACK_ASSET_NAME = "google-services-fallback.json"
  private const val NAMESPACE_PKG = "com.example"

  @Synchronized
  fun ensureInitialized(context: Context): FirebaseApp {
    val appContext = context.applicationContext ?: context
    FirebaseApp.getApps(appContext)
      .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
      ?.let { return it }

    // 1. Khởi tạo chuẩn từ tài nguyên sinh bởi google-services plugin
    runCatching { FirebaseApp.initializeApp(appContext) }
      .getOrNull()
      ?.let { return it }

    // 2. Đọc trực tiếp resource theo cả applicationId và namespace
    buildOptionsFromResources(appContext)?.let { options ->
      Log.i(TAG, "Khởi tạo FirebaseApp qua resource lookup trực tiếp.")
      return FirebaseApp.initializeApp(appContext, options)
    }

    // 3. Fallback từ assets nếu APK được build thiếu google-services hoặc thiết bị không resolve được resources
    buildOptionsFromFallbackAsset(appContext)?.let { options ->
      Log.w(TAG, "Khởi tạo FirebaseApp từ cấu hình fallback trong assets.")
      return FirebaseApp.initializeApp(appContext, options)
    }

    error(
      "Không thể khởi tạo FirebaseApp: thiếu cấu hình google-services.json và fallback asset."
    )
  }

  /**
   * Tự động ưu tiên databaseId nếu tồn tại trong firebase_applet_config.xml,
   * nếu không (dự án Firebase Console tự cấu hình với google-services.json) sẽ dùng database (default).
   */
  fun getFirestore(context: Context): FirebaseFirestore {
    val appContext = context.applicationContext ?: context
    val app = ensureInitialized(appContext)
    val dbId = readStringResource(appContext, "firestore_database_id")
    if (!dbId.isNullOrEmpty() && dbId != "(default)") {
      return FirebaseFirestore.getInstance(app, dbId)
    }
    return FirebaseFirestore.getInstance(app)
  }

  fun getAuth(context: Context): FirebaseAuth {
    val app = ensureInitialized(context)
    return FirebaseAuth.getInstance(app)
  }

  /**
   * Đọc default_web_client_id sinh ra bởi Google Services plugin khi oauth_client được cấu hình,
   * có fallback từ assets nếu thiếu trong resources.
   */
  fun getWebClientIdOrNull(context: Context): String? {
    val appContext = context.applicationContext ?: context
    readStringResource(appContext, "default_web_client_id")?.let { return it }
    return readFallbackWebClientId(appContext)
  }

  private fun readStringResource(context: Context, name: String): String? {
    val packages = listOf(context.packageName, NAMESPACE_PKG).distinct()
    for (pkg in packages) {
      val resId = context.resources.getIdentifier(name, "string", pkg)
      if (resId != 0) {
        val value = runCatching { context.getString(resId).trim() }.getOrNull()
        if (!value.isNullOrEmpty()) return value
      }
    }
    return null
  }

  private fun buildOptionsFromResources(context: Context): FirebaseOptions? {
    val appId = readStringResource(context, "google_app_id") ?: return null
    val apiKey = readStringResource(context, "google_api_key") ?: return null
    val builder =
      FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)
    readStringResource(context, "project_id")?.let { builder.setProjectId(it) }
    readStringResource(context, "gcm_defaultSenderId")?.let { builder.setGcmSenderId(it) }
    readStringResource(context, "google_storage_bucket")?.let { builder.setStorageBucket(it) }
    return builder.build()
  }

  private fun readFallbackJson(context: Context): JSONObject? {
    return runCatching {
      context.assets.open(FALLBACK_ASSET_NAME).bufferedReader().use { reader ->
        JSONObject(reader.readText())
      }
    }.getOrNull()
  }

  private fun selectFallbackClient(root: JSONObject, packageName: String): JSONObject? {
    val clients = root.optJSONArray("client") ?: return null
    var firstClient: JSONObject? = null
    for (i in 0 until clients.length()) {
      val client = clients.optJSONObject(i) ?: continue
      if (firstClient == null) firstClient = client
      val pkg =
        client
          .optJSONObject("client_info")
          ?.optJSONObject("android_client_info")
          ?.optString("package_name")
      if (pkg == packageName) return client
    }
    return firstClient
  }

  private fun buildOptionsFromFallbackAsset(context: Context): FirebaseOptions? {
    val root = readFallbackJson(context) ?: return null
    val projectInfo = root.optJSONObject("project_info")
    val client = selectFallbackClient(root, context.packageName) ?: return null
    val appId =
      client.optJSONObject("client_info")?.optString("mobilesdk_app_id")?.trim().orEmpty()
    val apiKey =
      client.optJSONArray("api_key")?.optJSONObject(0)?.optString("current_key")?.trim().orEmpty()
    if (appId.isEmpty() || apiKey.isEmpty()) return null

    val builder =
      FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)
    projectInfo?.optString("project_id")?.trim()?.takeIf { it.isNotEmpty() }?.let {
      builder.setProjectId(it)
    }
    projectInfo?.optString("project_number")?.trim()?.takeIf { it.isNotEmpty() }?.let {
      builder.setGcmSenderId(it)
    }
    projectInfo?.optString("storage_bucket")?.trim()?.takeIf { it.isNotEmpty() }?.let {
      builder.setStorageBucket(it)
    }
    return builder.build()
  }

  private fun readFallbackWebClientId(context: Context): String? {
    val root = readFallbackJson(context) ?: return null
    val client = selectFallbackClient(root, context.packageName) ?: return null
    val oauthClients = client.optJSONArray("oauth_client") ?: return null
    for (i in 0 until oauthClients.length()) {
      val entry = oauthClients.optJSONObject(i) ?: continue
      if (entry.optInt("client_type") == 3) {
        val clientId = entry.optString("client_id").trim()
        if (clientId.isNotEmpty()) return clientId
      }
    }
    return null
  }
}
