package com.abolfazl.avatarstudio

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.view.View
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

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
    var selectedEngine by rememberSaveable { mutableIntStateOf(0) }
    val webViewState = remember { mutableStateOf<WebView?>(null) }

    val urls = listOf(
        "https://grab3d.com/tools/character-mixer/",
        "https://appassets.androidplatform.net/assets/charactercreator/index.html?lang=en&outfit=tshirt,jeans,shoes",
        "https://appassets.androidplatform.net/assets/avatarstudio/index.html"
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
                        Text("استودیو آواتار سه‌بعدی")
                        Text(
                            "شخصیت زیباتر، مو و پوشاک، فرم بدن و خروجی سه‌بعدی",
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
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedEngine == 0,
                    onClick = { selectedEngine = 0 },
                    label = { Text("آواتار زیبا (Cozy)") }
                )
                FilterChip(
                    selected = selectedEngine == 1,
                    onClick = { selectedEngine = 1 },
                    label = { Text("ویرایشگر پیشرفته") }
                )
                FilterChip(
                    selected = selectedEngine == 2,
                    onClick = { selectedEngine = 2 },
                    label = { Text("مدل‌های آماده") }
                )
            }

            if (selectedEngine == 0) {
                Text(
                    "برای این بخش اینترنت لازم است؛ فایل‌های خروجی در پوشه Downloads ذخیره می‌شوند.",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    val assetLoader = WebViewAssetLoader.Builder()
                        .addPathHandler("/assets/", BundledAssetHandler(viewContext.assets))
                        .build()
                    val downloadBridge = AvatarDownloadBridge(viewContext)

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
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            mediaPlaybackRequiresUserGesture = true
                        }

                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                        setDownloadListener(
                            DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                                val uri = Uri.parse(url)
                                if (uri.scheme == "https" || uri.scheme == "http") {
                                    try {
                                        val fileName = android.webkit.URLUtil.guessFileName(
                                            url, contentDisposition, mimeType
                                        )
                                        val request = DownloadManager.Request(uri)
                                            .setTitle(fileName)
                                            .setDescription("Avatar Studio")
                                            .setNotificationVisibility(
                                                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                                            )
                                            .setDestinationInExternalFilesDir(
                                                viewContext,
                                                Environment.DIRECTORY_DOWNLOADS,
                                                fileName
                                            )
                                        if (!mimeType.isNullOrBlank()) request.setMimeType(mimeType)
                                        if (!userAgent.isNullOrBlank()) {
                                            request.addRequestHeader("User-Agent", userAgent)
                                        }
                                        CookieManager.getInstance().getCookie(url)?.let {
                                            request.addRequestHeader("Cookie", it)
                                        }
                                        viewContext.getSystemService(DownloadManager::class.java)
                                            .enqueue(request)
                                        Toast.makeText(
                                            viewContext,
                                            "دانلود فایل آغاز شد.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            viewContext,
                                            "دانلود این فایل انجام نشد.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        )

                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest
                            ): WebResourceResponse? =
                                assetLoader.shouldInterceptRequest(request.url)

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                if (!request.isForMainFrame) return false
                                val host = request.url.host.orEmpty()
                                val isAppHost = host == "appassets.androidplatform.net"
                                val isMixerHost = host == "grab3d.com" || host.endsWith(".grab3d.com")
                                if (isAppHost || isMixerHost) return false

                                return try {
                                    viewContext.startActivity(
                                        Intent(Intent.ACTION_VIEW, request.url)
                                    )
                                    true
                                } catch (_: Exception) {
                                    true
                                }
                            }

                            override fun onPageFinished(view: WebView, url: String) {
                                super.onPageFinished(view, url)
                                val host = Uri.parse(url).host.orEmpty()
                                if (host == "grab3d.com" || host.endsWith(".grab3d.com")) {
                                    view.addJavascriptInterface(downloadBridge, "AvatarDownload")
                                    view.evaluateJavascript(BLOB_DOWNLOAD_HOOK, null)
                                } else {
                                    view.removeJavascriptInterface("AvatarDownload")
                                }
                            }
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
                    webView.removeJavascriptInterface("AvatarDownload")
                    webView.destroy()
                }
            )
        }
    }
}

/**
 * Receives Blob-based GLB/VRM exports from the Character Mixer page in small
 * chunks, then writes them to the public Downloads collection on Android 10+.
 */
private class AvatarDownloadBridge(context: Context) {
    private val appContext = context.applicationContext
    private var tempFile: File? = null
    private var output: FileOutputStream? = null
    private var safeFileName = "avatar.glb"
    private var safeMimeType = "model/gltf-binary"
    private var expectedBytes = 0L
    private var writtenBytes = 0L

    @Synchronized
    @JavascriptInterface
    fun beginDownload(fileName: String, mimeType: String, totalBytes: Long) {
        cleanup()
        if (totalBytes <= 0L || totalBytes > MAX_DOWNLOAD_BYTES) {
            notifyUser("حجم فایل خروجی بیش از حد مجاز است.")
            return
        }
        safeFileName = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(100)
            .ifBlank { "avatar.glb" }
        safeMimeType = mimeType.take(100).ifBlank { "application/octet-stream" }
        expectedBytes = totalBytes
        writtenBytes = 0L
        try {
            val file = File(
                appContext.cacheDir,
                "avatar-export-" + UUID.randomUUID().toString() + ".tmp"
            )
            tempFile = file
            output = FileOutputStream(file)
        } catch (_: Exception) {
            cleanup()
            notifyUser("فضای کافی برای آماده‌سازی خروجی وجود ندارد.")
        }
    }

