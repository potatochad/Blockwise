//you cannot make js renamed: its ugly

package com.productivity.blockwise.Imports.Utils.Browser

import com.productivity.blockwise.Imports.UI_visible.Notification.*
import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.*
import com.productivity.blockwise.Imports.UI_visible.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*   
import com.productivity.blockwise.*
import kotlinx.coroutines.*
import org.json.*
import android.net.*
import com.lazy.kotlin.appNonUIScope


//RUNS BEFORE PAGE LOADS
fun Any?.importsJS() {
    val media = getTextAsset("Media.js")

    this.jsFun(media)
}

//RUNS BEFORE PAGE LOADS
private var audioJob: Job? = null
fun WebController.backgroundAudio() {
    val web = this//.launch blocks "this"
    val media = MediaNotification()
    var m: WebMedia? = null

    audioJob = appScope.launch {
    while (Bar.leftApp == no) {
        web.playingMedia {
            if (it != null && it != "null" && it != "") {
                Vlog("it: $it")
                m = WebMedia(it)

                m?.let {
                    /*
                    val notification = MediaNotification()

                    notification.audio("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3")
                    //notification.audio("https://example.com/music.mp3")

                    notification.ui {
                        title = "My Music"
                        artist = "Some Artist"
                        text = "Playing something"
                    }
                    */
                    /*
                    web.media.update(
                        title = it.title,
                        artist = it.artist,
                        playing = true
                    )
                    */
                }
            }
        }
        delay(10000)
    }
    }
    
}

//needs a on pageLoad to work
fun Any?.youtubeFilter(
    allowOnly: ListStr? = null,
    block: ListStr? = null,
) {
    val allow1 = JSONArray(allowOnly?.map { it.lowercase() } ?: emptyList<String>()).toString()
    val block1 = JSONArray(block?.map { it.lowercase() } ?: emptyList<String>()).toString()

    var jsImports = getTextAsset("Imports.js")
    var filter = getTextAsset("YoutubeFilter.js")
    
    
    this.jsFun(
        """
        $jsImports
        const blockTargets = $block1;
        const allowTargets = $allow1;
        $filter
        """
    )
}





