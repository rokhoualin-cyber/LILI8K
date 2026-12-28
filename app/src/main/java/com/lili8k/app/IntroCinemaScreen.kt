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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
        "ar", "العربية" -> "حديقة الورد الليلية • تجربة ترفيهية جديدة"
        "en", "english" -> "THE MIDNIGHT ROSE GARDEN • A NEW ENTERTAINMENT EXPERIENCE"
        else -> "LE JARDIN DE ROSE NOCTURNE • UNE NOUVELLE EXPÉRIENCE"
    }
    val motion = rememberInfiniteTransition(label = "lili8k-logo-motion")
    val shimmer by motion.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "logo-shimmer"
    )
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0B0309)), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.lili8k_splash),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color(0x401A0614), Color(0x260B0309), Color(0xD90B0309))
                )
            )
        )
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.40f)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x66FF7FA8).copy(alpha = shimmer), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = c
            )
            for (i in 0 until 64) {
                val x = ((i * 97 + 31) % 997) / 997f * size.width
                val y = ((i * 173 + 17) % 991) / 991f * size.height
                val starColor = when (i % 4) { 0 -> Color(0xFFFFD3DE); 1 -> Color(0xFF3FD6B0); else -> Color(0xFFFFF4EE) }
                drawCircle(
                    starColor.copy(alpha = if (i % 4 == 0) shimmer else 0.30f),
                    radius = if (i % 7 == 0) 2.0f else 0.9f,
                    center = Offset(x, y)
                )
            }
            drawCircle(Color(0x55FF7FA8), size.minDimension * 0.25f, c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f))
            drawCircle(Color(0x443FD6B0), size.minDimension * 0.31f, c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.9f))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(190.dp)) {
                Box(Modifier.size(190.dp).clip(RoundedCornerShape(50)).background(Color(0xB31A0614)))
                Image(
                    painter = painterResource(id = R.drawable.lili8k_logo_mark),
                    contentDescription = "LILI8K",
                    modifier = Modifier.size(134.dp)
                )
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("LILI ", color = Color(0xFFFFF4EE), fontSize = 40.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 6.sp)
                Text("8K", color = Color(0xFFFF7FA8), fontSize = 40.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 6.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text("PETAL NOIR  •  8K STREAMING", color = Color(0xFF3FD6B0),
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.width(210.dp).height(3.dp).clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF3FD6B0), Color(0xFFFF7FA8), Color(0xFFFFD3DE))))
            )
            Spacer(Modifier.height(14.dp))
            Text(welcomeLine, color = Color(0xFFFFD3DE),
                fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.1.sp)
        }
    }
}
