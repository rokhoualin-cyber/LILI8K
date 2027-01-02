package com.zizocinema.app

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@Composable
fun IntroCinemaScreen() {
    val context = LocalContext.current
    val language = context.getSharedPreferences("zizo_ui", android.content.Context.MODE_PRIVATE)
        .getString("language", "fr").orEmpty()
    val welcomeLine = when (language.lowercase()) {
        "ar", "العربية" -> "عالمك السينمائي الفاخر"
        "en", "english" -> "YOUR LUXURY CINEMA"
        else -> "VOTRE UNIVERS CINÉMA"
    }
    val startLine = when (language.lowercase()) {
        "ar", "العربية" -> "تجربة مشاهدة فائقة الجودة"
        "en", "english" -> "ULTRA PREMIUM STREAMING"
        else -> "EXPÉRIENCE ULTRA PREMIUM"
    }

    val motion = rememberInfiniteTransition(label = "cinema-intro")
    val orbit by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "halo-orbit"
    )
    val pulse by motion.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(2600, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "emblem-pulse"
    )
    val shimmer by motion.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1900, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "gold-shimmer"
    )
    val progress by motion.animateFloat(
        initialValue = 0.12f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "bar-progress"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_intro_backdrop)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZizoColors.Obsidian),
        contentAlignment = Alignment.Center
    ) {
        // Velvet noir cinema backdrop with warm projector light
        AsyncImage(
            model = R.drawable.img_intro_backdrop,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.72f)
        )

        // Subtle atmospheric vignette for razor-sharp center focus
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ZizoColors.Obsidian.copy(alpha = 0.45f),
                        0.46f to Color.Transparent,
                        1f to ZizoColors.Obsidian.copy(alpha = 0.88f)
                    )
                )
        )

        // Delicate rotating champagne-gold orbital halo & shimmering particles
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.44f
            val haloR = minOf(w, h) * 0.25f

            drawCircle(
                Brush.radialGradient(
                    colors = listOf(ZizoColors.ChampagneGold.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = haloR * 2.1f
                ),
                radius = haloR * 2.1f,
                center = Offset(cx, cy)
            )

            rotate(orbit, Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            ZizoColors.ChampagneGold.copy(alpha = 0.65f),
                            ZizoColors.ChampagneBright.copy(alpha = 0.9f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = 0f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(cx - haloR, cy - haloR),
                    size = Size(haloR * 2f, haloR * 2f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
            }

            rotate(-orbit * 0.6f, Offset(cx, cy)) {
                drawArc(
                    color = ZizoColors.ChampagneGold.copy(alpha = 0.28f),
                    startAngle = 40f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(cx - haloR * 1.24f, cy - haloR * 1.24f),
                    size = Size(haloR * 2.48f, haloR * 2.48f),
                    style = Stroke(width = 1.1f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ZizoColors.SapphireGlow.copy(alpha = 0.22f),
                    startAngle = 220f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(cx - haloR * 1.24f, cy - haloR * 1.24f),
                    size = Size(haloR * 2.48f, haloR * 2.48f),
                    style = Stroke(width = 1.1f, cap = StrokeCap.Round)
                )
            }

            // Minimal luxury floating gold motes
            for (i in 0 until 44) {
                val x = ((i * 97 + 31) % 997) / 997f * w
                val y = ((i * 151 + 67) % 991) / 991f * h
                val r = if (i % 7 == 0) 2.2f else 1.0f
                val a = if (i % 3 == 0) shimmer * 0.55f else 0.22f
                drawCircle(ZizoColors.ChampagneBright.copy(alpha = a), r, Offset(x, y))
            }
        }

        // Brand Centerpiece
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ZizoBrandEmblem(
                size = 120.dp,
                ringWidth = 2.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Zizo Cinéma",
                color = ZizoColors.ChampagneBright,
                fontFamily = ZizoFonts.Display,
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.2.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .width(34.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, ZizoColors.ChampagneGold)
                            )
                        )
                )
                Text(
                    text = "✦",
                    color = ZizoColors.ChampagneGold,
                    fontSize = 10.sp
                )
                Box(
                    Modifier
                        .width(34.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(ZizoColors.ChampagneGold, Color.Transparent)
                            )
                        )
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = welcomeLine,
                color = ZizoColors.IvoryText.copy(alpha = 0.90f),
                fontFamily = ZizoFonts.Display,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.2.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = startLine,
                color = ZizoColors.ChampagneGold.copy(alpha = 0.78f),
                fontFamily = ZizoFonts.Body,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.4.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
            // Minimalist champagne shimmer progress line
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .width((126f * progress).dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(ZizoColors.BurnishedGold, ZizoColors.ChampagneBright, ZizoColors.ChampagneGold)
                            )
                        )
                )
            }
        }
    }
}
