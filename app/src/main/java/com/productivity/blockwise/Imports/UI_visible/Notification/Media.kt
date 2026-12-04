//‼️‼️‼️RULES:
//DONT SAVE ANY NOTIFI VALUE IN A GLOBAL VAR
//Call create channels when building notifi

package com.productivity.blockwise.Imports.UI_visible.Notification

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
import com.productivity.blockwise.Imports.UI_visible.*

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






