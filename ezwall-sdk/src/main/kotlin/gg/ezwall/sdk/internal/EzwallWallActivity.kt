package gg.ezwall.sdk.internal

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import gg.ezwall.sdk.EzwallError
import gg.ezwall.sdk.EzwallErrorCode

internal class EzwallWallActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorContainer: LinearLayout
    private lateinit var baseUrl: String
    private lateinit var wallUrl: String
    private var listenerToken: String? = null
    private var closedNotified = false
    private var openedNotified = false
    private var backCallback: OnBackInvokedCallback? = null

    @Volatile
    private var cachedGaid: String? = null

    @Volatile
    private var activityDestroyed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val incomingWallUrl = intent.getStringExtra(EXTRA_WALL_URL)
        val incomingBaseUrl = intent.getStringExtra(EXTRA_BASE_URL)
        val collectGaid = intent.getBooleanExtra(EXTRA_COLLECT_GAID, true)
        listenerToken = intent.getStringExtra(EXTRA_LISTENER_TOKEN)

        val normalizedBase = incomingBaseUrl?.let { WallUrlBuilder.normalizeBaseUrl(it) }
        if (incomingWallUrl.isNullOrBlank() || normalizedBase == null) {
            notifyError(EzwallErrorCode.INVALID_CONFIG, "Missing Ezwall launch configuration.")
            finish()
            return
        }
        baseUrl = normalizedBase
        wallUrl = incomingWallUrl

        setContentView(buildLayout())
        configureWebView()
        registerBackHandler()

        if (!openedNotified) {
            openedNotified = true
            EzwallSessionStore.get(listenerToken)?.onOpened()
        }

        // Resolve optional GAID off the main thread before loading the wall so
        // window.EzwallAndroid.getGaid() is immediately available during wall bootstrap.
        GaidProvider.fetchAsync(this, collectGaid) { gaid ->
            cachedGaid = gaid
            runOnUiThread {
                if (!activityDestroyed && !isFinishing) {
                    webView.loadUrl(wallUrl)
                }
            }
        }
    }

    private fun buildLayout(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(16), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        val title = TextView(this).apply {
            text = "Rewards"
            setTextColor(Color.parseColor("#183B56"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val closeButton = TextView(this).apply {
            text = "\u2715"
            contentDescription = "Close offerwall"
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#183B56"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            minWidth = dp(44)
            minHeight = dp(44)
            setOnClickListener { finish() }
        }

        topBar.addView(title)
        topBar.addView(closeButton)

        val divider = View(this).apply {
            setBackgroundColor(Color.parseColor("#E5E7EB"))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
        }

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = false
            max = 100
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3))
        }

        val contentFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        }

        errorContainer = buildErrorOverlay()
        contentFrame.addView(webView)
        contentFrame.addView(errorContainer)

        root.addView(topBar)
        root.addView(divider)
        root.addView(progressBar)
        root.addView(contentFrame)

        // Edge-to-edge safe-area support for Android 15/16+ and notched devices.
        root.setOnApplyWindowInsetsListener { view, insets ->
            val topInset: Int
            val bottomInset: Int
            val leftInset: Int
            val rightInset: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                topInset = bars.top
                bottomInset = bars.bottom
                leftInset = bars.left
                rightInset = bars.right
            } else {
                @Suppress("DEPRECATION")
                topInset = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottomInset = insets.systemWindowInsetBottom
                @Suppress("DEPRECATION")
                leftInset = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                rightInset = insets.systemWindowInsetRight
            }
            view.setPadding(leftInset, topInset, rightInset, bottomInset)
            insets
        }
        root.requestApplyInsets()
        return root
    }

    private fun buildErrorOverlay(): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setBackgroundColor(Color.WHITE)
            setPadding(dp(24), dp(24), dp(24), dp(24))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        }

        val heading = TextView(this).apply {
            text = "Could not load offers"
            setTextColor(Color.parseColor("#183B56"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val detail = TextView(this).apply {
            text = "Check your internet connection and try again."
            setTextColor(Color.parseColor("#485865"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(20))
        }

        val retryBg = GradientDrawable().apply {
            setColor(Color.parseColor("#20D472"))
            cornerRadius = dp(12).toFloat()
        }

        val retryButton = Button(this).apply {
            text = "Try again"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = retryBg
            setPadding(dp(24), dp(10), dp(24), dp(10))
            setOnClickListener {
                errorContainer.visibility = View.GONE
                webView.visibility = View.VISIBLE
                progressBar.visibility = View.VISIBLE
                webView.loadUrl(wallUrl)
            }
        }

        box.addView(heading)
        box.addView(detail)
        box.addView(retryButton)
        return box
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        webView.addJavascriptInterface(AndroidBridge(), "EzwallAndroid")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url?.toString() ?: return true
                if (ExternalRedirectGuard.isAllowedExternalRedirect(baseUrl, url)) {
                    openInCustomTabs(url)
                    return true
                }
                if (WallUrlBuilder.isSameOriginWallNavigation(baseUrl, url)) {
                    return false
                }
                if (ExternalRedirectGuard.isSafeHttpsFallback(url)) {
                    openInCustomTabs(url)
                    return true
                }
                return true
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) {
                    showErrorState("Failed to load Ezwall wall (${error.errorCode}).")
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }

            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                if (!isUserGesture || resultMsg == null) return false
                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(this@EzwallWallActivity)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(popupView: WebView, request: WebResourceRequest): Boolean {
                        val target = request.url?.toString()
                        if (ExternalRedirectGuard.isAllowedExternalRedirect(baseUrl, target)
                            || ExternalRedirectGuard.isSafeHttpsFallback(target)
                        ) {
                            openInCustomTabs(target!!)
                        }
                        popupView.destroy()
                        return true
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }
        }
    }

    private fun openInCustomTabs(url: String) {
        val launched = CustomTabLauncher.open(this, url)
        if (!launched) {
            notifyError(EzwallErrorCode.EXTERNAL_BROWSER_UNAVAILABLE, "No browser available to open the offer.")
        }
    }

    private fun showErrorState(reason: String) {
        progressBar.visibility = View.GONE
        webView.visibility = View.GONE
        errorContainer.visibility = View.VISIBLE
        notifyError(EzwallErrorCode.NETWORK_ERROR, reason)
    }

    private fun registerBackHandler() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback { handleBackNavigation() }
            backCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
        }
    }

    @Deprecated("Deprecated in API 33; kept for API 24-32 compatibility")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        handleBackNavigation()
    }

    private fun handleBackNavigation() {
        if (this::webView.isInitialized && webView.visibility == View.VISIBLE && webView.canGoBack()) {
            webView.goBack()
        } else {
            finish()
        }
    }

    override fun onDestroy() {
        activityDestroyed = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            backCallback = null
        }
        if (this::webView.isInitialized) {
            webView.removeJavascriptInterface("EzwallAndroid")
            webView.stopLoading()
            webView.destroy()
        }
        if (isFinishing && !closedNotified) {
            closedNotified = true
            EzwallSessionStore.remove(listenerToken)?.onClosed()
        }
        super.onDestroy()
    }

    private fun notifyError(code: EzwallErrorCode, message: String) {
        EzwallSessionStore.get(listenerToken)?.onError(EzwallError(code, message))
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    /** Narrow JS bridge exposed on window.EzwallAndroid only while on the pinned Ezwall origin. */
    inner class AndroidBridge {
        @JavascriptInterface
        fun getGaid(): String? = cachedGaid

        @JavascriptInterface
        fun openExternalUrl(url: String?) {
            if (!ExternalRedirectGuard.isAllowedExternalRedirect(baseUrl, url)) return
            runOnUiThread {
                if (!activityDestroyed && !isFinishing) {
                    openInCustomTabs(url!!)
                }
            }
        }

        @JavascriptInterface
        fun closeWall() {
            runOnUiThread {
                if (!activityDestroyed && !isFinishing) {
                    finish()
                }
            }
        }
    }

    companion object {
        private const val EXTRA_WALL_URL = "gg.ezwall.sdk.EXTRA_WALL_URL"
        private const val EXTRA_BASE_URL = "gg.ezwall.sdk.EXTRA_BASE_URL"
        private const val EXTRA_COLLECT_GAID = "gg.ezwall.sdk.EXTRA_COLLECT_GAID"
        private const val EXTRA_LISTENER_TOKEN = "gg.ezwall.sdk.EXTRA_LISTENER_TOKEN"

        fun createIntent(
            context: Context,
            wallUrl: String,
            baseUrl: String,
            collectGaid: Boolean,
            listenerToken: String?,
        ): Intent = Intent(context, EzwallWallActivity::class.java).apply {
            putExtra(EXTRA_WALL_URL, wallUrl)
            putExtra(EXTRA_BASE_URL, baseUrl)
            putExtra(EXTRA_COLLECT_GAID, collectGaid)
            if (listenerToken != null) putExtra(EXTRA_LISTENER_TOKEN, listenerToken)
        }
    }
}
