package com.royalchess.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.WebViewAssetLoader
import com.royalchess.chess.Move
import com.royalchess.chess.Position
import kotlinx.coroutines.delay

private fun hex(c: Color): String = String.format("#%06X", c.toArgb() and 0xFFFFFF)

private fun stateJson(
    position: Position, theme: BoardTheme, flipped: Boolean, selected: Int, targets: Set<Int>,
    lastMove: Move?, arrows: List<BoardArrow>, anim: MoveAnim?, checkSquare: Int,
): String = buildString {
    append("{\"b\":[")
    for (i in 0 until 64) { if (i > 0) append(','); append(position.b[i]) }
    append("],\"flip\":").append(flipped)
    append(",\"sel\":").append(selected)
    append(",\"tg\":[").append(targets.joinToString(",")).append("]")
    append(",\"lm\":").append(lastMove?.let { "[${it.from},${it.to}]" } ?: "null")
    append(",\"chk\":").append(checkSquare)
    append(",\"ar\":[").append(arrows.joinToString(",") { "[${it.from},${it.to},\"${hex(it.color)}\",${it.color.alpha}]" }).append("]")
    append(",\"an\":").append(
        anim?.let { "{\"id\":${it.id.toInt()},\"from\":${it.move.from},\"to\":${it.move.to},\"piece\":${it.piece},\"cap\":${it.captured}}" } ?: "null",
    )
    append(",\"th\":{\"id\":\"").append(theme.id).append("\"")
    append(",\"l\":\"").append(hex(theme.light)).append("\",\"d\":\"").append(hex(theme.dark)).append("\"")
    append(",\"fo\":\"").append(hex(theme.frameOuter)).append("\",\"fi\":\"").append(hex(theme.frameInner)).append("\"")
    append(",\"wf\":\"").append(hex(theme.whiteFill)).append("\",\"bf\":\"").append(hex(theme.blackFill)).append("\"")
    append(",\"ac\":\"").append(hex(theme.accent)).append("\"}}")
}

class Bridge(
    private val onReadyCb: () -> Unit,
    private val onTapCb: (Int) -> Unit,
    private val onDoneCb: (Int) -> Unit,
    private val onFailCb: (String) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface fun ready() { main.post { onReadyCb() } }
    @JavascriptInterface fun onTap(sq: Int) { main.post { onTapCb(sq) } }
    @JavascriptInterface fun animDone(id: Int) { main.post { onDoneCb(id) } }
    @JavascriptInterface fun fail(msg: String) { main.post { onFailCb(msg) } }
    @JavascriptInterface fun log(msg: String) { Log.d("Board3D", msg) }
}

/** Real 3D board (three.js inside a WebView). Same contract as [BoardView]. */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun Board3DView(
    position: Position,
    theme: BoardTheme,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    selected: Int = -1,
    targets: Set<Int> = emptySet(),
    lastMove: Move? = null,
    arrows: List<BoardArrow> = emptyList(),
    anim: MoveAnim? = null,
    onAnimDone: (Long) -> Unit = {},
    checkSquare: Int = -1,
    onSquareTap: (Int) -> Unit = {},
    onFailed: () -> Unit = {},
) {
    val context = LocalContext.current
    val tapState = rememberUpdatedState(onSquareTap)
    val doneState = rememberUpdatedState(onAnimDone)
    val failState = rememberUpdatedState(onFailed)
    val animState = rememberUpdatedState(anim)
    var ready by remember { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            setOnTouchListener { v, _ -> v.parent?.requestDisallowInterceptTouchEvent(true); false }
            val loader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .build()
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    loader.shouldInterceptRequest(request.url)
            }
            addJavascriptInterface(
                Bridge(
                    onReadyCb = { ready = true },
                    onTapCb = { tapState.value(it) },
                    onDoneCb = { id -> animState.value?.let { if (it.id.toInt() == id) doneState.value(it.id) } },
                    onFailCb = { failState.value() },
                ),
                "Android",
            )
            loadUrl("https://appassets.androidplatform.net/assets/board3d/index.html")
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) webView.onPause()
            if (e == Lifecycle.Event.ON_RESUME) webView.onResume()
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            webView.removeJavascriptInterface("Android")
            webView.destroy()
        }
    }

    val json = remember(position, theme, flipped, selected, targets, lastMove, arrows, anim, checkSquare) {
        stateJson(position, theme, flipped, selected, targets, lastMove, arrows, anim, checkSquare)
    }
    LaunchedEffect(json, ready) {
        if (ready) webView.evaluateJavascript("window.B3D && window.B3D.setState($json)", null)
    }
    // Safety net: never leave the game blocked if the page does not report the end of an animation.
    LaunchedEffect(anim?.id) {
        val a = anim ?: return@LaunchedEffect
        delay(1400)
        doneState.value(a.id)
    }

    AndroidView(factory = { webView }, modifier = modifier)
}

/**
 * One entry point for every screen. mode: 0 = flat 2D, 1 = 2.5D (projected canvas), 2 = real 3D (WebView).
 * With [fillSpace] the board uses all the room it is given (game screen); otherwise it is sized by width.
 */
@Composable
fun BoardSurface(
    mode: Int,
    tilt: Float,
    position: Position,
    theme: BoardTheme,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    selected: Int = -1,
    targets: Set<Int> = emptySet(),
    lastMove: Move? = null,
    arrows: List<BoardArrow> = emptyList(),
    anim: MoveAnim? = null,
    onAnimDone: (Long) -> Unit = {},
    checkSquare: Int = -1,
    showCoords: Boolean = true,
    fillSpace: Boolean = false,
    onSquareTap: (Int) -> Unit = {},
) {
    var failed by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        if (mode == 2 && !failed) {
            val m = if (fillSpace) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(0.92f)
            Board3DView(
                position, theme, m, flipped, selected, targets, lastMove, arrows, anim, onAnimDone,
                checkSquare, onSquareTap, onFailed = { failed = true },
            )
        } else {
            val t = if (mode == 2) 0.85f else tilt
            val aspect = 1f / (1f - 0.2835f * t)
            val w = if (fillSpace && constraints.hasBoundedHeight) minOf(maxWidth, maxHeight * aspect) else maxWidth
            BoardView(
                position, theme, t, Modifier.width(w), flipped, selected, targets, lastMove, arrows, anim,
                onAnimDone, checkSquare, showCoords, onSquareTap,
            )
        }
    }
}
