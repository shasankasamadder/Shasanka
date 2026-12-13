package com.example.network

import android.net.Uri
import android.util.Log
import com.example.config.AppConfig
import com.example.model.RemoteVersionConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fetches remote version.json from UPDATE_CONFIG_URL over HTTPS using OkHttp
 * to enforce mandatory in-app updates whenever latestVersionCode > BuildConfig.VERSION_CODE.
 */
class UpdateCheckerService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun fetchRemoteUpdateConfig(
        url: String = AppConfig.UPDATE_CONFIG_URL,
    ): Result<RemoteVersionConfig> = withContext(Dispatchers.IO) {
        runCatching {
            require(isSafeHttpsUrl(url)) { "Update config URL must be a valid HTTPS URL." }
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Remote version config returned HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val latestCode = json.getInt("latestVersionCode")
                val latestName = json.optString("latestVersionName", "$latestCode.0")
                val apkUrl = json.getString("apkDownloadUrl").trim()
                val notes = json.optString(
                    "releaseNotes",
                    "A new mandatory update of SS Update is available.",
                )
                require(isSafeHttpsUrl(apkUrl)) { "APK download URL must use HTTPS." }
                RemoteVersionConfig(
                    latestVersionCode = latestCode,
                    latestVersionName = latestName,
                    apkDownloadUrl = apkUrl,
                    releaseNotes = notes,
                    isLiveRemote = true,
                )
            }
        }.onFailure { err ->
            Log.w("UpdateChecker", "Remote update check skipped/unavailable: ${err.message}")
        }
    }

    companion object {
        fun isSafeHttpsUrl(raw: String): Boolean {
            val uri = runCatching { Uri.parse(raw.trim()) }.getOrNull() ?: return false
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            if (scheme != "https") return false
            if (host == "localhost" || host == "127.0.0.1" || host.startsWith("10.") || host.startsWith("192.168.")) {
                return false
            }
            return host.contains(".")
        }
    }
}
