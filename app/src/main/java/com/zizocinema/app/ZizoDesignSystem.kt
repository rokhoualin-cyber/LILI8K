package com.zizocinema.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Zizo Cinéma « Velvet Noir & Champagne » cinematic design tokens: obsidian velvet, champagne gold and ruby accents.
 */
object ZizoColors {
    // Zizo Cinéma « Velvet Noir & Champagne » palette
    val Obsidian = Color(0xFF050406)
    val ObsidianDeep = Color(0xFF0B070C)
    val ObsidianSurface = Color(0xFF130C12)
    val ObsidianElevated = Color(0xFF1D1219)
    val GlassSurface = Color(0xB3120A11)
    val GlassBorder = Color(0x40E7B56A)
    val GlassSubtleBorder = Color(0x26FFFFFF)

    val ChampagneGold = Color(0xFFE7B56A)      // Primary Accent: Champagne Gold
    val ChampagneBright = Color(0xFFFFE9C4)    // Highlight: Champagne Creme
    val BurnishedGold = Color(0xFFB9823E)      // Secondary Accent: Burnished Bronze
    val SapphireGlow = Color(0xFFD8566E)       // Velvet Ruby accent
    val EmeraldLive = Color(0xFF5FD3A0)        // Live indicator jade
    val CrimsonError = Color(0xFFFF6B7A)       // Soft cinema crimson error

    val IvoryText = Color(0xFFFBF5EA)
    val SilverText = Color(0xFFD8CAB8)
    val MutedSlate = Color(0xFFA8998A)

    // Emerald & gold sanctuary tokens for the Islamic Center
    val IslamVoid = Color(0xFF06100C)
    val IslamDeep = Color(0xFF0A1A13)
    val IslamSurface = Color(0xCC10261C)
    val IslamCardElevated = Color(0xE6163326)
    val IslamGold = Color(0xFFD9B36C)
    val IslamGoldSoft = Color(0xFFF0D9A8)
    val IslamIvory = Color(0xFFF7F2E8)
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
    primaryContainer = Color(0xFF33220F),
    onPrimaryContainer = ZizoColors.ChampagneBright,
    secondary = ZizoColors.SapphireGlow,
    onSecondary = ZizoColors.Obsidian,
    secondaryContainer = Color(0xFF33121A),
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
                        0f to topTint.copy(alpha = 0.62f),
                        0.45f to topTint.copy(alpha = 0.28f),
                        1f to bottomTint.copy(alpha = 0.84f)
                    )
                )
        )
        content()
    }
}
