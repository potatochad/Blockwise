package com.productivity.blockwise.Imports.Utils.Notification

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



fun LazyMediaController.connect() {
    if (media != null || waitDo != null) return

    val token = SessionToken(App,
        ComponentName(App, BackgroundAudio::class.java)
    )

    waitDo = MediaController.Builder(App, token).buildAsync()

    waitDo?.addListener({
        try {
            media = waitDo?.get()
        } catch (e: Exception) {
            Vlog("Media connection failed: ${e.message}")
        }
    }, MoreExecutors.directExecutor())
}

fun LazyMediaController.onConnected(
    block: Do_<MediaController>
) {
    media?.let {
        block(it)
        return
    }

    connect()

    waitDo?.addListener({
        media?.let(block)
    }, MoreExecutors.directExecutor())
}



fun LazyMediaController.disconnect() {
    waitDo?.let(MediaController::releaseFuture)
    media = null
    waitDo = null
}



fun setMediaNotificationItem(player: MediaController, item: MediaItem) {
    if (player.mediaItemCount == 0)
        player.setMediaItem(item)
    else
        player.replaceMediaItem(player.currentMediaItemIndex, item)
}
