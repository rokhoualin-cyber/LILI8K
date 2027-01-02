package com.zizocinema.app

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Zizo Cinéma « Velvet Noir & Champagne » cinematic design tokens: obsidian velvet, champagne gold and ruby accents.
 */
object ZizoColors {
    // Zizo Cinéma « Midnight Glass » 2027 palette: deep ink navy, electric amber, ruby & violet glows.
    val Obsidian = Color(0xFF070B14)
    val ObsidianDeep = Color(0xFF04070E)
    val ObsidianSurface = Color(0xFF0E1626)
    val ObsidianElevated = Color(0xFF162238)
    val GlassSurface = Color(0xCC0F192A)
    val GlassBorder = Color(0x40FFB84A)
    val GlassSubtleBorder = Color(0x26FFFFFF)

    val ChampagneGold = Color(0xFFFFB547)      // Primary Accent: Electric Amber
    val ChampagneBright = Color(0xFFFFE4B0)    // Highlight: Warm Creme
    val BurnishedGold = Color(0xFFC97E2A)      // Secondary Accent: Burnished Bronze
    val SapphireGlow = Color(0xFFFF5C7A)       // Ruby Coral accent
    val EmeraldLive = Color(0xFF33E1A1)        // Live indicator mint
    val CrimsonError = Color(0xFFFF6B81)       // Soft cinema crimson error
    val ElectricBlue = Color(0xFF5B8CFF)       // Cool counterpoint accent
    val VioletGlow = Color(0xFF8B6CFF)         // Series / sci-fi accent
    val Hairline = Color(0x1FFFFFFF)

    val IvoryText = Color(0xFFF8FAFF)
    val SilverText = Color(0xFFC7D2E5)
    val MutedSlate = Color(0xFF8A97AE)

    // Emerald & gold sanctuary tokens for the Islamic Center
    val IslamVoid = Color(0xFF040D0A)
    val IslamDeep = Color(0xFF071812)
    val IslamSurface = Color(0xCC0C2219)
    val IslamCardElevated = Color(0xE6132F24)
    val IslamGold = Color(0xFFE3B65C)
    val IslamGoldSoft = Color(0xFFF7DCA4)
    val IslamIvory = Color(0xFFF8F6EF)
    val IslamParchment = Color(0xFFF7FAFC)
    val IslamParchmentInk = Color(0xFF142018)
}
object ZizoFonts {
    val Display = FontFamily(
        Font(R.font.outfit, FontWeight.Normal),
        Font(R.font.outfit, FontWeight.Medium),
        Font(R.font.outfit, FontWeight.SemiBold),
        Font(R.font.outfit, FontWeight.Bold),
        Font(R.font.outfit, FontWeight.ExtraBold),
        Font(R.font.outfit, FontWeight.Black)
    )
    val Body = FontFamily(
        Font(R.font.plus_jakarta_sans, FontWeight.Normal),
        Font(R.font.plus_jakarta_sans, FontWeight.Medium),
        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_sans, FontWeight.Bold)
    )
    val Arabic = FontFamily(
        Font(R.font.amiri, FontWeight.Normal),
        Font(R.font.amiri, FontWeight.Bold)
    )
}

private val ZizoColorScheme = darkColorScheme(
    primary = ZizoColors.ChampagneGold,
    onPrimary = ZizoColors.Obsidian,
    primaryContainer = Color(0xFF3A2A12),
    onPrimaryContainer = ZizoColors.ChampagneBright,
    secondary = ZizoColors.SapphireGlow,
    onSecondary = ZizoColors.Obsidian,
    secondaryContainer = Color(0xFF3A1622),
    onSecondaryContainer = ZizoColors.IvoryText,
    tertiary = ZizoColors.EmeraldLive,
    background = ZizoColors.Obsidian,
    onBackground = ZizoColors.IvoryText,
    surface = ZizoColors.ObsidianSurface,
    onSurface = ZizoColors.IvoryText,
    surfaceVariant = ZizoColors.ObsidianElevated,
    onSurfaceVariant = ZizoColors.SilverText,
    outline = ZizoColors.BurnishedGold.copy(alpha = 0.45f),
    outlineVariant = Color(0x28FFFFFF),
    error = ZizoColors.CrimsonError,
    onError = ZizoColors.Obsidian
)

val ZizoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ZizoFonts.Display,
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = 1.5.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ZizoFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.8.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ZizoFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.5.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ZizoFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ZizoFonts.Body,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ZizoFonts.Body,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ZizoFonts.Body,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ZizoFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ZizoFonts.Display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ZizoFonts.Body,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        letterSpacing = 0.4.sp
    )
)

private val ZizoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ZizoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZizoColorScheme,
        typography = ZizoTypography,
        shapes = ZizoShapes,
        content = content
    )
}

/**
 * Reusable luxury circular emblem displaying the custom metallic Zizo Cinéma icon.
 */
@Composable
fun ZizoBrandEmblem(
    size: Dp,
    modifier: Modifier = Modifier,
    ringWidth: Dp = 1.5.dp
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.zizo_logo_mark)
    } else {
        null
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 10.dp, shape = CircleShape, ambientColor = ZizoColors.ChampagneGold, spotColor = ZizoColors.ChampagneGold)
            .clip(CircleShape)
            .background(ZizoColors.Obsidian)
            .border(
                width = ringWidth,
                brush = Brush.linearGradient(
                    listOf(ZizoColors.ChampagneBright, ZizoColors.BurnishedGold, ZizoColors.ChampagneGold)
                ),
                shape = CircleShape
            )
    ) {
        AsyncImage(
            model = R.drawable.zizo_app_mark,
            contentDescription = "Zizo Cinéma",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
        )
    }
}

/**
 * Curated offline-guaranteed 4K 3D luxury wallpapers bundled in res/drawable.
 */
object ZizoWallpapers {
    val gallery: List<Int> = listOf(
        R.drawable.img_bg_3d_sapphire,
        R.drawable.img_bg_3d_nebula,
        R.drawable.img_browse_backdrop,
        R.drawable.img_bg_3d_emerald,
        R.drawable.img_hero_cinema,
        R.drawable.img_intro_backdrop,
        R.drawable.img_bg_3d_gold
    )

    @DrawableRes
    fun at(index: Int): Int = gallery[index.mod(gallery.size)]
}

/**
 * Reusable layered cinema backdrop with generated artwork and refined vignette scrims.
 */
@Composable
fun ZizoBackdrop(
    @DrawableRes drawableRes: Int = R.drawable.img_browse_backdrop,
    imageAlpha: Float = 0.62f,
    topTint: Color = ZizoColors.Obsidian,
    bottomTint: Color = ZizoColors.ObsidianDeep,
    content: @Composable BoxScope.() -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(drawableRes)
    } else {
        null
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(topTint, bottomTint, topTint))
            )
    ) {
        AsyncImage(
            model = drawableRes,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(imageAlpha)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to topTint.copy(alpha = 0.70f),
                        0.30f to topTint.copy(alpha = 0.30f),
                        0.66f to bottomTint.copy(alpha = 0.44f),
                        1f to bottomTint.copy(alpha = 0.94f)
                    )
                )
        )
        content()
    }
}

/**
 * Compact glass back pill used by every secondary screen for a consistent, TV-friendly
 * navigation affordance.
 */
@Composable
fun ZizoBackPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Retour"
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.05f else 1f, spring(), label = "back-pill-scale")
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50))
            .background(if (focused) ZizoColors.ChampagneGold.copy(alpha = 0.22f) else ZizoColors.GlassSurface)
            .border(
                1.dp,
                if (focused) ZizoColors.ChampagneGold else ZizoColors.GlassSubtleBorder,
                RoundedCornerShape(50)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 16.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "‹",
            color = ZizoColors.ChampagneGold,
            fontFamily = ZizoFonts.Display,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            label.uppercase(),
            color = ZizoColors.IvoryText,
            fontFamily = ZizoFonts.Display,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            maxLines = 1
        )
    }
}

