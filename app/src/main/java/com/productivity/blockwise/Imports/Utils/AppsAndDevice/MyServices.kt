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


class BackgroundAudio : Service() {

	//MediaSession Automatically gets audio and stuff for you.
	//You only need add the buttons.
	companion object {
        var mediaSession: MediaSessionCompat? = null
	}
    
    override fun onCreate() {
        super.onCreate()

        session = MediaSessionCompat(
            this,
            "BlockwiseBrowser"
        )

        session.isActive = true
    }

    override fun onDestroy() {
        session.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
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

















