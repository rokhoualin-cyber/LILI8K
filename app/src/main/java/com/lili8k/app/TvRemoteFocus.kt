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

internal data class LiliSectionColors(
    val accent: Color,
    val focus: Color,
    val confirm: Color
)

/** Three coordinated pastel colors for each section. The gold outline is shared app-wide. */
internal object LiliRemotePalette {
    val gold = Color(0xFFFFD36A)
    private val sectionColors = mapOf(
        "HOME" to LiliSectionColors(Color(0xFFE3D4FF), Color(0xFFCBB2FF), Color(0xFFF0E8FF)),
        "LIVE TV" to LiliSectionColors(Color(0xFFD5F5D7), Color(0xFFB6E9B8), Color(0xFFEAF9E9)),
        "LIVE" to LiliSectionColors(Color(0xFFD5F5D7), Color(0xFFB6E9B8), Color(0xFFEAF9E9)),
        "FILMS" to LiliSectionColors(Color(0xFFFFD6E8), Color(0xFFFFB9D5), Color(0xFFFFE8F1)),
        "SERIES" to LiliSectionColors(Color(0xFFFFF2C2), Color(0xFFFFE49A), Color(0xFFFFF9E4)),
        "KIDS" to LiliSectionColors(Color(0xFFE2F0C3), Color(0xFFCFE59A), Color(0xFFF3F9DE)),
        "SPORT" to LiliSectionColors(Color(0xFFD2EFD8), Color(0xFFB5DDBD), Color(0xFFF0E7B7)),
        "REPLAY" to LiliSectionColors(Color(0xFFE5D9FF), Color(0xFFD1BEFF), Color(0xFFFFEDC2)),
        "SETTINGS" to LiliSectionColors(Color(0xFFF8E1A5), Color(0xFFEFC96B), Color(0xFFFFF0C7)),
        "ISLAM" to LiliSectionColors(Color(0xFFD4F0DE), Color(0xFFB5E0C7), Color(0xFFFFE8B0)),
        "ACTUALITÉS" to LiliSectionColors(Color(0xFFFFF0BF), Color(0xFFE8D8FF), Color(0xFFFFE6A8)),
        "ENFANTS" to LiliSectionColors(Color(0xFFFFDCEB), Color(0xFFFFC3D9), Color(0xFFFFF0BD)),
        "CULTURE" to LiliSectionColors(Color(0xFFE8DCFF), Color(0xFFD2C0FF), Color(0xFFFFDCEB)),
        "PLANÈTE" to LiliSectionColors(Color(0xFFDDF2D2), Color(0xFFC2E5B4), Color(0xFFFFF0BF)),
        "LIVRES" to LiliSectionColors(Color(0xFFFFE9B8), Color(0xFFFFDDA0), Color(0xFFFFDCEB)),
        "MUSIQUE" to LiliSectionColors(Color(0xFFFFD6E8), Color(0xFFE6D5FF), Color(0xFFFFE8F1)),
        "ACTUS" to LiliSectionColors(Color(0xFFFFF0BF), Color(0xFFE8D8FF), Color(0xFFFFE6A8)),
        "JEUX" to LiliSectionColors(Color(0xFFFFE8B0), Color(0xFFE3D4FF), Color(0xFFFFF3D0)),
        "SEARCH" to LiliSectionColors(Color(0xFFE3D4FF), Color(0xFFFFDFA6), Color(0xFFF0E8FF)),
        "AI CINEMA" to LiliSectionColors(Color(0xFFFFD6E8), Color(0xFFFFE1A6), Color(0xFFFFEEF4)),
        "DOCS" to LiliSectionColors(Color(0xFFE5D9FF), Color(0xFFF4D5E4), Color(0xFFFFEDC2)),
        "WORLD" to LiliSectionColors(Color(0xFFD4F0DE), Color(0xFFE3D4FF), Color(0xFFEAF9E9)),
        "SPORT LIVE" to LiliSectionColors(Color(0xFFD2EFD8), Color(0xFFFFE1A6), Color(0xFFEAF9E9))
    )

    fun forSection(section: String): LiliSectionColors =
        sectionColors[section.trim().uppercase()] ?: sectionColors["HOME"]!!
}

/**
 * Focus is visible before activation. OK/center changes the fill while keeping
 * the event available to the native Button/clickable so activation still works.
 */
internal fun Modifier.tvRemoteFocus(
    section: String = "HOME",
    shape: Shape = RoundedCornerShape(14.dp)
): Modifier = composed {
    var hasRemoteFocus by remember { mutableStateOf(false) }
    var isConfirmPressed by remember { mutableStateOf(false) }
    val colors = LiliRemotePalette.forSection(section)
    this
        .onFocusChanged {
            hasRemoteFocus = it.isFocused
            if (!it.isFocused) isConfirmPressed = false
        }
        .onPreviewKeyEvent { event ->
            if ((event.key == Key.Enter || event.key == Key.DirectionCenter) &&
                event.type == KeyEventType.KeyDown
            ) {
                // Keep the confirmed color while this control remains focused.
                isConfirmPressed = true
            }
            false
        }
        .background(
            color = when {
                isConfirmPressed && hasRemoteFocus -> colors.confirm.copy(alpha = 0.96f)
                hasRemoteFocus -> colors.focus.copy(alpha = 0.86f)
                else -> Color.Transparent
            },
            shape = shape
        )
        .border(
            width = if (hasRemoteFocus) 3.dp else 1.dp,
            color = if (hasRemoteFocus) LiliRemotePalette.gold else colors.accent.copy(alpha = 0.48f),
            shape = shape
        )
}
