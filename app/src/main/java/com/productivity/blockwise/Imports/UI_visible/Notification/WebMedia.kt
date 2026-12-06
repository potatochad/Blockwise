//‼️‼️‼️ RULES:
//DONT SAVE ANY NOTIFI VALUE IN A GLOBAL VAR
//Call create channels when building notifi

package com.productivity.blockwise.Imports.UI_visible.Notification

import android.webkit.WebView
import android.webkit.JavascriptInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.productivity.blockwise.Imports.Utils.*
import com.productivity.blockwise.Imports.UI_visible.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import com.productivity.blockwise.Imports.Utils.Log.*
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {
    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* 结果不阻塞：用户拒绝也能播放，只是无通知 */ }

    private var webViewRef: WebView? = null

    /** 记录上次 onStop 时的播放状态，onResume 时据此恢复。 */
    private var wasPlayingBeforeBackground: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 关键修复：让窗口内容绘制在系统栏（状态栏、导航栏）内部，避免 WebView 内容与系统栏重叠。
        WindowCompat.setDecorFitsSystemWindows(window, true)

        setContent {
            val serverUrl by settings.serverUrl.collectAsState(initial = "")
            val playerPath by settings.playerPath.collectAsState(initial = Settings.DEFAULT_PLAYER_PATH)
            val scope = rememberCoroutineScope()
            var showConfig by remember { mutableStateOf(false) }

            // 显示配置页的条件：没有地址，或者用户手动点了设置按钮
            if (serverUrl.isEmpty() || showConfig) {
                // 配置页返回键：有已保存地址 → 回播放页；无（首次配置）→ 不拦截，退出 App
                BackHandler(enabled = serverUrl.isNotEmpty()) {
                    showConfig = false
                }
                ServerConfigScreen(
                    initialUrl = serverUrl,
                    initialPath = playerPath,
                    onConnect = { url, path ->
                        scope.launch {
                            settings.save(url, path)
                            showConfig = false
                        }
                    },
                    onBack = if (serverUrl.isNotEmpty()) {
                        { showConfig = false }
                    } else null
                )
            } else {
                PlayerScaffold(
                    baseUrl = "${serverUrl}${pathOrDefault(playerPath)}",
                    onReady = { bridge -> onWebViewReady(bridge) },
                    onWebViewAvailable = { webView -> webViewRef = webView },
                    onSettingsClick = { showConfig = true }
                )
            }
        }

        // 返回手势：仅处理播放页的 WebView 历史栈
        // 配置页的返回由 Compose 的 BackHandler 处理（优先级更高）
        onBackPressedDispatcher.addCallback(this) {
            val webView = webViewRef
            if (webView != null && webView.canGoBack()) {
                webView.goBack()
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }

        // 首次启动申请通知权限
        maybeRequestNotificationPermission()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        val isDark = newConfig.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        android.util.Log.i("LXPlayer", "onConfigurationChanged: isDark=$isDark")

        // 手动更新系统栏外观（configChanges="uiMode" 导致 Activity 不重建，theme 不会自动重应用）
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark   // 亮色 → 深色图标；暗色 → 浅色图标
        controller.isAppearanceLightNavigationBars = !isDark

        // 窗口背景也要手动切（系统栏透明，显示的就是 windowBackground）
        val bg = if (isDark) 0xFF111827.toInt() else 0xFFF9FAFB.toInt()
        window.decorView.setBackgroundColor(bg)

        // 同步 Web 页面主题
        webViewRef?.evaluateJavascript(
            "if (window.setAppearance) { window.setAppearance('${if (isDark) "dark" else "light"}', false); };",
            null
        )
    }

    private fun pathOrDefault(path: String): String =
        if (path.isBlank()) Settings.DEFAULT_PLAYER_PATH else path

    private var controllerFuture: ListenableFuture<MediaController>? = null

    
    @UnstableApi
    private fun onWebViewReady(bridge: JsBridge) {
        LxMediaSessionService.sharedController = bridge
        val sessionToken = SessionToken(this, android.content.ComponentName(this, LxMediaSessionService::class.java))
        controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
    }

    override fun onStop() {
        super.onStop()
        // 记住后台前的播放状态
        wasPlayingBeforeBackground = PlaybackBridge.state.value.isPlaying
        android.util.Log.i("LXPlayer", "onStop: wasPlaying=$wasPlayingBeforeBackground")
    }

    override fun onResume() {
        super.onResume()
        // 从后台回来时，如果之前在播放，主动恢复 audio 播放
        if (wasPlayingBeforeBackground) {
            android.util.Log.i("LXPlayer", "onResume: was playing before background, scheduling resume")
            webViewRef?.postDelayed({
                val wv = webViewRef ?: return@postDelayed
                android.util.Log.i("LXPlayer", "onResume: checking audio state and resuming")
                wv.evaluateJavascript("""
                    (function() {
                        var a = document.getElementById('audio-player');
                        if (!a) return;
                        if (a.paused && a.readyState >= 2 && a.currentTime > 0) {
                            a.play().then(function() {
                                if (window.AndroidBridge) AndroidBridge.log('[native-resume] audio.play() succeeded');
                            }).catch(function(e) {
                                if (window.AndroidBridge) AndroidBridge.log('[native-resume] audio.play() failed: ' + e.message);
                                if (window.togglePlay) { window.togglePlay(); AndroidBridge.log('[native-resume] fallback togglePlay()'); }
                            });
                        }
                    })();
                """.trimIndent(), null)
            }, 500)
            wasPlayingBeforeBackground = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        controllerFuture?.let { future ->
            if (future.isDone) {
                runCatching { future.get().release() }
            }
        }
        controllerFuture = null
        webViewRef = null
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}


@androidx.compose.runtime.Composable
private fun PlayerScaffold(
    baseUrl: String,
    onReady: (JsBridge) -> Unit,
    onWebViewAvailable: (WebView) -> Unit,
    onSettingsClick: () -> Unit,
) {
    android.util.Log.i("LXPlayer", "PlayerScaffold compose: baseUrl=$baseUrl")
    // 默认假设在密码页（audio-player 还没出现），按钮先显示
    var pageState by remember { mutableStateOf("password") }

    // 每次进入播放页时，重新绑定页面状态回调（WebView 是全局单例，factory 只执行一次）
    LaunchedEffect(Unit) {
        com.cakker.lxplayer.web.WebViewHolder.jsBridge?.onPageStateChanged = { state ->
            pageState = state
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        // 全屏：lxserver web 播放器
        MusicWebView(
            baseUrl = baseUrl,
            onReady = { bridge ->
                onReady(bridge)
                // 页面状态变化：更新 Compose state，控制按钮显隐
                bridge.onPageStateChanged = { state -> pageState = state }
            },
            onWebViewAvailable = onWebViewAvailable,
            modifier = Modifier.fillMaxSize()
        )

        // 右下角浮动设置按钮——只在密码页显示，进入播放器后隐藏
        if (pageState == "password") {
            FloatingActionButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(48.dp),
                containerColor = Color(0x99000000),
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "服务器设置",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}



//THERE IS ALSO ONE ✴️✴️✴️✴️ IN MAIN.KT

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MusicWebView(
    baseUrl: String,
    onReady: (JsBridge) -> Unit,
    onWebViewAvailable: (WebView) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // WebView 在全局单例中，不受 Compose 生命周期影响
    val jsBridge = WebViewHolder.ensureCreated(baseUrl)

    AndroidView(
        modifier = modifier,
        factory = { ctx: Context ->
            val wv = WebViewHolder.ensureCreated(baseUrl).let { WebViewHolder.webView!! }
            (wv.parent as? ViewGroup)?.removeView(wv)
            onWebViewAvailable(wv)
            onReady(jsBridge)
            wv
        },
        update = { }
    )

    DisposableEffect(Unit) {
        onDispose {
            WebViewHolder.detach()
        }
    }
}


object WebViewHolder {
    private const val TAG = "MusicWebView"

    var webView: WebView? = null
        private set

    var jsBridge: JsBridge? = null
        private set

    private var currentBaseUrl: String? = null

    fun ensureCreated(baseUrl: String): JsBridge {
        webView?.let { wv ->
            if (currentBaseUrl == baseUrl) {
                log("ensureCreated: returning EXISTING WebView, url=${wv.url}")
                return jsBridge!!
            }
            
            log("ensureCreated: URL changed ($currentBaseUrl → $baseUrl), recreating")
            destroy()
        }

        log("ensureCreated: creating NEW WebView, baseUrl=$baseUrl")
        val appCtx = App
        jsBridge = JsBridge(webViewProvider = { webView })
        val wv = createConfiguredWebView(appCtx).also { configure(it, jsBridge!!, baseUrl) }
        webView = wv
        currentBaseUrl = baseUrl
        return jsBridge!!
    }

    fun detach() {
        webView?.let { wv ->
            log("detach: removing from parent")
            (wv.parent as? ViewGroup)?.removeView(wv)
        }
    }

    fun destroy() {
        webView?.let { wv ->
            log("destroy: destroying WebView")
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.destroy()
        }
        webView = null
        jsBridge = null
        currentBaseUrl = null
    }
}




@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(ctx: Context): WebView {
    WebView.setWebContentsDebuggingEnabled(true)
    return WebView(ctx).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.userAgentString = settings.userAgentString + " LXPlayer/1.0 (Android)"

        // 跟随系统暗色模式：Android 13+ (API 33+) 支持 WebSettings.forceDark
        // 但 Android 14+ (API 34+) 废弃了 forceDark，改用 Compose/主题层处理。
        // 这里用 AndroidX 的 WebSettingsCompat 设置 algorithmic darkening。
        val nightModeFlags = ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val isDark = nightModeFlags == android.content.res.Configuration.UI_MODE_NIGHT_YES
        if (isDark) {
            // API 33+: 用 forceDark 系列API让 WebView 内容跟随暗色
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                // API 34+ 废弃了这些，但仍然有效（作为 fallback）
                settings.forceDark = WebSettings.FORCE_DARK_ON
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun configure(wv: WebView, jsBridge: JsBridge, baseUrl: String) {
    wv.addJavascriptInterface(jsBridge, "AndroidBridge")

    wv.webViewClient = object : WebViewClient() {
        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
            super.onPageStarted(view, url, favicon)
            Log.i("MusicWebView", "onPageStarted: $url")
        }
        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            Log.i("MusicWebView", "onPageFinished: $url")
            view?.let { injectScript(it) }
        }

        override fun onReceivedError(
            view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
            Log.e("MusicWebView", "onReceivedError: ${request?.url} | ${error?.description} (code=${error?.errorCode})")
        }

        override fun onReceivedHttpError(
            view: WebView?, request: WebResourceRequest?, errorResponse: android.webkit.WebResourceResponse?
        ) {
            super.onReceivedHttpError(view, request, errorResponse)
            Log.e("MusicWebView", "onReceivedHttpError: ${request?.url} | status=${errorResponse?.statusCode}")
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            // 不拦截任何导航——让 SPA 自己的路由系统正常工作。
            // 之前 view.loadUrl() + return true 会导致每次导航都整页重载，
            // 破坏 SPA 的 pushState 路由和历史栈，返回键失灵。
            Log.d("MusicWebView", "shouldOverrideUrlLoading: ${request.url} (not overridden)")
            return false
        }
    }
    wv.webChromeClient = WebChromeClient()

    wv.loadUrl(baseUrl)
}

private fun injectScript(view: WebView) {
    runCatching {
        val js = view.context.assets.open("inject.js").bufferedReader().use { it.readText() }
        view.evaluateJavascript(js, null)
    }.onFailure { Log.e("MusicWebView", "inject failed", it) }
}




@UnstableApi
class WebViewPlayer : SimpleBasePlayer(Looper.getMainLooper()) {
    var controller: JsBridge? = null

    private var lastDurationMs: Long = 0
    private var lastPositionMs: Long = 0

    private val availableCommands = Player.Commands.Builder()
        .add(Player.COMMAND_PLAY_PAUSE)
        .add(Player.COMMAND_SEEK_TO_PREVIOUS)
        .add(Player.COMMAND_SEEK_TO_NEXT)
        .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        .add(Player.COMMAND_SEEK_BACK)
        .add(Player.COMMAND_SEEK_FORWARD)
        
        .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
        .add(Player.COMMAND_GET_TIMELINE)
        .add(Player.COMMAND_GET_METADATA)
        .add(Player.COMMAND_GET_AUDIO_ATTRIBUTES)
        .add(Player.COMMAND_GET_DEVICE_VOLUME)
        .add(Player.COMMAND_GET_TRACKS)
        .build()

    private var currentState: State = State.Builder()
        .setAvailableCommands(availableCommands)
        .setPlayWhenReady(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        .setPlaybackState(Player.STATE_IDLE)
        .setPlaylist(ImmutableList.of())
        .setSeekBackIncrementMs(5000)
        .setSeekForwardIncrementMs(5000)
        .build()

    fun applyAll(meta: SongMedia, isPlaying: Bool, positionSec: Long, durationSec: Long) {
        log("applyAll: title='${meta.title}' isPlaying=$isPlaying pos=$positionSec dur=$durationSec")

        val mediaMetadata = MediaMetadata.Builder()
            .setTitle(meta.title.ifEmpty { "LXPlayer" })
            .setArtist(meta.artist)
            .setAlbumTitle(meta.album)
            .apply { if (meta.artwork.isNotEmpty()) setArtworkUri(Uri.parse(meta.artwork)) }
            .build()

        lastDurationMs = durationSec * 1000
        lastPositionMs = positionSec * 1000

        val itemData = SimpleBasePlayer.MediaItemData.Builder(0L)
            .setMediaItem(
                MediaItem.Builder()
                    .setMediaId(meta.title.ifEmpty { "current" })
                    .setMediaMetadata(mediaMetadata)
                    .build()
            )
            .setMediaMetadata(mediaMetadata)
            .setDurationUs(if (lastDurationMs > 0) lastDurationMs * 1000 else C.TIME_UNSET)
            .setIsSeekable(lastDurationMs > 0)
            .build()

        currentState = currentState.buildUpon()
            .setPlaylist(ImmutableList.of(itemData))
            .setCurrentMediaItemIndex(0)
            .setPlaylistMetadata(mediaMetadata)
            .setContentPositionMs(lastPositionMs)
            .setPlayWhenReady(isPlaying, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(Player.STATE_READY)
            .build()

        log("applyAll: done, ${dumpState()}")
        invalidateState()
    }

    fun applyMetadata(meta: SongMedia) {
        log("applyMetadata: title='${meta.title}' artist='${meta.artist}' dur=${meta.durationSec} pos=${meta.positionSec}")
        val mediaMetadata = MediaMetadata.Builder()
            .setTitle(meta.title.ifEmpty { "BlockwisePlayer" })
            .setArtist(meta.artist)
            .setAlbumTitle(meta.album)
            .apply { if (meta.artwork.isNotEmpty()) setArtworkUri(Uri.parse(meta.artwork)) }
            .build()

        lastDurationMs = meta.durationSec * 1000
        lastPositionMs = meta.positionSec * 1000

        val itemData = SimpleBasePlayer.MediaItemData.Builder(0L)
            .setMediaItem(
                MediaItem.Builder()
                    .setMediaId(meta.title.ifEmpty { "current" })
                    .setMediaMetadata(mediaMetadata)
                    .build()
            )
            .setMediaMetadata(mediaMetadata)
            .setDurationUs(if (lastDurationMs > 0) lastDurationMs * 1000 else C.TIME_UNSET)
            .setIsSeekable(lastDurationMs > 0)
            .build()

        currentState = currentState.buildUpon()
            .setPlaylist(ImmutableList.of(itemData))
            .setCurrentMediaItemIndex(0)
            .setPlaylistMetadata(mediaMetadata)
            .setContentPositionMs(lastPositionMs)
            .build()
        log("applyMetadata: state updated, playlist.size=${currentState.playlist.size}, index=${currentState.currentMediaItemIndex}, title='${mediaMetadata.title}'")
        invalidateState()
    }

    fun applyProgress(positionSec: Long, durationSec: Long) {
        lastPositionMs = positionSec * 1000
        val newDurationMs = durationSec * 1000
        val durationChanged = newDurationMs != lastDurationMs && newDurationMs > 0
        lastDurationMs = newDurationMs

        val playlist = currentState.playlist
        val updatedPlaylist = if (durationChanged && playlist.isNotEmpty()) {
            val item = playlist[0]
            ImmutableList.of(
                item.buildUpon()
                    .setDurationUs(lastDurationMs * 1000)
                    .setIsSeekable(true)
                    .build()
            )
        } else playlist

        currentState = currentState.buildUpon()
            .setPlaylist(updatedPlaylist)
            .setContentPositionMs(lastPositionMs)
            .build()
        invalidateState()
    }

    fun applyPlaying(isPlaying: Bool) {
        log("applyPlaying: isPlaying=$isPlaying, playlist.size=${currentState.playlist.size}, lastPosMs=$lastPositionMs")
        currentState = currentState.buildUpon()
            .setPlayWhenReady(isPlaying, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(Player.STATE_READY)
            .setContentPositionMs(lastPositionMs)
            .build()
        invalidateState()
    }

    override fun getState(): State = currentState

    fun dumpState(): Str = "playlist.size=${currentState.playlist.size}, index=${currentState.currentMediaItemIndex}, playWhenReady=${currentState.playWhenReady}, state=${currentState.playbackState}"

    override fun handleSetPlayWhenReady(playWhenReady: Bool): ListenableFuture<*> {
        if (currentState.playWhenReady != playWhenReady) {
            controller?.togglePlay()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: Int
    ): ListenableFuture<*> {
        when (seekCommand) {
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS_WINDOW -> controller?.playPrev()

            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_NEXT_WINDOW -> controller?.playNext()

            Player.COMMAND_SEEK_BACK,
            Player.COMMAND_SEEK_FORWARD,
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
            Player.COMMAND_SEEK_IN_CURRENT_WINDOW,
            Player.COMMAND_SEEK_TO_DEFAULT_POSITION -> {
                controller?.seekTo(positionMs / 1000)
            }
        }
        return Futures.immediateVoidFuture()
    }
}


data class SongMedia(
    val title: Str = "",
    val artist: Str = "",
    val album: Str = "",
    val artwork: Str = "",
    val durationSec: Long = 0,
    val positionSec: Long = 0,
)

data class PlaybackState(
    val song: SongMedia = SongMedia(),
    val isPlaying: Bool = no,
    val durationSec: Long = 0,
    val positionSec: Long = 0,
)

object PlaybackBridge {
    private const val TAG = "PlaybackBridge"

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var lastValidPos: Long = -1

    
    fun onPlayState(isPlaying: Bool, snapshotJson: Str) {
        runCatching {
            val s = parseSnapshot(snapshotJson)
            val current = _state.value

            if (lastValidPos >= 0 && s.positionSec < lastValidPos - 2) {
                log("onPlayState: GHOST filtered (pos ${lastValidPos}→${s.positionSec} title='${s.title}'), keeping isPlaying=${current.isPlaying}")
                return
            }

            log("onPlayState: isPlaying=$isPlaying title='${s.title}' pos=${s.positionSec} dur=${s.durationSec}")
            _state.value = current.copy(
                song = s,
                isPlaying = isPlaying,
                durationSec = s.durationSec,
                positionSec = s.positionSec
            )
            lastValidPos = s.positionSec
        }.onFailure { log("onPlayState parse failed: ${it.message}") }
    }

    fun onMetadata(snapshotJson: Str) {
        runCatching {
            val s = parseSnapshot(snapshotJson)
            val paused = JSONObject(snapshotJson).optBoolean("paused", true)
            log("onMetadata: title='${s.title}' artist='${s.artist}' dur=${s.durationSec} paused=$paused")
           
            _state.value = _state.value.copy(
                song = s,
                isPlaying = !paused,
                durationSec = s.durationSec,
                positionSec = s.positionSec
            )
            lastValidPos = s.positionSec
        }.onFailure { log("onMetadata parse failed: ${it.message}") }
    }
    

    fun onProgress(positionSec: Long, durationSec: Long) {
        val current = _state.value

        if (lastValidPos >= 0 && positionSec < lastValidPos - 2) {
            return
        }

        val healed = !current.isPlaying && lastValidPos >= 0 && positionSec > lastValidPos

        _state.value = current.copy(
            positionSec = positionSec,
            durationSec = durationSec,
            isPlaying = if (healed) true else current.isPlaying
        )
        if (healed) {
            log("onProgress: HEALING false-pause (pos ${lastValidPos}→${positionSec})")
        }
        lastValidPos = positionSec
    }

    fun onEnded() {
        _state.value = _state.value.copy(isPlaying = false)
        lastValidPos = -1
    }

    private fun parseSnapshot(json: Str): SongMedia = runCatching {
        val o = JSONObject(json)
        SongMedia(
            title = o.optString("title"),
            artist = o.optString("artist"),
            album = o.optString("album"),
            artwork = o.optString("artwork"),
            durationSec = o.optDouble("duration", 0.0).toLong(),
            positionSec = o.optDouble("position", 0.0).toLong()
        )
    }.getOrDefault(SongMedia())
}


class JsBridge(private val webViewProvider: () -> WebView?) {
    private val mainHandler = Handler(Looper.getMainLooper())

    var onPageStateChanged: ((String) -> Unit)? = null

    @JavascriptInterface
    fun onInjected() {
        log("inject.js loaded")
    }

    @JavascriptInterface
    fun log(message: Str) {
        Vlog("[js] $message")
    }

    @JavascriptInterface
    fun onPlayState(isPlaying: Bool, snapshotJson: Str) {
        PlaybackBridge.onPlayState(isPlaying, snapshotJson)
    }

    @JavascriptInterface
    fun onMetadata(snapshotJson: Str) {
        PlaybackBridge.onMetadata(snapshotJson)
    }

    @JavascriptInterface
    fun onProgress(positionSec: Long, durationSec: Long) {
        PlaybackBridge.onProgress(positionSec, durationSec)
    }

    @JavascriptInterface
    fun onEnded() {
        PlaybackBridge.onEnded()
    }

    @JavascriptInterface
    fun onPageState(state: Str) {
        log("[js] onPageState: $state")
        mainHandler.post { onPageStateChanged?.invoke(state) }
    }


    fun togglePlay() = invoke("window.LXPlayer && window.LXPlayer.togglePlay()")
    fun playNext() = invoke("window.LXPlayer && window.LXPlayer.playNext()")
    fun playPrev() = invoke("window.LXPlayer && window.LXPlayer.playPrev()")
    fun seekTo(sec: Long) = invoke("window.LXPlayer && window.LXPlayer.seek($sec)")
    
    private fun invoke(js: Str) {
        mainHandler.post {
            webViewProvider()?.evaluateJavascript(js, null)
        }
    }
}



class BrowserMediaNotification(
    val web: WebView
) {

    private val session = BackgroundAudio.session

    init {
        web.addJavascriptInterface(
            this,
            "BlockwiseMedia"
        )
    }

    @JavascriptInterface
    fun update(title: String, playing: Boolean) {
        web.post {
            session?.setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(
                        MediaMetadataCompat.METADATA_KEY_TITLE,
                        title
                    )
                    .build()
            )

            session?.setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setState(
                        if (playing) PlaybackStateCompat.STATE_PLAYING
                        else PlaybackStateCompat.STATE_PAUSED,
                        0,
                        1f
                    )
                    .build()
            )
        }
    }

    fun onPageFinished() {
        web.evaluateJavascript(
            """
            (() => {
                const send = () => {
                    const media = [...document.querySelectorAll('audio, video')];
                    const active = media.find(e => !e.paused && !e.ended);

                    BlockwiseMedia.update(
                        document.title || "Web audio",
                        !!active
                    );
                };

                document.addEventListener("play", send, true);
                document.addEventListener("pause", send, true);
                document.addEventListener("ended", send, true);

                send();
            })();
            """.trimIndent(),
            null
        )
    }
}






