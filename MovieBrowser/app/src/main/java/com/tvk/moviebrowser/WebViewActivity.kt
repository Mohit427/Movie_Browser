package com.tvk.moviebrowser

import android.os.Bundle
import android.view.KeyEvent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.fragment.app.FragmentActivity

class WebViewActivity : FragmentActivity() {

    companion object {
        const val EXTRA_URL = "extra_url"
        private const val SEEK_SECONDS = 10
    }

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_webview)

        val url = intent.getStringExtra(EXTRA_URL) ?: return
        webView = findViewById(R.id.web_view)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            userAgentString = "Mozilla/5.0 (Linux; Android 10; TV) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = false

            override fun onPageFinished(view: WebView?, url: String?) {
                injectVideoControls()
            }
        }

        webView.isFocusableInTouchMode = true
        webView.requestFocus()
        webView.loadUrl(url)
    }

    private fun injectVideoControls() {
        webView.evaluateJavascript("""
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

                // Unmute as soon as video element appears
                var unmuteTimer = setInterval(function() {
                    var v = findVideo();
                    if (v) {
                        v.muted = false;
                        v.volume = 1.0;
                        clearInterval(unmuteTimer);
                        // Also unmute again if src changes (player reloads)
                        v.addEventListener('loadedmetadata', function() {
                            v.muted = false;
                            v.volume = 1.0;
                        });
                    }
                }, 500);

                // Keep player controls visible by simulating mouse hover near the bottom
                // where subtitle/audio buttons live — fires every 3 seconds
                setInterval(function() {
                    var v = findVideo();
                    if (!v) return;
                    var rect = v.getBoundingClientRect();
                    if (rect.width === 0) return;
                    var cx = rect.left + rect.width / 2;
                    var cy = rect.top + rect.height * 0.92;
                    ['mousemove', 'mouseover', 'mouseenter'].forEach(function(type) {
                        var e = new MouseEvent(type, {
                            bubbles: true, cancelable: true,
                            view: window, clientX: cx, clientY: cy
                        });
                        v.dispatchEvent(e);
                        if (v.parentElement) v.parentElement.dispatchEvent(e);
                    });
                }, 3000);

                window.__tvPlay       = function() { var v = findVideo(); if (v) { v.paused ? v.play() : v.pause(); } };
                window.__tvSeek       = function(s) { var v = findVideo(); if (v) { v.currentTime += s; } };
                window.__tvVol        = function(d) { var v = findVideo(); if (v) { v.volume = Math.min(1, Math.max(0, v.volume + d)); } };
                window.__tvShowCtrls  = function() {
                    var v = findVideo();
                    if (!v) return;
                    var rect = v.getBoundingClientRect();
                    var cx = rect.left + rect.width / 2;
                    var cy = rect.top + rect.height * 0.92;
                    var e = new MouseEvent('mousemove', {
                        bubbles: true, cancelable: true,
                        view: window, clientX: cx, clientY: cy
                    });
                    v.dispatchEvent(e);
                    if (v.parentElement) v.parentElement.dispatchEvent(e);
                    document.dispatchEvent(e);
                };
            })();
        """.trimIndent(), null)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                webView.evaluateJavascript("window.__tvPlay()", null)
                true
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                webView.evaluateJavascript("window.__tvSeek($SEEK_SECONDS)", null)
                true
            }
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                webView.evaluateJavascript("window.__tvSeek(-$SEEK_SECONDS)", null)
                true
            }
            // OK/Select button shows controls so remote can navigate to subtitle/audio buttons
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> {
                webView.evaluateJavascript("window.__tvShowCtrls()", null)
                // Also pass the event through so focused buttons can be clicked
                super.onKeyDown(keyCode, event)
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                webView.evaluateJavascript("window.__tvVol(0.1)", null)
                true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                webView.evaluateJavascript("window.__tvVol(-0.1)", null)
                true
            }
            // D-pad left/right passed through so remote can navigate player control buttons
            else -> super.onKeyDown(keyCode, event)
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
