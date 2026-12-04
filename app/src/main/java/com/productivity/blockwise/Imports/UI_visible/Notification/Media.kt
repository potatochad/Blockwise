//‼️‼️‼️RULES:
//DONT SAVE ANY NOTIFI VALUE IN A GLOBAL VAR
//Call create channels when building notifi

package com.productivity.blockwise.Imports.UI_visible

import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.*
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import android.content.ComponentName
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.ListenableFuture
import android.net.Uri
import androidx.media3.common.Player
import com.productivity.blockwise.Imports.Utils.Notification.*


//THIS GETS CALLED A LOT-> ADD A FORCED RUN ONCE
private class MediaUI(
    val controller: LazyMediaController?,
    val title: Str,
    val artist: Str,
    val text: Str,
    val image: Uri?
) {
    val media = controller?.media
    val item = media?.currentMediaItem
    val uri = media?.audio

    init {
        if (isNull(media, item, uri)) {
            Vlog("Connected: ${media != null}, Item: ${item != null}, Audio: $uri")
        } else {
            val item = BuildMediaNotificationItem(
                uri!!, title, artist, text, image
            )
            
            setMediaNotificationItem(media!!, item!!)
        }
    }
}

private fun MediaPlayer() = ExoPlayer.Builder(App).build()

class LazyMediaController {
    //if getting weird nulls and similar, might need to call onConnected.
    //use onConnected when using it
    var media: MediaController? = null
    var waitDo: ListenableFuture<MediaController>? = null

    init { this.connect() }

    fun close() = this.disconnect()
    fun audio(uri: Str) = this.setAudio(uri)
}


class MediaNotification {
    val controller = LazyMediaController()
    val media get() = controller.media
    val batch = LazyBatch(::update)

    fun update() {
        controller.onConnected {
            MediaUI(controller, 
                title, 
                artist, 
                text,
                image
            )
        }
    }

    var title: Str by batch("Music")
    var artist: Str by batch("")
    var text: Str by batch("")
    var image: Uri? by batch(null)

    fun ui(block: MediaNotification.() -> Unit) {
        batch { block() }
    }

    fun audio(uri: Str) = controller.audio(uri)
}


/*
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

        if (
                    
    }

    /**  =  = .://i\\.ytimg\\.com/(?:vi|vi_webp)/([A-Za-z0-9_-]{11})/").find(cleanUrl)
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
