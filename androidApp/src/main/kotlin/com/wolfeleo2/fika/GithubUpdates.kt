package com.wolfeleo2.fika

import android.content.Context
import com.wolfeleo2.fika.settings.AppRelease
import com.wolfeleo2.fika.settings.AppUpdates
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Reads the latest GitHub Release. The repository is public, so no token is involved. */
class GithubUpdates(private val context: Context) : AppUpdates {
    override val installedVersion: String = BuildConfig.VERSION_NAME

    override val canCheck: Boolean by lazy {
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName != PLAY_STORE
    }

    override suspend fun latest(): Result<AppRelease?> = withContext(Dispatchers.IO) {
        try {
            val connection = URL(LATEST_RELEASE).openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            try {
                when (val code = connection.responseCode) {
                    HttpURLConnection.HTTP_OK ->
                        Result.success(parse(connection.inputStream.bufferedReader().use { it.readText() }))
                    HttpURLConnection.HTTP_NOT_FOUND -> Result.success(null) // nothing released yet
                    else -> Result.failure(IllegalStateException("GitHub answered $code"))
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parse(body: String): AppRelease {
        val release = JSONObject(body)
        val assets = release.getJSONArray("assets")
        val apk = (0 until assets.length()).map(assets::getJSONObject).firstOrNull { it.getString("name").endsWith(".apk") }
        return AppRelease(release.getString("tag_name"), apk?.getString("browser_download_url") ?: release.getString("html_url"))
    }

    private companion object {
        const val LATEST_RELEASE = "https://api.github.com/repos/WolfeLeo2/fika/releases/latest"
        const val PLAY_STORE = "com.android.vending"
        const val TIMEOUT_MS = 10_000
    }
}
