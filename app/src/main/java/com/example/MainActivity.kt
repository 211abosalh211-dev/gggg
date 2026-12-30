package com.example

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.ActionMode
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bridge.AndroidWebBridge
import com.example.ui.CyberSplashOverlay
import com.example.ui.theme.AlMutaaqibTheme
import com.example.ui.theme.CyberBgDark
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var webViewRef: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Prevent screenshots and hide preview in Android Recents switcher
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            AlMutaaqibTheme {
                MutaaqibRootScreen(
                    onWebViewCreated = { webViewRef = it },
                    onExitRequested = { finish() }
                )
            }
        }
    }

    override fun onActionModeStarted(mode: ActionMode?) {
        // Suppress floating context selection popup menu across the app
        mode?.finish()
        super.onActionModeStarted(mode)
    }

    override fun onDestroy() {
        webViewRef?.apply {
            stopLoading()
            removeJavascriptInterface(AndroidWebBridge.BRIDGE_NAME)
            destroy()
        }
        webViewRef = null
        super.onDestroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MutaaqibRootScreen(
    onWebViewCreated: (WebView) -> Unit,
    onExitRequested: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val safePadding = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()

    val topInsetDp = safePadding.calculateTopPadding().value
    val bottomInsetDp = safePadding.calculateBottomPadding().value

    var pageLoaded by remember { mutableStateOf(false) }
    var minSplashElapsed by remember { mutableStateOf(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    val showSplash = !pageLoaded || !minSplashElapsed

    LaunchedEffect(Unit) {
        delay(1150L)
        minSplashElapsed = true
    }

    LaunchedEffect(webViewInstance, pageLoaded, topInsetDp, bottomInsetDp) {
        if (pageLoaded) {
            val topPx = topInsetDp.coerceAtLeast(0f)
            val bottomPx = bottomInsetDp.coerceAtLeast(0f)
            webViewInstance?.evaluateJavascript(
                "if (window.__setSafeArea) { window.__setSafeArea($topPx, $bottomPx); }",
                null
            )
        }
    }

    BackHandler(enabled = true) {
        val wv = webViewInstance
        if (wv == null) {
            onExitRequested()
            return@BackHandler
        }
        wv.evaluateJavascript(
            "(function(){ return window.__handleAndroidBack ? window.__handleAndroidBack() : 'exit'; })()"
        ) { result ->
            val cleanResult = result?.trim()?.trim('"')
            if (cleanResult != "handled") {
                onExitRequested()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewInstance = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBgDark)
            .imePadding()
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("mutaaqib_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(AndroidColor.parseColor("#05080D"))
                    overScrollMode = View.OVER_SCROLL_NEVER
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false

                    // Disable long-press popup / context menu
                    isLongClickable = false
                    isHapticFeedbackEnabled = false
                    setOnLongClickListener { true }

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        @Suppress("DEPRECATION")
                        databaseEnabled = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        allowFileAccess = true
                        allowContentAccess = false
                        // Disable pinch zoom completely
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        textZoom = (100 * density.fontScale.coerceIn(0.9f, 1.15f)).toInt()
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        mediaPlaybackRequiresUserGesture = true
                    }

                    addJavascriptInterface(AndroidWebBridge(context), AndroidWebBridge.BRIDGE_NAME)

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            return !url.startsWith("file:///android_asset/")
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            pageLoaded = true
                            val topPx = topInsetDp.coerceAtLeast(0f)
                            val bottomPx = bottomInsetDp.coerceAtLeast(0f)
                            view?.evaluateJavascript(
                                "if (window.__setSafeArea) { window.__setSafeArea($topPx, $bottomPx); }",
                                null
                            )
                        }
                    }

                    loadUrl("file:///android_asset/index.html")
                    webViewInstance = this
                    onWebViewCreated(this)
                }
            }
        )

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(durationMillis = 360))
        ) {
            CyberSplashOverlay(modifier = Modifier.testTag("splash_overlay"))
        }
    }
}
