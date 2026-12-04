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

// ============================================================
// BROWSER MEDIA NOTIFICATION
// ============================================================

class BrowserMediaNotification(
    val web: WebView
) {
    val session = BrowserMediaSession(web)
    val batch = LazyBatch(::update)

    var title: Str by batch("Media")
    var artist: Str by batch("")
    var text: Str by batch("")
    var image: Uri? by batch(null)

    fun ui(block: BrowserMediaNotification.() -> Unit) {
        batch { block() }
    }

    fun update() {
        session.update(
            title = title,
            artist = artist,
            text = text,
            image = image
        )
    }

    fun play() = session.play()
    fun pause() = session.pause()
    fun toggle() = session.toggle()
    fun seekTo(position: Long) = session.seekTo(position)

    fun close() {
        session.close()
    }
    fun pageLoaded() {
        this.session.pageLoaded()
    }
}


// ============================================================
// BROWSER MEDIA SESSION
// ============================================================

class BrowserMediaSession(
    val web: WebView
) {
    private val handler = Handler(Looper.getMainLooper())

    private var session: MediaSessionCompat? = null
    private var position = 0L
    private var duration = 0L
    private var playing = false

    private val bridge = object {

        @JavascriptInterface
        fun state(value: Boolean) {
            handler.post {
                playing = value
                updateState()
            }
        }

        @JavascriptInterface
        fun progress(position: Double, duration: Double) {
            handler.post {
                this@BrowserMediaSession.progress(
                    position.toLong(),
                    duration.toLong()
                )
            }
        }
    }

    init {
        web.addJavascriptInterface(bridge, "BlockwiseMedia")
        this.connect()
    }

    private fun connect() {
        val session = MediaSessionCompat(
            web.context,
            "BlockwiseBrowser"
        )

        session.setCallback(object : MediaSessionCompat.Callback() {

            override fun onPlay() = play()

            override fun onPause() = pause()

            override fun onStop() = close()

            override fun onSeekTo(pos: Long) = seekTo(pos)

            override fun onFastForward() =
                seekTo(position + 10_000L)

            override fun onRewind() =
                seekTo(position - 10_000L)
        })

        session.setFlags(
            MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
            MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
        )

        session.isActive = true
        this.session = session
    }

    fun update(
        title: Str,
        artist: Str,
        text: Str,
        image: Uri?
    ) {
        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, text)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, duration)
            .build()

        session?.setMetadata(metadata)
        this.updateState()
    }

    fun play() {
        this.evaluate("window.__blockwiseMediaPlay?.()")
    }

    fun pause() {
        this.evaluate("window.__blockwiseMediaPause?.()")
    }

    fun toggle() {
        this.evaluate("window.__blockwiseMediaToggle?.()")
    }

    fun seekTo(position: Long) {
        this.evaluate(
            "window.__blockwiseMediaSeek?.(${position.coerceAtLeast(0L)})"
        )
    }

    fun progress(position: Long, duration: Long) {
        this.position = position.coerceAtLeast(0L)
        this.duration = duration.coerceAtLeast(0L)

        this.updateState()
    }

    private fun updateState() {
        val state = if (playing) {
            PlaybackStateCompat.STATE_PLAYING
        } else {
            PlaybackStateCompat.STATE_PAUSED
        }

        session?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_SEEK_TO or
                    PlaybackStateCompat.ACTION_FAST_FORWARD or
                    PlaybackStateCompat.ACTION_REWIND or
                    PlaybackStateCompat.ACTION_STOP
                )
                .setState(
                    state,
                    position,
                    if (playing) 1f else 0f
                )
                .build()
        )
    }

    private fun evaluate(script: Str) {
        web.post {
            try {
                web.evaluateJavascript(script, null)
            } catch (_: Exception) { }
        }
    }

    // Call from WebViewClient.onPageFinished()
    fun pageLoaded() {
        this.evaluate(MEDIA_SCRIPT)
    }

    fun close() {
        this.pause()

        session?.isActive = false
        session?.release()
        session = null

        web.removeJavascriptInterface("BlockwiseMedia")
    }

    companion object {
        private const val MEDIA_SCRIPT = """
            (() => {
                let media = null;

                const findMedia = () =>
                    document.querySelector("video, audio");

                const attach = (element) => {
                    if (!element || media === element) return;

                    media = element;

                    media.addEventListener("play", () => {
                        window.BlockwiseMedia?.state(true);
                    });

                    media.addEventListener("pause", () => {
                        window.BlockwiseMedia?.state(false);
                    });

                    media.addEventListener("timeupdate", () => {
                        window.BlockwiseMedia?.progress(
                            media.currentTime * 1000,
                            Number.isFinite(media.duration)
                                ? media.duration * 1000
                                : 0
                        );
                    });

                    media.addEventListener("loadedmetadata", () => {
                        window.BlockwiseMedia?.progress(
                            media.currentTime * 1000,
                            Number.isFinite(media.duration)
                                ? media.duration * 1000
                                : 0
                        );
                    });
                };

                window.__blockwiseMediaPlay = () => {
                    attach(findMedia());
                    media?.play();
                };

                window.__blockwiseMediaPause = () => {
                    media?.pause();
                };

                window.__blockwiseMediaToggle = () => {
                    attach(findMedia());

                    if (media?.paused) media.play();
                    else media?.pause();
                };

                window.__blockwiseMediaSeek = (position) => {
                    if (media) media.currentTime = position / 1000;
                };

                document.addEventListener("play", event => {
                    if (event.target instanceof HTMLMediaElement) {
                        attach(event.target);
                    }
                }, true);

                attach(findMedia());
            })();
        """
    }
}






