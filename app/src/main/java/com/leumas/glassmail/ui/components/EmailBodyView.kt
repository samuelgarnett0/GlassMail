package com.leumas.glassmail.ui.components

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.leumas.glassmail.domain.EmailHtmlFormatter

/**
 * Renders an email body in a locked-down WebView: no JavaScript, no file access, links open in the
 * user's browser. Remote images load only when [loadRemoteImages] is true.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmailBodyView(
    htmlBody: String?,
    plainBody: String,
    loadRemoteImages: Boolean,
    modifier: Modifier = Modifier
) {
    val document = remember(htmlBody, plainBody) {
        if (!htmlBody.isNullOrBlank()) {
            EmailHtmlFormatter.buildHtmlDocument(htmlBody)
        } else {
            EmailHtmlFormatter.buildPlainDocument(plainBody)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isVerticalScrollBarEnabled = true
                isHorizontalScrollBarEnabled = false
                settings.apply {
                    javaScriptEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    domStorageEnabled = false
                    builtInZoomControls = true
                    displayZoomControls = false
                    setSupportZoom(true)
                    loadWithOverviewMode = false
                    useWideViewPort = true
                    textZoom = 100
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        openExternally(view.context, request.url)
                        return true
                    }
                }
                tag = null
            }
        },
        update = { web ->
            web.settings.blockNetworkImage = !loadRemoteImages
            web.settings.loadsImagesAutomatically = true
            val key = "${document.hashCode()}_$loadRemoteImages"
            if (web.tag != key) {
                web.tag = key
                web.loadDataWithBaseURL(null, document, "text/html", "utf-8", null)
            }
        }
    )
}

private fun openExternally(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Nothing can open this link type; ignore.
    }
}
