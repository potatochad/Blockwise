package com.productivity.blockwise.Screens.Web

import com.productivity.blockwise.Imports.Utils.String.*
import androidx.compose.foundation.layout.*
import com.productivity.blockwise.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.productivity.blockwise.Imports.Utils.*
import androidx.compose.ui.unit.*
import com.productivity.blockwise.Imports.UI_visible.*
import androidx.compose.ui.platform.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.productivity.blockwise.Screens.*
import com.productivity.blockwise.Imports.Utils.Browser.*
import com.lazy.kotlin.utils.navigation.*
import com.lazy.kotlin.utils.log.*



@Composable
fun Main(){
    log("Rendering Main Screen with URL: ${Bar.Url}")
    RunOnce { MainStart() }

    //returns class: WebController
    var ctx = LocalContext.current
    val web = r { WebController(ctx) }

	RunOnce {
		web.url(Bar.Url)
	}
    
    WebProps.WebPointTimer()

	BlockingLogic(web)

    LazyScreen(
        top = {
			AppItem.Menu()
			
			SafeMaxW {
				WebProps.TopBarInput(web){
					if (it.empty) goTo("WebHome")
				}
			}
			AppItem.Add {
				goTo("WebKeywords")
			}
			move(10)
        },
        scroll = no,
        dividerP = no,
		backIcon = no,
    ) {
        WebXml(web)
    }
}



@Composable
fun WebHome(){
    log("Rendering WebHome Screen")
    var ctx = LocalContext.current
    val web = r { WebController(ctx) }

    LazyScreen(
        top = {
            End {
                AppItem.Add {
                    goTo("WebKeywords")
                }
            }
        },
        scroll = no,
        backIcon = no,
        onBackIcon = { goTo("Main") }
    ) {
        log("Rendering WebHome inner content")
        LazzyRow(Mod.centerX.space(5)) {
            Text("Home".size(28.sp))
        }
        WebProps.Home.Input(web)

        move(h = 16)

        // Quick access cards (like Google shortcuts)
        Text("Recent".size(12.sp).gray(), modifier = Mod.space(start = 8))



        LazzyRow(Mod.centerX.space(5).Xscroll()) {
            QuickItem("Youtube", "https://www.youtube.com", Icons.Default.PlayArrow)
            QuickItem("My First Million", "www.mfmpod.com", Icons.Default.PlayArrow)
            QuickItem("Mel Robbins", "https://www.melrobbins.com/podcast/", Icons.Default.PlayArrow)
        }




    }
}



@Composable
fun QuickItem(
    title: Str,
    url: Str,
    icon: icon,
) {
    LazyCard(
        modCard = Mod
            .space(5,0)
            .click {
                Bar.Url = url
                goTo("Main")
            },
        modUI = Mod.space(
            start = 12,
            end = 12,
            bottom = 4,
            top = 8,
        ),
    ) {
        LazzyColumn(Mod.centerX) {
            Icon(icon = icon, size = 20)

            move(8)

            Text(title.size(11.sp))
        }
    }
}







