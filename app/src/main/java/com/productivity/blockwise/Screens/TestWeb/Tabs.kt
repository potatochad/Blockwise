package com.example.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.UrlUtils
import com.example.data.model.BrowserProfile
import com.example.data.model.BrowserTab
import kotlin.math.abs
import kotlin.math.roundToInt
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.utils.string.*
import com.example.media.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.BorderStroke


@Composable
fun TabsScreen(
    tabs: List<BrowserTab>,
    activeTabId: Str,
    currentProfile: BrowserProfile?,
    isPrivateMode: Bool,
    onSelectTab: (Str) -> Unit,
    onCloseTab: (Str) -> Unit,
    onNewTab: Do,
    onCloseAllTabs: Do,
    onTogglePrivateMode: Do,
    onDismiss: Do,
    modifier: Mod = Mod,
    profiles: List<BrowserProfile> = emptyList(),
    onSelectProfile: ((Str) -> Unit)? = null,
    canReopenClosedTab: Bool = false,
    onReopenClosedTab: (() -> Unit)? = null
) {
    val mediaTabId by MediaSessionManager.activeMediaTabId.collectAsStateWithLifecycle()
    val playbackState by MediaSessionManager.playbackState.collectAsStateWithLifecycle()
    val isMediaPlaying = playbackState == BrowserPlaybackState.PLAYING ||
        playbackState == BrowserPlaybackState.BUFFERING

    val listState = rememberLazyListState()
    var showCloseAllDialog by r(false)

    val displayedTabs = tabs

    LazyScreen("Tabs") {
        Icon.Add {
            onNewTab()
        }

        if (displayedTabs.empty) {
            Text("No open tabs")
        } else {
            displayedTabs.forEach { tab ->
                val isActive = tab.id == activeTabId

                TabCard(
                    tab = tab,
                    isActive = isActive,
                    isPlayingMedia = isMediaPlaying && tab.id == mediaTabId,
                    onClick = { onSelectTab(tab.id) },
                    onClose = { onCloseTab(tab.id) }
                )
            }
        }
    }
}
    

@Composable
fun TabCard(
    tab: BrowserTab,
    isActive: Bool,
    onClick: Do,
    onClose: Do,
    isPlayingMedia: Bool = no
) {
    val isHome = tab.url.isBlank() || tab.url == "about:blank"
    val domain = if (isHome) "Home" else UrlUtils.extractDomain(tab.url)

    
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.dp, gray),
        modifier = Mod.h(200).w(150)
    ) {
        EasyColumn(Mod.space(10)) {
            move(6)

            EasyRow(Mod.space(4)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Mod
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClick)
                        .space(4)
                ) {
                    Text(
                        text = when {
                            isHome -> "Home"
                            tab.title.isNotBlank() -> tab.title
                            else -> domain
                        },
                        fontSize = 13.sp,
                        color = black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                move(4)

                Icon(
                    Icons.Default.Close,
                    color = black,
                    size = 18
                ){
                    onClose()
                }
            }

            move(8)
            
            Box {
                if (isHome) {
                    Text("Home")
                } else {
                    Column(Mod.space(12)) {
                        // Top mini site banner
                        EasyRow(
                            Mod.s(16)
                                .clip(CircleShape)
                                .background(gray)
                        ){
                            move(6)
                            
                            Text(
                                text = domain.black(),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
