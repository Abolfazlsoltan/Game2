package com.abolfazl.avatarstudio

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private const val RELEASE_API =
    "https://api.github.com/repos/Abolfazlsoltan/Game2/releases/tags/android-latest"
private const val PREFS_NAME = "avatar_studio_updates"
private const val PREF_PENDING_DOWNLOAD = "pending_update_download_id"
private const val PREF_PENDING_URI = "pending_update_uri"
private const val APK_MIME = "application/vnd.android.package-archive"

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val downloadUrl: String,
    val notes: String
)

class MainActivity : ComponentActivity() {
    private val updateInfoState = mutableStateOf<AppUpdateInfo?>(null)
    private val checkingUpdateState = mutableStateOf(false)
    private var lastUpdateCheckAt = 0L
    private var receiverRegistered = false

    private val downloadCompleteReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val completedId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            val expectedId = updatePreferences().getLong(PREF_PENDING_DOWNLOAD, -2L)
            if (completedId != expectedId) return

            val manager = getSystemService(DownloadManager::class.java)
            val cursor = manager.query(DownloadManager.Query().setFilterById(completedId))
            cursor?.use {
                if (!it.moveToFirst()) {
                    showToast("وضعیت دانلود به‌روزرسانی مشخص نشد.")
                    return
                }
                val statusIndex = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val status = if (statusIndex >= 0) it.getInt(statusIndex) else -1
                if (status != DownloadManager.STATUS_SUCCESSFUL) {
                    updatePreferences().edit().remove(PREF_PENDING_DOWNLOAD).apply()
                    showToast("دانلود به‌روزرسانی کامل نشد. دوباره تلاش کن.")
                    return
                }
            }

            val downloadedUri = manager.getUriForDownloadedFile(completedId)
            if (downloadedUri == null) {
                showToast("فایل به‌روزرسانی پیدا نشد.")
                return
            }

