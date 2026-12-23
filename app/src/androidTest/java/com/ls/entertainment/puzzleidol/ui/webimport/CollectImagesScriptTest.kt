package com.ls.entertainment.puzzleidol.ui.webimport

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ls.entertainment.puzzleidol.data.custom.pictureUrls
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CollectImagesScriptTest {
    @Test
    fun findsThePictures_andTheLargestVersion() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val script = instrumentation.targetContext.assets.open("collect_images.js").bufferedReader().readText()
        val html = """
            <meta property="og:image" content="/cover.jpg">
            <img src="small.jpg" srcset="w300.jpg 300w, w900.jpg 900w">
            <img src="lazy-placeholder.gif" data-src="/lazy.jpg">
            <img src="icon.png">
            <img src="http://x/insecure.jpg">
            <a href="full.webp?x=1">full</a><a href="page.html">page</a>
        """
        val loaded = CountDownLatch(1)
        val done = CountDownLatch(1)
        var found = emptyList<String>()
        val icon = ByteArrayOutputStream().also {
            Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
        lateinit var web: WebView
        instrumentation.runOnMainSync {
            web = WebView(instrumentation.targetContext)
            web.settings.javaScriptEnabled = true
            web.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) = loaded.countDown()

                // Only the icon loads; the rest stay unloaded, as lazy pictures do.
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                    WebResourceResponse(
                        "image/png", null,
                        ByteArrayInputStream(if (request.url.path == "/a/icon.png") icon else ByteArray(0)),
                    )
            }
            web.layout(0, 0, 1000, 1000)
            web.loadDataWithBaseURL("https://x.test/a/", html, "text/html", "utf-8", null)
        }
        assertTrue(loaded.await(10, TimeUnit.SECONDS))
        instrumentation.runOnMainSync {
            web.evaluateJavascript(script) {
                found = pictureUrls(it)
                done.countDown()
            }
        }
        assertTrue(done.await(10, TimeUnit.SECONDS))
        instrumentation.runOnMainSync { web.destroy() }

        assertEquals(
            listOf("cover.jpg", "a/w900.jpg", "lazy.jpg", "a/full.webp?x=1").map { "https://x.test/$it" },
            found,
        )
    }
}
