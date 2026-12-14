package com.productivity.blockwise.Screens.Web

import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.NavControl.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import com.productivity.blockwise.Imports.Utils.String.*
import androidx.compose.runtime.*
import com.productivity.blockwise.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.productivity.blockwise.Imports.*
import com.productivity.blockwise.Imports.Utils.*
import androidx.compose.ui.unit.*
import com.productivity.blockwise.Imports.UI_visible.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import com.productivity.blockwise.Imports.Utils.Browser.*
import android.webkit.WebResourceRequest
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.lazy.kotlin.utils.log.*

@Composable
fun Menu() {
    LazzyColumn(Mod.black().maxS()) {
		move(20)
        MenuHeader()
		move(20)
        LazyItem(
            icon = { Icon.Chat() },
            title = "Support",
            onClick = { SendEmail(); menu = no },
        )
        LazyItem(
            icon = { Icon.Landscape() },
            title = "Settings",
            onClick = { goTo("SettingsScreen"); menu = no },         
        )
    }
}


object AppItem {

    @Composable
    fun Menu(){
        Icon.Menu { menu = yes }
    }
    @Composable
    fun Delete(
        mod: Mod = Mod.space(5),
        Do: Do = {}
    ) {
        var show = r(no)

        Icon(Icons.Default.Delete, mod = mod){
            show.it = yes
        }
        IsSure(show) {
            Do()
        }
    }

    @Composable
    fun <T> ItemDelete(
        list: MutableList<T>,
        item: T?,
        Do: Do
    ) {
        if (item != null) {
            AppItem.Delete {
                list.delete(item)
                Do()
            }
        }
    }

    @Composable
    fun <T> FancyAdd(
        list: MutableList<T>,
        item: T?,
        newItem: () -> T,
        stop: () -> Bool = { no },
        edit: (T) -> Unit = {},
    ) {
        val iconPick = if (item != null) Icons.Default.Edit else Icons.Default.Add

        Icon(iconPick) {
            if (stop()) return@Icon

            val target = item ?: newItem()
            if (item == null) list.add(target)

            edit(target)
        }
    }


    @Composable
    fun Add(Do: Do = {}) {
        Icon.Add {
            Do()
        }
    }
    @Composable
    fun Edit(
        noPoints: Bool = no,
        mod: Mod = Mod.space(10),
        Do: Do,
    ) {
        Icon.Edit(mod) {
            if (!noPoints){
                Do()
            } else {
                Do()
            }
        }
    }
}


object WebProps {
	@Composable
    fun WebPointTimer() {
		OnceEach(1000){
			if (Bar.Dpoints > 0) {
				if (Bar.funTime < 1) {
					goTo("main")
					pop("GetPoints")
				} else {
					Bar.funTime -= 1
				}
			}
		}
	}


	
	@Composable
	fun BtnAllow(
		action1: WebAction,
		Do: Do = {}
	){
		Ctext(
			"Allow", Mod.space(5),
			selected = action1 == WebAction.Allow,
		) {
			Do()
		}
	}

	@Composable
	fun BtnBlock(
		action1: WebAction,
		Do: Do = {}
	){
		Ctext(
			"Block", Mod.space(5),
			selected = action1 == WebAction.Block,
		) {
			Do()				
		}
	}

	@Composable
	fun BtnsTypes(webAction: WebAction, type: WebType, Do: Do_<WebType>){
		Ctext(
			"Url", Mod.space(5),
			selected = type == WebType.Url,
		) {
			Do(WebType.Url)				
		}
		if (webAction != WebAction.Allow){
			Ctext(
				"Blot", Mod.space(5),
				selected = type == WebType.Blot,
			) {
				Do(WebType.Blot)			
			}
		}
		Ctext(
			"KeyWord", Mod.space(5),
			selected = type == WebType.KeyWord,
		) {
			Do(WebType.KeyWord)				
		}
	}


	@Composable
	fun TopBarInput(
		web: WebController,
		Do: DoStr = {},
	) {
		var Input1 by r(Bar.Url)
		TinyInput(
			Input1, 
			Mod.h(40).maxW(), 
			isInt = no, 
			maxLetters = 400,
			onAction = {
				if (Input1.empty){
					Do(Input1)
				} else {
					Bar.Url = Input1
					web.url(Bar.Url)
					Do(Input1)
				}
			},
		){       
			Input1 = it
		}
	}

