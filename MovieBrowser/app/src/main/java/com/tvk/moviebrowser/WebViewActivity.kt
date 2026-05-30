package com.tvk.moviebrowser

import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.fragment.app.FragmentActivity

/**
 * Full-screen WebView player activity optimised for Android TV / 10-foot UI.
 *
 * Features:
 *  1. Immersive full-screen mode (no system bars).
 *  2. Auto-hide player overlay: any D-pad key shows it; hides after 4 s idle.
 *  3. Native play/pause, rewind, forward buttons in overlay (D-pad navigable).
 *  4. Full D-pad / media-key mapping via [onKeyDown].
 *  5. Stream-load timeout (15 s) → "Stream Unavailable" dialog → finish().
 *  6. HTTP 404 / connection error → same dialog.
 *  7. JavaScript bridge: __tvPlay, __tvSeek, __tvVol, __tvShowCtrls.
 */
class WebViewActivity : FragmentActivity() {

    companion object {
        const val EXTRA_URL = "extra_url"
        private const val SEEK_SECONDS   = 10
        private const val OVERLAY_HIDE_DELAY_MS = 4_000L
        private const val LOAD_TIMEOUT_MS       = 15_000L
    }

    // ── Views ─────────────────────────────────────────────────────────────────

    private lateinit var webView:       WebView
    private lateinit var playerOverlay: LinearLayout
    private lateinit var btnPlayPause:  ImageButton
    private lateinit var btnRewind:     ImageButton
    private lateinit var btnForward:    ImageButton

    // ── State ─────────────────────────────────────────────────────────────────

    private val uiHandler = Handler(Looper.getMainLooper())
    private var isPlaying    = true        // optimistic assumption
    private var overlayShown = false
    private var pageLoaded   = false
    private var errorShown   = false

    // Runnable that hides the overlay after OVERLAY_HIDE_DELAY_MS of inactivity
    private val hideOverlayRunnable = Runnable { hideOverlay() }

    // Runnable fired if the page has not finished loading within LOAD_TIMEOUT_MS
    private val loadTimeoutRunnable = Runnable {
        if (!pageLoaded && !errorShown) {
            errorShown = true
            showStreamUnavailableDialog(getString(R.string.error_load_timeout))
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Full-screen immersive (no status/nav bars on TV)
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
          or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
          or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )

        setContentView(R.layout.activity_webview)

        // 2. Bind views
        webView       = findViewById(R.id.web_view)
        playerOverlay = findViewById(R.id.player_overlay)
        btnPlayPause  = findViewById(R.id.btn_play_pause)
        btnRewind     = findViewById(R.id.btn_rewind)
        btnForward    = findViewById(R.id.btn_forward)

        // 3. Validate URL
        val url = intent.getStringExtra(EXTRA_URL)
        if (url.isNullOrBlank()) {
            showStreamUnavailableDialog(getString(R.string.error_stream_unavailable_msg))
            return
        }

        // 4. Wire overlay button click listeners
        btnPlayPause.setOnClickListener  { jsTogglePlay() }
        btnRewind.setOnClickListener     { jsSeek(-SEEK_SECONDS) }
        btnForward.setOnClickListener    { jsSeek(SEEK_SECONDS)  }

        // 5. Configure WebView
        configureWebView()

        // 6. Start loading + arm the 15-second timeout
        webView.loadUrl(url)
        uiHandler.postDelayed(loadTimeoutRunnable, LOAD_TIMEOUT_MS)
    }

    override fun onDestroy() {
        super.onDestroy()
        uiHandler.removeCallbacksAndMessages(null)
        webView.stopLoading()
        webView.destroy()
    }