/*
THJS WORKS FOR WEB, BUT I DONT LIKE THE PROGRAMMING STYLE:
data class BrowserMediaMetadata(
    val title: Str,
    val artist: Str,
    val album: Str = "",
    val artworkUrl: Str = "",
    val tabId: Str = "",
    val durationMs: Long = 0L
)

enum class MediaControlAction {
    PLAY,
    PAUSE,
    TOGGLE_PLAY_PAUSE,
    NEXT,
    PREVIOUS,
    STOP
}

enum class BrowserPlaybackState {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ENDED
}

object MediaSessionManager {

    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    private val _currentMetadata = mStateFlow<BrowserMediaMetadata?>(null)
    val currentMetadata = _currentMetadata.asStateFlow()

    private val _playbackState = mStateFlow(BrowserPlaybackState.IDLE)
    val playbackState = _playbackState.asStateFlow()

    private val _activeMediaTabId = mStateFlow<Str?>(null)
    val activeMediaTabId = _activeMediaTabId.asStateFlow()

    private val _currentPositionMs = mStateFlow(0L)
    val currentPositionMs = _currentPositionMs.asStateFlow()

    /** Playback speed reported by the page, surfaced in the system media player. */
    private val _currentPlaybackRate = mStateFlow(1f)
    val currentPlaybackRate = _currentPlaybackRate.asStateFlow()

    private val _controlActions = MutableSharedFlow<MediaControlAction>(extraBufferCapacity = 16)
    val controlActions = _controlActions.asSharedFlow()

    // Strong/weak registry of WebViews per tabId so background commands can be directly dispatched
    private val webViewRegistry = java.util.concurrent.ConcurrentHashMap<Str, WeakReference<WebView>>()

    @Volatile
    private var isServiceActive = no

    fun registerWebView(tabId: Str, webView: WebView) {
        webViewRegistry[tabId] = WeakReference(webView)
    }

    fun unregisterWebView(tabId: Str) {
        webViewRegistry.remove(tabId)
    }

    fun updateMetadata(
        context: Context,
        tabId: Str,
        title: Str,
        artist: Str,
        album: Str = "",
        artworkUrl: Str = "",
        durationMs: Long = 0L
    ) {
        val cleanTitle = title.trim().ifBlank { "Playing Audio" }
        val cleanArtist = artist.trim().ifBlank { "Feather Browser" }
        val current = _currentMetadata.value
        val isSameTrack = current?.tabId == tabId &&
            current.title == cleanTitle &&
            current.artist == cleanArtist &&
            (artworkUrl.isBlank() || current.artworkUrl.isBlank() || current.artworkUrl == artworkUrl)
        val effectiveArtworkUrl = if (artworkUrl.isNotBlank()) {
            artworkUrl
        } else if (isSameTrack && current.artworkUrl.isNotBlank()) {
            current.artworkUrl
        } else {
            ""
        }
        // Never carry the previous video's duration into a new track. That was the cause of
        // the notification seek bar briefly showing the old length (or the ad's length).
        val effectiveDuration = when {
            durationMs > 0L -> durationMs
            isSameTrack -> current?.durationMs ?: 0L
            else -> 0L
        }
        val meta = BrowserMediaMetadata(
            title = cleanTitle,
            artist = cleanArtist,
            album = album,
            artworkUrl = effectiveArtworkUrl,
            tabId = tabId,
            durationMs = effectiveDuration
        )
        _currentMetadata.value = meta
        _activeMediaTabId.value = tabId

        // Only start or update service if media is currently playing or service is already active
        if (_playbackState.value == BrowserPlaybackState.PLAYING || _playbackState.value == BrowserPlaybackState.BUFFERING || isServiceActive) {
            startOrUpdateService(context)
        }
    }

    fun updatePlaybackState(
        context: Context,
        tabId: Str,
        state: BrowserPlaybackState
    ) {
        val isCurrentlyActive = _playbackState.value == BrowserPlaybackState.PLAYING || _playbackState.value == BrowserPlaybackState.BUFFERING
        val isNewActive = state == BrowserPlaybackState.PLAYING || state == BrowserPlaybackState.BUFFERING

        if (!isNewActive && !isCurrentlyActive && !isServiceActive) {
            return
        }

        if (isNewActive) {
            val prevTabId = _activeMediaTabId.value
            if (prevTabId != null && prevTabId != tabId) {
                // Another tab has started playing media! Pause the previous tab so sound sources don't overlap
                val prevWebView = webViewRegistry[prevTabId]?.get()
                prevWebView?.post {
                    prevWebView.evaluateJavascript(
                        "if (typeof window.__feather_media_pause === 'function') { window.__feather_media_pause(); }",
                        null
                    )
                }
            }
        }

        _playbackState.value = state
        _activeMediaTabId.value = tabId

        if (state == BrowserPlaybackState.ENDED) {
            onMediaEnded(context, tabId)
            return
        }

        if (isNewActive) {
            if (_currentMetadata.value == null) {
                _currentMetadata.value = BrowserMediaMetadata(
                    title = "YouTube Video",
                    artist = "YouTube",
                    album = "Feather Browser",
                    artworkUrl = "",
                    tabId = tabId
                )
            }
            startOrUpdateService(context)
        } else if (isServiceActive) {
            startOrUpdateService(context)
        }
    }

    /**
     * Runs [script] on the WebView that owns the media session (falling back to any live
     * WebView) on the main thread, so controls keep working while the app is in the
     * background.
     */
    private fun evaluateOnMediaWebView(tabId: String?, script: String) {
        val targetTabId = tabId?.takeIf { it.isNotBlank() } ?: _activeMediaTabId.value
        val webView = targetTabId?.let { webViewRegistry[it]?.get() }
            ?: webViewRegistry.values.firstNotNullOfOrNull { it.get() }
            ?: return
        webView.post {
            try {
                webView.evaluateJavascript(script, null)
            } catch (e: Throwable) { }
        }
    }

    fun dispatchAction(action: MediaControlAction) {
        when (action) {
            MediaControlAction.PLAY -> _playbackState.value = BrowserPlaybackState.PLAYING
            MediaControlAction.PAUSE -> _playbackState.value = BrowserPlaybackState.PAUSED
            MediaControlAction.TOGGLE_PLAY_PAUSE -> { if (_playbackState.value == BrowserPlaybackState.PLAYING) _playbackState.value = BrowserPlaybackState.PAUSED else _playbackState.value = BrowserPlaybackState.PLAYING }
            MediaControlAction.STOP -> _playbackState.value = BrowserPlaybackState.PAUSED
            else -> {}
        }
        scope.launch {
            _controlActions.emit(action)
        }
        // Also execute directly on the registered WebView on the Main thread to ensure background execution succeeds
        val targetTabId = _activeMediaTabId.value
        val webView = targetTabId?.let { webViewRegistry[it]?.get() }
            ?: webViewRegistry.values.firstNotNullOfOrNull { it.get() }

        if (webView != null) {
            webView.post {
                val script = when (action) {
                    MediaControlAction.PLAY -> {
                        "if (window.__feather_media_play) window.__feather_media_play(); else document.querySelector('video, audio')?.play();"
                    }
                    MediaControlAction.PAUSE -> {
                        "if (window.__feather_media_pause) window.__feather_media_pause(); else document.querySelector('video, audio')?.pause();"
                    }
                    MediaControlAction.TOGGLE_PLAY_PAUSE -> {
                        "if (window.__feather_media_toggle) window.__feather_media_toggle(); else if (window.__feather_media_play) window.__feather_media_play(); else document.querySelector('video, audio')?.play();"
                    }
                    MediaControlAction.NEXT -> {
                        "if (window.__feather_media_next) window.__feather_media_next();"
                    }
                    MediaControlAction.PREVIOUS -> {
                        "if (window.__feather_media_prev) window.__feather_media_prev();"
                    }
                    MediaControlAction.STOP -> {
                        "if (window.__feather_media_pause) window.__feather_media_pause(); else document.querySelector('video, audio')?.pause();"
                    }
                }
                try {
                    webView.evaluateJavascript(script, null)
                } catch (e: Throwable) {}
            }
        }
    }

    fun onMediaEnded(context: Context, tabId: String) {
        if (_activeMediaTabId.value == tabId || _activeMediaTabId.value == null) {
            scope.launch {
                // Grace period: YouTube SPA playlist/next-video transitions (and the end of a
                // skipped ad) briefly report ENDED before the next source starts. Being too
                // eager here stopped and restarted the notification, which looked like a
                // flicker in the lock-screen player.
                kotlinx.coroutines.delay(1500)
                val isActive = _playbackState.value == BrowserPlaybackState.PLAYING || _playbackState.value == BrowserPlaybackState.BUFFERING
                if (!isActive && (_activeMediaTabId.value == tabId || _activeMediaTabId.value == null)) {
                    stopPlayback(context)
                }
            }
        }
    }

    fun stopPlayback(context: Context) {
        _playbackState.value = BrowserPlaybackState.IDLE
        _currentMetadata.value = null
        _activeMediaTabId.value = null
        _currentPositionMs.value = 0L
        _currentPlaybackRate.value = 1f
        isServiceActive = false
        stopService(context)
    }

    /** Refreshes the media notification / lock screen player with the current state. */
    fun refreshNotification(context: Context) {
        if (_currentMetadata.value != null) {
            startOrUpdateService(context)
        }
    }

    /** Human-readable snapshot for logs / debugging the notification pipeline. */
    fun describeState(): String {
        val meta = _currentMetadata.value
        return "state=${_playbackState.value} tab=${_activeMediaTabId.value ?: "-"} " +
            "title='${meta?.title ?: "-"}' artwork=${!meta?.artworkUrl.isNullOrBlank()} " +
            "duration=${meta?.durationMs ?: 0} position=${_currentPositionMs.value} " +
            "rate=${_currentPlaybackRate.value} serviceActive=$isServiceActive"
    }

    fun updateProgress(context: Context, tabId: String, positionMs: Long, durationMs: Long) {
        // Ignore keep-alive reports from pages that do not own the media session at all.
        if (_activeMediaTabId.value != null && _activeMediaTabId.value != tabId) {
            return
        }
        if (_activeMediaTabId.value == null && _currentMetadata.value == null &&
            _playbackState.value != BrowserPlaybackState.PLAYING &&
            _playbackState.value != BrowserPlaybackState.BUFFERING
        ) {
            return
        }
        val current = _currentMetadata.value
        val effectiveDuration = when {
            durationMs > 0L -> durationMs
            current?.tabId == tabId -> current.durationMs
            else -> 0L
        }
        if (positionMs >= 0) {
            _currentPositionMs.value = if (effectiveDuration > 0L) {
                positionMs.coerceIn(0L, effectiveDuration)
            } else {
                positionMs
            }
        }
        var durationChanged = false
        if (current != null && current.tabId == tabId) {
            if (effectiveDuration > 0L && current.durationMs != effectiveDuration) {
                _currentMetadata.value = current.copy(durationMs = effectiveDuration)
                durationChanged = true
            }
        } else if (effectiveDuration > 0L) {
            _currentMetadata.value = BrowserMediaMetadata(
                title = "YouTube Video",
                artist = "YouTube",
                album = "Feather Browser",
                artworkUrl = "",
                tabId = tabId,
                durationMs = effectiveDuration
            )
            durationChanged = true
            _activeMediaTabId.value = tabId
        }
        val isActive = _playbackState.value == BrowserPlaybackState.PLAYING || _playbackState.value == BrowserPlaybackState.BUFFERING
        // Duration changes are rare (one per video) and must reach the running service so
        // its seek bar and metadata are rebuilt. Ordinary position ticks are read by the
        // service's own ticker, so they do not post an intent.
        if ((!isServiceActive && isActive && _currentMetadata.value != null) ||
            (isServiceActive && durationChanged)
        ) {
            startOrUpdateService(context)
        }
    }

    fun seekTo(context: Context, tabId: String, positionMs: Long) {
        if (positionMs >= 0) {
            _currentPositionMs.value = positionMs
        }
        evaluateOnMediaWebView(
            tabId,
            "if (window.__feather_media_seek) window.__feather_media_seek($positionMs);"
        )
        val isActive = _playbackState.value == BrowserPlaybackState.PLAYING || _playbackState.value == BrowserPlaybackState.BUFFERING
        if (isServiceActive || isActive) {
            startOrUpdateService(context)
        }
    }

    /**
     * Relative seek for the system media player's skip buttons (the same 10 second steps
     * Chromium based browsers expose). The reported position is moved optimistically so the
     * seek bar follows the button press immediately.
     */
    fun seekBy(context: Context, tabId: String, deltaSeconds: Double) {
        if (_activeMediaTabId.value != null && _activeMediaTabId.value != tabId) return
        val deltaMs = (deltaSeconds * 1000.0).toLong()
        val durationMs = _currentMetadata.value?.durationMs ?: 0L
        var target = _currentPositionMs.value + deltaMs
        if (target < 0L) target = 0L
        if (durationMs > 0L && target > durationMs) target = durationMs
        _currentPositionMs.value = target
        evaluateOnMediaWebView(
            tabId,
            "if (window.__feather_media_seek_by) window.__feather_media_seek_by($deltaSeconds);"
        )
        val isActive = _playbackState.value == BrowserPlaybackState.PLAYING || _playbackState.value == BrowserPlaybackState.BUFFERING
        if (isServiceActive || isActive) {
            startOrUpdateService(context)
        }
    }

    /** Playback speed reported by the page (used for the system media player's speed chip). */
    fun updatePlaybackRate(context: Context, tabId: String, rate: Float) {
        if (_activeMediaTabId.value != null && _activeMediaTabId.value != tabId) return
        if (rate > 0f && rate.isFinite()) {
            _currentPlaybackRate.value = rate
        }
    }

    /** Applies a new playback speed from the system media player. */
    fun setPlaybackRate(context: Context, rate: Float) {
        val value = if (rate > 0f && rate.isFinite()) rate else 1f
        _currentPlaybackRate.value = value
        evaluateOnMediaWebView(
            _activeMediaTabId.value,
            "if (window.__feather_media_set_rate) window.__feather_media_set_rate($value);"
        )
        if (isServiceActive) {
            startOrUpdateService(context)
        }
    }

    /** Ducks (or restores) the page volume while another app temporarily owns audio focus. */
    fun duckMedia(context: Context, duck: Boolean) {
        evaluateOnMediaWebView(
            _activeMediaTabId.value,
            "if (window.__feather_media_duck) window.__feather_media_duck($duck);"
        )
    }

    private fun startOrUpdateService(context: Context) {
        val isActive = _playbackState.value == BrowserPlaybackState.PLAYING || _playbackState.value == BrowserPlaybackState.BUFFERING
        if (!isActive && _currentMetadata.value == null) {
            return
        }
        try {
            isServiceActive = true
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = MediaPlaybackService.ACTION_UPDATE_STATE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            // Safe fallback if background execution limits apply
        }
    }

    private fun stopService(context: Context) {
        try {
            isServiceActive = false
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = MediaPlaybackService.ACTION_STOP
            }
            context.startService(intent)
        } catch (e: Exception) {
            // If the service isn't running (or background start limits apply), there is
            // nothing to stop; make sure a stale notification can't linger.
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.cancel(MediaPlaybackService.NOTIFICATION_ID)
            } catch (ex: Exception) { }
        }
    }
}



class MediaPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "feather_media_playback_channel_v4"
        const val NOTIFICATION_ID = 2001
        private const val TAG = "MediaPlaybackService"

        /** Position is re-published to the media session once per second while playing. */
        private const val TICKER_INTERVAL_MS = 1000L

        /** How long a failed artwork download is remembered before it is retried. */
        private const val ARTWORK_RETRY_COOLDOWN_MS = 60_000L

        /** Skip step used by the system media player's rewind / fast forward buttons. */
        private const val SKIP_STEP_SECONDS = 10.0

        /** Extra carrying the tab that owns the media session, so tapping the notification
         *  brings the user back to the page that is actually playing. */
        const val EXTRA_MEDIA_TAB_ID = "com.example.media.EXTRA_MEDIA_TAB_ID"

        const val ACTION_UPDATE_STATE = "com.example.media.UPDATE_STATE"
        const val ACTION_PLAY = "com.example.media.PLAY"
        const val ACTION_PAUSE = "com.example.media.PAUSE"
        const val ACTION_TOGGLE = "com.example.media.TOGGLE"
        const val ACTION_NEXT = "com.example.media.NEXT"
        const val ACTION_PREV = "com.example.media.PREV"
        const val ACTION_STOP = "com.example.media.STOP"

        // Only the artwork of the current / recently played videos is needed; 8 square
        // 512px thumbnails keep the cache well under a couple of megabytes.
        private val artworkCache = LruCache<String, Bitmap>(8)

        /**
         * Creates the media notification channel. Safe to call from anywhere (also invoked
         * early from BrowserApplication.onCreate so the channel exists before the service
         * needs it). Idempotent.
         */
        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Media Playback",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Background audio and media playback controls"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(null, null)
                    enableVibration(false)
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(channel)
            }
        }

        /** One-line diagnostic snapshot of the notification presentation state. */
        private fun logNotificationState(context: Context, where: String) {
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val enabled = manager.areNotificationsEnabled()
                var postPermission = "n/a"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    postPermission = if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        == android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) "GRANTED" else "DENIED"
                }
                val channelImportanceStr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = manager.getNotificationChannel(CHANNEL_ID)
                    if (channel != null) "exists(importance=${channel.importance})" else "MISSING"
                } else {
                    "n/a"
                }
                android.util.Log.i(
                    TAG,
                    "[$where] notificationsEnabled=$enabled postNotifications=$postPermission " +
                        "channel=$channelImportanceStr"
                )
            } catch (e: Throwable) {
                android.util.Log.e(TAG, "[$where] notification state diagnostics failed", e)
            }
        }
    }

    private var mediaSession: MediaSessionCompat? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var cachedArtworkUrl: String = ""
    private var cachedArtworkBitmap: Bitmap? = null
    private var cachedArtworkTitleKey: String = ""
    private var artworkRequestId = 0
    private val inFlightArtwork = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val failedArtwork = java.util.Collections.synchronizedMap(mutableMapOf<String, Long>())

    // Keeps the system media seek bar (Android 13+ notification, lock screen, Bluetooth,
    // Android Auto) moving between the once-per-second position reports that arrive from the
    // page, so the bar never freezes or drifts away from the player's own progress bar.
    private val progressHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var lastPushedPositionMs = -1L
    private var lastPushedState = -1
    private var lastPushedRate = -1f
    private var lastPushedDurationMs = -1L
    private var tickerRunning = false
    private val progressTicker = object : Runnable {
        override fun run() {
            tickerRunning = false
            try {
                val state = MediaSessionManager.playbackState.value
                val isActive = state == BrowserPlaybackState.PLAYING || state == BrowserPlaybackState.BUFFERING
                if (!isActive) return
                pushPlaybackStateOnly()
                tickerRunning = true
                progressHandler.postDelayed(this, TICKER_INTERVAL_MS)
            } catch (e: Throwable) {
                tickerRunning = false
            }
        }
    }
    // Set when the service is (re)started solely to process a STOP command, so onCreate
    // does not promote an empty service to foreground and briefly post a phantom notification.
    private var pendingStop = false

    // --- Audio focus --------------------------------------------------------------
    // Deliberate design: this service NEVER requests Android audio focus.
    //
    // The Chromium WebView that plays the video lives in this same app and already owns
    // system audio focus on behalf of the page (that is how YouTube in a WebView pauses
    // when another app starts playing). A focus request from here is a *second, competing*
    // requester, so the system revokes focus from the WebView with AUDIOFOCUS_LOSS and
    // Chromium responds by pausing the page media. Since requestAudioFocusIfNeeded() ran on
    // every PLAYING report (and abandonAudioFocus() on every PAUSED report), each play press
    // ended in an instant pause - an infinite request/steal/pause loop.
    //
    // Letting the WebView keep the focus also keeps the Chromium audio-focus behaviours for
    // free: pause on phone calls / other apps, ducking under navigation prompts, and resume
    // after transient losses are all handled by the page's own player. What the page cannot
    // do itself is still covered below (headphone unplug) and by the pause/duck entry points
    // in the page script, which keep the notification in sync via the FeatherMediaBridge.

    /** Pauses playback in the page and immediately reflects it in the notification. */
    private fun pauseForAudioFocus() {
        try {
            MediaSessionManager.dispatchAction(MediaControlAction.PAUSE)
            updateNotificationAndSession()
        } catch (e: Throwable) { }
    }

    // Headphones unplugged: Chromium pauses media, and so do we.
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                android.util.Log.i(TAG, "ACTION_AUDIO_BECOMING_NOISY -> pausing playback")
                pauseForAudioFocus()
            }
        }
    }
    private var noisyReceiverRegistered = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel(this)
        registerNoisyReceiver()
        setupMediaSession()

        val metadata = MediaSessionManager.currentMetadata.value
        val playbackState = MediaSessionManager.playbackState.value
        val isPlaying = playbackState == BrowserPlaybackState.PLAYING || playbackState == BrowserPlaybackState.BUFFERING

        if (metadata == null && !isPlaying) {
            // Nothing to present yet (e.g. service started only to receive ACTION_STOP).
            // Skip foreground promotion; onStartCommand will stop us immediately.
            pendingStop = true
            android.util.Log.i(TAG, "onCreate: no active playback -> skipping foreground promotion")
            return
        }
        logNotificationState(this, "onCreate")

        val title = metadata?.title?.ifBlank { "Media Playback" } ?: "Media Playback"
        val artist = metadata?.artist?.ifBlank { "Feather Browser" } ?: "Feather Browser"
        val album = metadata?.album?.ifBlank { "Feather Browser" } ?: "Feather Browser"

        // Immediate foreground promotion to comply with Android 8+ 5-second deadline
        val initialNotification = buildNotification(
            title = title,
            artist = artist,
            album = album,
            isPlaying = isPlaying,
            artwork = cachedArtworkBitmap
        )
        promoteToForeground(initialNotification)
    }

    private fun setupMediaSession() {
        val session = MediaSessionCompat(this, "FeatherMediaSession")
        session.setFlags(
            MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
            MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
        )

        session.setSessionActivity(buildSessionActivityIntent(MediaSessionManager.activeMediaTabId.value ?: ""))

        session.setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() {
                MediaSessionManager.dispatchAction(MediaControlAction.PLAY)
            }

            override fun onPause() {
                MediaSessionManager.dispatchAction(MediaControlAction.PAUSE)
            }

            override fun onSkipToNext() {
                MediaSessionManager.dispatchAction(MediaControlAction.NEXT)
            }

            override fun onSkipToPrevious() {
                MediaSessionManager.dispatchAction(MediaControlAction.PREVIOUS)
            }

            override fun onStop() {
                stopProgressTicker()
                MediaSessionManager.stopPlayback(this@MediaPlaybackService)
                session.isActive = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.cancel(NOTIFICATION_ID)
                stopSelf()
            }

            override fun onSeekTo(pos: Long) {
                val tabId = MediaSessionManager.activeMediaTabId.value ?: ""
                MediaSessionManager.seekTo(this@MediaPlaybackService, tabId, pos)
            }

            override fun onFastForward() {
                val tabId = MediaSessionManager.activeMediaTabId.value ?: ""
                MediaSessionManager.seekBy(this@MediaPlaybackService, tabId, SKIP_STEP_SECONDS)
            }

            override fun onRewind() {
                val tabId = MediaSessionManager.activeMediaTabId.value ?: ""
                MediaSessionManager.seekBy(this@MediaPlaybackService, tabId, -SKIP_STEP_SECONDS)
            }

            override fun onSetPlaybackSpeed(speed: Float) {
                MediaSessionManager.setPlaybackRate(this@MediaPlaybackService, speed)
            }
        })

        session.isActive = true
        mediaSession = session
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_UPDATE_STATE
        android.util.Log.i(TAG, "onStartCommand action=$action startId=$startId pendingStop=$pendingStop")

        when (action) {
            ACTION_PLAY -> MediaSessionManager.dispatchAction(MediaControlAction.PLAY)
            ACTION_PAUSE -> MediaSessionManager.dispatchAction(MediaControlAction.PAUSE)
            ACTION_TOGGLE -> MediaSessionManager.dispatchAction(MediaControlAction.TOGGLE_PLAY_PAUSE)
            ACTION_NEXT -> MediaSessionManager.dispatchAction(MediaControlAction.NEXT)
            ACTION_PREV -> MediaSessionManager.dispatchAction(MediaControlAction.PREVIOUS)
            ACTION_STOP -> {
                stopProgressTicker()
                MediaSessionManager.stopPlayback(this)
                mediaSession?.setActive(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.cancel(NOTIFICATION_ID)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_STATE -> {
                if (pendingStop) {
                    // onCreate skipped foreground promotion because there was no active
                    // playback at that moment. Re-check now: if state arrived in between,
                    // run the normal update path; otherwise shut down cleanly without ever
                    // having posted a notification.
                    val metadata = MediaSessionManager.currentMetadata.value
                    val ps = MediaSessionManager.playbackState.value
                    val active = metadata != null ||
                        ps == BrowserPlaybackState.PLAYING || ps == BrowserPlaybackState.BUFFERING
                    if (!active) {
                        android.util.Log.i(TAG, "ACTION_UPDATE_STATE with no active playback -> stopping without posting notification")
                        mediaSession?.setActive(false)
                        stopSelf()
                        return START_NOT_STICKY
                    }
                    pendingStop = false
                }
                updateNotificationAndSession()
                return START_NOT_STICKY
            }
        }

        updateNotificationAndSession()
        return START_NOT_STICKY
    }

    private fun updateNotificationAndSession() {
        val metadata = MediaSessionManager.currentMetadata.value
        val isPlaying = (MediaSessionManager.playbackState.value == BrowserPlaybackState.PLAYING || MediaSessionManager.playbackState.value == BrowserPlaybackState.BUFFERING)

        if (metadata == null && !isPlaying) {
            stopProgressTicker()
            mediaSession?.setActive(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(NOTIFICATION_ID)
            stopSelf()
            return
        }
        if (!isPlaying) stopProgressTicker()

        val title = metadata?.title?.ifBlank { "Media Playing" } ?: "Media Playing"
        val artist = metadata?.artist?.ifBlank { "Feather Browser" } ?: "YouTube"
        val album = metadata?.album?.ifBlank { "Feather Browser" } ?: "Feather Browser"
        val artworkUrl = metadata?.artworkUrl?.trim() ?: ""
        val durationMs = metadata?.durationMs ?: 0L
        val positionMs = MediaSessionManager.currentPositionMs.value.let {
            if (durationMs > 0L) it.coerceIn(0L, durationMs) else it.coerceAtLeast(0L)
        }

        if (artworkUrl.isNotBlank()) {
            if (artworkUrl != cachedArtworkUrl) {
                // A new video (or a re-resolved thumbnail) always invalidates the previous
                // bitmap so the notification can never keep showing the old thumbnail.
                cachedArtworkUrl = artworkUrl
                cachedArtworkBitmap = artworkCache.get(artworkUrl)
                artworkRequestId++
            }
        } else {
            cachedArtworkUrl = ""
            cachedArtworkBitmap = null
        }
        val trackKey = (metadata?.tabId ?: "") + "|" + title
        if (trackKey != cachedArtworkTitleKey) {
            cachedArtworkTitleKey = trackKey
            artworkRequestId++
        }

        // Update MediaSession state (position + duration drive the system seek bar)
        val isBuffering = MediaSessionManager.playbackState.value == BrowserPlaybackState.BUFFERING
        val playbackState = buildPlaybackState(isPlaying, isBuffering, positionMs, durationMs)
        mediaSession?.setPlaybackState(playbackState)
        mediaSession?.isActive = true
        lastPushedPositionMs = positionMs
        lastPushedState = playbackState.state
        lastPushedRate = MediaSessionManager.currentPlaybackRate.value
        lastPushedDurationMs = durationMs

        // Keep the position flowing between the once-per-second reports from the page.
        // Audio focus is NOT requested here on purpose (see the note at the top of the
        // class): this app already owns it through the WebView that is playing, and a
        // competing request from the service makes Chromium pause the page media -
        // which is exactly the pause-on-play regression this used to cause.
        if (isPlaying) {
            startProgressTicker()
        }

        val metaBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album)
        if (durationMs > 0L) {
            metaBuilder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs)
        }

        if (cachedArtworkBitmap != null) {
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, cachedArtworkBitmap)
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, cachedArtworkBitmap)
        }
        mediaSession?.setMetadata(metaBuilder.build())

        // Tapping the notification / lock screen player returns to the tab that owns the
        // media session instead of whatever tab was open last.
        mediaSession?.setSessionActivity(buildSessionActivityIntent(metadata?.tabId ?: ""))

        val notification = buildNotification(title, artist, album, isPlaying, cachedArtworkBitmap)
        promoteToForeground(notification)
        android.util.Log.i(TAG, "notify -> ${MediaSessionManager.describeState()}")
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) { }

        // Asynchronously fetch artwork when the URL is new (or a previous attempt failed)
        if (artworkUrl.isNotBlank() && cachedArtworkBitmap == null) {
            val targetUrl = artworkUrl
            val requestId = artworkRequestId
            val lastFailure = failedArtwork[targetUrl] ?: 0L
            val failedRecently = lastFailure > 0L && (System.currentTimeMillis() - lastFailure) < ARTWORK_RETRY_COOLDOWN_MS
            if (!failedRecently && inFlightArtwork.add(targetUrl)) {
                android.util.Log.i(TAG, "Fetching artwork for '$title' <- $targetUrl")
                serviceScope.launch {
                    val bmp = fetchBitmap(targetUrl)
                    inFlightArtwork.remove(targetUrl)
                    if (bmp != null) {
                        artworkCache.put(targetUrl, bmp)
                        failedArtwork.remove(targetUrl)
                    } else {
                        if (failedArtwork.size > 40) failedArtwork.clear()
                        failedArtwork[targetUrl] = System.currentTimeMillis()
                        android.util.Log.w(TAG, "Artwork download failed for $targetUrl")
                    }
                    if (bmp != null && cachedArtworkUrl == targetUrl && requestId == artworkRequestId) {
                        cachedArtworkBitmap = bmp

                        // Update MediaSession metadata with artwork for Android 11+ System Media Carousel
                        val latestMeta = MediaSessionManager.currentMetadata.value
                        val currentPlaybackState = MediaSessionManager.playbackState.value
                        val currentIsPlaying = currentPlaybackState == BrowserPlaybackState.PLAYING || currentPlaybackState == BrowserPlaybackState.BUFFERING
                        val currentIsBuffering = currentPlaybackState == BrowserPlaybackState.BUFFERING
                        val latestTitle = latestMeta?.title ?: title
                        val latestArtist = latestMeta?.artist ?: artist
                        val latestAlbum = latestMeta?.album ?: album
                        val latestDuration = latestMeta?.durationMs ?: durationMs
                        val latestPosition = MediaSessionManager.currentPositionMs.value

                        val updatedMetaBuilder = MediaMetadataCompat.Builder()
                            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, latestTitle)
                            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, latestArtist)
                            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, latestAlbum)
                            .putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, bmp)
                            .putBitmap(MediaMetadataCompat.METADATA_KEY_ART, bmp)
                        if (latestDuration > 0L) {
                            updatedMetaBuilder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, latestDuration)
                        }
                        mediaSession?.setMetadata(updatedMetaBuilder.build())
                        mediaSession?.setPlaybackState(
                            buildPlaybackState(
                                currentIsPlaying,
                                currentIsBuffering,
                                latestPosition,
                                latestDuration
                            )
                        )

                        val updatedNotification = buildNotification(
                            title = latestTitle,
                            artist = latestArtist,
                            album = latestAlbum,
                            isPlaying = currentIsPlaying,
                            artwork = bmp
                        )
                        promoteToForeground(updatedNotification)
                        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                        manager?.notify(NOTIFICATION_ID, updatedNotification)
                    }
                }
            }
        }
    }

    /**
     * Builds the media session playback state. Position and duration are what Android 13+ uses
     * to render the seek bar in the media notification / lock screen player, so both must be
     * real values (`PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN` hides the bar entirely).
     */
    private fun buildPlaybackState(
        isPlaying: Boolean,
        isBuffering: Boolean,
        positionMs: Long,
        durationMs: Long = 0L
    ): PlaybackStateCompat {
        val state = when {
            isBuffering -> PlaybackStateCompat.STATE_BUFFERING
            isPlaying -> PlaybackStateCompat.STATE_PLAYING
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        val rate = MediaSessionManager.currentPlaybackRate.value.takeIf { it.isFinite() && it > 0f } ?: 1f
        val speed = if (isPlaying || isBuffering) rate else 0f
        val safePosition = if (durationMs > 0L) {
            positionMs.coerceIn(0L, durationMs)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        return PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_PLAY_PAUSE or
                PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                PlaybackStateCompat.ACTION_STOP or
                PlaybackStateCompat.ACTION_SEEK_TO or
                PlaybackStateCompat.ACTION_FAST_FORWARD or
                PlaybackStateCompat.ACTION_REWIND or
                PlaybackStateCompat.ACTION_SET_PLAYBACK_SPEED
            )
            .setState(state, safePosition, speed)
            .build()
    }

    private fun startProgressTicker() {
        if (tickerRunning) return
        tickerRunning = true
        progressHandler.removeCallbacks(progressTicker)
        progressHandler.postDelayed(progressTicker, TICKER_INTERVAL_MS)
    }

    private fun stopProgressTicker() {
        tickerRunning = false
        progressHandler.removeCallbacks(progressTicker)
        lastPushedPositionMs = -1L
        lastPushedState = -1
        lastPushedRate = -1f
        lastPushedDurationMs = -1L
    }

    /**
     * Re-publishes only the playback state (position / rate) of the media session. The system
     * media controls listen to the session itself, so this updates the seek bar without
     * rebuilding and re-posting the notification every second.
     */
    private fun pushPlaybackStateOnly() {
        val session = mediaSession ?: return
        val state = MediaSessionManager.playbackState.value
        val isPlaying = state == BrowserPlaybackState.PLAYING
        val isBuffering = state == BrowserPlaybackState.BUFFERING
        val durationMs = MediaSessionManager.currentMetadata.value?.durationMs ?: 0L
        val positionMs = MediaSessionManager.currentPositionMs.value.let {
            if (durationMs > 0L) it.coerceIn(0L, durationMs) else it.coerceAtLeast(0L)
        }
        val rate = MediaSessionManager.currentPlaybackRate.value
        val compatState = when {
            isBuffering -> PlaybackStateCompat.STATE_BUFFERING
            isPlaying -> PlaybackStateCompat.STATE_PLAYING
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        // A duration change means the notification metadata (and its seek bar) must be
        // rebuilt, not just the playback state. This is what fixes the first second of a
        // new video showing the previous video's length.
        if (durationMs != lastPushedDurationMs) {
            updateNotificationAndSession()
            return
        }
        if (positionMs == lastPushedPositionMs && compatState == lastPushedState && rate == lastPushedRate) return
        session.setPlaybackState(buildPlaybackState(isPlaying, isBuffering, positionMs, durationMs))
        lastPushedPositionMs = positionMs
        lastPushedState = compatState
        lastPushedRate = rate
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        try {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            ContextCompat.registerReceiver(this, noisyReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            noisyReceiverRegistered = true
        } catch (e: Throwable) {
            android.util.Log.w(TAG, "Unable to register becoming-noisy receiver: ${e.message}")
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        noisyReceiverRegistered = false
        try {
            unregisterReceiver(noisyReceiver)
        } catch (e: Throwable) { }
    }

    private fun buildNotification(
        title: String,
        artist: String,
        album: String,
        isPlaying: Boolean,
        artwork: Bitmap?
    ): Notification {
        val prevIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_PREV },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseAction = if (isPlaying) ACTION_PAUSE else ACTION_PLAY
        val playPauseIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, MediaPlaybackService::class.java).apply { action = playPauseAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_NEXT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            4,
            Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIcon = if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
        val playPauseTitle = if (isPlaying) "Pause" else "Play"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(myAppRes)
            .setContentTitle(title)
            .setContentText(artist)
            .setSubText(album)
            .setContentIntent(contentPendingIntent)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .addAction(R.drawable.ic_media_prev, "Previous", prevIntent)
            .addAction(playPauseIcon, playPauseTitle, playPauseIntent)
            .addAction(R.drawable.ic_media_next, "Next", nextIntent)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
                    .setShowCancelButton(true)
                    .setCancelButtonIntent(stopIntent)
            )

        if (artwork != null) {
            builder.setLargeIcon(artwork)
        }

        return builder.build()
    }

    private fun promoteToForeground(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            android.util.Log.i(TAG, "startForeground OK id=$NOTIFICATION_ID")
        } catch (e: Exception) {
            // Never let foreground promotion (or artwork state) prevent the notification
            // from being presented: fall back to a plain notify().
            android.util.Log.e(TAG, "startForeground FAILED: ${e.message}", e)
            logNotificationState(this, "promoteToForeground-fallback")
            try {
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(NOTIFICATION_ID, notification)
            } catch (ex: Exception) {
                android.util.Log.e(TAG, "fallback notify() also failed", ex)
            }
        }
    }

    /**
     * Downloads a media thumbnail. YouTube only guarantees `hqdefault.jpg` / `mqdefault.jpg`
     * for every upload, so the higher quality variants are tried first and the function walks
     * down to the variants that always exist instead of giving up (which used to leave the
     * notification without artwork for many videos).
     */
    private suspend fun fetchBitmap(urlString: String): Bitmap? = withContext(Dispatchers.IO) {
        for (candidate in artworkCandidates(urlString)) {
            val bitmap = downloadBitmap(candidate)
            if (bitmap != null) return@withContext bitmap
        }
        null
    }

    /** Builds the ordered list of candidate thumbnail URLs for a given artwork URL. */
    private fun artworkCandidates(urlString: String): List<String> {
        val cleanUrl = when {
            urlString.startsWith("//") -> "https:$urlString"
            urlString.startsWith("/") -> "https://www.youtube.com$urlString"
            else -> urlString
        }
        val match = Regex("^https://i\\.ytimg\\.com/(?:vi|vi_webp)/([A-Za-z0-9_-]{11})/").find(cleanUrl)
            ?: return listOf(cleanUrl)
        val videoId = match.groupValues[1]
        val qualities = listOf("maxresdefault", "sddefault", "hq720", "hqdefault", "mqdefault")
        val ordered = LinkedHashSet<String>()
        ordered.add(cleanUrl)
        qualities.forEach { ordered.add("https://i.ytimg.com/vi/$videoId/$it.jpg") }
        return ordered.toList()
    }

    private fun downloadBitmap(urlString: String): Bitmap? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                doInput = true
                instanceFollowRedirects = true
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
                )
            }
            connection.connect()
            if (connection.responseCode !in 200..299) {
                null
            } else {
                java.io.BufferedInputStream(connection.inputStream).use { stream ->
                    val raw = BitmapFactory.decodeStream(stream)
                    if (raw == null) null else prepareArtwork(raw)
                }
            }
        } catch (e: Exception) {
            null
        } finally {
            try { connection?.disconnect() } catch (e: Exception) { }
        }
    }


    /**
     * Down-scales the downloaded thumbnail and center-crops it to a square: the media
     * notification / lock screen player renders artwork 1:1, so a letterboxed 4:3 thumbnail
     * (hqdefault.jpg) would otherwise show black bars.
     */
    private fun prepareArtwork(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val cropped = if (source.width != source.height) {
            try {
                Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
            } catch (e: Exception) {
                source
            }
        } else {
            source
        }
        val maxSide = 512
        if (cropped.width <= maxSide) return cropped
        return try {
            Bitmap.createScaledBitmap(cropped, maxSide, maxSide, true)
        } catch (e: Exception) {
            cropped
        }
    }

    private fun createNotificationChannel() = createNotificationChannel(this)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (!(MediaSessionManager.playbackState.value == BrowserPlaybackState.PLAYING || MediaSessionManager.playbackState.value == BrowserPlaybackState.BUFFERING)) {
            stopProgressTicker()
            MediaSessionManager.stopPlayback(this)
            mediaSession?.setActive(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(NOTIFICATION_ID)
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopProgressTicker()
        unregisterNoisyReceiver()
        mediaSession?.setActive(false)
        mediaSession?.release()
        mediaSession = null
        cachedArtworkBitmap = null
    }
}


*/
