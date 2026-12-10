package com.lili8k.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WorldBackground = Color(0xFF090914)
private val WorldAccent = Color(0xFF45E0A2)
private val WorldText = Color(0xFFF4F1FF)

@Composable
fun WorldDiscoveryScreen(onBack: () -> Unit) {
    var activeCategory by remember { mutableStateOf("FILMS") }
    val categories = listOf("FILMS", "SÉRIES", "CHAÎNES GRATUITES")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WorldBackground)
            .padding(horizontal = 28.dp, vertical = 22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "‹  RETOUR",
                    color = WorldAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onBack() }.padding(vertical = 8.dp)
                )
                Spacer(Modifier.width(22.dp))
                Text(
                    "LILI8K WORLD",
                    color = WorldText,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    "DÉCOUVREZ VOTRE UNIVERS",
                    color = WorldText,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Films, séries et chaînes accessibles depuis un seul espace.",
                    color = WorldText.copy(alpha = .72f),
                    fontSize = 13.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                categories.forEach { category ->
                    val selected = activeCategory == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) WorldAccent.copy(alpha = .16f) else Color.White.copy(alpha = .05f))
                            .border(
                                1.dp,
                                if (selected) WorldAccent else Color.White.copy(alpha = .18f),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { activeCategory = category }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            category,
                            color = if (selected) WorldAccent else WorldText.copy(alpha = .82f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = .045f))
                    .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(18.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        when (activeCategory) {
                            "FILMS" -> "CINÉMA DU MONDE"
                            "SÉRIES" -> "SÉRIES DU MOMENT"
                            else -> "TÉLÉVISION GRATUITE"
                        },
                        color = WorldAccent,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "Espace prêt pour connecter les catalogues et les sources autorisées.",
                        color = WorldText.copy(alpha = .78f),
                        fontSize = 13.sp
                    )
                    Text(
                        "Les contenus réels seront affichés après l'intégration des sources vérifiées.",
                        color = WorldText.copy(alpha = .52f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
