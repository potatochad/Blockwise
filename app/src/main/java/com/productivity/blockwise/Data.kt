package com.productivity.blockwise 

import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.SaveData.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.NavControl.*
import com.productivity.blockwise.Screens.Settings.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import com.productivity.blockwise.Imports.Utils.Notification.*
import com.productivity.blockwise.Screens.*
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.productivity.blockwise.Imports.*
import com.productivity.blockwise.Imports.Utils.*
import kotlinx.serialization.*
import androidx.compose.foundation.text.selection.*
import com.productivity.blockwise.Imports.UI_visible.*
import com.google.maps.android.compose.*
import android.content.Intent
import androidx.navigation.NavGraphBuilder
import com.productivity.blockwise.Screens.Settings.LogScreen.*
import com.productivity.blockwise.Screens.Web.*
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import com.productivity.blockwise.Imports.UI_visible.Notification.*
import com.lazy.kotlin.AppState

/*! NEVER move bar and lists to another FOLDER, or other file
aka....got some functions in datatools, that though a bit tantrum...
yea....i cant figure out how fix it or rewire it...(kinda lazy--i made it long ago dont remember what did)
*/

fun newDay() {
}

//!! Global var that shouldnt be saved
var defaultScreen by mState("Main")
val pkgMyApp = "com.productivity.blockwise"
var SettingsItemCardColor = Color(0xFF121212)


object Bar {
	//BASIC
    var funTime by s(0)
    var Dpoints by s(0)

	
	var appCrashed by s(no)
	var lastDate by s("")
	var leftApp by s(no)
	var encryptedBackup by s(yes)
	var logs = sList<Str>("logs")
	
	var Url by s("https://google.com")
	

	//LOCATION
	var userLatLng by s("51.5074,-0.1278")
	var userLocation by synch(toLatLng(userLatLng)) {
		userLatLng = toStr(it)
	}
	var savedMapType by s(MapType.NORMAL.name)

	// LISTS
	var webWord = sList<WebWord>("WebWord", listOf("anime", "youtube.com", "facebook.com", "instagram.com", "x.com", "tiktok.com").map { WebWord(word = it) })

	var waits = sList<Waits>("waits")
}


@Serializable
data class Waits (
    val id: Str = Id(),
    var start: Long = now(),
    var wait: Long,//ml
    var DoJs: Str = "",
){
	val end: Long
        get() = start + wait
}

@Serializable
enum class WebAction {
    Allow,
    Block,
	AI,
	Blot,
	BlotImages,
	BlotVideos,
}
@Serializable
enum class WebType {
    Url,
    Blot,
	KeyWord,
}

@Serializable
data class WebWord(
    val id: Str = Id(),
	var word: Str = "",
	var schedule: Schedule = Schedule(),
	var locked: Bool = no,
	var type: WebType = WebType.Url,
	var action: WebAction = WebAction.Block,
)
//top saves, end does not
@Serializable
data class GeoCircle(
    val id: Str = Id(),
    var Lat: Double = 0.0,
    var Lng: Double = 0.0,
    var radius: Float =0f,
)
@Serializable
data class txtLine(
    val id: Str = Id(),
    var line: Int = 0,
	var size: Int = 0,
)




fun NavGraphBuilder.ScreenNav() {
    //Main—StartDestination    
    url("Main") { Main() }
    url("WebKeywords") { WebKeywords() }
	url("WebHome") { WebHome() }
	url("WebWordConfigure/{WordId}") { 
		var x: Str = it.url("WordId") ?: ""
		WebWordConfigure(x) 
	}
	
	url("filterExtraWeb") { filterExtraWeb() }

	url("TestScreen") { TestScreen() }

    url("SettingsScreen") { SettingsScreen() }
    url("SettingsOtherScreen") { SettingsOtherScreen() }
	url("LogsScreen") { LogsScreen() }

	// popups ‼️Nav back on close
	popup("AllowAppUsage") { AllowAppUsage() }
}




@Composable
fun AppContent() {
	LazyTheme {
        Surface(Mod.maxS()) {
			SelectionContainer {
				AppStart()			
			}
		}
	}
}



fun HandleIntent(intent: Intent){
	val uri = intent.data ?: return
	
	if (uri.scheme == "blockwise") {

	}
}


@RequiresApi(Build.VERSION_CODES.O)
fun AppStart_beforeUI() {
	//ignore, must be
	NotificationChannel() 

	
}

fun MainStart() {

}

fun OnLogsScreen() {
	Bar.appCrashed = no
}

fun OnLeaveApp(){
	Bar.leftApp = yes
	defaultScreen = "Main"
	
}

fun InitAppState() {
    AppState.onResume {
        Vlog("App resumed")
        DeviceGray(no)
        Bar.leftApp = no

        if (isNewDay()) newDay()
    }
	AppState.onResume {
		Vlog("Resumed Again")
	}
}

suspend fun BackgroundWork(notifi: LazyNotification){
	var lastUsed = LastUsedApp()

	if (
		!Permission.hasAccessibility("com.teqtic.lockmeout") ||
		lastUsed == "com.chess"
	   ) {
		DeviceGray()
	} else {
		DeviceGray(no)
	}
	
	notifi.text = "$lastUsed"
	delay(1000)
}


@Composable
fun AppStart() {
	Keyboard.track()
	AppFocus.track()

	RunOnce {
		
		Bar.waits.each{
			it.end
			// DoJs = "var x = 5; x = 6;"
		}
		
		getMyAppLogs()
	}

	LazyMenu { Menu() }
	
    MyNavGraph(navController = AppNav)
}



