package com.example.preview

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.GameProject
import com.example.data.model.ProjectJsonCodec
import org.json.JSONObject

data class Preview3DHudInfo(
    val fps: Int = 0,
    val objectCount: Int = 0,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerZ: Float = 0f,
    val renderMode: String = "Initializing...",
)

class Preview3DController {
    internal var webView: WebView? = null

    fun setInput(dx: Float, dz: Float, sprint: Boolean) {
        eval("window.setInput(${dx.coerceIn(-1f, 1f)}, ${dz.coerceIn(-1f, 1f)}, $sprint);")
    }

    fun triggerJump() {
        eval("window.triggerJump();")
    }

    fun resetCamera() {
        eval("window.resetCamera();")
    }

    fun zoom(delta: Float) {
        eval("window.zoomCamera($delta);")
    }

    fun setCameraMode(modeName: String) {
        eval("window.setCameraMode(${JSONObject.quote(modeName)});")
    }

    fun restartPlay() {
        eval("window.restartPlay();")
    }

    fun setPaused(paused: Boolean) {
        eval("window.setPaused($paused);")
    }

    internal fun eval(js: String) {
        webView?.post {
            webView?.evaluateJavascript(js, null)
        }
    }
}

private class RestrictedForgeBridge(
    private val onReady: (String) -> Unit,
    private val onSelect: (String) -> Unit,
    private val onHud: (Preview3DHudInfo) -> Unit,
    private val onErr: (String) -> Unit,
) {
    @JavascriptInterface
    fun onEngineReady(mode: String) {
        onReady(mode)
    }

    @JavascriptInterface
    fun onObjectSelected(id: String) {
        onSelect(id)
    }

    @JavascriptInterface
    fun onHudUpdate(json: String) {
        runCatching {
            val o = JSONObject(json)
            onHud(
                Preview3DHudInfo(
                    fps = o.optInt("fps", 0),
                    objectCount = o.optInt("objects", 0),
                    playerX = o.optDouble("px", 0.0).toFloat(),
                    playerY = o.optDouble("py", 0.0).toFloat(),
                    playerZ = o.optDouble("pz", 0.0).toFloat(),
                    renderMode = o.optString("mode", "WebGL"),
                )
            )
        }
    }

    @JavascriptInterface
    fun onEngineError(message: String) {
        onErr(message)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Preview3DWebView(
    project: GameProject,
    selectedObjectId: String?,
    showGrid: Boolean,
    playMode: Boolean,
    paused: Boolean,
    controller: Preview3DController,
    onObjectSelected: (String) -> Unit,
    onHudUpdate: (Preview3DHudInfo) -> Unit,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var ready by remember { mutableStateOf(false) }
    val latestOnSelect by rememberUpdatedState(onObjectSelected)
    val latestOnHud by rememberUpdatedState(onHudUpdate)
    val latestOnError by rememberUpdatedState(onError)
    val jsonPayload = remember(project) { ProjectJsonCodec.toJson(project) }

    val webViewRef = remember { mutableStateOf<WebView?>(null) }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                // Hardened WebView sandbox: no file/content access, no popups, restricted JS bridge.
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptCanOpenWindowsAutomatically = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    setSupportZoom(false)
                }
                setBackgroundColor(android.graphics.Color.parseColor("#0A0D14"))
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                addJavascriptInterface(
                    RestrictedForgeBridge(
                        onReady = { mode ->
                            post {
                                ready = true
                                latestOnHud(Preview3DHudInfo(renderMode = mode))
                            }
                        },
                        onSelect = { id ->
                            post { if (id.isNotBlank()) latestOnSelect(id) }
                        },
                        onHud = { hud -> post { latestOnHud(hud) } },
                        onErr = { err -> post { latestOnError(err) } },
                    ),
                    "ForgeBridge"
                )
                val html = ctx.assets.open("preview3d.html").bufferedReader().use { it.readText() }
                loadDataWithBaseURL("https://local.gameforge/", html, "text/html", "UTF-8", null)
                controller.webView = this
                webViewRef.value = this
            }
        }
    )

    LaunchedEffect(ready, jsonPayload) {
        if (ready) {
            val quoted = JSONObject.quote(jsonPayload)
            controller.eval("window.loadProjectJson($quoted);")
        }
    }
    LaunchedEffect(ready, selectedObjectId) {
        if (ready) {
            controller.eval("window.setSelectedObject(${JSONObject.quote(selectedObjectId.orEmpty())});")
        }
    }
    LaunchedEffect(ready, showGrid) {
        if (ready) {
            controller.eval("window.setShowGrid($showGrid);")
        }
    }
    LaunchedEffect(ready, playMode) {
        if (ready) {
            controller.eval("window.setPlayMode($playMode);")
        }
    }
    LaunchedEffect(ready, paused) {
        if (ready) {
            controller.eval("window.setPaused($paused);")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.webView = null
            webViewRef.value?.apply {
                removeJavascriptInterface("ForgeBridge")
                stopLoading()
                destroy()
            }
        }
    }
}