            updatePreferences().edit()
                .putString(PREF_PENDING_URI, downloadedUri.toString())
                .remove(PREF_PENDING_DOWNLOAD)
                .apply()
            tryInstallPendingUpdate()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 13, 30)
        window.navigationBarColor = android.graphics.Color.rgb(8, 13, 30)
        registerDownloadReceiver()

        setContent {
            AvatarStudioTheme {
                AvatarStudioHost(
                    updateInfo = updateInfoState.value,
                    isCheckingForUpdate = checkingUpdateState.value,
                    onCheckForUpdates = { force -> checkForUpdates(force) },
                    onDownloadUpdate = { info -> downloadAndInstall(info) },
                    onDismissUpdate = { updateInfoState.value = null }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tryInstallPendingUpdate()
        checkForUpdates(force = false)
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            try { unregisterReceiver(downloadCompleteReceiver) } catch (_: Exception) { }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    private fun updatePreferences() = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

    private fun registerDownloadReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(downloadCompleteReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(downloadCompleteReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun checkForUpdates(force: Boolean) {
        if (checkingUpdateState.value) return
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdateCheckAt < 6L * 60L * 60L * 1000L) return

        checkingUpdateState.value = true
        Thread {
            var available: AppUpdateInfo? = null
            try {
                val release = JSONObject(downloadText(RELEASE_API))
                val assets = release.getJSONArray("assets")
                var versionJsonUrl: String? = null
                var apkUrl: String? = null
                for (index in 0 until assets.length()) {
                    val asset = assets.getJSONObject(index)
                    when (asset.optString("name")) {
                        "version.json" -> versionJsonUrl = asset.optString("browser_download_url")
                        "Avatar-Studio.apk" -> apkUrl = asset.optString("browser_download_url")
                    }
                }

                if (!versionJsonUrl.isNullOrBlank() && !apkUrl.isNullOrBlank()) {
                    val version = JSONObject(downloadText(versionJsonUrl))
                    val remoteCode = version.optLong("versionCode", 0L)
                    val remoteName = version.optString("versionName", "")
                    if (remoteCode > installedVersionCode() && remoteName.isNotBlank()) {
                        available = AppUpdateInfo(
                            versionCode = remoteCode,
                            versionName = remoteName,
                            downloadUrl = apkUrl,
                            notes = version.optString(
                                "notes",
                                "بهبودهای عملکرد و امکانات جدید"
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                // A failed or offline check is intentionally silent.
            }

            runOnUiThread {
                updateInfoState.value = available
                checkingUpdateState.value = false
                lastUpdateCheckAt = System.currentTimeMillis()
            }
        }.start()
    }

    @Suppress("DEPRECATION")
    private fun installedVersionCode(): Long {
        val info = packageManager.getPackageInfo(packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }
    }

    private fun downloadText(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 20_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "AvatarStudio-Android")
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("GitHub update endpoint unavailable")
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadAndInstall(info: AppUpdateInfo) {
        try {
            val request = DownloadManager.Request(Uri.parse(info.downloadUrl))
                .setTitle("Avatar Studio " + info.versionName)
                .setDescription("در حال دریافت به‌روزرسانی برنامه")
                .setMimeType(APK_MIME)
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalFilesDir(
                    this,
                    Environment.DIRECTORY_DOWNLOADS,
                    "Avatar-Studio-" + info.versionName + ".apk"
                )
            val downloadId = getSystemService(DownloadManager::class.java).enqueue(request)
            updatePreferences().edit()
                .putLong(PREF_PENDING_DOWNLOAD, downloadId)
                .remove(PREF_PENDING_URI)
                .apply()
            updateInfoState.value = null
            showToast("دانلود به‌روزرسانی شروع شد؛ پس از دریافت، نصب را تأیید کن.")
        } catch (_: Exception) {
            showToast("شروع دانلود ناموفق بود. اتصال اینترنت را بررسی کن.")
        }
    }

    private fun tryInstallPendingUpdate() {
        val uriText = updatePreferences().getString(PREF_PENDING_URI, null) ?: return
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !packageManager.canRequestPackageInstalls()
        ) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + packageName)
                    )
                )
                showToast("اجازهٔ نصب برنامه از این منبع را فعال کن.")
            } catch (_: Exception) {
                showToast("برای نصب، اجازهٔ نصب از این منبع لازم است.")
            }
            return
        }

        updatePreferences().edit().remove(PREF_PENDING_URI).apply()
        try {
            val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                setDataAndType(Uri.parse(uriText), APK_MIME)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(installIntent)
        } catch (_: Exception) {
            updatePreferences().edit().putString(PREF_PENDING_URI, uriText).apply()
            showToast("بازکردن نصب‌کننده انجام نشد. فایل APK را از Downloads باز کن.")
        }
    }

    private fun showToast(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvatarStudioHost(
    updateInfo: AppUpdateInfo?,
    isCheckingForUpdate: Boolean,
    onCheckForUpdates: (Boolean) -> Unit,
    onDownloadUpdate: (AppUpdateInfo) -> Unit,
    onDismissUpdate: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedEngine by rememberSaveable { mutableIntStateOf(0) }
    val webViewState = remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(Unit) { onCheckForUpdates(false) }

    BackHandler(
        enabled = selectedTab != 0 ||
            (selectedTab == 1 && webViewState.value?.canGoBack() == true)
    ) {
        val currentWebView = webViewState.value
        if (selectedTab == 1 && currentWebView?.canGoBack() == true) {
            currentWebView.goBack()
        } else {
            selectedTab = 0
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Scaffold(
            containerColor = StudioBackground,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF10182B)) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { androidx.compose.material3.Icon(Icons.Rounded.Home, null) },
                        label = { Text("خانه") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { androidx.compose.material3.Icon(Icons.Rounded.ViewInAr, null) },
                        label = { Text("ساخت") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, null) },
                        label = { Text("حرکت") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { androidx.compose.material3.Icon(Icons.Rounded.FolderOpen, null) },
                        label = { Text("فایل‌ها") }
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(StudioBackground)
            ) {
                StudioTopBar(
                    isChecking = isCheckingForUpdate,
                    onCheckUpdates = { onCheckForUpdates(true) }
                )
                when (selectedTab) {
                    0 -> HomeDashboard(
                        onCreate = { selectedEngine = 0; selectedTab = 1 },
                        onAdvanced = { selectedEngine = 1; selectedTab = 1 },
                        onReadyModels = { selectedEngine = 2; selectedTab = 1 },
                        onMotion = { selectedTab = 2 }
                    )
                    1 -> StudioPage(
                        selectedEngine = selectedEngine,
                        onEngineChange = { selectedEngine = it },
                        webViewState = webViewState
                    )
                    2 -> MotionDashboard(
                        onOpenStudio = { selectedEngine = 0; selectedTab = 1 }
                    )
                    else -> FilesDashboard()
                }
            }
        }
    }

    if (updateInfo != null) {
        AlertDialog(
            onDismissRequest = onDismissUpdate,
            containerColor = Color(0xFF18223B),
            title = {
                Text("نسخهٔ جدید آماده است", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "نسخهٔ " + updateInfo.versionName + " برای نصب منتشر شده است.",
                        color = Color(0xFFE7ECFA)
                    )
                    Text(updateInfo.notes, color = Color(0xFFB8C3DD))
                    Text(
                        "پس از دانلود، اندروید برای نصب نهایی از تو تأیید می‌گیرد.",
                        color = Color(0xFF95A4C8),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onDownloadUpdate(updateInfo) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
                ) { Text("دانلود و نصب") }
            },
            dismissButton = {
                TextButton(onClick = onDismissUpdate) { Text("بعداً") }
            }
        )
    }
}

@Composable
private fun StudioTopBar(isChecking: Boolean, onCheckUpdates: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioBackground)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher),
            contentDescription = "Avatar Studio",
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("آواتار استودیو", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "نسخهٔ " + BuildConfig.VERSION_NAME + "  ·  سه‌بعدی و خلاقانه",
                color = Color(0xFF9AA9C8),
                fontSize = 11.sp
            )
        }
        if (isChecking) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = StudioAccent,
                strokeWidth = 2.dp
            )
        } else {
            androidx.compose.material3.IconButton(onClick = onCheckUpdates) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.SystemUpdateAlt,
                    contentDescription = "بررسی به‌روزرسانی",
                    tint = Color(0xFFB6A1FF)
                )
            }
        }
    }
}