    // ── WebView setup ─────────────────────────────────────────────────────────

    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled             = true
            domStorageEnabled             = true
            mediaPlaybackRequiresUserGesture = false
            userAgentString = "Mozilla/5.0 (Linux; Android 10; TV) " +
                "AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36"
        }

        webView.isFocusable           = true
        webView.isFocusableInTouchMode = true
        webView.requestFocus()

        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView, request: WebResourceRequest
            ) = false            // let the WebView handle all navigation itself

            override fun onPageFinished(view: WebView?, url: String?) {
                pageLoaded = true
                // Cancel the load-timeout watchdog
                uiHandler.removeCallbacks(loadTimeoutRunnable)
                injectVideoControls()
            }

            /** HTTP-level errors (e.g. 404, 503) */
            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                val status = errorResponse?.statusCode ?: return
                // Only surface errors for the main frame URL, not sub-resources
                if (request?.isForMainFrame == true && status >= 400 && !errorShown) {
                    errorShown = true
                    uiHandler.removeCallbacks(loadTimeoutRunnable)
                    showStreamUnavailableDialog(getString(R.string.error_stream_unavailable_msg))
                }
            }

            /** Network / SSL / connection errors */
            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true && !errorShown) {
                    errorShown = true
                    uiHandler.removeCallbacks(loadTimeoutRunnable)
                    showStreamUnavailableDialog(getString(R.string.error_network))
                }
            }
        }
    }

    // ── JavaScript injection ──────────────────────────────────────────────────

    /**
     * Injected once after [onPageFinished].
     * Exposes: __tvPlay, __tvSeek(s), __tvVol(delta), __tvShowCtrls.
     * Also unmutes the video and keeps the player's own overlay controls alive.
     */
    private fun injectVideoControls() {
        val js = """
            (function() {
                function findVideo() {
                    var v = document.querySelector('video');
                    if (v) return v;
                    var frames = document.querySelectorAll('iframe');
                    for (var i = 0; i < frames.length; i++) {
                        try {
                            v = frames[i].contentDocument.querySelector('video');
                            if (v) return v;
                        } catch(e) {}
                    }
                    return null;
                }

                // Unmute as soon as the video element appears
                var unmuteTimer = setInterval(function() {
                    var v = findVideo();
                    if (v) {
                        v.muted  = false;
                        v.volume = 1.0;
                        clearInterval(unmuteTimer);
                        v.addEventListener('loadedmetadata', function() {
                            v.muted  = false;
                            v.volume = 1.0;
                        });
                    }
                }, 500);

                // Simulate mouse movement near the bottom of the video every 3 s
                // so the third-party player keeps its own subtitle/audio buttons visible
                setInterval(function() {
                    var v = findVideo();
                    if (!v) return;
                    var rect = v.getBoundingClientRect();
                    if (rect.width === 0) return;
                    var cx = rect.left + rect.width  / 2;
                    var cy = rect.top  + rect.height * 0.92;
                    ['mousemove', 'mouseover', 'mouseenter'].forEach(function(type) {
                        var e = new MouseEvent(type, {
                            bubbles: true, cancelable: true,
                            view: window, clientX: cx, clientY: cy
                        });
                        v.dispatchEvent(e);
                        if (v.parentElement) v.parentElement.dispatchEvent(e);
                    });
                }, 3000);

                // ── Public API ──────────────────────────────────────────────
                window.__tvPlay = function() {
                    var v = findVideo();
                    if (v) { v.paused ? v.play() : v.pause(); }
                };
                window.__tvSeek = function(s) {
                    var v = findVideo();
                    if (v) { v.currentTime = Math.max(0, v.currentTime + s); }
                };
                window.__tvVol = function(d) {
                    var v = findVideo();
                    if (v) { v.volume = Math.min(1, Math.max(0, v.volume + d)); }
                };
                window.__tvShowCtrls = function() {
                    var v = findVideo();
                    if (!v) return;
                    var rect = v.getBoundingClientRect();
                    var cx = rect.left + rect.width  / 2;
                    var cy = rect.top  + rect.height * 0.92;
                    ['mousemove', 'mouseover', 'mouseenter'].forEach(function(type) {
                        var e = new MouseEvent(type, {
                            bubbles: true, cancelable: true,
                            view: window, clientX: cx, clientY: cy
                        });
                        v.dispatchEvent(e);
                        if (v.parentElement) v.parentElement.dispatchEvent(e);
                        document.dispatchEvent(e);
                    });
                };
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    // ── D-pad / remote key handling ───────────────────────────────────────────

    /**
     * Central D-pad + media-key router.
     *
     * Any directional or media key:
     *   1. Shows (or resets the timer of) the player overlay.
     *   2. Dispatches the appropriate action.
     *
     * Key mapping:
     *   MEDIA_PLAY_PAUSE / MEDIA_PLAY / MEDIA_PAUSE  → toggle play/pause
     *   DPAD_CENTER / ENTER                          → show overlay, focus Play/Pause
     *   MEDIA_FAST_FORWARD                           → seek +10 s
     *   MEDIA_REWIND                                 → seek −10 s
     *   DPAD_UP                                      → volume +10 %
     *   DPAD_DOWN                                    → volume −10 %
     *   DPAD_LEFT / DPAD_RIGHT                       → pass-through (navigate
     *                                                  the player's own controls)
     *   BACK                                         → goBack or finish
     *   All others                                   → pass-through to super
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // Every key press resets the overlay auto-hide timer
        showOverlay()

        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                jsTogglePlay()
                true
            }

            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> {
                // If overlay is already showing and Play/Pause has focus → toggle
                if (overlayShown && btnPlayPause.hasFocus()) {
                    jsTogglePlay()
                    true
                } else {
                    // Just showing overlay / granting focus is enough; pass through
                    // so Leanback rows / WebView can also act on ENTER
                    super.onKeyDown(keyCode, event)
                }
            }

            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                jsSeek(SEEK_SECONDS)
                true
            }

            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                jsSeek(-SEEK_SECONDS)
                true
            }

            KeyEvent.KEYCODE_DPAD_UP -> {
                webView.evaluateJavascript("window.__tvVol(0.1)", null)
                true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                webView.evaluateJavascript("window.__tvVol(-0.1)", null)
                true
            }

            // LEFT/RIGHT passed through: lets the remote navigate the player's
            // own subtitle / audio selection menus inside the WebView
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT -> super.onKeyDown(keyCode, event)

            else -> super.onKeyDown(keyCode, event)
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    // ── Overlay show / hide ───────────────────────────────────────────────────

    /**
     * Make the player overlay visible and (re)start the 4-second idle timer.
     * The first call animates alpha 0→1; subsequent calls within the window
     * just reset the timer.
     */
    private fun showOverlay() {
        uiHandler.removeCallbacks(hideOverlayRunnable)

        if (!overlayShown) {
            overlayShown = true
            playerOverlay.visibility = View.VISIBLE
            playerOverlay.animate()
                .alpha(1f)
                .setDuration(200)
                .start()

            // Show the WebView's own player controls too
            webView.evaluateJavascript("window.__tvShowCtrls && window.__tvShowCtrls()", null)

            // Grant D-pad focus to the Play/Pause button
            btnPlayPause.requestFocus()
        }

        // (Re)arm the hide timer
        uiHandler.postDelayed(hideOverlayRunnable, OVERLAY_HIDE_DELAY_MS)
    }

    /**
     * Fade the overlay out and return focus to the WebView.
     */
    private fun hideOverlay() {
        overlayShown = false
        playerOverlay.animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction {
                playerOverlay.visibility = View.GONE
                webView.requestFocus()
            }
            .start()
    }

    // ── JavaScript call wrappers ──────────────────────────────────────────────

    private fun jsTogglePlay() {
        webView.evaluateJavascript("window.__tvPlay()", null)
        // Optimistically flip the icon
        isPlaying = !isPlaying
        btnPlayPause.setImageResource(
            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        )
    }

    private fun jsSeek(seconds: Int) {
        webView.evaluateJavascript("window.__tvSeek($seconds)", null)
    }

    // ── Error dialog ──────────────────────────────────────────────────────────

    /**
     * Shows a blocking dialog with [message] and an OK button that calls
     * [finish] so the user returns to the search screen.
     */
    private fun showStreamUnavailableDialog(message: String) {
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle(R.string.error_stream_unavailable)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton(R.string.btn_ok) { dialog, _ ->
                dialog.dismiss()
                finish()    // back to SearchActivity / SearchFragment
            }
            .show()
    }
}