/**
 * Primary screen title block: warm amber eyebrow, bold display headline and optional muted
 * summary. Gives every screen an immediate, Netflix-style hierarchy.
 */
@Composable
fun ZizoScreenTitle(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accent: Color = ZizoColors.ChampagneGold,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    eyebrow.uppercase(),
                    color = accent,
                    fontFamily = ZizoFonts.Display,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                title,
                color = ZizoColors.IvoryText,
                fontFamily = ZizoFonts.Display,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 32.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = ZizoColors.SilverText.copy(alpha = 0.86f),
                    fontFamily = ZizoFonts.Body,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * Clear streaming-style row heading with optional "Tout voir" action.
 */
@Composable
fun ZizoSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    accent: Color = ZizoColors.ChampagneGold,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    eyebrow.uppercase(),
                    color = accent,
                    fontFamily = ZizoFonts.Display,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.0.sp,
                    maxLines = 1
                )
            }
            Text(
                title,
                color = ZizoColors.IvoryText,
                fontFamily = ZizoFonts.Display,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 25.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = ZizoColors.MutedSlate,
                    fontFamily = ZizoFonts.Body,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            var focused by remember { mutableStateOf(false) }
            Row(
                Modifier
                    .padding(start = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (focused) accent.copy(alpha = 0.24f) else ZizoColors.GlassSurface)
                    .border(1.dp, if (focused) accent else ZizoColors.GlassSubtleBorder, RoundedCornerShape(50))
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
                    .clickable(onClick = onAction)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    actionLabel.uppercase(),
                    color = accent,
                    fontFamily = ZizoFonts.Display,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    maxLines = 1
                )
                Spacer(Modifier.width(4.dp))
                Text("›", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Modern category / filter pill with obvious selected and D-pad focus states.
 */
@Composable
fun ZizoFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = ZizoColors.ChampagneGold,
    leadingDot: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        selected -> accent
        focused -> accent.copy(alpha = 0.20f)
        else -> ZizoColors.GlassSurface
    }
    val fg = when {
        selected -> ZizoColors.Obsidian
        focused -> accent
        else -> ZizoColors.SilverText
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                1.dp,
                if (selected) accent else if (focused) accent.copy(alpha = 0.8f) else ZizoColors.GlassSubtleBorder,
                RoundedCornerShape(50)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingDot) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (selected) ZizoColors.Obsidian else fg)
            )
        }
        Text(
            text.uppercase(),
            color = fg,
            fontFamily = ZizoFonts.Display,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            maxLines = 1
        )
    }
}

/**
 * Frosted panel used for cards and list rows across the new UI.
 */
@Composable
fun ZizoGlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    tint: Color = ZizoColors.GlassSurface,
    borderColor: Color = ZizoColors.GlassSubtleBorder,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(tint)
            .border(1.dp, borderColor, shape),
        content = content
    )
}

/**
 * Bold gradient call-to-action with clear D-pad focus enlargement.
 */
@Composable
fun ZizoCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingSymbol: String? = "▶",
    accent: Color = ZizoColors.ChampagneGold
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.05f else 1f, spring(), label = "cta-scale")
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (focused) 18.dp else 8.dp, RoundedCornerShape(50), ambientColor = accent, spotColor = accent)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(accent, ZizoColors.ChampagneBright)))
            .border(1.dp, Color.White.copy(alpha = if (focused) 0.65f else 0.22f), RoundedCornerShape(50))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!leadingSymbol.isNullOrBlank()) {
            Text(leadingSymbol, color = ZizoColors.Obsidian, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
        Text(
            text.uppercase(),
            color = ZizoColors.Obsidian,
            fontFamily = ZizoFonts.Display,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp,
            maxLines = 1
        )
    }
}

