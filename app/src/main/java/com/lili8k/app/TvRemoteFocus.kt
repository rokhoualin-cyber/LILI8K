package com.lili8k.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Shared LILI8K TV remote palette and focus treatment.
 * Focus is shown before activation; the gold ring follows real Compose focus.
 */
internal object LiliRemotePalette {
    val lightPurple = Color(0xFFDCCBFF)
    val lightYellow = Color(0xFFFFF0B8)
    val lightPink = Color(0xFFFFD1E5)
    val lightGreen = Color(0xFFCFF5D6)
    val gold = Color(0xFFFFD36A)
    val focusGreen = Color(0xFFBDECCB)
    val activatedGold = Color(0xFFFFE2A6)
}

internal fun Modifier.tvRemoteFocus(
    shape: Shape = RoundedCornerShape(14.dp)
): Modifier = composed {
    var hasRemoteFocus by remember { mutableStateOf(false) }
    var isConfirmPressed by remember { mutableStateOf(false) }
    this
        .onFocusChanged {
            hasRemoteFocus = it.isFocused
            if (!it.isFocused) isConfirmPressed = false
        }
        // Observe OK/center without consuming the event; the Button/clickable still activates normally.
        .onPreviewKeyEvent { event ->
            if (event.key == Key.Enter || event.key == Key.DirectionCenter) {
                isConfirmPressed = event.type == KeyEventType.KeyDown
            }
            false
        }
        .background(
            color = when {
                isConfirmPressed && hasRemoteFocus -> LiliRemotePalette.activatedGold.copy(alpha = 0.9f)
                hasRemoteFocus -> LiliRemotePalette.focusGreen.copy(alpha = 0.72f)
                else -> Color.Transparent
            },
            shape = shape
        )
        .border(
            width = if (hasRemoteFocus) 3.dp else 0.dp,
            color = if (hasRemoteFocus) LiliRemotePalette.gold else Color.Transparent,
            shape = shape
        )
}
