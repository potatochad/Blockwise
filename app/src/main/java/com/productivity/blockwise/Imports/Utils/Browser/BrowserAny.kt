package com.productivity.blockwise.Imports.Utils.Browser

import com.productivity.blockwise.R
import com.productivity.blockwise.Imports.Utils.SaveData.List.*
import com.productivity.blockwise.Imports.Utils.Generic_list.*
import com.productivity.blockwise.Imports.Utils.SaveData.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import android.annotation.SuppressLint
import android.content.*
import androidx.compose.runtime.*
import androidx.activity.compose.*
import android.os.*
import androidx.compose.ui.viewinterop.*
import android.view.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import com.productivity.blockwise.*
import com.productivity.blockwise.Imports.*
import android.webkit.*
import android.graphics.*
import kotlinx.coroutines.*
import com.productivity.blockwise.Imports.Utils.*
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import android.view.LayoutInflater
import com.productivity.blockwise.Imports.Utils.String.*
import java.io.ByteArrayInputStream
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.utils.navigation.*



@SuppressLint("SetJavaScriptEnabled")
fun WebView.enable(){
	this.settings.apply {
		mediaPlaybackRequiresUserGesture = no
        javaScriptEnabled = yes
		domStorageEnabled = yes
        useWideViewPort = yes
        loadWithOverviewMode = yes
		
		javaScriptCanOpenWindowsAutomatically = yes
		setSupportMultipleWindows(yes)
	}
}


fun createRootView(ctx: Context): View =
    LayoutInflater.from(ctx).inflate(R.layout.web, null, no)
fun getWebView(rootView: View): WebView =
    rootView.findViewById(R.id.myWebView)
fun getSwipeRefresh(rootView: View): SwipeRefreshLayout =
    rootView.findViewById(R.id.swipeRefreshContainer)
fun SwipeRefreshLayout.setUp(webView: WebView) {
    setOnChildScrollUpCallback { _, _ ->
        webView.scrollY > 0
    }

    setOnRefreshListener {
        webView.reload()
    }
}



var WebView.chrome: WebChromeClient?
    get() = webChromeClient
    set(value) {
        webChromeClient = value
	}



fun Str.isUrl() = startsWithAny(
    "http://",
    "https://",
    "file://",
    "about:",
    "data:",
    "javascript:",
    "//",
    "ftp://",
    "mailto:",
    "ws://",
    "wss://",
    "tel:",
    "sms:",
    "geo:",
    "content://",
    "intent://"
)


@SuppressLint("SetJavaScriptEnabled")
fun WebView.clearWebData() {
    clearMatches()
    clearHistory()
    clearFormData()
    clearSslPreferences()
    clearCache(yes)

    CookieManager.getInstance().removeAllCookies(null)
    WebStorage.getInstance().deleteAllData()
}

@SuppressLint("SetJavaScriptEnabled")
fun WebSettings.applyDefaultConfig() {
    javaScriptEnabled = yes
    setSupportZoom(yes)
    builtInZoomControls = yes
    displayZoomControls = no
}

@Composable
fun UrlLong(input: Str): Str {
    return remember(input) {
        if (input.startsWith("http://") || input.startsWith("https://")) {
            input
        } else {
            "https://$input"
        }
    }
}
@Composable
fun UrlShort(x: String): String {
    return remember(x) {
        x.remove("https://", "http://", "www.")
    }
}

fun BlockKeywords(
    web: WebController,
    keywords: List<Str>,
    Do: Do = {},
) {
    web.html {
        if (it != null) {
            val lowerHtml = it.lowercase()
            for (word in keywords) {
                if (lowerHtml.contains(word.lowercase())) {
                    web.back()
                    Do()
                    Vlog("Blocked $word") 
                    return@html
                }
            }
        }
    }
}

val WebResourceRequest.image: Bool
        get() = url.toString().lowercase().image


class WebResource {
    companion object {
        fun empty(): WebResourceResponse {
            return WebResourceResponse(
                "text/plain",
                "UTF-8",
                ByteArrayInputStream(ByteArray(0))
            )
        }

        fun emptyImage(): WebResourceResponse {
            return WebResourceResponse(
                "image/png",
                null,
                ByteArrayInputStream(ByteArray(0))
            )
        }
    }
}











