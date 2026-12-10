package com.lili8k.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SettingsWhite = Color(0xFFF4F1FF)
private val SettingsGreen = Color(0xFF45E0A2)
private val SettingsPurple = Color(0xFF8B5CF6)

private data class SavedSubscription(
    val name: String, val type: String, val server: String,
    val username: String, val password: String, val mac: String
)

@Composable
fun SubscriptionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var type by remember { mutableStateOf("M3U") }
    var name by remember { mutableStateOf("") }
    var server by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var subscriptions by remember { mutableStateOf(loadSubscriptions(context)) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF090914)).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("GESTION DES ABONNEMENTS", color = SettingsWhite, fontSize = 22.sp)
        Text("Ajoutez une source IPTV que vous êtes autorisé à utiliser.", color = SettingsWhite.copy(alpha = .7f), fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("M3U", "XTREAM", "STALKER").forEach { option ->
                Surface(color = if (type == option) SettingsPurple else Color(0xFF202033),
                    shape = RoundedCornerShape(20.dp), modifier = Modifier.clickable { type = option }) {
                    Text(option, color = SettingsWhite, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), fontSize = 12.sp)
                }
            }
        }
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom de l'abonnement") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = server, onValueChange = { server = it }, label = { Text(if (type == "M3U") "URL M3U / M3U8" else if (type == "XTREAM") "URL du serveur" else "URL du portail") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (type == "XTREAM") {
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Nom d'utilisateur") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Mot de passe") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        if (type == "STALKER") {
            OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text("Adresse MAC de l'appareil") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        Button(onClick = {
            if (name.isBlank() || server.isBlank() ||
                (type == "XTREAM" && (username.isBlank() || password.isBlank())) ||
                (type == "STALKER" && mac.isBlank())) {
                message = "Veuillez remplir les champs obligatoires."
            } else {
                subscriptions = subscriptions + SavedSubscription(name.trim(), type, server.trim(), username.trim(), password, mac.trim())
                saveSubscriptions(context, subscriptions)
                name = ""; server = ""; username = ""; password = ""; mac = ""
                message = "Abonnement enregistré sur cet appareil."
            }
        }, colors = ButtonDefaults.buttonColors(containerColor = SettingsGreen, contentColor = Color(0xFF090914))) {
            Text("ENREGISTRER")
        }
        if (message.isNotBlank()) Text(message, color = SettingsGreen, fontSize = 12.sp)
        HorizontalDivider(color = Color.White.copy(alpha = .15f))
        Text("MES ABONNEMENTS (${subscriptions.size})", color = SettingsWhite, fontSize = 15.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(subscriptions) { item ->
                Row(Modifier.fillMaxWidth().background(Color(0xFF191929), RoundedCornerShape(10.dp)).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = SettingsWhite, fontSize = 14.sp)
                        Text(item.type + " • " + item.server, color = SettingsWhite.copy(alpha = .65f), fontSize = 10.sp, maxLines = 1)
                    }
                    Text("SUPPRIMER", color = Color(0xFFFF8A8A), fontSize = 10.sp,
                        modifier = Modifier.clickable {
                            subscriptions = subscriptions.filterNot { it == item }
                            saveSubscriptions(context, subscriptions)
                        }.padding(8.dp))
                }
            }
        }
        TextButton(onClick = onBack) { Text("RETOUR À L'ACCUEIL", color = SettingsGreen) }
    }
}

private fun loadSubscriptions(context: Context): List<SavedSubscription> {
    val raw = context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).getString("items", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            SavedSubscription(item.optString("name"), item.optString("type"), item.optString("server"),
                item.optString("username"), item.optString("password"), item.optString("mac"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun saveSubscriptions(context: Context, items: List<SavedSubscription>) {
    val array = JSONArray()
    items.forEach { item ->
        array.put(JSONObject().apply {
            put("name", item.name); put("type", item.type); put("server", item.server)
            put("username", item.username); put("password", item.password); put("mac", item.mac)
        })
    }
    context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).edit().putString("items", array.toString()).apply()
}
