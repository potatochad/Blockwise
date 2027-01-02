// useful: https://github.com/duckduckgo/Android/blob/develop/app/src/main/java/com/duckduckgo/app/browser/BrowserChromeClient.kt?utm_source=chatgpt.com
//useful: https://github.com/duckduckgo/Android/blob/396ac4085123d122a78c00475d1faeb0f55010a9/app/src/main/java/com/duckduckgo/app/browser/WebViewClientListener.kt#L4
//general good: https://github.com/duckduckgo/Android/tree/396ac4085123d122a78c00475d1faeb0f55010a9/app/src/main/java/com/duckduckgo/app/browser

package com.productivity.blockwise.Imports.Utils.Browser

import com.productivity.blockwise.Imports.UI_visible.*
import android.content.*
import androidx.compose.runtime.*
import android.webkit.*
import android.graphics.*
import com.productivity.blockwise.Imports.Utils.*
import com.productivity.blockwise.Imports.Utils.String.*
import com.productivity.blockwise.Imports.UI_visible.Notification.*
import android.util.Log
import android.view.ViewGroup
import android.os.Message
import android.net.Uri
import android.view.*


class WebController(
    ctx: Context //!NEEDS ONLY LOCAL CONTEXT
): WebEngine(ctx) {  
	val mediaNotification = BrowserMediaNotification(webView)

	init {
		
		//should run first
		onPageCommitVisible {
			webView.importsJS()
			this.backgroundAudio()
		}
		onPageFinished {
			mediaNotification.onPageFinished()
			webView.gray(90f)
			swipeRefresh.isRefreshing = no
		}
		onConsoleMessage {
			val msg = it.message()

			if (msg.has("[WINDWEB_LOG]")) {
				Log.e("badWEB", msg)
			}
		}
	}

	fun zoomOut() = webView.zoomOut()
    fun reload() = webView.reload()
	fun canGoBack() = webView.canGoBack()
    fun back() {
		if (webView.canGoBack()) {
			webView.goBack()
		}
	}
	
    val url: Str?
        get() = webView.url
    fun url(u: Str) {
    val url = u.trim()
		webView.loadUrl(
			if (url.isUrl()) {
				url
			} else {
				"https://$url"
			}
		)
	}
   
	val web: WebView?
        get() = webView

	
    fun blockImages(Do: () -> Bool = { yes }) {
        shouldInterceptRequest { request ->
            val url = request.url.toString().lowercase()

            val host = request.url.host?.lowercase()

            if (host?.contains("ytimg") == true) {

                return@shouldInterceptRequest WebResource.emptyImage()
            }
            
            if (!url.image && Do()) return@shouldInterceptRequest null
            else WebResource.emptyImage()
        }
    }
}



