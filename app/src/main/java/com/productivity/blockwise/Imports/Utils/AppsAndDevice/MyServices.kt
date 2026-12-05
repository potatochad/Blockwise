package com.productivity.blockwise.Imports.Utils.AppsAndDevice

import com.productivity.blockwise.*
import android.app.*
import kotlinx.coroutines.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import android.content.Intent
import com.productivity.blockwise.Imports.Utils.*
import com.productivity.blockwise.Imports.UI_visible.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.productivity.blockwise.Imports.UI_visible.Notification.*

class BrowserPlayer(
    looper: Looper,
    private val onPlay: (Boolean) -> Unit
) : SimpleBasePlayer(looper) {

    private var title = "Web audio"
    private var playing = false

    override fun getState(): State {
        return State.Builder()
            .setAvailableCommands(
                Player.Commands.Builder()
                    .add(Player.COMMAND_PLAY_PAUSE)
                    .add(Player.COMMAND_GET_METADATA)
                    .build()
            )
            .setPlaybackState(
                if (playing) Player.STATE_READY
                else Player.STATE_IDLE
            )
            .setPlayWhenReady(
                playing,
                Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST
            )
            .setPlaylistMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .build()
            )
            .build()
    }

    override fun handleSetPlayWhenReady(
        playWhenReady: Boolean
    ): ListenableFuture<*> {
        onPlay(playWhenReady)
        return Futures.immediateVoidFuture()
    }

    fun update(title: String, playing: Boolean) {
        this.title = title
        this.playing = playing
        invalidateState()
    }
}

class BackgroundAudio : MediaSessionService() {

    companion object {
        var mediaSession: MediaSession? = null
    }

    private lateinit var player: BrowserPlayer

    override fun onCreate() {
        super.onCreate()

        player = BrowserPlayer(
    Looper.getMainLooper()
) { play ->
    webView.post {
        webView.evaluateJavascript(
            if (play) {
                "window.WindWeb.play()"
            } else {
                "window.WindWeb.pause()"
            },
            null
        )
    }
		}
        mediaSession = MediaSession.Builder(
            this,
            player
        ).build()
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo
    ): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null

        player.release()

        super.onDestroy()
    }
}



class BackgroundService : Service() {
    val notifi = LazyNotification(1, "Background tasks", "Loading...")
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var job: Job? = null
    

    override fun onCreate() {
        super.onCreate()

		Permission.notification()

        startForeground(notifi)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        if (job?.isActive != true) {
            job = serviceScope.launch {
				while (yes){
					BackgroundWork(notifi)
				}
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        job?.cancel()
        serviceScope.cancel()

        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}

















