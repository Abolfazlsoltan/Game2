package com.abolfazl.avatarstudio

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import java.io.InputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AvatarStudioTheme { AvatarStudioHost() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvatarStudioHost() {
    val context = LocalContext.current
    var selectedEngine by rememberSaveable { mutableIntStateOf(1) }
    val webViewState = remember { mutableStateOf<WebView?>(null) }

    val urls = listOf(
        "https://appassets.androidplatform.net/assets/avatarstudio/index.html",
        "https://appassets.androidplatform.net/assets/charactercreator/index.html?lang=en&outfit=tshirt,jeans,shoes"
    )
    val targetUrl = urls[selectedEngine]

    BackHandler(enabled = webViewState.value?.canGoBack() == true) {
        webViewState.value?.goBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("استودیو شخصیت سه‌بعدی")
                        Text(
                            "مدل‌های واقعی، ویرایش چهره و بدن، پوشاک و حرکت",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedEngine == 1,
                    onClick = { selectedEngine = 1 },
                    label = { Text("ساخت و ویرایش شخصیت") }
                )
                FilterChip(
                    selected = selectedEngine == 0,
                    onClick = { selectedEngine = 0 },
                    label = { Text("شخصیت‌های آماده") }
                )
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    if ((viewContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                        WebView.setWebContentsDebuggingEnabled(true)
                    }
                    val assetLoader = WebViewAssetLoader.Builder()
                        .addPathHandler("/assets/", BundledAssetHandler(viewContext.assets))
                        .build()

                    WebView(viewContext).apply {
                        webViewState.value = this
                        isFocusable = true
                        isFocusableInTouchMode = true
                        setBackgroundColor(android.graphics.Color.rgb(17, 21, 31))
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            loadsImagesAutomatically = true
                            javaScriptCanOpenWindowsAutomatically = false
                            setSupportMultipleWindows(false)
                            allowFileAccess = false
                            allowContentAccess = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            cacheMode = WebSettings.LOAD_NO_CACHE
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            mediaPlaybackRequiresUserGesture = true
                        }

                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest
                            ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)
                        }

                        loadUrl(targetUrl)
                    }
                },
                update = { webView ->
                    if (webView.url != targetUrl) webView.loadUrl(targetUrl)
                },
                onRelease = { webView ->
                    webViewState.value = null
                    webView.stopLoading()
                    webView.destroy()
                }
            )
        }
    }
}

/**
 * Android's default asset handler leaves .js and .glb without a MIME type the
 * WebView will execute or hand to Three.js, so the character never appears.
 */
private class BundledAssetHandler(
    private val assets: android.content.res.AssetManager
) : WebViewAssetLoader.PathHandler {
    override fun handle(path: String): WebResourceResponse? {
        val clean = path.substringBefore('?').substringBefore('#')
        if (clean.isEmpty() || clean.contains("..") || clean.startsWith("/")) return null
        val stream = openAsset(clean) ?: return null
        val mime = mimeFor(clean)
        val headers = mapOf(
            "Access-Control-Allow-Origin" to "*",
            "Cache-Control" to "no-store"
        )
        val encoding = if (mime.startsWith("text/") || mime.endsWith("/javascript") || mime.endsWith("+json") || mime == "application/json") {
            "utf-8"
        } else {
            null
        }
        return WebResourceResponse(mime, encoding, 200, "OK", headers, stream)
    }

    private fun openAsset(path: String): InputStream? = try {
        assets.open(path)
    } catch (_: Exception) {
        null
    }

    private fun mimeFor(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "js", "mjs" -> "text/javascript"
        "css" -> "text/css"
        "json" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "glb" -> "model/gltf-binary"
        "gltf" -> "model/gltf+json"
        "hdr" -> "application/octet-stream"
        "bin" -> "application/octet-stream"
        "wasm" -> "application/wasm"
        "woff" -> "font/woff"
        "woff2" -> "font/woff2"
        else -> "application/octet-stream"
    }
}

@Composable
private fun AvatarStudioTheme(content: @Composable () -> Unit) {
    val colors = androidx.compose.material3.darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFF9CB8FF),
        secondary = androidx.compose.ui.graphics.Color(0xFF6DD6C3),
        background = androidx.compose.ui.graphics.Color(0xFF11151F),
        surface = androidx.compose.ui.graphics.Color(0xFF1A2232)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
