//‼️‼️‼️RULES:
//DONT SAVE ANY NOTIFI VALUE IN A GLOBAL VAR
//Call create channels when building notifi


package com.productivity.blockwise.Imports.UI_visible

import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.*
import android.content.Context
import android.webkit.WebView
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.media.session.MediaButtonReceiver
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.support.v4.media.MediaMetadataCompat

class WebMediaNotification(
    val id: Int = 100,
    val icon: Int = myAppRes
) {
    val context: Context = App
    var webView: WebView? = null
        private set

    val session = MediaSessionCompat(
        context,
        "WindWebMedia"
    )

    var title: Str = "Music"
        private set

    var artist: Str = ""
        private set

    var duration: Long = 0
        private set

    var isPlaying: Bool = false
        private set

    init {
        session.setCallback(object : MediaSessionCompat.Callback() {

            override fun onPlay() {
                play()
            }

            override fun onPause() {
                pause()
            }

            override fun onStop() {
                pause()
            }
        })

        session.isActive = true
    }

    fun connect(web: WebView) {
        webView = web
    }

    fun update(
        title: Str,
        artist: Str = "",
        duration: Long = 0,
        playing: Bool = false
    ) {
        this.title = title
        this.artist = artist
        this.duration = duration
        this.isPlaying = playing

        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(
                    MediaMetadataCompat.METADATA_KEY_TITLE,
                    title
                )
                .putString(
                    MediaMetadataCompat.METADATA_KEY_ARTIST,
                    artist
                )
                .putLong(
                    MediaMetadataCompat.METADATA_KEY_DURATION,
                    duration
                )
                .build()
        )

        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE
                )
                .setState(
                    if (playing)
                        PlaybackStateCompat.STATE_PLAYING
                    else
                        PlaybackStateCompat.STATE_PAUSED,
                    0,
                    if (playing) 1f else 0f
                )
                .build()
        )

        show()
    }

    fun play() {
        webView?.post {
            webView?.evaluateJavascript(
                """
                document.querySelector('video, audio')?.play();
                """.trimIndent(),
                null
            )
        }
    }

    fun pause() {
        webView?.post {
            webView?.evaluateJavascript(
                """
                document.querySelector('video, audio')?.pause();
                """.trimIndent(),
                null
            )
        }
    }

    fun show() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "wind_media",
                "Media playback",
                NotificationManager.IMPORTANCE_LOW
            )

            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        
        val playIntent =
            MediaButtonReceiver.buildMediaButtonPendingIntent(
                context,
                PlaybackStateCompat.ACTION_PLAY
            )

        val pauseIntent =
            MediaButtonReceiver.buildMediaButtonPendingIntent(
                context,
                PlaybackStateCompat.ACTION_PAUSE
            )

        val notification = NotificationCompat.Builder(
            context,
            "wind_media"
        )
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(artist)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .addAction(
                android.R.drawable.ic_media_play,
                "Play",
                playIntent
            )
            .addAction(
                android.R.drawable.ic_media_pause,
                "Pause",
                pauseIntent
            )
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1)
            )
            .build()

        NotificationManagerCompat.from(context)
            .notify(id, notification)
    }

    fun close() {
        session.isActive = false
        session.release()

        NotificationManagerCompat.from(context)
            .cancel(id)

        webView = null
    }
}
