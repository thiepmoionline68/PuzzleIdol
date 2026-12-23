package com.ls.entertainment.puzzleidol.data.custom

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Asks for the picture the way the web page itself did, so hotlink protection lets it through. */
class HttpImageFetcher @Inject constructor(
    @ApplicationContext private val context: Context,
) : ImageFetcher {
    override suspend fun fetch(url: String, pageUrl: String): ByteArray? = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://")) return@withContext null
        var connection: HttpURLConnection? = null
        try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", WebSettings.getDefaultUserAgent(context))
            connection.setRequestProperty("Referer", pageUrl)
            CookieManager.getInstance().getCookie(url)?.let { connection.setRequestProperty("Cookie", it) }
            if (connection.responseCode != 200) return@withContext null
            val output = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    if (output.size() > MAX_BYTES) return@withContext null
                }
            }
            output.toByteArray()
        } catch (e: java.io.IOException) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