    @Synchronized
    @JavascriptInterface
    fun appendBase64(chunk: String) {
        val stream = output ?: return
        try {
            if (chunk.length > MAX_BASE64_CHUNK_CHARS) {
                throw IllegalArgumentException("Chunk too large")
            }
            val decoded = Base64.decode(chunk, Base64.DEFAULT)
            if (writtenBytes + decoded.size > expectedBytes ||
                writtenBytes + decoded.size > MAX_DOWNLOAD_BYTES
            ) {
                throw IllegalArgumentException("Export size limit exceeded")
            }
            stream.write(decoded)
            writtenBytes += decoded.size
        } catch (_: Exception) {
            cleanup()
            notifyUser("ذخیره‌سازی خروجی ناموفق بود.")
        }
    }

    @Synchronized
    @JavascriptInterface
    fun finishDownload() {
        val file = tempFile
        val stream = output
        if (file == null || stream == null) return
        try {
            stream.flush()
            stream.close()
            output = null
            if (writtenBytes != expectedBytes) {
                throw IllegalStateException("Incomplete export")
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, safeFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, safeMimeType)
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/Avatar Studio"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = appContext.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create download")
                try {
                    resolver.openOutputStream(uri)?.use { destination ->
                        file.inputStream().use { source -> source.copyTo(destination) }
                    } ?: throw IllegalStateException("Could not write download")
                    val published = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(uri, published, null, null)
                } catch (error: Exception) {
                    resolver.delete(uri, null, null)
                    throw error
                }
            } else {
                val directory = File(
                    appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                        ?: appContext.filesDir,
                    "Avatar Studio"
                ).apply { mkdirs() }
                file.copyTo(File(directory, safeFileName), overwrite = true)
            }
            notifyUser("فایل در Downloads / Avatar Studio ذخیره شد.")
        } catch (_: Exception) {
            notifyUser("ذخیره‌سازی فایل خروجی انجام نشد.")
        } finally {
            cleanup()
        }
    }

    @Synchronized
    @JavascriptInterface
    fun cancelDownload() {
        cleanup()
    }

    private fun cleanup() {
        try { output?.close() } catch (_: Exception) { }
        output = null
        tempFile?.delete()
        tempFile = null
        expectedBytes = 0L
        writtenBytes = 0L
    }

    private fun notifyUser(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val MAX_DOWNLOAD_BYTES = 100L * 1024L * 1024L
        const val MAX_BASE64_CHUNK_CHARS = 300_000
    }
}

private val BLOB_DOWNLOAD_HOOK = """
(function () {
  if (window.__avatarStudioDownloadHook) return;
  window.__avatarStudioDownloadHook = true;

  const originalCreateObjectURL = URL.createObjectURL.bind(URL);
  const blobs = new Map();

  URL.createObjectURL = function (value) {
    const url = originalCreateObjectURL(value);
    if (value instanceof Blob) blobs.set(url, value);
    return url;
  };

  async function saveBlob(blob, requestedName) {
    if (!window.AvatarDownload || !(blob instanceof Blob)) return;
    if (blob.size <= 0 || blob.size > 100 * 1024 * 1024) {
      window.AvatarDownload.cancelDownload();
      return;
    }

    const name = (requestedName || "avatar.glb").split(/[\\\\/]/).pop();
    window.AvatarDownload.beginDownload(
      name,
      blob.type || "application/octet-stream",
      blob.size
    );

    const chunkSize = 196608;
    for (let offset = 0; offset < blob.size; offset += chunkSize) {
      const bytes = new Uint8Array(
        await blob.slice(offset, offset + chunkSize).arrayBuffer()
      );
      let binary = "";
      for (let i = 0; i < bytes.length; i += 8192) {
        binary += String.fromCharCode.apply(null, bytes.subarray(i, i + 8192));
      }
      window.AvatarDownload.appendBase64(btoa(binary));
    }
    window.AvatarDownload.finishDownload();
  }

  document.addEventListener("click", function (event) {
    const anchor = event.target && event.target.closest
      ? event.target.closest("a[download]") : null;
    if (!anchor) return;
    const url = anchor.href || anchor.getAttribute("href") || "";
    if (!url.startsWith("blob:") || !blobs.has(url)) return;
    event.preventDefault();
    event.stopImmediatePropagation();
    saveBlob(blobs.get(url), anchor.download || "avatar.glb");
  }, true);

  const nativeClick = HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click = function () {
    const url = this.href || this.getAttribute("href") || "";
    if (this.hasAttribute("download") && url.startsWith("blob:") && blobs.has(url)) {
      saveBlob(blobs.get(url), this.download || "avatar.glb");
      return;
    }
    return nativeClick.call(this);
  };
})();
""".trimIndent()

/**
 * Android's default asset handler leaves some model and script extensions
 * without useful MIME types for Three.js and WebGL.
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
        val encoding = if (
            mime.startsWith("text/") ||
            mime.endsWith("/javascript") ||
            mime.endsWith("+json") ||
            mime == "application/json"
        ) "utf-8" else null
        return WebResourceResponse(mime, encoding, 200, "OK", headers, stream)
    }

    private fun openAsset(path: String): InputStream? = try {
        assets.open(path)
    } catch (_: Exception) {
        null
    }

    private fun mimeFor(path: String): String =
        when (path.substringAfterLast('.', "").lowercase()) {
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
            "hdr", "bin" -> "application/octet-stream"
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
