package com.productivity.blockwise.Screens.TestWeb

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



object WebProps {
    
    @Composable
    fun TabCounter(
        tabCount: Int,
        onClick: Do
    ) {
        Box(
            Mod.s(26)
                .border(2.dp, white, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
                .click { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$tabCount",
                color = white,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }


    fun WebUrlDisplayText(url: Str?, title: Str?): Str {
        val safeUrl = url ?: ""

        if (safeUrl.isBlank() || safeUrl == "about:blank") {
            return "Search or type URL"
        }

        return try {
            Uri.parse(safeUrl).host
            ?: title?.takeIf { it.isNotBlank() }
            ?: safeUrl
        } catch (e: Exception) {
            title?.takeIf { it.isNotBlank() } ?: safeUrl
        }
    }

}
    @Composable
    fun RowScope.BrowserInput(
        inputText: TextFieldValue,
        onValueChange: (TextFieldValue) -> Unit,
        focusRequester: FocusRequester,
        isEditing: Bool,
        onEditingChanged: ((Bool) -> Unit)? = null,
        onAction: Do = {}
    ) {
        BasicTextField(
            value = inputText,
            onValueChange = onValueChange,
            singleLine = yes,
            textStyle = TextStyle(
                color = white,
                fontSize = 15.sp
            ),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Search,
                keyboardType = KeyboardType.Uri
            ),
            keyboardActions = KeyboardActions(
                onSearch = { onAction() },
                onGo = { onAction() }
            ),
            decorationBox = { innerTextField ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (inputText.text.isEmpty()) {
                            Text(
                                "Search or type URL",
                                color = white.copy(alpha = 0.55f),
                                fontSize = 14.sp
                            )
                        }
                        innerTextField()
                    }
                }
            },
            modifier = Mod
                .weight(1f)
                .h(42)
                .background(
                    gray,
                    RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .focusRequester(focusRequester)
                /*
                .onFocusChanged { focusState ->
                    if (focusState.isFocused && !isEditing) {
                        onEditingChanged?.invoke(yes)
                    } else if (!focusState.isFocused && isEditing) {
                        onEditingChanged?.invoke(no)
                    }
                }
                */
        )
    }
