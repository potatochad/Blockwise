package com.productivity.blockwise.Screens.Web

import com.productivity.blockwise.Imports.Utils.String.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import com.productivity.blockwise.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.productivity.blockwise.Imports.*
import com.productivity.blockwise.Imports.Utils.*
import com.productivity.blockwise.Imports.UI_visible.*
import com.productivity.blockwise.Screens.*
import com.productivity.blockwise.Imports.Utils.Browser.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.utils.navigation.*
import com.lazy.kotlin.ui.move
import com.lazy.kotlin.ui.End
import com.lazy.kotlin.ui.SafeMaxW
import com.lazy.kotlin.ui.Weight


@Composable
fun WebKeywords() {
	var filterAction by r(WebAction.Block)
	var locked1 = r(no)
	
    LazyScreen(
		top = {
			Text("List")
			End {
				AppItem.Add {
					goTo("WebWordConfigure/_")
				}
			}
		},
		onBackIcon = { goTo("Main") }
	) {
		LazyCard {
			LazzyRow(Mod.centerY){
				Weight {
					LazzyRow(Mod.centerX){
						WebProps.BtnAllow(filterAction) {
							filterAction = WebAction.Allow
						}
						WebProps.BtnBlock(filterAction) {
							filterAction = WebAction.Block					
						}
					}
				}
				Icon.Lock(locked1)
			}
		}
		
	
        Bar.webWord.findUI({
			it.action == filterAction &&
			if (locked1.it) it.locked else !it.locked
		}) {
            LazyCard(
				modUI = Mod.space(10),
				modCard = Mod.space(10).maxW().click {    
					if (!it.locked) goTo("WebWordConfigure/${it.id}")
				},
			) { 
                LazzyRow {
                    Text(text = it.word)
					End {
						if (it.locked) Icon.Lock(color = gold)
					}
                }
            }
        }

		
    }
}


@Composable
fun WebWordConfigure(id: Str = "") {
    var word1 = r(UrlShort(Bar.Url))
	var action1 by r(WebAction.Block)
	var type1 by r(WebType.Url)
	var locked1 = r(no)
	var schedule1 by r(Schedule(
	    	type = "WEEKLY",
	    	every = 1,
	    )
	)
	var webWord by r<WebWord?>(null)


	WebProps.Popup.WebWordLock(locked1)
	
	
    LoadItemFromId(id, Bar.webWord) { t ->
		word1.it = t.word
		action1 = t.action
		schedule1 = t.schedule
		locked1.it = t.locked
		type1 = t.type
		webWord = t
	}
	
    LazyScreen(top = {
        Text("Configure")

        End {
			AppItem.ItemDelete(Bar.webWord, webWord){
				goTo("WebKeywords")
			}

			AppItem.FancyAdd(
				list = Bar.webWord,
				item = webWord,
				stop = { 
					var stop = word1.it.empty
					if (stop) Vlog("Add time")
					stop
				},
				newItem = { WebWord() },
			){ x ->
				x.edit {
					action = action1
					word = word1.it
					schedule = schedule1
					locked = locked1.it
					type = type1
				}  
				goTo("WebKeywords")
			}
		}
	}) {
		LazyCard {
			Column{
				LazzyRow(Mod.centerX) {
					WebProps.BtnAllow(action1) {
						action1 = WebAction.Allow
					}
					WebProps.BtnBlock(action1) {
						action1 = WebAction.Block					
					}
				}
				LazzyRow {
					TinyInput(word1, Mod.weight(1f), isInt = no, maxLetters = 800)      
				}
				move(10)
				LazzyRow {
					Text("Type:")
					WebProps.BtnsTypes(action1, type1) {
						type1 = it
					}
				}
				LazzyRow {
					Text("Lock:")
					Icon.Lock(locked1)
				}
				
			}
		}
		LazyCard{
			LazyMore("Schedule"){
			ScheduleUI(schedule1) {
				schedule1 = it
			}
			}
		}
	  

    }
}



@Composable
fun filterExtraWeb() {
    LazyScreen("fancy blocking") {
        
    }
}