@Composable
private fun HomeDashboard(
    onCreate: () -> Unit,
    onAdvanced: () -> Unit,
    onReadyModels: () -> Unit,
    onMotion: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF30206D), Color(0xFF1E2D63), Color(0xFF12364B))
                    ),
                    RoundedCornerShape(28.dp)
                )
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        "3D  CHARACTER  CREATOR",
                        color = Color(0xFFE0D9FF),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "شخصیت من، سبک من",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "آواتار دلخواهت را بساز؛ مو، لباس، چهره و ظاهرش را تغییر بده و به آن حرکت بده.",
                    color = Color(0xFFD8E1F7),
                    fontSize = 13.sp,
                    lineHeight = 21.sp
                )
                Button(
                    onClick = onCreate,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8A61FF)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.AutoAwesome, null)
                    Spacer(Modifier.width(8.dp))
                    Text("شروع ساخت شخصیت", fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickFeatureCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Person,
                title = "شخصیت‌های آماده",
                subtitle = "انتخاب مدل",
                onClick = onReadyModels
            )
            QuickFeatureCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Checkroom,
                title = "لباس و استایل",
                subtitle = "مو، لباس و کفش",
                onClick = onCreate
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickFeatureCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Face,
                title = "ویرایش پیشرفته",
                subtitle = "چهره و فرم بدن",
                onClick = onAdvanced
            )
            QuickFeatureCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.PlayArrow,
                title = "حرکت و رقص",
                subtitle = "پیش‌نمایش انیمیشن",
                onClick = onMotion
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = StudioCard),
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF263B67)),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Rounded.ViewInAr,
                        contentDescription = null,
                        tint = Color(0xFF81D8FF)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("خروجی سه‌بعدی", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        "تصویر، GLB و VRM را ذخیره کن.",
                        color = Color(0xFF9EADCC),
                        fontSize = 12.sp
                    )
                }
                Text("↗", color = Color(0xFF9B80FF), fontSize = 22.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun QuickFeatureCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = StudioCard),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF28244C)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    icon,
                    contentDescription = null,
                    tint = Color(0xFFB5A1FF)
                )
            }
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, color = Color(0xFF9EADCC), fontSize = 11.sp)
        }
    }
}

