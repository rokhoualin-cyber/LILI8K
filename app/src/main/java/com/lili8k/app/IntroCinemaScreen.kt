package com.lili8k.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun IntroCinemaScreen() {
    val context = LocalContext.current
    val language = context.getSharedPreferences("lili8k_ui", android.content.Context.MODE_PRIVATE)
        .getString("language", "fr").orEmpty()
    val welcomeLine = when (language.lowercase()) {
        "ar", "العربية" -> "عالمك السينمائي"
        "en", "english" -> "YOUR CINEMA WORLD"
        else -> "VOTRE UNIVERS CINÉMA"
    }
    val startLine = when (language.lowercase()) {
        "ar", "العربية" -> "العرض على وشك أن يبدأ"
        "en", "english" -> "YOUR SHOW IS ABOUT TO BEGIN"
        else -> "LA SÉANCE VA COMMENCER"
    }
    val motion = rememberInfiniteTransition(label = "cinema-intro")
    val orbit by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "globe-orbit"
    )
    val shimmer by motion.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "cinema-shimmer"
    )

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF05040D), Color(0xFF171020), Color(0xFF080710))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.43f
            val globeR = minOf(w, h) * 0.205f

            // Deep cinema atmosphere and warm stage lighting.
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x553C246B), Color(0x00201835)),
                    center = Offset(cx, cy),
                    radius = h * 0.82f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x44D49A45), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.08f),
                    radius = w * 0.72f
                )
            )

            // Fine stars surrounding the cinematic globe.
            for (i in 0 until 96) {
                val x = ((i * 73 + 29) % 997) / 997f * w
                val y = ((i * 137 + 53) % 991) / 991f * h
                val r = if (i % 9 == 0) 2.1f else 0.8f
                val alpha = if (i % 3 == 0) shimmer else 0.34f
                drawCircle(Color(0xFFFFE7B0).copy(alpha = alpha), r, Offset(x, y))
            }

            // Elegant light rays from the upper cinema proscenium.
            drawLine(
                Brush.verticalGradient(listOf(Color(0x33F4C77A), Color.Transparent)),
                Offset(w * 0.19f, 0f), Offset(w * 0.43f, cy + globeR * 0.5f),
                strokeWidth = w * 0.055f
            )
            drawLine(
                Brush.verticalGradient(listOf(Color(0x22A98BFF), Color.Transparent)),
                Offset(w * 0.82f, 0f), Offset(w * 0.59f, cy + globeR * 0.55f),
                strokeWidth = w * 0.045f
            )

            // Rotating golden orbital rings.
            rotate(orbit, Offset(cx, cy)) {
                drawOval(
                    Color(0xBFE7BD78),
                    topLeft = Offset(cx - globeR * 1.55f, cy - globeR * 0.42f),
                    size = Size(globeR * 3.1f, globeR * 0.84f),
                    style = Stroke(width = 2.0f)
                )
                drawArc(
                    Color(0x99FFF0C8),
                    startAngle = 205f,
                    sweepAngle = 125f,
                    useCenter = false,
                    topLeft = Offset(cx - globeR * 1.72f, cy - globeR * 0.52f),
                    size = Size(globeR * 3.44f, globeR * 1.04f),
                    style = Stroke(width = 1.2f, cap = StrokeCap.Round)
                )
            }

            // Luminous globe with slowly turning meridians.
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFB8A5E8), Color(0xFF51417D), Color(0xFF17152F)),
                    center = Offset(cx - globeR * 0.32f, cy - globeR * 0.42f),
                    radius = globeR * 1.55f
                ),
                radius = globeR,
                center = Offset(cx, cy)
            )
            drawCircle(Color(0x99F2D89A), globeR, Offset(cx, cy), style = Stroke(width = 2.2f))
            rotate(orbit * 0.72f, Offset(cx, cy)) {
                drawOval(
                    Color(0x88F6E7C7),
                    topLeft = Offset(cx - globeR * 0.38f, cy - globeR),
                    size = Size(globeR * 0.76f, globeR * 2f),
                    style = Stroke(width = 1.5f)
                )
                drawOval(
                    Color(0x66F6E7C7),
                    topLeft = Offset(cx - globeR * 0.72f, cy - globeR),
                    size = Size(globeR * 1.44f, globeR * 2f),
                    style = Stroke(width = 1.1f)
                )
                drawOval(
                    Color(0x66F6E7C7),
                    topLeft = Offset(cx - globeR, cy - globeR * 0.36f),
                    size = Size(globeR * 2f, globeR * 0.72f),
                    style = Stroke(width = 1.1f)
                )
            }
            drawCircle(Color(0x33FFFFFF), globeR * 0.88f, Offset(cx - globeR * 0.13f, cy - globeR * 0.17f), style = Stroke(width = 1f))

            // Discreet luxury cinema seats at the bottom edge.
            for (i in 0 until 7) {
                val seatW = w * 0.105f
                val x = w * 0.5f + (i - 3) * seatW * 0.91f - seatW / 2f
                val top = h * (0.89f + (3 - kotlin.math.abs(i - 3)) * 0.006f)
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0xFF4A1836), Color(0xFF160D1D))),
                    topLeft = Offset(x, top),
                    size = Size(seatW * 0.82f, h * 0.15f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(seatW * 0.22f)
                )
                drawRoundRect(
                    Color(0x88D5A65E),
                    topLeft = Offset(x + seatW * 0.1f, top + h * 0.018f),
                    size = Size(seatW * 0.62f, h * 0.012f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.lili8k_logo_mark),
                contentDescription = "LILI8K",
                modifier = Modifier.size(104.dp)
            )
            Spacer(Modifier.height(13.dp))
            Text(
                "LILI8K",
                color = Color(0xFFFFE7B0),
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 7.sp
            )
            Spacer(Modifier.height(9.dp))
            Text(
                welcomeLine,
                color = Color(0xFFE8D8B5),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                startLine,
                color = Color(0xFFBDA9E8),
                fontSize = 9.sp,
                letterSpacing = 2.2.sp
            )
        }
    }
}
