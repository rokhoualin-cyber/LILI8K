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
        "HOME" to LiliSectionColors(Color(0xFFDCCBFF), Color(0xFFCDB5FF), Color(0xFFE8DCFF)),
        "LIVE TV" to LiliSectionColors(Color(0xFFCFF5D6), Color(0xFFAEE8BE), Color(0xFFDDF9E3)),
        "LIVE" to LiliSectionColors(Color(0xFFCFF5D6), Color(0xFFAEE8BE), Color(0xFFDDF9E3)),
        "FILMS" to LiliSectionColors(Color(0xFFFFD1E5), Color(0xFFFFB8D5), Color(0xFFFFE0ED)),
        "SERIES" to LiliSectionColors(Color(0xFFFFF0B8), Color(0xFFFFE18A), Color(0xFFFFF6D6)),
        "KIDS" to LiliSectionColors(Color(0xFFBFEFF0), Color(0xFF91DEE2), Color(0xFFD9F8F8)),
        "SPORT" to LiliSectionColors(Color(0xFFC5F0C7), Color(0xFF9DE3A2), Color(0xFFDDF8DE)),
        "REPLAY" to LiliSectionColors(Color(0xFFD7D9FF), Color(0xFFB9BEFF), Color(0xFFE8E9FF)),
        "SETTINGS" to LiliSectionColors(Color(0xFFFFE7A8), Color(0xFFFFD36A), Color(0xFFFFF1C9)),
        "ISLAM" to LiliSectionColors(Color(0xFFBDEBD8), Color(0xFF91D8BA), Color(0xFFD9F5E9)),
        "ACTUALITÉS" to LiliSectionColors(Color(0xFFD1E2FF), Color(0xFFB1CCFF), Color(0xFFE5EEFF)),
        "ENFANTS" to LiliSectionColors(Color(0xFFE4F0B8), Color(0xFFCDE28B), Color(0xFFF2F8D8)),
        "CULTURE" to LiliSectionColors(Color(0xFFE6D2FF), Color(0xFFD1B0FF), Color(0xFFF1E5FF)),
        "PLANÈTE" to LiliSectionColors(Color(0xFFC8E9FF), Color(0xFFA7D9FF), Color(0xFFE0F3FF)),
        "LIVRES" to LiliSectionColors(Color(0xFFFFD8C2), Color(0xFFFFBE9B), Color(0xFFFFE9DC)),
        "MUSIQUE" to LiliSectionColors(Color(0xFFFFCBEF), Color(0xFFFFA9E4), Color(0xFFFFE2F6)),
        "ACTUS" to LiliSectionColors(Color(0xFFD1E2FF), Color(0xFFB1CCFF), Color(0xFFE5EEFF)),
        "JEUX" to LiliSectionColors(Color(0xFFE4F0B8), Color(0xFFCDE28B), Color(0xFFF2F8D8)),
        "SEARCH" to LiliSectionColors(Color(0xFFD0E8E8), Color(0xFFAAD5D5), Color(0xFFE3F4F4)),
        "AI CINEMA" to LiliSectionColors(Color(0xFFF2D3B8), Color(0xFFE8B98F), Color(0xFFFAE8D8)),
        "DOCS" to LiliSectionColors(Color(0xFFD9D0F5), Color(0xFFBEB0EA), Color(0xFFECE7FB)),
        "WORLD" to LiliSectionColors(Color(0xFFC7E8E0), Color(0xFFA5D9CD), Color(0xFFDEF4EE)),
        "SPORT LIVE" to LiliSectionColors(Color(0xFFCCEBD8), Color(0xFFA6DCC0), Color(0xFFE0F5E9))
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
