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
import android.app.Service
import android.os.IBinder
import androidx.media.session.MediaButtonReceiver
import android.support.v4.media.session.MediaSessionCompat



class BackgroundAudio : MediaSessionService() {
    companion object {
        var session: MediaSessionCompat? = null

		private const val TAG = "LxMediaSessionService"
        const val NOTIFICATION_CHANNEL_ID = "lxplayer_playback"

        var sharedController: JsBridge? = null
    }

	private lateinit var player: WebViewPlayer
    private val serviceScope = appScope
    private var session: MediaSession? = null
    private var stateJob: Job? = null

    override fun onCreate() {
        super.onCreate()

		//NEED create notification channel✴️
		//And notification stuff for it

		player = WebViewPlayer()
        player.controller = sharedController

        stateJob = serviceScope {
            PlaybackBridge.state.collectLatest { st ->
                player.applyAll(st.song, st.isPlaying, st.positionSec, st.durationSec)
			}
        }
        session = MediaSession.Builder(this, player).build()
    }

	
	//Swiping the recent-apps list card of blockwise
	//That's what onTaskRemoved() refers to.
    override fun onTaskRemoved(rootIntent: Intent?) {
        // if (!player.isPlaying) stopSelf()
        super.onTaskRemoved(rootIntent)
	}

	override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

	override fun onDestroy() {
        // stateJob?.cancel()
        // serviceScope.cancel()
		
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
	}

    override fun onBind(intent: Intent?): IBinder? = null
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

















