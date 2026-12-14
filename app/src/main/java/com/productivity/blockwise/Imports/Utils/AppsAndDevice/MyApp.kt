package com.productivity.blockwise.Imports.Utils.AppsAndDevice

import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import android.app.*
import androidx.compose.ui.unit.*
import androidx.compose.runtime.*
import android.os.*
import android.content.*
import androidx.compose.ui.platform.*
import kotlinx.coroutines.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import androidx.activity.result.contract.ActivityResultContracts
import com.productivity.blockwise.*
import androidx.compose.runtime.getValue
import android.content.Intent
import androidx.navigation.NavHostController
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.*
import com.productivity.blockwise.Imports.Utils.*
import androidx.lifecycle.*
import com.productivity.blockwise.Imports.UI_visible.*
import java.lang.ref.WeakReference
import com.lazy.kotlin.LazyKotlin
import com.lazy.kotlin.AppH
import com.lazy.kotlin.AppW
import com.lazy.kotlin.scope


fun CloseMyApp() {
    AppActivity.it?.finishAffinity()
}


lateinit var AppNav: NavHostController
lateinit var permission: ActivityResultLauncher<Str>

var AppLazyH by mState(0.dp)
val AppPkg = "com.productivity.blockwise"


class TheApp : Application() {
    override fun onCreate() {
        super.onCreate()

		LazyKotlin.Init(this)

		try {
			AppCrash.printLastCrash(this)
			AppCrash.install(this)
		} catch(e: Exception){
			Vlog("Logs crashed: ${e.message}")
		}
    }
}




	
class AppUI : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

		WindowCompat.enableEdgeToEdge(window)

		LazyKotlin.InitActivity(this)
		InitAppState()
		
		permission = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            log("permission granted?: $granted")
		}
		
		HandleIntent(intent)
		
		AppStart_beforeUI()
		

        setContent { 
			LazyKotlin.InitOnSetContent()

			AppNav = rememberNavController()
			AppLazyH = AppH - Device.bottomBarHeight()

			Bar.userLocation = toLatLng(Bar.userLatLng)
			
			BottomAppBarPadding{
				AppContent()
			}

        }
    }
	

	override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        HandleIntent(intent)
	}

	
}
