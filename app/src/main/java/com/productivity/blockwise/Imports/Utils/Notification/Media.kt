package com.productivity.blockwise.Imports.Utils.Notification

import com.productivity.blockwise.Imports.UI_visible.Notification.*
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
import com.productivity.blockwise.Imports.UI_visible.*
import com.lazy.kotlin.App
import com.lazy.kotlin.utils.log.*



fun LazyMediaController.connect() {
    if (this.media != null || this.waitDo != null) return

    val token = SessionToken(
        App,
        ComponentName(App, BackgroundAudio::class.java)
    )

    this.waitDo = MediaController.Builder(App, token).buildAsync()

    this.waitDo?.addListener({
        try {
            this.media = this.waitDo?.get()
        } catch (e: Exception) {
            Vlog("Media connection failed: ${e.message}")
        }
    }, MoreExecutors.directExecutor())
}

fun LazyMediaController.onConnected(
    block: Do_<MediaController>
) {
    this.media?.let {
        block(it)
        return
    }

    this.connect()

    this.waitDo?.addListener({
        this.media?.let(block)
    }, MoreExecutors.directExecutor())
}


fun LazyMediaController.disconnect() {
    this.waitDo?.let(MediaController::releaseFuture)
    this.media = null
    this.waitDo = null
}


fun LazyMediaController.setAudio(uri: Str) {
    this.onConnected {
        it.setMediaItem(MediaItem.fromUri(uri))
        it.prepare()
    }
}


val LazyMediaController.audio: Uri?
    get() = this.media
        ?.currentMediaItem
        ?.localConfiguration
        ?.uri

val MediaController.audio: Uri?
    get() = this.currentMediaItem
        ?.localConfiguration
        ?.uri


fun BuildMediaNotificationItem(
    uri: Uri,
    title: Str,
    artist: Str,
    text: Str,
    image: Uri?
) = MediaItem.Builder()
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



fun setMediaNotificationItem(player: MediaController, item: MediaItem) {
    if (player.mediaItemCount == 0)
        player.setMediaItem(item)
    else
        player.replaceMediaItem(player.currentMediaItemIndex, item)
}
