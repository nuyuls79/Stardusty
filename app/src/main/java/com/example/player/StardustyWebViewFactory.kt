package com.example.player

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.TvSettings

data class WebViewCallbacks(
    val onPageStarted: (url: String) -> Unit,
    val onPageFinished: (url: String, title: String?) -> Unit,
    val onTitleChanged: (title: String) -> Unit,
    val onProgressChanged: (progress: Int) -> Unit,
    val onNavigationStateChanged: (canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    val onPageError: () -> Unit,
    val onPopupBlocked: () -> Unit,
    val onShowCustomView: (view: View, callback: WebChromeClient.CustomViewCallback) -> Unit,
    val onHideCustomView: () -> Unit,
)

object StardustyWebViewFactory {

    private val blockedHostPatterns = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.com",
        "onclickalgo.com",
        "highperformanceformat.com",
        "profitabledisplaynetwork.com",
        "adcash.com",
        "hilltopads.net",
        "clickadu.com",
        "mgid.com",
        "taboola.com",
        "outbrain.com",
        "syndication.exosrv.com",
        "realsrv.com",
        "betsapi",
        "1xbet",
        "slotgacor",
        "judionline",
    )

    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        context: Context,
        initialSettings: TvSettings,
        popupGuardEnabledProvider: () -> Boolean,
        callbacks: WebViewCallbacks,
    ): WebView {
        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(0xFF070913.toInt())
            isFocusable = true
            isFocusableInTouchMode = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }

        // Enable cookies & third-party cookies for streaming CDNs and player preferences
        runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(webView, true)
        }

        applySettings(webView, initialSettings)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val uri = request?.url ?: return false
                return handleUrlNavigation(view, uri, popupGuardEnabledProvider(), callbacks)
            }

            @Deprecated("Deprecated in Java", ReplaceWith("shouldOverrideUrlLoading(view, request)"))
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                val uri = url?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return false
                return handleUrlNavigation(view, uri, popupGuardEnabledProvider(), callbacks)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank()) {
                    callbacks.onPageStarted(url)
                }
                view?.let {
                    callbacks.onNavigationStateChanged(it.canGoBack(), it.canGoForward())
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectTvOptimizationScript(view)
                view?.let {
                    callbacks.onPageFinished(url ?: it.url.orEmpty(), it.title)
                    callbacks.onNavigationStateChanged(it.canGoBack(), it.canGoForward())
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    callbacks.onPageError()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?,
            ) {
                super.onReceivedError(view, errorCode, description, failingUrl)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                    callbacks.onPageError()
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onProgressChanged(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    callbacks.onTitleChanged(title)
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    callbacks.onShowCustomView(view, callback)
                } else {
                    super.onShowCustomView(view, callback)
                }
            }

            override fun onHideCustomView() {
                callbacks.onHideCustomView()
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                // Prevent popunder ad windows from hijacking the TV screen.
                if (popupGuardEnabledProvider()) {
                    callbacks.onPopupBlocked()
                    return false
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(context)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        subView: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val target = request?.url?.toString()
                        if (!target.isNullOrBlank() && view != null) {
                            view.loadUrl(target)
                        }
                        subView?.destroy()
                        return true
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }
        }

        return webView
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applySettings(webView: WebView, settings: TvSettings) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(true)
            textZoom = settings.textZoomPercent.coerceIn(85, 140)
            userAgentString = settings.userAgentMode.userAgent
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }
    }

    private fun handleUrlNavigation(
        view: WebView?,
        uri: Uri,
        popupGuardEnabled: Boolean,
        callbacks: WebViewCallbacks,
    ): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "http" || scheme == "https") {
            val host = uri.host?.lowercase().orEmpty()
            if (popupGuardEnabled && isBlockedHost(host)) {
                callbacks.onPopupBlocked()
                return true
            }
            return false
        }
        // Block non-web redirect schemes (intent://, market://, etc.) that trap TV remotes
        if (popupGuardEnabled) {
            callbacks.onPopupBlocked()
        }
        return true
    }

    fun isBlockedHost(host: String): Boolean {
        if (host.isBlank()) return false
        return blockedHostPatterns.any { pattern -> host.contains(pattern) }
    }

    private fun injectTvOptimizationScript(webView: WebView?) {
        val js = """
            (function() {
              try {
                if (!document.getElementById('stardusty-tv-style')) {
                  var style = document.createElement('style');
                  style.id = 'stardusty-tv-style';
                  style.textContent = `
                    *:focus { outline: 2px solid #F5C451 !important; outline-offset: 2px !important; }
                    html, body { scroll-behavior: smooth; }
                    video { max-width: 100vw !important; max-height: 100vh !important; }
                  `;
                  (document.head || document.documentElement).appendChild(style);
                }
              } catch(e) {}
            })();
        """.trimIndent()
        webView?.evaluateJavascript(js, null)
    }

    fun dispatchSyntheticTap(targetView: View, x: Float, y: Float) {
        val downTime = SystemClock.uptimeMillis()
        val eventTime = downTime + 20L
        val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val upEvent = MotionEvent.obtain(downTime, eventTime, MotionEvent.ACTION_UP, x, y, 0)
        targetView.dispatchTouchEvent(downEvent)
        targetView.dispatchTouchEvent(upEvent)
        downEvent.recycle()
        upEvent.recycle()
    }

    fun scrollBy(webView: WebView, deltaY: Int) {
        val js = "window.scrollBy({top: $deltaY, behavior: 'smooth'});"
        webView.evaluateJavascript(js, null)
    }

    fun toggleVideoPlayPause(webView: WebView, onResult: (String?) -> Unit) {
        val js = """
            (function() {
              var findVideo = function(doc) {
                var v = doc.querySelector('video');
                if (v) return v;
                var frames = doc.querySelectorAll('iframe');
                for (var i = 0; i < frames.length; i++) {
                  try {
                    var inner = frames[i].contentDocument;
                    if (inner) {
                      var iv = inner.querySelector('video');
                      if (iv) return iv;
                    }
                  } catch(e) {}
                }
                return null;
              };
              var v = findVideo(document);
              if (!v) return 'none';
              if (v.paused) { v.play(); return 'play'; }
              v.pause(); return 'pause';
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { raw ->
            val clean = raw?.trim('"')
            onResult(if (clean == "none" || clean == "null") null else clean)
        }
    }

    fun seekVideoBySeconds(webView: WebView, seconds: Int, onResult: (Boolean) -> Unit) {
        val js = """
            (function() {
              var v = document.querySelector('video');
              if (!v) {
                var frames = document.querySelectorAll('iframe');
                for (var i = 0; i < frames.length; i++) {
                  try {
                    var iv = frames[i].contentDocument && frames[i].contentDocument.querySelector('video');
                    if (iv) { v = iv; break; }
                  } catch(e) {}
                }
              }
              if (!v) return false;
              var next = Math.max(0, v.currentTime + ($seconds));
              if (!isNaN(v.duration) && v.duration > 0) {
                next = Math.min(v.duration, next);
              }
              v.currentTime = next;
              return true;
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { raw ->
            onResult(raw == "true")
        }
    }
}
