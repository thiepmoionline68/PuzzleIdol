package com.ls.entertainment.puzzleidol.data.custom

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Asks for the picture the way the web page itself did, so hotlink protection lets it through. */
class HttpImageFetcher @Inject constructor(
    @ApplicationContext private val context: Context,
) : ImageFetcher, ImageProbe {
    override suspend fun fetch(url: String, pageUrl: String): ByteArray? = read(url, pageUrl, FETCH_MILLIS) { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            if (output.size() > MAX_BYTES) return@read null
        }
        output.toByteArray()
    }

    override suspend fun size(url: String, pageUrl: String): ImageSize? =
        read(url, pageUrl, PROBE_MILLIS) { sizeOf(it) }

    /** Opens [url] and hands over its body; null on any network failure or unusable answer. */
    private suspend fun <T> read(
        url: String,
        pageUrl: String,
        deadline: Long,
        body: suspend (InputStream) -> T?,
    ): T? =
        withContext(Dispatchers.IO) {
            if (!url.startsWith("https://")) return@withContext null
            var connection: HttpURLConnection? = null
            // A blocking read ignores cancellation and a trickling server never times out;
            // closing the connection from another coroutine ends both.
            val guard = launch {
                try {
                    delay(deadline)
                } finally {
                    connection?.disconnect()
                }
            }
            try {
                var address = url
                // Redirects are followed by hand, so each host only gets its own cookies.
                var redirects = 0
                while (true) {
                    connection?.disconnect()
                    connection = URL(address).openConnection() as HttpURLConnection
                    connection.instanceFollowRedirects = false
                    connection.connectTimeout = 10_000
                    connection.readTimeout = 10_000
                    connection.setRequestProperty("User-Agent", WebSettings.getDefaultUserAgent(context))
                    connection.setRequestProperty("Referer", pageUrl)
                    CookieManager.getInstance().getCookie(address)?.let { connection.setRequestProperty("Cookie", it) }
                    if (connection.responseCode !in 300..399) break
                    val target = connection.getHeaderField("Location") ?: return@withContext null
                    address = URL(URL(address), target).toString()
                    if (++redirects > 5 || !address.startsWith("https://")) return@withContext null
                }
                val connected = connection!!
                if (connected.responseCode != 200) return@withContext null
                connected.inputStream.use { body(it) }
            } catch (e: java.io.IOException) {
                null
            } finally {
                guard.cancel()
                connection?.disconnect()
            }
        }

    private companion object {
        const val PROBE_MILLIS = 12_000L
        const val FETCH_MILLIS = 60_000L
    }
}
