package com.example.screens
 
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.*
import com.example.data.model.*
import com.example.media.MediaSessionManager
import com.example.screens.*
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.utils.Bool
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*


@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val activeTabState by viewModel.activeTabState.collectAsStateWithLifecycle()
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val isPrivateMode by viewModel.isPrivateMode.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val currentTabs by viewModel.currentTabs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isCurrentUrlBookmarked.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val isFindInPageActive by viewModel.isFindInPageActive.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val isBarsVisible by viewModel.isBarsVisible.collectAsStateWithLifecycle()
    val contextMenuData by viewModel.contextMenuData.collectAsStateWithLifecycle()
    val toolbarPosition by viewModel.toolbarPosition.collectAsStateWithLifecycle()
    val readerArticle by viewModel.readerArticle.collectAsStateWithLifecycle()
    val readerTheme by viewModel.readerTheme.collectAsStateWithLifecycle()
    val readerFontSize by viewModel.readerFontSize.collectAsStateWithLifecycle()
    val readerIsSerif by viewModel.readerIsSerif.collectAsStateWithLifecycle()
    var isAddressBarEditing by remember { mutableStateOf(false) }

    // Settings
    val searchEngine by viewModel.searchEngine.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val useMaterialYou by viewModel.useMaterialYou.collectAsStateWithLifecycle()
    val newTabStyle by viewModel.newTabStyle.collectAsStateWithLifecycle()
    val isAdBlockEnabled by viewModel.isAdBlockEnabled.collectAsStateWithLifecycle()
    val blockThirdPartyCookies by viewModel.blockThirdPartyCookies.collectAsStateWithLifecycle()
    val httpsMode by viewModel.httpsMode.collectAsStateWithLifecycle()
    val enableBackgroundPlay by viewModel.enableBackgroundPlay.collectAsStateWithLifecycle()
    val profileIdentityVersion by viewModel.profileIdentityVersion.collectAsStateWithLifecycle()
    val downloadProvider by viewModel.downloadProvider.collectAsStateWithLifecycle()
    val isWeatherEnabled by viewModel.isWeatherOnNewTab.collectAsStateWithLifecycle()
    val isWeatherFahrenheit by viewModel.isWeatherFahrenheit.collectAsStateWithLifecycle()
    val adBlockExceptions by viewModel.adBlockExceptions.collectAsStateWithLifecycle()
    val quickShortcuts by viewModel.quickShortcuts.collectAsStateWithLifecycle()
    val stripTrackingParams by viewModel.stripTrackingParams.collectAsStateWithLifecycle()
    val sendPrivacySignals by viewModel.sendPrivacySignals.collectAsStateWithLifecycle()
    val hideCookieBanners by viewModel.hideCookieBanners.collectAsStateWithLifecycle()
    val pageTextZoom by viewModel.pageTextZoom.collectAsStateWithLifecycle()
    val canReopenClosedTab by viewModel.canReopenClosedTab.collectAsStateWithLifecycle()
    val pendingUnlockProfile by viewModel.pendingUnlockProfile.collectAsStateWithLifecycle()
    val activeMediaTabId by MediaSessionManager.activeMediaTabId.collectAsStateWithLifecycle()

    var showMenuSheet by r(no)
    var showClearDataDialog by r(no)
    
    val ctx = LocalContext.current
    val pendingProfileRef by rememberUpdatedState(pendingUnlockProfile)
    val deviceAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val target = pendingProfileRef ?: return@rememberLauncherForActivityResult
        viewModel.onProfileUnlockResult(target.id, result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(pendingUnlockProfile?.id) {
        val target = pendingUnlockProfile ?: return@LaunchedEffect
        val keyguard = ctx.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard == null || !keyguard.isDeviceSecure) {
            // If user removed their Android screen lock after locking a profile, unlock gracefully
            viewModel.onProfileUnlockResult(target.id, true)
            return@LaunchedEffect
        }
    }

    RunOnce(activeSheet == ActiveSheet.DOWNLOADS) {
        if (activeSheet == ActiveSheet.DOWNLOADS) {
            while (yes) {
                viewModel.refreshDownloadStates()
                delay(1500)
            }
        }
    }

    val whitelistedDomains = remember(adBlockExceptions) {
        adBlockExceptions.filter { it.isAdBlockDisabled }.map { it.domain }.toSet()
    }

    val currentUrl = activeTabState?.url ?: ""
    val isHome = currentUrl.isBlank() || currentUrl == "about:blank"
    val isSiteWhitelisted = remember(currentUrl, whitelistedDomains) {
        val domain = UrlUtils.extractDomain(currentUrl)
        whitelistedDomains.any { UrlUtils.isSameOrSubdomain(domain, it) }
    }

    val focusManager = LocalFocusManager.current
    val dismissAddressBar: () -> Unit = {
        if (isAddressBarEditing) {
            isAddressBarEditing = false
            focusManager.clearFocus(force = true)
        }
    }

    RunOnce(activeSheet) {
        if (activeSheet != ActiveSheet.NONE) {
            dismissAddressBar()
        }
    }

    val systemInDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> no
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
        AppThemeMode.SYSTEM -> systemInDark
    }

    Box(modifier.maxS()) {
        
        BackHandler(enabled = activeSheet == ActiveSheet.NONE) {
            if (isAddressBarEditing) {
                dismissAddressBar()
            } else if (isFindInPageActive) {
                viewModel.closeFindInPage()
            } else if (activeTabState?.canGoBack == true) {
                viewModel.goBack()
            } else if (!isHome) {
                viewModel.goHome()
            } else {
                // An empty/new-tab browser should still obey Android back
                // instead of consuming the gesture with no visible effect.
                (ctx as? android.app.Activity)?.finish()
            }
        }



        LazyScreen(
            top = { 
                TopWebBar(
                 activeTab = activeTabState,
                 tabCount = currentTabs.size,
                 isEditingExternally = isAddressBarEditing,
                 onGoHome = { dismissAddressBar(); viewModel.goHome() },
                 onOpenTabs = { dismissAddressBar(); viewModel.openSheet(ActiveSheet.TABS) },
                 onNavigate = {
                         focusManager.clearFocus(force = true)
                         viewModel.navigateTo(it)
                 },
                 onEditingChanged = { isAddressBarEditing = it },
                )
         },
         backIcon = no,
         scroll = no,
         divider = yes,
         dividerP = no,
        ) {
            val activeTabId = activeTabState?.id ?: ""
            val activeTabProfileId = activeTabState?.profileId
            val activeTabUrl = activeTabState?.url
            val activeTabTitle = activeTabState?.title
            val activeTabIsDesktop = activeTabState?.isDesktopMode
            val activeTabIsPrivate = activeTabState?.isPrivate

            val openTabs = remember(
                currentTabs,
                activeTabId,
                activeTabUrl,
                activeTabTitle,
                activeTabIsDesktop,
                activeTabIsPrivate
            ) {
                val map = linkedMapOf<Str, BrowserTab>()
                currentTabs.forEach { tab ->
                    if (tab.id == activeTabId && activeTabUrl != null) {
                        map[tab.id] = tab.copy(
                            url = activeTabUrl,
                            title = activeTabTitle ?: tab.title,
                            isDesktopMode = activeTabIsDesktop ?: tab.isDesktopMode,
                            isPrivate = activeTabIsPrivate ?: tab.isPrivate
                        )
                    } else {
                        map[tab.id] = tab
                    }
                }
                if (activeTabId.isNotBlank() && !map.containsKey(activeTabId)) {
                    map[activeTabId] = BrowserTab(
                        id = activeTabId,
                        profileId = activeTabProfileId ?: "default",
                        url = activeTabUrl ?: "",
                        title = activeTabTitle ?: "New Tab",
                        isDesktopMode = activeTabIsDesktop ?: false,
                        isPrivate = activeTabIsPrivate ?: false
                    )
                }
                map.values.toList()
            }

            // Keep status bar and navigation bar insets cleanly separated from web content
            // so web page elements (like YouTube's bottom navigation menu) never collide with browser toolbars.
            // Decoupled from intermediate frame-by-frame innerPadding animations so WebView does NOT thrash layout
            // or trigger progressive space reclamation during scroll or address bar dismiss.
            val density = LocalDensity.current
            val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
            val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
            val areBarsVisible = isBarsVisible || isHome || isFindInPageActive || isAddressBarEditing

            val effectiveTopPadding = when {
                isFindInPageActive -> statusBarTopDp + 56.dp
                toolbarPosition == ToolbarPosition.TOP -> if (areBarsVisible) statusBarTopDp + 56.dp else statusBarTopDp
                else -> statusBarTopDp
            }
            val effectiveBottomPadding = when {
                toolbarPosition == ToolbarPosition.BOTTOM -> if (areBarsVisible && !isFindInPageActive) navBarBottomDp + 56.dp else 0.dp
                toolbarPosition == ToolbarPosition.TOP -> if (areBarsVisible) navBarBottomDp + 48.dp else 0.dp
                else -> 0.dp
            }

            Box(Mod.maxS()) {
                // Retain all open tabs in memory with View.GONE when inactive so page state,
                // video playback, and scroll positions are never lost or refreshed on tab switch.
                for (tab in openTabs) {
                    val isActive = (tab.id == activeTabId && !isHome)
                    key(tab.id) {
                        Box(
                            Mod.maxS()
                                .zIndex(if (isActive) 1f else 0f)
                                .then(
                                    if (!isActive) Mod.pointerInput(Unit) {} else Modifier
                                )
                        ) {
                                WebViewContainer(
                                    tabId = tab.id,
                                    initialUrl = tab.url,
                                    isDesktopMode = tab.isDesktopMode,
                                    isAdBlockEnabled = isAdBlockEnabled,
                                    whitelistedDomains = whitelistedDomains,
                                    blockThirdPartyCookies = blockThirdPartyCookies,
                                    enableBackgroundPlay = enableBackgroundPlay,
                                    httpsMode = httpsMode,
                                    isDarkTheme = isDarkTheme,
                                    currentProfile = currentProfile,
                                    viewModel = viewModel,
                                    actions = viewModel.webViewActionEvent,
                                    isActive = isActive,
                                    isPrivate = tab.isPrivate,
                                    profileIdentityVersion = profileIdentityVersion,
                                    stripTrackingParams = stripTrackingParams,
                                    sendPrivacySignals = sendPrivacySignals,
                                    hideCookieBanners = hideCookieBanners,
                                    pageTextZoom = pageTextZoom,
                                    isAddressBarEditing = isAddressBarEditing,
                                    onDismissAddressBar = {
                                        if (isAddressBarEditing) {
                                            isAddressBarEditing = false
                                            focusManager.clearFocus(force = true)
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }

        // Full Screen Overlay Sheets (Keeps underlying WebViews alive and unpaused)
        AnimatedVisibility(
            visible = activeSheet == ActiveSheet.TABS,
            enter = fadeIn(tween(200)) + slideInVertically(tween(250)) { it / 4 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(200)) { it / 4 }
        ) {
            BackHandler {
                viewModel.dismissSheet()
            }
            TabsScreen(
                tabs = currentTabs,
                activeTabId = activeTabState?.id ?: "",
                currentProfile = currentProfile,
                isPrivateMode = isPrivateMode,
                profiles = profiles,
                onSelectProfile = { viewModel.switchProfile(it) },
                onSelectTab = { viewModel.selectTab(it) },
                onCloseTab = { viewModel.closeTab(it) },
                onNewTab = { viewModel.createNewTab() },
                onCloseAllTabs = { viewModel.closeAllTabs() },
                onTogglePrivateMode = { viewModel.togglePrivateMode() },
                canReopenClosedTab = canReopenClosedTab,
                onReopenClosedTab = { viewModel.reopenLastClosedTab() },
                onDismiss = { viewModel.dismissSheet() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
