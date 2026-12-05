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






