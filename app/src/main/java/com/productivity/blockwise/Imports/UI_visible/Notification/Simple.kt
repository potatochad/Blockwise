//‼️‼️‼️RULES:
//DONT SAVE ANY NOTIFI VALUE IN A GLOBAL VAR
//Call create channels when building notifi


package com.productivity.blockwise.Imports.UI_visible.Notification

import com.productivity.blockwise.Imports.Utils.Notification.*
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
import com.lazy.kotlin.utils.log.*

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



