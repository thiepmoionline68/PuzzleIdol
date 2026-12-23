package com.ls.entertainment.puzzleidol.ui.webimport

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.widget.ImageButton
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import android.widget.Toast
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.snackbar.Snackbar
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.custom.addressFor
import com.ls.entertainment.puzzleidol.data.custom.domainOf
import com.ls.entertainment.puzzleidol.data.custom.isSearchPage
import com.ls.entertainment.puzzleidol.data.custom.pictureUrls
import com.ls.entertainment.puzzleidol.databinding.FragmentImportWebBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely

/** The page is shown for real: many picture sites only answer to a visible browser. */
class ImportWebFragment : Fragment(R.layout.fragment_import_web) {
    private val args: ImportWebFragmentArgs by navArgs()
    private var web: WebView? = null

    /** Keeps the page and its history while the pick screen is on top. */
    private var webState: Bundle? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentImportWebBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        var loading = false

        val page = binding.web.also { web = it }
        page.settings.javaScriptEnabled = true
        page.settings.domStorageEnabled = true
        page.settings.allowFileAccess = false
        page.settings.allowContentAccess = false

        val back = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() = page.goBack()
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, back)

        // Only the domain while closed, so a long or crafted address cannot pose as another site.
        fun showAddress(url: String) {
            if (!binding.address.isFocused) binding.address.setText(domainOf(url))
        }
        fun showHistory() {
            back.isEnabled = page.canGoBack()
            binding.pageBackButton.enable(page.canGoBack())
            binding.pageForwardButton.enable(page.canGoForward())
        }
        // Focus goes to the page, or a half typed address would stay in the bar.
        binding.pageBackButton.setOnClickListener {
            page.requestFocus()
            page.goBack()
        }
        binding.pageForwardButton.setOnClickListener {
            page.requestFocus()
            page.goForward()
        }
        binding.reloadButton.setOnClickListener {
            page.requestFocus()
            if (loading) page.stopLoading() else page.reload()
        }
        binding.address.setOnEditorActionListener { field, _, _ ->
            val url = addressFor(field.text.toString()) ?: return@setOnEditorActionListener true
            ViewCompat.getWindowInsetsController(field)?.hide(WindowInsetsCompat.Type.ime())
            page.requestFocus()
            showAddress(url)
            page.loadUrl(url)
            true
        }
        binding.address.setOnFocusChangeListener { _, focused ->
            if (focused) {
                binding.address.setText(page.url ?: args.url)
                binding.address.selectAll()
            } else {
                showAddress(page.url ?: args.url)
            }
        }

        page.webChromeClient = object : WebChromeClient() {
            // A page looping dialogs would otherwise lock the player in it.
            override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult) = dismiss(result)
            override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult) = dismiss(result)
            override fun onJsBeforeUnload(view: WebView, url: String, message: String, result: JsResult) =
                result.confirm().let { true }

            override fun onJsPrompt(
                view: WebView, url: String, message: String, defaultValue: String?, result: JsPromptResult,
            ) = dismiss(result)

            private fun dismiss(result: JsResult): Boolean {
                result.cancel()
                return true
            }

            override fun onProgressChanged(view: WebView, newProgress: Int) {
                loading = newProgress < 100
                binding.loading.progress = newProgress
                binding.loading.isInvisible = !loading
                binding.reloadButton.setImageResource(if (loading) R.drawable.ic_close else R.drawable.ic_refresh)
                binding.reloadButton.contentDescription =
                    getString(if (loading) R.string.browser_stop else R.string.browser_reload)
            }
        }

        page.webViewClient = object : WebViewClient() {
            // Only https pages: no app links, no plain http, no files.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.scheme == "https") return false
                if (request.isForMainFrame) {
                    Snackbar.make(binding.root, R.string.browser_https_only, Snackbar.LENGTH_LONG)
                        .setAnchorView(binding.collectButton).show()
                }
                return true
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                showHistory()
                showAddress(url)
            }

            // A heavy page can crash the renderer; without this the whole app dies with it.
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                (view.parent as? android.view.ViewGroup)?.removeView(view)
                view.destroy()
                web = null
                webState = null
                Toast.makeText(view.context, R.string.import_page_crashed, Toast.LENGTH_LONG).show()
                findNavController().popBackStack()
                return true
            }
        }
        val saved = webState ?: savedInstanceState?.getBundle(STATE)
        if (saved == null || page.restoreState(saved) == null) {
            showAddress(args.url)
            page.loadUrl(args.url)
        } else {
            showAddress(page.url ?: args.url)
        }
        showHistory()

        val script = requireContext().assets.open("collect_images.js").bufferedReader().use { it.readText() }
        binding.collectButton.setOnClickListener {
            page.evaluateJavascript(script) { result ->
                if (getView() == null) return@evaluateJavascript
                val urls = pictureUrls(result)
                if (urls.isEmpty()) {
                    val hint = if (isSearchPage(page.url.orEmpty())) {
                        R.string.import_open_result
                    } else {
                        R.string.import_no_pictures
                    }
                    Snackbar.make(binding.root, hint, Snackbar.LENGTH_LONG)
                        .setAnchorView(binding.collectButton).show()
                } else {
                    navigateSafely(
                        ImportWebFragmentDirections.actionImportWebToPick(
                            args.name, page.url ?: args.url, urls.toTypedArray(),
                        )
                    )
                }
            }
        }
    }

    override fun onPause() {
        web?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        web?.onResume()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // While another screen is on top there is no view; keep what was saved when it went.
        val state = web?.let { page -> Bundle().also { page.saveState(it) } } ?: webState
        state?.let { outState.putBundle(STATE, it) }
    }

    override fun onDestroyView() {
        web?.let { page ->
            webState = Bundle().also { page.saveState(it) }
            (page.parent as? android.view.ViewGroup)?.removeView(page)
            page.destroy()
        }
        web = null
        super.onDestroyView()
    }

    private fun ImageButton.enable(enabled: Boolean) {
        isEnabled = enabled
        alpha = if (enabled) 1f else 0.4f
    }

    private companion object {
        const val STATE = "web"
    }
}
