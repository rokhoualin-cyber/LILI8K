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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun IntroCinemaScreen() {
    val context = LocalContext.current
    val language = context.getSharedPreferences("lili8k_ui", android.content.Context.MODE_PRIVATE)
        .getString("language", "fr").orEmpty()
    val welcomeLine = when (language.lowercase()) {
        "ar", "العربية" -> "تجربة ترفيهية بتصميم جديد"
        "en", "english" -> "A NEW ENTERTAINMENT EXPERIENCE"
        else -> "UNE NOUVELLE EXPÉRIENCE CINÉMA"
    }
    val motion = rememberInfiniteTransition(label = "lili8k-logo-motion")
    val shimmer by motion.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "logo-shimmer"
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = listOf(Color(0xFF102C48), Color(0xFF080F20), Color(0xFF030711)),
                radius = 1200f
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.43f)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x5542D9F5).copy(alpha = shimmer), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.48f
                ),
                radius = size.minDimension * 0.48f,
                center = c
            )
            for (i in 0 until 70) {
                val x = ((i * 97 + 31) % 997) / 997f * size.width
                val y = ((i * 173 + 17) % 991) / 991f * size.height
                drawCircle(Color(0xFFDDF8FF).copy(alpha = if (i % 4 == 0) shimmer else 0.28f),
                    radius = if (i % 7 == 0) 1.8f else 0.8f, center = Offset(x, y))
            }
            drawCircle(Color(0x5542D9F5), size.minDimension * 0.25f, c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f))
            drawCircle(Color(0x33A98BFF), size.minDimension * 0.31f, c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8f))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.lili8k_logo_mark),
                contentDescription = "LILI8K",
                modifier = Modifier.size(142.dp)
            )
            Spacer(Modifier.height(20.dp))
            Text("LILI8K", color = Color(0xFFEAF8FF), fontSize = 38.sp,
                fontWeight = FontWeight.Black, letterSpacing = 8.sp)
            Spacer(Modifier.height(11.dp))
            Text("SMART ENTERTAINMENT", color = Color(0xFF42D9F5),
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(14.dp))
            Text(welcomeLine, color = Color(0xFFE7EAF0),
                fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.3.sp)
        }
    }
}