@Composable
private fun StudioPage(
    selectedEngine: Int,
    onEngineChange: (Int) -> Unit,
    webViewState: androidx.compose.runtime.MutableState<WebView?>
) {
    val urls = listOf(
        "https://grab3d.com/tools/character-mixer/",
        "https://appassets.androidplatform.net/assets/charactercreator/index.html?lang=en&outfit=tshirt,jeans,shoes",
        "https://appassets.androidplatform.net/assets/avatarstudio/index.html"
    )
    val targetUrl = urls[selectedEngine]

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
            Text(
                "استودیوی ساخت آواتار",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "یک مدل انتخاب کن و ظاهرش را به سلیقهٔ خودت تغییر بده.",
                color = Color(0xFF9AA9C8),
                fontSize = 12.sp
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selectedEngine == 0, { onEngineChange(0) }, label = { Text("آواتار زیبا") })
            FilterChip(selectedEngine == 1, { onEngineChange(1) }, label = { Text("ویرایشگر پیشرفته") })
            FilterChip(selectedEngine == 2, { onEngineChange(2) }, label = { Text("مدل‌های آماده") })
        }

        if (selectedEngine == 0) {
            Text(
                "این بخش برای بارگذاری مدل‌ها و خروجی گرفتن به اینترنت نیاز دارد.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                color = Color(0xFF8797B8),
                fontSize = 10.sp
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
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
                            val isMixerHost =
                                host == "grab3d.com" || host.endsWith(".grab3d.com")
                            if (isAppHost || isMixerHost) return false
                            return try {
                                viewContext.startActivity(Intent(Intent.ACTION_VIEW, request.url))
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

@Composable
private fun MotionDashboard(onOpenStudio: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("حرکت و انیمیشن", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioCard),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFFB5A1FF),
                    modifier = Modifier.size(38.dp)
                )
                Text("به آواتارت حرکت بده", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "برای پیش‌نمایش حرکت‌ها، رقص‌ها و ژست‌ها وارد استودیوی آواتار شو.",
                    color = Color(0xFF9EADCC),
                    fontSize = 13.sp,
                    lineHeight = 21.sp
                )
                Button(
                    onClick = onOpenStudio,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAccent)
                ) { Text("بازکردن استودیوی حرکت") }
            }
        }
        Text(
            "خروجی‌های متحرک و مدل‌های سه‌بعدی را می‌توانی از داخل ویرایشگر ذخیره کنی.",
            color = Color(0xFF8797B8),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun FilesDashboard() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("فایل‌های من", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioCard),
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = Color(0xFF9FCFFF),
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("خروجی‌های آواتار", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Downloads / Avatar Studio", color = Color(0xFF9EADCC), fontSize = 12.sp)
                }
            }
        }
        Text(
            "تصویرها و مدل‌های خروجی مانند PNG، GLB و VRM در این مسیر ذخیره می‌شوند.",
            color = Color(0xFF8797B8),
            fontSize = 12.sp,
            lineHeight = 20.sp
        )
    }
}

private val StudioBackground = Color(0xFF080D1E)
private val StudioCard = Color(0xFF151E34)
private val StudioAccent = Color(0xFF805BFF)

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
            if (
                writtenBytes + decoded.size > expectedBytes ||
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
            if (writtenBytes != expectedBytes) throw IllegalStateException("Incomplete export")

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
    const name = (requestedName || "avatar.glb").split("/").pop();
    window.AvatarDownload.beginDownload(name, blob.type || "application/octet-stream", blob.size);
    const chunkSize = 196608;
    for (let offset = 0; offset < blob.size; offset += chunkSize) {
      const bytes = new Uint8Array(await blob.slice(offset, offset + chunkSize).arrayBuffer());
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
            mime.startsWith("text/") || mime.endsWith("/javascript") ||
            mime.endsWith("+json") || mime == "application/json"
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
        primary = StudioAccent,
        secondary = Color(0xFF42C6E8),
        background = StudioBackground,
        surface = StudioCard,
        onPrimary = Color.White,
        onBackground = Color.White,
        onSurface = Color.White
    )
    MaterialTheme(colorScheme = colors, content = content)
}
