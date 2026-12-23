package com.ls.entertainment.puzzleidol.ui.webimport

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.Toast
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.snackbar.Snackbar
import com.ls.entertainment.puzzleidol.R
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

        val page = binding.web.also { web = it }
        page.settings.javaScriptEnabled = true
        page.settings.domStorageEnabled = true
        page.settings.allowFileAccess = false
        page.settings.allowContentAccess = false

        val back = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() = page.goBack()
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, back)

        page.webViewClient = object : WebViewClient() {
            // Only https pages: no app links, no plain http, no files.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                request.url.scheme != "https"

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                back.isEnabled = view.canGoBack()
                binding.host.text = android.net.Uri.parse(url).host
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

            override fun onPageFinished(view: WebView, url: String) {
                binding.loading.isVisible = false
            }
        }
        val saved = webState ?: savedInstanceState?.getBundle(STATE)
        if (saved == null || page.restoreState(saved) == null) page.loadUrl(args.url)
        binding.host.text = android.net.Uri.parse(args.url).host

        val script = requireContext().assets.open("collect_images.js").bufferedReader().use { it.readText() }
        binding.collectButton.setOnClickListener {
            page.evaluateJavascript(script) { result ->
                if (getView() == null) return@evaluateJavascript
                val urls = pictureUrls(result)
                if (urls.isEmpty()) {
                    Snackbar.make(binding.root, R.string.import_no_pictures, Snackbar.LENGTH_LONG)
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
        web?.let { page -> outState.putBundle(STATE, Bundle().also { page.saveState(it) }) }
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

    private companion object {
        const val STATE = "web"
    }
}
