package dev.betterdsget.ui.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private val bareSchemes = listOf("magnet:", "ed2k:", "thunder:", "flashget:", "qqdl:", "mailto:", "data:", "about:", "tel:")
private val ipv4Pattern = Regex("""\d{1,3}(\.\d{1,3}){3}""")

/** Bare hosts get a scheme: DSM ports and local addresses stay plain HTTP, the rest HTTPS. */
internal fun normalizeUrl(input: String): String {
    val target = input.trim()
    if (target.isEmpty() || target.contains("://")) return target
    if (bareSchemes.any { target.startsWith(it, ignoreCase = true) }) return target
    val authority = target.substringBefore('/')
    val host = authority.substringBeforeLast(':', authority)
    val port = authority.substringAfterLast(':', "").toIntOrNull()
    val secure = when {
        port == 5001 || port == 8001 -> true
        port == 5000 || port == 8000 -> false
        host == "localhost" || ipv4Pattern.matches(host) -> false
        else -> true
    }
    return (if (secure) "https" else "http") + "://" + target
}

/** True for links Download Station can take over (magnet, ed2k, torrent/NZB files). */
internal fun isDownloadLink(url: String): Boolean {
    val lower = url.lowercase()
    if (lower.startsWith("magnet:") || lower.startsWith("ed2k://") ||
        lower.startsWith("thunder://") || lower.startsWith("flashget://") || lower.startsWith("qqdl://")
    ) return true
    val path = lower.substringBefore('#').substringBefore('?')
    return path.endsWith(".torrent") || path.endsWith(".nzb")
}

/**
 * Holds the WebView and its visible state outside the browser screen, so switching
 * tabs or coming back from the new-task screen keeps the page and its history.
 */
@SuppressLint("SetJavaScriptEnabled")
class BrowserState(context: Context, private val onDownload: (String) -> Unit) {

    var address by mutableStateOf("")
    var url by mutableStateOf<String?>(null)
    var title by mutableStateOf("")
    var interceptedUrl by mutableStateOf<String?>(null)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)

    val webView: WebView = WebView(context).apply {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val target = request.url.toString()
                if (isDownloadLink(target)) {
                    interceptedUrl = target
                    onDownload(target)
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView, target: String?, favicon: Bitmap?) {
                target?.let { this@BrowserState.url = it; address = it }
            }

            override fun onPageFinished(view: WebView, target: String?) {
                this@BrowserState.canGoBack = view.canGoBack()
                this@BrowserState.canGoForward = view.canGoForward()
                this@BrowserState.title = view.title.orEmpty()
            }
        }
    }

    fun go(input: String) {
        val target = input.trim()
        if (target.isEmpty()) return
        webView.loadUrl(normalizeUrl(target))
    }
}
