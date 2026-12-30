package com.lili8k.app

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
 * Centralized Carbon Void, Electric Aurora Cyan & Liquid Platinum design tokens for LILI8K.
 */
object LiliColors {
    val Obsidian = Color(0xFF00030A)
    val ObsidianDeep = Color(0xFF060B18)
    val ObsidianSurface = Color(0xFF0C1426)
    val ObsidianElevated = Color(0xFF141E36)
    val GlassSurface = Color(0xB30B1326)
    val GlassBorder = Color(0x3822D3EE)
    val GlassSubtleBorder = Color(0x28FFFFFF)

    val ChampagneGold = Color(0xFF22D3EE)      // Primary Accent: Electric Aurora Cyan
    val ChampagneBright = Color(0xFFE0F7FF)    // Highlight: Liquid Ice Platinum
    val BurnishedGold = Color(0xFF8B5CF6)      // Secondary Accent: Royal Iris Violet
    val SapphireGlow = Color(0xFFA78BFA)       // Soft Amethyst glow
    val EmeraldLive = Color(0xFF34D399)        // Live indicator mint
    val CrimsonError = Color(0xFFFB7185)       // Crisp rose-coral error

    val IvoryText = Color(0xFFF3F8FF)
    val SilverText = Color(0xFFC2D0E6)
    val MutedSlate = Color(0xFF8496B2)

    // Complementary Deep Royal Teal & Pearl Ice sanctuary tokens for the Islamic Center
    val IslamVoid = Color(0xFF04131A)
    val IslamDeep = Color(0xFF082430)
    val IslamSurface = Color(0xCC0C303F)
    val IslamCardElevated = Color(0xE6114254)
    val IslamGold = Color(0xFF38BDF8)          // Luminous sky-cyan accent
    val IslamGoldSoft = Color(0xFFBAE6FD)      // Soft pearl ice
    val IslamIvory = Color(0xFFF0F9FF)
    val IslamParchment = Color(0xFFF7FAFC)     // Crisp pearl-white reading card
    val IslamParchmentInk = Color(0xFF0F2933)
}

object LiliFonts {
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

private val LiliColorScheme = darkColorScheme(
    primary = LiliColors.ChampagneGold,
    onPrimary = LiliColors.Obsidian,
    primaryContainer = Color(0xFF33260F),
    onPrimaryContainer = LiliColors.ChampagneBright,
    secondary = LiliColors.SapphireGlow,
    onSecondary = LiliColors.Obsidian,
    secondaryContainer = Color(0xFF112442),
    onSecondaryContainer = LiliColors.IvoryText,
    tertiary = LiliColors.EmeraldLive,
    background = LiliColors.Obsidian,
    onBackground = LiliColors.IvoryText,
    surface = LiliColors.ObsidianSurface,
    onSurface = LiliColors.IvoryText,
    surfaceVariant = LiliColors.ObsidianElevated,
    onSurfaceVariant = LiliColors.SilverText,
    outline = LiliColors.BurnishedGold.copy(alpha = 0.45f),
    outlineVariant = Color(0x28FFFFFF),
    error = LiliColors.CrimsonError,
    onError = LiliColors.Obsidian
)

val LiliTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = LiliFonts.Display,
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = 1.5.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = LiliFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.8.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = LiliFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.5.sp
    ),
    titleLarge = TextStyle(
        fontFamily = LiliFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = LiliFonts.Body,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = LiliFonts.Body,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = LiliFonts.Body,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = LiliFonts.Display,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp
    ),
    labelMedium = TextStyle(
        fontFamily = LiliFonts.Display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = LiliFonts.Body,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        letterSpacing = 0.4.sp
    )
)

private val LiliShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun LiliTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LiliColorScheme,
        typography = LiliTypography,
        shapes = LiliShapes,
        content = content
    )
}

/**
 * Reusable luxury circular emblem displaying the custom metallic LILI8K icon.
 */
@Composable
fun LiliBrandEmblem(
    size: Dp,
    modifier: Modifier = Modifier,
    ringWidth: Dp = 1.5.dp
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.lili8k_logo_mark)
    } else {
        null
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 10.dp, shape = CircleShape, ambientColor = LiliColors.ChampagneGold, spotColor = LiliColors.ChampagneGold)
            .clip(CircleShape)
            .background(LiliColors.Obsidian)
            .border(
                width = ringWidth,
                brush = Brush.linearGradient(
                    listOf(LiliColors.ChampagneBright, LiliColors.BurnishedGold, LiliColors.ChampagneGold)
                ),
                shape = CircleShape
            )
    ) {
        AsyncImage(
            model = R.drawable.app_icon_mark,
            contentDescription = "LILI8K",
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
object LiliWallpapers {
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
fun LiliBackdrop(
    @DrawableRes drawableRes: Int = R.drawable.img_browse_backdrop,
    imageAlpha: Float = 0.62f,
    topTint: Color = LiliColors.Obsidian,
    bottomTint: Color = LiliColors.ObsidianDeep,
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
