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


//! ONLY use this for notifications
//it has id manager and can be easily messed up
class LazyNotification(
    val id: Int,
    title: Str = "Wind",
    text: Str = "",
    icon: Int = myAppRes
) {
    val manager = NotificationManager()
    val builder = NotificationBuilder()
        .title(title)
        .text(text)
        .icon(icon)
        .silentUpdates()

    var text: Str = text
       set(value) {
           field = value
           manager.notify(id, builder.text(value).build())
       }

    fun show() {
        manager.notify(id, builder.build())
    }

    fun cancel() {
        manager.cancel(id)
    }
}



private class MediaUI(
    val player: Player,//accepts oddly media item
    val uri: Uri,
    val title: Str,
    val artist: Str,
    val text: Str,
    val image: Uri?
) {
    init {
        val item = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setDisplayTitle(text)
                    .setArtworkUri(image)
                    .build()
            )
            .build()

        if (player.mediaItemCount == 0)
            player.setMediaItem(item)
        else
            player.replaceMediaItem(player.currentMediaItemIndex, item)
    }
}
private fun MediaPlayer() = ExoPlayer.Builder(App).build()

class LazyMediaController {
    var media: MediaController? = null
        private set
    
    var waitDo: ListenableFuture<MediaController>? = null

    init {
        val token = SessionToken(
            App,
            ComponentName(App, BackgroundAudio::class.java)
        )

        waitDo = MediaController.Builder(App, token).buildAsync()

        waitDo?.addListener({
            media = waitDo?.get()
        }, MoreExecutors.directExecutor())
    }

    fun close() {
        waitDo?.let(MediaController::releaseFuture)
        media = null
        waitDo = null
    }
    
    fun audio(uri: Str) {
        media?.let {
            it.setMediaItem(MediaItem.fromUri(uri))
            it.prepare()
            it.play()
        }
    }
}



open class MediaNotificationController() {
    val controller = LazyMediaController()
    val media get() = controller.media
    protected var waitDo: ListenableFuture<MediaController>? = null
   
    protected val batch = LazyBatch(::update)

    protected open fun update() {
        val item = media?.currentMediaItem ?: run {
            Vlog("No mediaItem or media")
            return
        }

        val uri = item.localConfiguration?.uri ?: run {
            Vlog("No audio, need audio")
            return
        }
        
        MediaUI(
            media!!,
            uri,
            title,
            artist,
            text,
            image
        )
    }

    open var title: Str = "Music"
    open var artist: Str = ""
    open var text: Str = ""
    open var image: Uri? = null
}



class MediaNotification : MediaNotificationController() {
    override var title: Str by batch("Music")
    override var artist: Str by batch("")
    override var text: Str by batch("")
    override var image: Uri? by batch(null)

    fun ui(block: MediaNotification.() -> Unit) {
        batch { block() }
    }

    val isConnected: Bool
        get() = media != null

    val isPlaying: Bool
        get() = media?.isPlaying == true

    val currentPosition: Long
        get() = media?.currentPosition ?: 0L

    val duration: Long
        get() = media?.duration ?: 0L

    fun play() = media?.play()
    fun pause() = media?.pause()
    fun stop() = media?.stop()
    fun goTo(x: Long) = media?.seekTo(x)
    fun volume(x: Float) {
        media?.volume = x.fromTo(0f, 1f)
    }
    fun speed(x: Float) = media?.setPlaybackSpeed(x)


    fun audio(uri: Str) = controller.audio(uri)
    fun close() = controller.close()
}




