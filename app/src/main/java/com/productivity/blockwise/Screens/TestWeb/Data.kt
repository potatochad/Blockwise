package com.example  

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserViewModel
import com.example.media.MediaSessionManager
import com.example.screens.BrowserScreen
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*



import android.app.Application
import android.system.Os
import com.example.browser.DeviceUtils
import com.example.media.MediaPlaybackService
import com.example.privacy.WebViewProfileManager
import java.io.File
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*

class BrowserApplication : Application() {

    init {
        configureGraphicsEnvironment()
    }

    override fun attachBaseContext(base: android.content.Context?) {
        super.attachBaseContext(base)
        configureGraphicsEnvironment()
    }

    override fun onCreate() {
        super.onCreate()
        LazyKotlin.Init(this)
        
        configureGraphicsEnvironment()

        try {
            MediaPlaybackService.createNotificationChannel(this)
        } catch (e: Throwable) {
            log("Failed to create media notification channel")
        }

        // Clean up any improperly nested Code Cache inside HTTP Cache that breaks Chromium's SimpleIndexFile
        try {
            val cache = cacheDir
            val legacyWrongCache = File(cache, "WebView/Default/HTTP Cache/Code Cache")
            if (legacyWrongCache.exists()) {
                legacyWrongCache.deleteRecursively()
            }

            // Ensure standard root WebView cache directories exist with proper access permissions
            val defaultHttpCache = File(cache, "WebView/Default/HTTP Cache")
            if (!defaultHttpCache.exists()) {
                defaultHttpCache.mkdirs()
            }
            defaultHttpCache.setReadable(true, false)
            defaultHttpCache.setWritable(true, false)
            defaultHttpCache.setExecutable(true, false)

            val defaultCodeCache = File(cache, "WebView/Default/Code Cache")
            if (!defaultCodeCache.exists()) {
                defaultCodeCache.mkdirs()
            }
            defaultCodeCache.setReadable(true, false)
            defaultCodeCache.setWritable(true, false)
            defaultCodeCache.setExecutable(true, false)
        } catch (e: Throwable) { }

        // Finish profile deletions that WebKit had to defer because a WebView was still
        // alive at the time, and drop any private-session cookies from the last run.
        // Both must happen before the first WebView opens a profile.
        try {
            WebViewProfileManager.processPendingDeletions(this)
            WebViewProfileManager.clearProfileData(this, WebViewProfileManager.PRIVATE_PROFILE_ID)
        } catch (t: Throwable) {
            android.util.Log.w("BrowserApp", "Profile cleanup failed", t)
        }
    }

    private fun configureGraphicsEnvironment() {
        // In containerized and virtualized emulator environments, silence Mesa debug logging
        // and direct Mesa to software rendering to prevent rendernode ENOENT errors when /dev/dri is absent.
        try {
            Os.setenv("MESA_DEBUG", "silent", true)
            Os.setenv("MESA_LOG_FILE", "/dev/null", true)

            val hasDri = try {
                val driDir = File("/dev/dri")
                driDir.exists() && (driDir.listFiles()?.isNotEmpty() == true)
            } catch (e: Throwable) {
                false
            }

            if (!hasDri || DeviceUtils.isEmulator) {
                Os.setenv("LIBGL_ALWAYS_SOFTWARE", "1", true)
                Os.setenv("GALLIUM_DRIVER", "llvmpipe", true)
                Os.setenv("MESA_LOADER_DRIVER_OVERRIDE", "swrast", true)
            }
        } catch (e: Throwable) { }
    }
}




var AppLazyH by mutableStateOf(0.dp)


class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()
    private var notificationPermissionRequested = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // No action needed; notification is posted only when media actively begins playing
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
		
		LazyKotlin.InitActivity(this)
		
        enableEdgeToEdge()
        enableHighRefreshRate()

        handleIntent(intent)

        setContent {
			LazyKotlin.InitOnSetContent()
			AppLazyH = AppH - Device.bottomBarHeight()
			
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val useMaterialYou by viewModel.useMaterialYou.collectAsStateWithLifecycle()
            val isPrivateMode by viewModel.isPrivateMode.collectAsStateWithLifecycle()
            val playbackState by MediaSessionManager.playbackState.collectAsStateWithLifecycle()

            LaunchedEffect(playbackState) {
                if (playbackState == com.example.media.BrowserPlaybackState.PLAYING ||
                    playbackState == com.example.media.BrowserPlaybackState.BUFFERING
                ) {
                    requestNotificationPermissionIfNeeded()
                }
            }
			
			BrowserScreen(
				viewModel = viewModel,				
				modifier = Mod.maxS()
			)
            
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationPermissionRequested &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionRequested = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun enableHighRefreshRate() {
        if (com.example.browser.DeviceUtils.isEmulator) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val currentDisplay = display
                val maxRefresh = currentDisplay?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 0f
                if (maxRefresh > 60f) {
                    val params = window.attributes
                    params.preferredRefreshRate = maxRefresh
                    window.attributes = params
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                @Suppress("DEPRECATION")
                val currentDisplay = windowManager.defaultDisplay
                val maxRefresh = currentDisplay?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 0f
                if (maxRefresh > 60f) {
                    val params = window.attributes
                    params.preferredRefreshRate = maxRefresh
                    window.attributes = params
                }
            }
        } catch (e: Throwable) {
            // Safe fallback if display mode adjustment is restricted by system
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val action = intent?.action
        val data = intent?.dataString
        if (action == Intent.ACTION_VIEW && !data.isNullOrBlank()) {
            viewModel.navigateTo(data)
            intent.data = null
        }

        // Tapping the media notification / lock screen player should land on the tab that is
        // playing, not on whatever tab happened to be active last.
        val mediaTabId = intent?.getStringExtra(com.example.media.MediaPlaybackService.EXTRA_MEDIA_TAB_ID)
        if (!mediaTabId.isNullOrBlank()) {
            intent.removeExtra(com.example.media.MediaPlaybackService.EXTRA_MEDIA_TAB_ID)
            viewModel.openMediaTab(mediaTabId)
        }
    }
}
