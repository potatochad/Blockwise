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


/*
THERE IS ALSO ONE ✴️✴️✴️✴️ IN MAIN.KT


package com.cakker.lxplayer.web

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.cakker.lxplayer.LXPlayerApp

/**
 * WebView 全局单例持有器。
 *
 * WebView 用 Application context 创建，生命周期完全独立于 Activity 和 Compose。
 * Activity onStop→onResume 或 Compose dispose→recompose 时，WebView 实例不变。
 *
 * 关键设计：
 * - WebView 只在首次调用 [ensureCreated] 时加载 URL，之后永不重新加载
 * - Composable 只负责 attach/detach，不创建不销毁
 * - Activity onDestroy 时不销毁 WebView（进程级别的 Application 会在退出时自动清理）
 */
object WebViewHolder {
    private const val TAG = "MusicWebView"

    var webView: WebView? = null
        private set

    var jsBridge: JsBridge? = null
        private set

    /** 当前已加载的 baseUrl，用于检测地址变化。 */
    private var currentBaseUrl: String? = null

    /**
     * 首次调用时创建 WebView 并加载 URL；后续调用返回已有实例。
     * 如果 baseUrl 变了（用户在配置页改了地址），自动销毁旧 WebView 并重建。
     */
    fun ensureCreated(baseUrl: String): JsBridge {
        webView?.let { wv ->
            if (currentBaseUrl == baseUrl) {
                Log.i(TAG, "ensureCreated: returning EXISTING WebView, url=${wv.url}")
                return jsBridge!!
            }
            // 地址变了——销毁旧的，重新创建
            Log.i(TAG, "ensureCreated: URL changed ($currentBaseUrl → $baseUrl), recreating")
            destroy()
        }

        Log.i(TAG, "ensureCreated: creating NEW WebView, baseUrl=$baseUrl")
        val appCtx = LXPlayerApp.get()
        jsBridge = JsBridge(webViewProvider = { webView })
        val wv = createConfiguredWebView(appCtx).also { configure(it, jsBridge!!, baseUrl) }
        webView = wv
        currentBaseUrl = baseUrl
        return jsBridge!!
    }

    /** 从父 View 中 detach（不销毁）。 */
    fun detach() {
        webView?.let { wv ->
            Log.i(TAG, "detach: removing from parent")
            (wv.parent as? ViewGroup)?.removeView(wv)
        }
    }

    /** 彻底销毁 WebView（地址变更时调用）。 */
    fun destroy() {
        webView?.let { wv ->
            Log.i(TAG, "destroy: destroying WebView")
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.destroy()
        }
        webView = null
        jsBridge = null
        currentBaseUrl = null
    }
}

/**
 * 宿主 WebView：加载 lxserver web 播放器，注入 [JsBridge] 与 inject.js。
 *
 * @param baseUrl 完整播放器地址，如 http://192.168.1.10:9527/music
 * @param onReady WebView 就绪后回调，参数为控制桥（供系统媒体通知反向控制）。
 * @param onWebViewAvailable WebView 实例创建后回调，用于返回键等原生侧控制。
 */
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
            // 返回已存在的 WebView（或首次创建）
            val wv = WebViewHolder.ensureCreated(baseUrl).let { WebViewHolder.webView!! }
            // 把 WebView 从上一个父 View 摘下来（如果有），然后 AndroidView 会自动 addView
            (wv.parent as? ViewGroup)?.removeView(wv)
            onWebViewAvailable(wv)
            onReady(jsBridge)
            wv
        },
        // 不在 update 里做任何事——WebView 由全局单例管理
        update = { }
    )

    // Composable dispose 时只 detach，不销毁
    DisposableEffect(Unit) {
        onDispose {
            WebViewHolder.detach()
        }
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
*/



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

    fun applyAll(meta: SongMeta, isPlaying: Boolean, positionSec: Long, durationSec: Long) {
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

    fun applyMetadata(meta: SongMeta) {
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

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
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

    private fun parseSnapshot(json: Str): SongMeta = runCatching {
        val o = JSONObject(json)
        SongMedia(
            title = o.optString("title"),
            artist = o.optString("artist"),
            album = o.optString("album"),
            artwork = o.optString("artwork"),
            durationSec = o.optDouble("duration", 0.0).toLong(),
            positionSec = o.optDouble("position", 0.0).toLong()
        )
    }.getOrDefault(SongMeta())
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


    /*
    fun togglePlay() = invoke("window.LXPlayer && window.LXPlayer.togglePlay()")
    fun playNext() = invoke("window.LXPlayer && window.LXPlayer.playNext()")
    fun playPrev() = invoke("window.LXPlayer && window.LXPlayer.playPrev()")
    fun seekTo(sec: Long) = invoke("window.LXPlayer && window.LXPlayer.seek($sec)")
    */
    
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






