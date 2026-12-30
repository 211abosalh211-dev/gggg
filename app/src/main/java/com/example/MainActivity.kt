package com.example

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.util.Log
import android.view.ActionMode
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.bridge.AndroidWebBridge
import com.example.ui.CyberSplashOverlay
import com.example.ui.theme.AlMutaaqibTheme
import com.example.ui.theme.CyberBgDark
import com.example.ui.theme.CyberTextMain
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.NeonCyan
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

    override fun onResume() {
        super.onResume()
        webViewRef?.onResume()
    }

    override fun onPause() {
        webViewRef?.onPause()
        super.onPause()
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

private const val APP_ENTRY_URL = "file:///android_asset/index.html"
private const val WEBVIEW_TAG = "MutaaqibWebView"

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
    var loadError by remember { mutableStateOf<String?>(null) }
    var minSplashElapsed by remember { mutableStateOf(false) }
    var splashTimeoutElapsed by remember { mutableStateOf(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    val showSplash = (!pageLoaded && loadError == null && !splashTimeoutElapsed) || !minSplashElapsed

    LaunchedEffect(Unit) {
        delay(1150L)
        minSplashElapsed = true
        delay(2850L)
        splashTimeoutElapsed = true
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
        if (wv == null || loadError != null) {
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
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    visibility = View.VISIBLE
                    setBackgroundColor(AndroidColor.parseColor("#05080D"))
                    overScrollMode = View.OVER_SCROLL_NEVER
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    isFocusable = true
                    isFocusableInTouchMode = true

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
                        useWideViewPort = false
                        loadWithOverviewMode = false
                        allowFileAccess = true
                        allowContentAccess = false
                        // Disable pinch zoom completely
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        textZoom = (100 * density.fontScale.coerceIn(0.9f, 1.15f)).toInt()
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        mediaPlaybackRequiresUserGesture = true
                        defaultTextEncodingName = "UTF-8"
                    }

                    addJavascriptInterface(AndroidWebBridge(context), AndroidWebBridge.BRIDGE_NAME)

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            if (consoleMessage != null) {
                                Log.d(
                                    WEBVIEW_TAG,
                                    "${consoleMessage.messageLevel()}: ${consoleMessage.message()} (${consoleMessage.lineNumber()})"
                                )
                            }
                            return super.onConsoleMessage(consoleMessage)
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            return !url.startsWith("file:///android_asset/")
                        }

                        override fun onPageCommitVisible(view: WebView?, url: String?) {
                            super.onPageCommitVisible(view, url)
                            view?.requestLayout()
                            view?.invalidate()
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            loadError = null
                            pageLoaded = true
                            val topPx = topInsetDp.coerceAtLeast(0f)
                            val bottomPx = bottomInsetDp.coerceAtLeast(0f)
                            view?.evaluateJavascript(
                                """
                                (function() {
                                  if (window.__setSafeArea) { window.__setSafeArea($topPx, $bottomPx); }
                                  if (!document.querySelector('.screen.active')) {
                                    var w = document.getElementById('screen-welcome');
                                    if (w) { w.classList.add('active'); }
                                  }
                                })();
                                """.trimIndent(),
                                null
                            )
                            view?.requestLayout()
                            view?.invalidate()
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                val desc = error?.description?.toString() ?: "تعذر تحميل الواجهة"
                                Log.e(WEBVIEW_TAG, "Main frame load error: $desc")
                                loadError = desc
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            Log.e(WEBVIEW_TAG, "WebView render process gone (didCrash=${detail?.didCrash()})")
                            loadError = "توقف محرك العرض مؤقتاً، اضغط إعادة المحاولة."
                            return true
                        }
                    }

                    loadUrl(APP_ENTRY_URL)
                    webViewInstance = this
                    onWebViewCreated(this)
                }
            }
        )

        if (loadError != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CyberBgDark)
                    .padding(24.dp)
                    .zIndex(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "تعذر عرض واجهة المتعقب",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = CyberTextMain,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = loadError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        loadError = null
                        pageLoaded = false
                        webViewInstance?.loadUrl(APP_ENTRY_URL)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = CyberBgDark
                    ),
                    modifier = Modifier.testTag("retry_webview_button")
                ) {
                    Text(text = "إعادة المحاولة", fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(durationMillis = 360)),
            modifier = Modifier.zIndex(2f)
        ) {
            CyberSplashOverlay(modifier = Modifier.testTag("splash_overlay"))
        }
    }
}
