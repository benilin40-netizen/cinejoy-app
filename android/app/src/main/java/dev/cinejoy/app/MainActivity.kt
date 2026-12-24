package dev.cinejoy.app

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Rational
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var rootContainer: FrameLayout
    private lateinit var webView: WebView
    private lateinit var errorView: LinearLayout
    private lateinit var retryButton: Button
    private lateinit var fullscreenContainer: FrameLayout
    private lateinit var pipButton: Button
    private lateinit var tvCursorView: TvCursorView

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var originalOrientation: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private var isTvDevice: Boolean = false
    private var lastBackPressMs: Long = 0L
    private var mainFrameFailed: Boolean = false

    private val handler = Handler(Looper.getMainLooper())
    private val hideCursorRunnable = Runnable { tvCursorView.visibility = View.GONE }
    private val hidePipButtonRunnable = Runnable { pipButton.visibility = View.GONE }
    private var dpadHoldCount: Int = 0
    private var lastDpadKey: Int = KeyEvent.KEYCODE_UNKNOWN

    private val startUrl: String = BuildConfig.CINEJOY_URL
    private val appHost: String by lazy { Uri.parse(startUrl).host.orEmpty() }

    private val isInFullscreen: Boolean
        get() = customView != null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.parseColor("#0b0b0f")
        window.navigationBarColor = Color.parseColor("#0b0b0f")
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
        isTvDevice = uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) &&
            !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)

        if (isTvDevice) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }

        setContentView(R.layout.activity_main)

        rootContainer = findViewById(R.id.rootContainer)
        webView = findViewById(R.id.webView)
        errorView = findViewById(R.id.errorView)
        retryButton = findViewById(R.id.retryButton)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        pipButton = findViewById(R.id.pipButton)
        tvCursorView = findViewById(R.id.tvCursorView)

        applySafeAreaInsets()
        configureWebView()

        retryButton.setOnClickListener {
            mainFrameFailed = false
            errorView.visibility = View.GONE
            webView.visibility = View.VISIBLE
            if (webView.url.isNullOrBlank()) {
                webView.loadUrl(startUrl)
            } else {
                webView.reload()
            }
        }

        pipButton.setOnClickListener {
            enterPiPMode()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    isInFullscreen -> exitFullscreen()
                    webView.canGoBack() -> webView.goBack()
                    else -> {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastBackPressMs < 2000L) {
                            finish()
                        } else {
                            lastBackPressMs = now
                            Toast.makeText(
                                this@MainActivity,
                                getString(R.string.exit_confirm),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        })

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl(startUrl)
        }

        if (isTvDevice) {
            showTvCursor()
        }
    }

    private fun applySafeAreaInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            if (isInFullscreen || isInPictureInPictureModeCompat()) {
                webView.setPadding(0, 0, 0, 0)
                errorView.setPadding(0, 0, 0, 0)
            } else {
                webView.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
                )
                errorView.setPadding(
                    systemBars.left + 64,
                    systemBars.top + 32,
                    systemBars.right + 64,
                    systemBars.bottom + 32
                )
            }
            insets
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.setBackgroundColor(Color.parseColor("#0b0b0f"))
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            useWideViewPort = true
            loadWithOverviewMode = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = "$userAgentString CineJoyApp/1.0${if (isTvDevice) " TV" else ""}"
        }

        webView.addJavascriptInterface(NativeBridge(), "CineJoyNative")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url
                val scheme = uri.scheme?.lowercase().orEmpty()
                if (scheme == "http" || scheme == "https") {
                    // Keep CineJoy navigation inside the app; allow subframes freely.
                    if (!request.isForMainFrame || uri.host.equals(appHost, ignoreCase = true)) {
                        return false
                    }
                    // Open external main-frame links in the system browser.
                    return runCatching {
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                        true
                    }.getOrDefault(false)
                }
                return runCatching {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                }.getOrDefault(true)
            }

            override fun onPageStarted(
                view: WebView,
                url: String?,
                favicon: android.graphics.Bitmap?
            ) {
                super.onPageStarted(view, url, favicon)
                mainFrameFailed = false
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                if (!mainFrameFailed) {
                    errorView.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    mainFrameFailed = true
                    webView.visibility = View.GONE
                    errorView.visibility = View.VISIBLE
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (customView != null) {
                    callback.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                originalOrientation = requestedOrientation

                fullscreenContainer.addView(
                    view,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                fullscreenContainer.visibility = View.VISIBLE
                webView.visibility = View.INVISIBLE

                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                hideSystemBars()
                updatePipParams(autoEnter = true)

                if (supportsPip() && !isTvDevice) {
                    showPipButtonTemporarily()
                }
            }

            override fun onHideCustomView() {
                exitFullscreen()
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                val protectedMedia = request.resources.filter {
                    it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                }.toTypedArray()
                if (protectedMedia.isNotEmpty()) {
                    request.grant(protectedMedia)
                } else {
                    request.deny()
                }
            }
        }
    }

    private fun exitFullscreen() {
        val view = customView ?: return
        handler.removeCallbacks(hidePipButtonRunnable)
        pipButton.visibility = View.GONE

        fullscreenContainer.removeView(view)
        fullscreenContainer.visibility = View.GONE
        webView.visibility = View.VISIBLE

        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null

        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requestedOrientation = if (isTvDevice) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            originalOrientation
        }
        showSystemBars()
        updatePipParams(autoEnter = false)
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun showSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun showPipButtonTemporarily() {
        pipButton.visibility = View.VISIBLE
        handler.removeCallbacks(hidePipButtonRunnable)
        handler.postDelayed(hidePipButtonRunnable, 4500L)
    }

    private fun supportsPip(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    private fun isInPictureInPictureModeCompat(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode
    }

    private fun updatePipParams(autoEnter: Boolean) {
        if (!supportsPip()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(autoEnter)
                builder.setSeamlessResizeEnabled(true)
            }
            runCatching { setPictureInPictureParams(builder.build()) }
        }
    }

    private fun enterPiPMode() {
        if (!supportsPip()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setSeamlessResizeEnabled(true)
                    }
                }
                .build()
            pipButton.visibility = View.GONE
            tvCursorView.visibility = View.GONE
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isInFullscreen && supportsPip()) {
            enterPiPMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            pipButton.visibility = View.GONE
            tvCursorView.visibility = View.GONE
            errorView.visibility = View.GONE
            hideSystemBars()
        } else {
            if (isInFullscreen) {
                hideSystemBars()
                if (!isTvDevice) showPipButtonTemporarily()
            } else {
                showSystemBars()
            }
        }
        ViewCompat.requestApplyInsets(rootContainer)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isTvDevice && !isInPictureInPictureModeCompat()) {
            val code = event.keyCode
            if (code == KeyEvent.KEYCODE_MENU && event.action == KeyEvent.ACTION_UP) {
                if (isInFullscreen && supportsPip()) {
                    enterPiPMode()
                } else {
                    showTvCursor()
                }
                return true
            }

            if (code == KeyEvent.KEYCODE_DPAD_UP ||
                code == KeyEvent.KEYCODE_DPAD_DOWN ||
                code == KeyEvent.KEYCODE_DPAD_LEFT ||
                code == KeyEvent.KEYCODE_DPAD_RIGHT
            ) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    if (lastDpadKey == code) {
                        dpadHoldCount = (dpadHoldCount + 1).coerceAtMost(14)
                    } else {
                        lastDpadKey = code
                        dpadHoldCount = 0
                    }
                    val step = (20f + dpadHoldCount * 4f) * resources.displayMetrics.density / 1.5f
                    showTvCursor()
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            if (tvCursorView.cursorY <= step && !isInFullscreen) {
                                webView.scrollBy(0, -140)
                            }
                            tvCursorView.moveBy(0f, -step)
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (tvCursorView.cursorY >= tvCursorView.height - step - 1f && !isInFullscreen) {
                                webView.scrollBy(0, 140)
                            }
                            tvCursorView.moveBy(0f, step)
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> tvCursorView.moveBy(-step, 0f)
                        KeyEvent.KEYCODE_DPAD_RIGHT -> tvCursorView.moveBy(step, 0f)
                    }
                } else if (event.action == KeyEvent.ACTION_UP) {
                    dpadHoldCount = 0
                    lastDpadKey = KeyEvent.KEYCODE_UNKNOWN
                }
                return true
            }

            if ((code == KeyEvent.KEYCODE_DPAD_CENTER ||
                    code == KeyEvent.KEYCODE_ENTER ||
                    code == KeyEvent.KEYCODE_NUMPAD_ENTER) &&
                tvCursorView.visibility == View.VISIBLE
            ) {
                if (event.action == KeyEvent.ACTION_UP) {
                    dispatchVirtualClick(tvCursorView.cursorX, tvCursorView.cursorY)
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (isInFullscreen && !isTvDevice && supportsPip() && ev.action == MotionEvent.ACTION_DOWN) {
            showPipButtonTemporarily()
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun showTvCursor() {
        tvCursorView.visibility = View.VISIBLE
        handler.removeCallbacks(hideCursorRunnable)
        handler.postDelayed(hideCursorRunnable, 4500L)
    }

    private fun dispatchVirtualClick(x: Float, y: Float) {
        val target: View = if (isInFullscreen) fullscreenContainer else webView
        val downTime = SystemClock.uptimeMillis()
        val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val upEvent = MotionEvent.obtain(downTime, downTime + 40L, MotionEvent.ACTION_UP, x, y, 0)
        target.dispatchTouchEvent(downEvent)
        target.dispatchTouchEvent(upEvent)
        downEvent.recycle()
        upEvent.recycle()
        showTvCursor()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onPause() {
        if (!isInPictureInPictureModeCompat()) {
            webView.onPause()
        }
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        customViewCallback?.onCustomViewHidden()
        webView.destroy()
        super.onDestroy()
    }

    inner class NativeBridge {
        @JavascriptInterface
        fun enterPiP() {
            runOnUiThread { enterPiPMode() }
        }

        @JavascriptInterface
        fun isTv(): Boolean = isTvDevice

        @JavascriptInterface
        fun isPiPSupported(): Boolean = supportsPip()
    }
}
