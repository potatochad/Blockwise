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


fun setMediaNotificationItem(player: MediaController, item: MediaItem) {
    if (player.mediaItemCount == 0)
        player.setMediaItem(item)
    else
        player.replaceMediaItem(player.currentMediaItemIndex, item)
}
