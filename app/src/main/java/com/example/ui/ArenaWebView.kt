package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import java.io.IOException

class ArenaWebViewController {
    private var webView: WebView? = null

    fun attach(wv: WebView) {
        webView = wv
    }

    fun detach() {
        webView = null
    }

    fun eval(js: String) {
        val wv = webView ?: return
        wv.post { wv.evaluateJavascript(js, null) }
    }

    fun applyConfig(configJson: String) {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.applyConfig(${quoteJs(configJson)});")
    }

    fun setLobbyOffset(offset: Float) {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.setLobbyOffset($offset);")
    }

    fun rotateLobby(dx: Float) {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.rotateLobby($dx);")
    }

    fun startMatch(matchConfigJson: String) {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.startMatch(${quoteJs(matchConfigJson)});")
    }

    fun resumeMatch() {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.resumeMatch();")
    }

    fun quitToLobby() {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.quitToLobby();")
    }

    fun pauseFromBack() {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.pauseFromBack();")
    }

    fun updateRemotePeers(peersJson: String) {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.updateRemotePeers(${quoteJs(peersJson)});")
    }

    fun applyRemoteDamage(damage: Int, ax: Float, az: Float) {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.applyRemoteDamage($damage, $ax, $az);")
    }

    fun spawnRemoteShot(shotJson: String) {
        eval("window.AR_BRIDGE && window.AR_BRIDGE.spawnRemoteShot(${quoteJs(shotJson)});")
    }

    private fun quoteJs(raw: String): String {
        val escaped = raw
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")
        return "\"$escaped\""
    }
}

interface EngineBridgeListener {
    fun onEngineReady()
    fun onMatchPause()
    fun onMatchEnd(resultJson: String)
    fun onMatchQuit()
    fun onLocalPlayerState(stateJson: String)
    fun onLocalShot(shotJson: String)
}

private class JsAndroidBridge(private val listener: EngineBridgeListener) {
    @JavascriptInterface
    fun onEngineReady() {
        listener.onEngineReady()
    }

    @JavascriptInterface
    fun onMatchPause() {
        listener.onMatchPause()
    }

    @JavascriptInterface
    fun onMatchEnd(resultJson: String) {
        listener.onMatchEnd(resultJson)
    }

    @JavascriptInterface
    fun onMatchQuit() {
        listener.onMatchQuit()
    }

    @JavascriptInterface
    fun onLocalPlayerState(stateJson: String) {
        listener.onLocalPlayerState(stateJson)
    }

    @JavascriptInterface
    fun onLocalShot(shotJson: String) {
        listener.onLocalShot(shotJson)
    }
}

private const val ASSET_ORIGIN = "https://appassets.androidplatform.net/"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ArenaWebView(
    controller: ArenaWebViewController,
    listener: EngineBridgeListener,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.parseColor("#150B3A"))
                setLayerType(View.LAYER_TYPE_HARDWARE, null)

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                }

                webChromeClient = WebChromeClient()
                webViewClient = AssetInterceptWebViewClient(context.applicationContext)
                addJavascriptInterface(JsAndroidBridge(listener), "AndroidBridge")
                controller.attach(this)
                loadUrl("${ASSET_ORIGIN}engine.html")
            }
        },
        onRelease = { webView ->
            controller.detach()
            webView.destroy()
        }
    )
}

private class AssetInterceptWebViewClient(private val appContext: Context) : WebViewClient() {

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        val url = request?.url ?: return null
        if (url.scheme != "https" || url.host != "appassets.androidplatform.net") {
            return super.shouldInterceptRequest(view, request)
        }
        val rawPath = url.path?.trimStart('/').orEmpty().ifEmpty { "engine.html" }
        return try {
            val stream = appContext.assets.open(rawPath)
            val mime = guessMimeType(rawPath)
            WebResourceResponse(
                mime,
                if (mime.startsWith("text/") || mime == "application/javascript") "UTF-8" else null,
                200,
                "OK",
                mapOf(
                    "Access-Control-Allow-Origin" to "*",
                    "Cache-Control" to "no-cache"
                ),
                stream
            )
        } catch (_: IOException) {
            WebResourceResponse(
                "text/plain",
                "UTF-8",
                404,
                "Not Found",
                mapOf("Access-Control-Allow-Origin" to "*"),
                java.io.ByteArrayInputStream(ByteArray(0))
            )
        }
    }

    private fun guessMimeType(path: String): String = when {
        path.endsWith(".html", true) -> "text/html"
        path.endsWith(".js", true) -> "application/javascript"
        path.endsWith(".css", true) -> "text/css"
        path.endsWith(".glb", true) -> "model/gltf-binary"
        path.endsWith(".gltf", true) -> "model/gltf+json"
        path.endsWith(".ogg", true) -> "audio/ogg"
        path.endsWith(".png", true) -> "image/png"
        path.endsWith(".jpg", true) -> "image/jpeg"
        path.endsWith(".json", true) -> "application/json"
        else -> "application/octet-stream"
    }
}
