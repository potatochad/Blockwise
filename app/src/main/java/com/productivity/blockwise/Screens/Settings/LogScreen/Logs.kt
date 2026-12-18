package com.productivity.blockwise.Screens.Settings.LogScreen

import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.String.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.productivity.blockwise.*
import com.productivity.blockwise.Imports.Utils.*
import androidx.compose.ui.unit.*
import androidx.compose.foundation.lazy.*
import com.productivity.blockwise.Imports.UI_visible.*
import androidx.compose.material3.*
import com.lazy.kotlin.AppH
import com.lazy.kotlin.AppW
import com.lazy.kotlin.ui.Center
import com.lazy.kotlin.ui.move
import com.lazy.kotlin.ui.End
import com.lazy.kotlin.ui.SafeMaxW



@Composable
fun LogsScreen() {
	OnLogsScreen() 
	
    var Reload = r(no)
    var Tag = r("")
	var scroll = LazyList()

	
	val Logs = remember(Tag.it, Bar.logs.size) {
		Bar.logs
			.filter { it.contains(Tag.it) }
			.toList()
	}

	var gotStyle by r(no)
	var strStyle by r(StrStyle())
	var maxW = Logs.rMaxWidth(strStyle) + 15.dp
	

	RunOnce {
		scroll.toBottom()
	}

    LazyScreen(
		top = {
			TinyInput(Tag, Mod.h(36).w(AppW - 180.dp), isInt = no, maxLetters = 100)
		
			End {
				Icon.Delete {
					Bar.logs.clear()
				}
				Icon.Copy(Logs.joinToString("\n"))
			}
		},
		scroll = no,
	) {
        if (Bar.logs.empty){
              Center { Text("No logs".gray()) }
        } else {
			Box(
				Mod.w(AppW - 10.dp).move(w = 5).h(AppH - 35.dp).Xscroll()
			) {
				LazyColumn(
					state = scroll,
					modifier = Mod.w(maxW)   
				) {
					items(Logs) { 
						LogTxt(it){ style ->
						   if (gotStyle == no) {
							   gotStyle = yes
							   strStyle = style
						   }
					   } 
					}
				}
			}
        }
    }
}
