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

//✴️✴️import com.cakker.lxplayer.playback.PlaybackBridge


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






