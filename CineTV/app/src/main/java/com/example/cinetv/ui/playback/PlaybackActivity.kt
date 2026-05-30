package com.example.cinetv.ui.playback

import android.annotation.SuppressLint
import android.net.http.SslError
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.cinetv.theme.CineTVTheme
import com.example.cinetv.theme.DarkBackground
import com.example.cinetv.theme.NetflixRed
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PlaybackActivity : ComponentActivity() {

    companion object {
        const val EXTRA_URL   = "extra_url"
        const val EXTRA_TITLE = "extra_title"
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on while playing
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Full-screen immersive for TV / media playback
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )

        val url = intent.getStringExtra(EXTRA_URL) ?: ""

        setContent {
            CineTVTheme {
                PlaybackScreen(url = url, onBack = ::finish)
            }
        }
    }
}

/**
 * Full-screen WebView for vidsrc.to embed player.
 * URL pattern: https://vidsrc.to/embed/movie/{imdbId}
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlaybackScreen(url: String, onBack: () -> Unit) {
    var isLoading by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        AndroidView(
            factory = { context ->
                val webView = WebView(context)
                webView.apply {
                    // Hardware acceleration for smooth video
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)

                    settings.apply {
                        javaScriptEnabled                = true
                        domStorageEnabled                = true
                        @Suppress("DEPRECATION")
                        databaseEnabled                  = true
                        mediaPlaybackRequiresUserGesture = false
                        loadWithOverviewMode             = true
                        useWideViewPort                  = true
                        allowFileAccess                  = true
                        allowContentAccess               = true
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs      = true
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = true
                        @Suppress("DEPRECATION")
                        mixedContentMode                 = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        // Spoof a modern Chrome desktop UA for maximum site compatibility
                        userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                            "AppleWebKit/537.36 (KHTML, like Gecko) " +
                            "Chrome/124.0.0.0 Safari/537.36"
                        setSupportZoom(false)
                        builtInZoomControls  = false
                        displayZoomControls  = false
                        // Enable autoplay on HTML5 video
                        @Suppress("DEPRECATION")
                        setPluginState(WebSettings.PluginState.ON)
                    }

                    // Accept all cookies (required for vidsrc.to player state)
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(webView, true)
                    }

                    // Full-screen video support
                    val fullscreenContainer = FrameLayout(context).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        visibility = View.GONE
                    }
                    (context as? android.app.Activity)?.addContentView(
                        fullscreenContainer,
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )

                    webChromeClient = object : WebChromeClient() {
                        private var customView: View? = null
                        private var customViewCallback: CustomViewCallback? = null

                        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                            customView = view
                            customViewCallback = callback
                            fullscreenContainer.addView(view)
                            fullscreenContainer.visibility = View.VISIBLE
                            this@apply.visibility = View.GONE
                        }

                        override fun onHideCustomView() {
                            fullscreenContainer.visibility = View.GONE
                            fullscreenContainer.removeView(customView)
                            this@apply.visibility = View.VISIBLE
                            customViewCallback?.onCustomViewHidden()
                            customView = null
                        }

                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            if (newProgress == 100) isLoading = false
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ) = false  // let WebView handle all navigation internally

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            // Inject JS to trigger video autoplay after page is ready
                            view?.evaluateJavascript(
                                """
                                (function() {
                                    var videos = document.querySelectorAll('video');
                                    videos.forEach(function(v) { v.play(); });
                                })();
                                """.trimIndent(), null
                            )
                        }

                        @Suppress("DEPRECATION")
                        override fun onReceivedSslError(
                            view: WebView?,
                            handler: SslErrorHandler?,
                            error: SslError?
                        ) {
                            // Allow SSL errors for CDN content on streaming sites
                            handler?.proceed()
                        }
                    }

                    if (url.isNotEmpty()) loadUrl(url)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Spinner while page loads
        if (isLoading) {
            CircularProgressIndicator(
                color    = NetflixRed,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Back button overlay (top-left)
        IconButton(
            onClick  = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Icon(
                imageVector        = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint               = Color.White
            )
        }
    }
}
