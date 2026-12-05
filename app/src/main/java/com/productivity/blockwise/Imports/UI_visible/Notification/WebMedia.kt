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






