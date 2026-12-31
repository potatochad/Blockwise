package com.example.screens  

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.*
import com.example.data.model.Bookmark
import com.example.data.model.BrowserProfile
import com.example.data.model.HistoryItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.string.*
import androidx.compose.foundation.layout.RowScope
import android.net.Uri


@Composable
fun RowScope.TopWebBar(
    activeTab: ActiveTabState?,
    tabCount: Int,
    isEditingExternally: Bool? = null,
    onGoHome: Do,
    onOpenTabs: Do,
    onNavigate: (Str) -> Unit,
    onEditingChanged: ((Bool) -> Unit)? = null,
) {
    var isEditing by r(no)
    var inputText by r(activeTab?.url) { mutableStateOf(TextFieldValue(activeTab?.url ?: "")) }
    val focusRequester = r { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentView = LocalView.current
    
    RunOnce(isEditingExternally) {
        if (isEditingExternally == no && isEditing) {
            isEditing = no
            keyboardController?.hide()
            focusManager.clearFocus(force = yes)
            inputText = TextFieldValue(activeTab?.url ?: "")
        }
    }
    
    // Intercept back button while editing search/address
    BackHandler(enabled = isEditing) {
        isEditing = no
        onEditingChanged?.invoke(no)
        keyboardController?.hide()
        focusManager.clearFocus(force = yes)
    }

    fun submitNavigation(query: Str) {
        val textToSubmit = query.trim()
        if (textToSubmit.isNotBlank()) {
            isEditing = no
            onEditingChanged?.invoke(no)
            keyboardController?.hide()
            focusManager.clearFocus(force = yes)
            try {
                val imm = currentView.context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                imm?.hideSoftInputFromWindow(currentView.windowToken, 0)
            } catch (e: Exception) { }
            onNavigate(textToSubmit)
        }
    }

    val currentProgressRatio = ((activeTab?.progress ?: 0) / 100f).coerceIn(0.08f, 1f)
    val density = LocalDensity.current
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }

    if (isEditing) {
        EasyRow(Mod.weight(1f).h(40).background(gray, RoundedCornerShape(20.dp))) {
            move(10)
            BrowserInput(
                inputText = inputText,
                onValueChange = { inputText = it },
                focusRequester = focusRequester,
                isEditing = isEditing,
                onEditingChanged = { isEditing = it },
                onAction = { submitNavigation(inputText.text) }
            )
        }
        
        RunOnce {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    } else {
        Icon.Menu()
        
        EasyRow(
            Mod.weight(1f).h(40)
                .background(gray, RoundedCornerShape(20.dp))
                .click {
                    isEditing = yes
                    onEditingChanged?.invoke(yes)
                    inputText = if (activeTab?.url == "about:blank") TextFieldValue("") else TextFieldValue(activeTab?.url ?: "", TextRange(0, activeTab?.url?.length ?: 0))                    
                }
        ) {
            move(10)
            
            val displayText = r(activeTab?.url, activeTab?.title) {
                WebProps.WebUrlDisplayText(activeTab?.url, activeTab?.title)
            }
                
            Text(
                text = displayText.white(),
                fontSize = 13.sp,
                overflow = TextOverflow.Ellipsis,            
            )
        }

        move(10)


        Icon.Add()

        
        move(10)
        
        WebProps.TabCounter(tabCount) {
            onOpenTabs()
        }

        move(10)


        Icon.MoreMenu()

        move(5)


    }
}
