//‼️‼️‼️ RULES:
//DONT SAVE ANY NOTIFI VALUE IN A GLOBAL VAR
//Call create channels when building notifi

package com.productivity.blockwise.Imports.UI_visible

import android.webkit.WebView
import android.webkit.JavascriptInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.productivity.blockwise.Imports.Utils.*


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