	object Popup {
		@Composable
		fun WebWordLock(
			locked: mStateBool,
		){
			var show = r(locked.it)

			var oldLocked by r(locked.it)
			RunOnce(locked.it){
				if (locked.it != oldLocked){
					if (locked.it) show.it = yes
				}
				oldLocked = locked.it
			}
			
			LazyPopup(
				show, 
				"Are you sure?",
				"Locked keywords can NOT be editted, deleted, can NOT reverse choice, ONLY the global settings page option restore can REVERSE it",    
				onCancel = {
					if (locked.it) locked.it = no
				},
			)
		}
	}
	
	object Home {
		@Composable
		fun Input(web: WebController){
			LazyCard(
				modUI = Mod.space(start = 8),
				modCard = Mod.space(8, 10).maxW().click {
					Bar.Url = "google.com"
					goTo("Main")
				},
			) {
				LazzyRow(Mod.centerY) {
					Icon.Search()
					move(8)
					Text("Search Google or type URL".gray().size(14.sp))
				}
			}
		}
		
		@Composable
		fun RecentCard(
			label: Str,
			Do: Do = {},
		){
			LazzyColumn {
				LazyCard(
					modUI = Mod.space(2),
					modCard = Mod
						.clip(CircleShape)
						.click{ 
							Do() 
						},
				) {
					LazyImage(
						Icons.Default.Add,
						Mod.clip(CircleShape).s(80),
					)
				}
					//Icon round
				Text(label.overFlow(10))
			}
		}

		
	}

	
}


object WebUtils {
	fun FindBadWord(txt: Str): Str {
		for (y in Bar.webWord) {
			if (
				txt.contains(y.word, ignoreCase = true) &&
					y.action == WebAction.Block
			) {
				return y.word
			}
		}
		return ""
	}
	fun EachFoundBadWord(
		txt: Str,
		Do: Do_<WebWord>,
	){
        for (y in Bar.webWord) {
            if (txt.contains(y.word, ignoreCase = true) && y.action == WebAction.Block) {
				Do(y)
            }
        }
	}
	fun HasBadWord(
		txt: Str,
		extraCheck: (WebWord) -> Bool = { yes }
	): Bool {
		for (y in Bar.webWord) {
			if (
				txt.contains(y.word, ignoreCase = true) &&
					y.action == WebAction.Block &&
					extraCheck(y)
			) {
				return true
			}
		}
		return false
	}

	fun HasGoodWord(
		txt: Str,
		extraCheck: (WebWord) -> Bool = { yes },
	): Bool {
		for (y in Bar.webWord) {
			if (
				txt.contains(y.word, ignoreCase = true) &&
					y.action == WebAction.Allow && extraCheck(y)
			) {
				return yes
			}
		}
		return no
	}
	fun EachFoundGoodWord(
		txt: Str,
		Do: Do_<WebWord>,
	){
        for (y in Bar.webWord) {
            if (txt.contains(y.word, ignoreCase = true) && y.action == WebAction.Allow) {
				Do(y)
            }
        }
	}

	fun FindGoodWord(txt: Str): Str {
		for (y in Bar.webWord) {
			if (
				txt.contains(y.word, ignoreCase = true) &&
					y.action == WebAction.Allow
			) {
				return y.word
			}
		}
		return ""
	}

	fun IsGood(ask: WebResourceRequest): WebAction {
		var Blot = WebType.Blot
		var KeyWord = WebType.KeyWord

		val url = toStr(ask.url)

		
		val badWords = mutableListOf<WebWord>()
		val goodWords = mutableListOf<WebWord>()

		fun AddBadWord(type1: WebType){
			badWords.add(WebWord(type = type1))
		}
		fun AddGoodWord(type1: WebType){
			goodWords.add(WebWord(type = type1))
		}
		
		
		var return1 by mState(no)
		EachFoundBadWord(url) {
			if (it.locked) {
				it.vlog("Locked word")
				return1 = yes
			}
			when (it.type) {
				Blot -> AddBadWord(Blot)
				KeyWord -> AddBadWord(KeyWord)
				else -> {}
			}
		}
		if (return1) return WebAction.Block

		if (badWords.empty) return WebAction.Allow

		

		WebUtils.EachFoundGoodWord(url){ x ->
			when (x.type) {
				Blot -> AddGoodWord(Blot)
				KeyWord -> AddGoodWord(KeyWord)
				else -> {}
			}
		}

		

		var noGoodWords by mState(goodWords.empty)
		var BadBlot by mState(badWords.find { it.type == Blot })
		var BadKeyWord by mState(badWords.find { it.type == KeyWord })

		if (noGoodWords){
			if (BadKeyWord != null) {
				BadKeyWord.vlog("Some random keyword")
				return WebAction.Block
			}
			if (BadBlot != null){
				BadBlot.vlog("Blotting!")
				return WebAction.Blot
			}
		}
				
		return WebAction.Allow
	}

}
















