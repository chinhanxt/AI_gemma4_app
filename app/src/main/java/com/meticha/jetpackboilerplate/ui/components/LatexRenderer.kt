package com.meticha.jetpackboilerplate.ui.components

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView

private val LATEX_PATTERN = Regex("\\$.*?\\$|\\$\\$[\\s\\S]*?\\$\\$|\\\\\\[[\\s\\S]*?\\\\]")

fun containsLatex(text: String): Boolean = LATEX_PATTERN.containsMatchIn(text)

@Composable
fun LatexRenderer(
    text: String,
    modifier: Modifier = Modifier
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val hexColor = String.format("#%06X", 0xFFFFFF and textColor.toArgb())

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                setBackgroundColor(0x00000000)
                webViewClient = WebViewClient()
                loadUrl("file:///android_asset/katex/render.html")
            }
        },
        update = { webView ->
            val escaped = text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
            webView.evaluateJavascript(
                "renderContent(\"$escaped\", \"$hexColor\")",
                null
            )
        }
    )
}