abstract class WebEngine(
    protected val ctx: Context
) {
    val rootView = createRootView(ctx)
    val webView = getWebView(rootView)
    val swipeRefresh = getSwipeRefresh(rootView)
	var popup: WebView? = null

	lateinit var chrome: WebChromeClient
	

	var shouldOverrideUrlLoading = mList<(Str?) -> Bool>()
    var onPageFinished = mList<(Str?) -> Unit>()
    var onLoadResource = mList<(Str?) -> Unit>()
    val doUpdateVisitedHistory = mList<(Str?, Bool) -> Unit>()
    val onPageStarted = mList<(Str?) -> Unit>()
    val shouldInterceptRequest = mList<(WebResourceRequest) -> WebResourceResponse?>()
    var onProgressChanged = mList<(Int) -> Unit>()
    var onReceivedTitle = mList<(Str?) -> Unit>()
	var onPageCommitVisible = mList<(Str?) -> Unit>()
	var onConsoleMessage = mList<(ConsoleMessage) -> Unit>()

	init {
		webView.enable()//enables settings stuff
		swipeRefresh.setUp(webView)
        
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, url: Str?): Bool {
                return shouldOverrideUrlLoading.any { it(url) } // return true if any handler wants to override
            }
			override fun onPageCommitVisible(view: WebView?, url: Str?) {
				super.onPageCommitVisible(view, url)
				onPageCommitVisible.forEach { it(url) }
			}

			override fun onPageFinished(view: WebView?, url: Str?) {
				super.onPageFinished(view, url)
				onPageFinished.forEach { it(url) }
			}
            override fun onLoadResource(view: WebView?, url: Str?) {
                super.onLoadResource(view, url)
                onLoadResource.forEach { it(url) }
            }
            override fun doUpdateVisitedHistory(view: WebView?, url: Str?, isReload: Bool) {
                super.doUpdateVisitedHistory(view, url, isReload)
                doUpdateVisitedHistory.forEach { it(url, isReload) } // call your handlers
            }
            override fun onPageStarted(view: WebView?, url: Str?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                onPageStarted.forEach { it(url) }
            }
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest): WebResourceResponse? {
				//toList fixes edit and add at same times crashes 
				shouldInterceptRequest.toList().forEach { 
                    val result = it(request)
                    if (result != null) return result
                }
                return super.shouldInterceptRequest(view, request)
            }
        }
		
        
        //objects name is chrome
        chrome = object : WebChromeClient() chrome {
			
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged.forEach { it(newProgress) }
            }
            override fun onReceivedTitle(view: WebView?, title: Str?) {
                onReceivedTitle.forEach { it(title) }
            }
			override fun onConsoleMessage(message: ConsoleMessage): Bool {
				onConsoleMessage.forEach { it(message) }
				return yes
			}

			

			override fun onCreateWindow(
				view: WebView?,
				isDialog: Bool,
				isUserGesture: Bool,
				resultMsg: Message?
			): Bool {
				//IS DIALOG-> MEANS POPUP
				//OTHERWISE-> YOU CREATE A NEW TAB
				if (!isUserGesture || popup != null) return no

				val parent = rootView as? android.view.ViewGroup ?: return no

				
				val child = WebView(ctx).apply {
					settings.javaScriptEnabled = webView.settings.javaScriptEnabled
					settings.domStorageEnabled = webView.settings.domStorageEnabled

					webViewClient = WebViewClient()
					webChromeClient = chrome//chrome object
				}

				popup = child
				webView.visibility = android.view.View.GONE

				parent.addView(
					child,
					ViewGroup.LayoutParams(
						ViewGroup.LayoutParams.MATCH_PARENT,
						ViewGroup.LayoutParams.MATCH_PARENT
					)
				)

				val transport = resultMsg?.obj as? WebView.WebViewTransport
				    ?: return no

				transport.setWebView(child)
				resultMsg.sendToTarget()

				return yes
			}

			override fun onCloseWindow(window: WebView?) {
				val child = popup ?: return

				(child.parent as? android.view.ViewGroup)?.removeView(child)

				child.stopLoading()
				child.destroy()

				popup = null
				webView.visibility = android.view.View.VISIBLE
			}

			

			override fun onShowFileChooser(
				webView: WebView?,
				callback: ValueCallback<Array<Uri>>?,
				params: FileChooserParams?					
			): Bool {
				//NEED IMPLEMENT: Open Android file picker
				//NEED IMPLEMENT: Return selected file URI through callback
				return no
			}
			override fun onShowCustomView(
				view: View?,
				callback: CustomViewCallback?
			) {
				//NEED IMPLEMENT: Add view to fullscreen container
				//NEED IMPLEMENT: Hide normal browser UI
			}
			override fun onHideCustomView() {
				//NEED IMPLEMENT: Remove fullscreen view
				//NEED IMPLEMENT: Restore normal browser UI
			}
			override fun onJsAlert(
				view: WebView?,
				url: Str?,
				message: Str?,
				result: JsResult?
			): Bool {
				//‼️‼️ NEED IMPLEMENT: Show alert dialog
				return no
			}
			override fun onJsConfirm(
				view: WebView?,
				url: String?,
				message: String?,
				result: JsResult?
			): Bool {
				//‼️‼️ NEED IMPLEMENT: Show confirm dialog
				return no
			}
			override fun onJsPrompt(
				view: WebView?,
				url: Str?,
				message: Str?,
				defaultValue: Str?,
				result: JsPromptResult?
			): Bool {
				//‼️‼️ NEED IMPLEMENT: Show input dialog
				return no
			}
		}
		webView.webChromeClient = chrome
    }


    fun shouldOverrideUrlLoading(Do: (Str?) -> Bool) {
        shouldOverrideUrlLoading.add(Do)
    }
    fun onPageFinished(Do: (Str?) -> Unit) {
        onPageFinished.add(Do)
    }
    fun onLoadResource(Do: (Str?) -> Unit) {
        onLoadResource.add(Do)
    }
    fun doUpdateVisitedHistory(handler: (Str?, Bool) -> Unit) {
        doUpdateVisitedHistory.add(handler)
    }
    fun onPageStarted(handler: (Str?) -> Unit) {
        onPageStarted.add(handler)
    }
    fun shouldInterceptRequest(handler: (WebResourceRequest) -> WebResourceResponse?) {
        shouldInterceptRequest.add(handler)
    }
	fun onPageCommitVisible(Do: (Str?) -> Unit) {
		onPageCommitVisible.add(Do)
	}
    

    fun onProgressChanged(handler: (Int) -> Unit) {
        onProgressChanged.add(handler)
    }
    fun onReceivedTitle(handler: (Str?) -> Unit) {
        onReceivedTitle.add(handler)
    }    
	fun onConsoleMessage(Do: (ConsoleMessage) -> Unit){
		onConsoleMessage.add(Do)
	}

    
}


