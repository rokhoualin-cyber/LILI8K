package com.lili8k.app

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import java.net.NetworkInterface
import java.util.UUID
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import org.json.JSONArray
import org.json.JSONObject
import fi.iki.elonen.NanoHTTPD
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var passwordVisible by remember { mutableStateOf(false) }
    var mac by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var editingSubscriptionKey by remember { mutableStateOf<String?>(null) }
    var pendingDeleteSubscription by remember { mutableStateOf<SavedSubscription?>(null) }
    var subscriptions by remember { mutableStateOf(loadSubscriptions(context)) }
    var activeServer by remember { mutableStateOf(context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).getString("active_server", "").orEmpty()) }
    var activeSubscriptionKey by remember { mutableStateOf(context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).getString("active_subscription_key", "").orEmpty()) }
    var isImporting by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionMessage by remember { mutableStateOf("") }
    var importSummary by remember { mutableStateOf<M3uImportResult?>(null) }
    var parentalPin by remember { mutableStateOf("") }
    var parentalNewPin by remember { mutableStateOf("") }
    var parentalEnabled by remember { mutableStateOf(context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE).getBoolean("adult_block", false)) }
    var parentalMessage by remember { mutableStateOf("") }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var playbackHistoryCount by remember {
        mutableIntStateOf(context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
            .all.keys.count { it.startsWith("position_") })
    }
    var selectedBackground by remember { mutableIntStateOf(context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE).getInt("background_index", 0).coerceIn(0, 2)) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var qrServer by remember { mutableStateOf<QrTransferServer?>(null) }
    var qrMessage by remember { mutableStateOf("Le transfert QR fonctionne sur le même réseau Wi-Fi.") }
    val scope = rememberCoroutineScope()
    DisposableEffect(qrServer) { onDispose { qrServer?.stop() } }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("EFFACER L'HISTORIQUE ?") },
            text = { Text("Les positions de reprise de $playbackHistoryCount film(s) ou épisode(s) seront supprimées. Cette action est irréversible.") },
            confirmButton = {
                TextButton(onClick = {
                    context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
                        .edit().clear().apply()
                    playbackHistoryCount = 0
                    showClearHistoryConfirm = false
                    message = "Historique de lecture effacé."
                }) { Text("EFFACER", color = Color(0xFFFF8A8A)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { Text("ANNULER") }
            }
        )
    }

    pendingDeleteSubscription?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSubscription = null },
            title = { Text("CONFIRMER LA SUPPRESSION ?") },
            text = { Text("Voulez-vous vraiment supprimer " + target.name + " ? Cette action ne peut pas être annulée.") },
            confirmButton = {
                TextButton(onClick = {
                    val wasActive = activeSubscriptionKey == subscriptionKey(target) ||
                        (activeSubscriptionKey.isBlank() && activeServer == target.server)
                    subscriptions = subscriptions.filterNot { it == target }
                    saveSubscriptions(context, subscriptions)
                    if (wasActive) {
                        val fallback = subscriptions.lastOrNull()
                        activeServer = fallback?.server.orEmpty()
                        activeSubscriptionKey = fallback?.let { subscriptionKey(it) }.orEmpty()
                        context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).edit()
                            .putString("active_server", activeServer)
                            .putString("active_subscription_key", activeSubscriptionKey).apply()
                    }
                    if (editingSubscriptionKey == subscriptionKey(target)) {
                        editingSubscriptionKey = null
                        name = ""; server = ""; username = ""; password = ""; mac = ""
                    }
                    pendingDeleteSubscription = null
                    message = "Abonnement supprimé."
                }) { Text("SUPPRIMER", color = Color(0xFFFF8A8A)) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteSubscription = null }) { Text("ANNULER") } }
        )
    }
    Column(
        Modifier.fillMaxSize().background(Color(0xFF090914)).verticalScroll(rememberScrollState()).padding(22.dp),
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
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Mot de passe") }, visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { TextButton(onClick = { passwordVisible = !passwordVisible }) { Text(if (passwordVisible) "MASQUER" else "AFFICHER") } }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        if (type == "STALKER") {
            OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text("Adresse MAC de l'appareil") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        if (type == "M3U") {
            Button(
                enabled = !isImporting && server.isNotBlank(),
                onClick = {
                    isImporting = true
                    message = ""
                    scope.launch {
                        try {
                            val result = withContext(Dispatchers.IO) { M3uImporter.downloadAndParse(server.trim()) }
                            importSummary = result
                            val entryName = name.trim().ifBlank { "Playlist M3U" }
                            val m3uKey = listOf("M3U", server.trim().trimEnd('/').lowercase(), "", "").joinToString("|")
                            val existing = subscriptions.filterNot { subscriptionKey(it) == m3uKey || subscriptionKey(it) == editingSubscriptionKey }
                            subscriptions = existing + SavedSubscription(entryName, "M3U", server.trim(), "", "", "")
                            saveSubscriptions(context, subscriptions)
                            activeServer = server.trim()
                            activeSubscriptionKey = subscriptionKey(subscriptions.last())
                            context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).edit()
                                .putString("active_server", activeServer).putString("active_subscription_key", activeSubscriptionKey).apply()
                            editingSubscriptionKey = null
                            message = "Import réussi : ${result.channels.size} flux analysés."
                        } catch (error: Exception) {
                            message = "Échec de l'import : ${error.message ?: "erreur inconnue"}"
                        } finally {
                            isImporting = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SettingsPurple, contentColor = SettingsWhite)
            ) { Text(if (isImporting) "ANALYSE EN COURS…" else "TÉLÉCHARGER ET ANALYSER M3U") }
        }
        Button(
            enabled = !isTestingConnection && server.isNotBlank() && (type != "XTREAM" || (username.isNotBlank() && password.isNotBlank())) && (type != "STALKER" || mac.isNotBlank()),
            onClick = {
                isTestingConnection = true
                connectionMessage = ""
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            when (type) {
                                "XTREAM" -> {
                                    XtreamImporter.testConnection(XtreamAccount(server.trim(), username.trim(), password))
                                    "Connexion Xtream réussie. Identifiants acceptés."
                                }
                                "STALKER" -> {
                                    StalkerImporter.testConnection(StalkerAccount(server.trim(), mac.trim().uppercase()))
                                    "Connexion Stalker réussie. Portail accessible."
                                }
                                else -> {
                                    val parsed = M3uImporter.downloadAndParse(server.trim())
                                    "Playlist accessible : ${parsed.channels.size} flux détectés."
                                }
                            }
                        }
                        connectionMessage = result
                    } catch (error: Exception) {
                        connectionMessage = "Échec du test : ${error.message ?: "serveur inaccessible"}"
                    } finally {
                        isTestingConnection = false
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30304A), contentColor = SettingsWhite)
        ) { Text(if (isTestingConnection) "TEST EN COURS…" else "TESTER LA CONNEXION") }
        if (connectionMessage.isNotBlank()) {
            Text(connectionMessage, color = if (connectionMessage.startsWith("Échec")) Color(0xFFFF8A8A) else SettingsGreen, fontSize = 11.sp)
        }
        Button(onClick = {
            val validation = validateSubscriptionFields(type, name, server, username, password, mac)
            if (validation != null) {
                message = validation
            } else {
                val newItem = SavedSubscription(name.trim(), type, server.trim(), username.trim(), password, mac.trim().uppercase())
                subscriptions = subscriptions.filterNot { subscriptionKey(it) == editingSubscriptionKey || subscriptionKey(it) == subscriptionKey(newItem) } + newItem
                saveSubscriptions(context, subscriptions)
                activeServer = server.trim()
                activeSubscriptionKey = subscriptionKey(newItem)
                context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).edit()
                    .putString("active_server", activeServer).putString("active_subscription_key", activeSubscriptionKey).apply()
                name = ""; server = ""; username = ""; password = ""; passwordVisible = false; mac = ""
                editingSubscriptionKey = null
                message = "Abonnement enregistré sur cet appareil."
            }
        }, colors = ButtonDefaults.buttonColors(containerColor = SettingsGreen, contentColor = Color(0xFF090914))) {
            Text(if (editingSubscriptionKey == null) "ENREGISTRER" else "ENREGISTRER LES MODIFICATIONS")
        }
        if (editingSubscriptionKey != null) {
            TextButton(onClick = {
                name = ""; server = ""; username = ""; password = ""; mac = ""
                type = "M3U"
                editingSubscriptionKey = null
                message = "Modification annulée."
            }) { Text("ANNULER LA MODIFICATION", color = Color(0xFFFF8A8A)) }
        }
        if (message.isNotBlank()) Text(message, color = if (message.startsWith("Échec")) Color(0xFFFF8A8A) else SettingsGreen, fontSize = 12.sp)
        importSummary?.let { result ->
            Column(Modifier.fillMaxWidth().background(Color(0xFF191929), RoundedCornerShape(10.dp)).padding(12.dp)) {
                Text("PLAYLIST ANALYSÉE", color = SettingsWhite, fontSize = 13.sp)
                Text("${result.channels.size} flux au total", color = SettingsGreen, fontSize = 12.sp)
                Text("Live : ${result.liveCount}  •  Films : ${result.movieCount}  •  Séries : ${result.seriesCount}", color = SettingsWhite, fontSize = 11.sp)
                Text("Les catégories sont estimées à partir des noms et groupes M3U.", color = SettingsWhite.copy(alpha = .55f), fontSize = 10.sp)
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = .15f))
        Text("APPARENCE DE L'ACCUEIL", color = SettingsWhite, fontSize = 15.sp)
        Text("Choisissez l'ambiance de départ. Le fond continue de changer automatiquement chaque minute.", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("VIOLET", "ÉMERAUDE", "BLEU NUIT").forEachIndexed { index, label ->
                val colors = listOf(
                    listOf(Color(0xFF201044), Color(0xFF081D25)),
                    listOf(Color(0xFF30134A), Color(0xFF102B24)),
                    listOf(Color(0xFF171B48), Color(0xFF2B1534))
                )[index]
                Surface(
                    color = if (selectedBackground == index) SettingsPurple else Color(0xFF202033),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).clickable {
                        selectedBackground = index
                        context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
                            .edit().putInt("background_index", index).apply()
                    }
                ) {
                    Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().height(28.dp).background(
                            androidx.compose.ui.graphics.Brush.linearGradient(colors), RoundedCornerShape(6.dp)
                        ))
                        Text(label, color = SettingsWhite, fontSize = 9.sp)
                        if (selectedBackground == index) Text("SÉLECTIONNÉ", color = SettingsGreen, fontSize = 8.sp)
                    }
                }
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = .15f))
        Text("TRANSFERT D'ABONNEMENT PAR QR", color = SettingsWhite, fontSize = 15.sp)
        Text("Scannez le QR avec un téléphone connecté au même Wi-Fi pour envoyer un abonnement au téléviseur.", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        Button(onClick = {
            try {
                qrServer?.stop()
                val ip = localWifiAddress()
                if (ip == null) {
                    qrMessage = "Adresse Wi-Fi introuvable. Connectez le téléviseur au Wi-Fi."
                    qrBitmap = null
                } else {
                    val token = UUID.randomUUID().toString().replace("-", "")
                    val serverInstance = QrTransferServer(8765, token) { incoming ->
                        Handler(Looper.getMainLooper()).post {
                            val item = SavedSubscription(incoming.name, incoming.type, incoming.server,
                                incoming.username, incoming.password, incoming.mac)
                            subscriptions = subscriptions.filterNot { subscriptionKey(it) == subscriptionKey(item) } + item
                            saveSubscriptions(context, subscriptions)
                            activeServer = item.server
                            activeSubscriptionKey = subscriptionKey(item)
                            context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).edit()
                                .putString("active_server", activeServer).putString("active_subscription_key", activeSubscriptionKey).apply()
                            qrMessage = "Abonnement reçu : ${item.name}"
                        }
                    }
                    serverInstance.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
                    qrServer = serverInstance
                    val url = "http://$ip:8765/?token=$token"
                    val matrix = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 480, 480)
                    qrBitmap = Bitmap.createBitmap(480, 480, Bitmap.Config.RGB_565).also { bitmap ->
                        for (x in 0 until 480) for (y in 0 until 480) {
                            bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                        }
                    }
                    qrMessage = "QR prêt. Le téléphone doit être sur le même Wi-Fi."
                }
            } catch (e: Exception) {
                qrMessage = "Impossible de démarrer : ${e.message ?: "erreur"}"
                qrBitmap = null
            }
        }, colors = ButtonDefaults.buttonColors(containerColor = SettingsPurple, contentColor = SettingsWhite)) {
            Text("AFFICHER LE QR DE RÉCEPTION")
        }
        qrBitmap?.let { bitmap ->
            Image(bitmap = bitmap.asImageBitmap(), contentDescription = "QR de transfert LILI8K",
                modifier = Modifier.size(190.dp).align(Alignment.CenterHorizontally))
            TextButton(onClick = {
                qrServer?.stop()
                qrServer = null
                qrBitmap = null
                qrMessage = "Transfert arrêté."
            }) { Text("ARRÊTER LE TRANSFERT", color = Color(0xFFFF8A8A)) }
        }
        if (qrMessage.isNotBlank()) Text(qrMessage, color = SettingsGreen, fontSize = 10.sp)

        Text("CONTRÔLE PARENTAL", color = SettingsWhite, fontSize = 15.sp)
        Text("Bloquez les chaînes identifiées comme contenu adulte.", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        OutlinedTextField(
            value = parentalPin,
            onValueChange = { parentalPin = it.filter(Char::isDigit).take(8) },
            label = { Text("PIN actuel / vérification") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = parentalNewPin,
            onValueChange = { parentalNewPin = it.filter(Char::isDigit).take(8) },
            label = { Text("Nouveau PIN (4 à 8 chiffres)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                val prefs = context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE)
                val savedHash = prefs.getString("pin_hash", "").orEmpty()
                when {
                    parentalNewPin.length < 4 -> parentalMessage = "Le nouveau PIN doit contenir au moins 4 chiffres."
                    savedHash.isNotBlank() && (parentalPin.length < 4 || !verifyParentalPin(parentalPin, savedHash)) ->
                        parentalMessage = "Saisissez le PIN actuel correct avant de le modifier."
                    else -> {
                        prefs.edit().putString("pin_hash", hashParentalPin(parentalNewPin)).apply()
                        parentalMessage = "Nouveau PIN enregistré."
                        parentalPin = ""
                        parentalNewPin = ""
                    }
                }
            }) { Text("ENREGISTRER LE PIN") }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Switch(checked = parentalEnabled, onCheckedChange = { enabled ->
                    val prefs = context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE)
                    val savedHash = prefs.getString("pin_hash", "").orEmpty()
                    if (savedHash.isBlank()) {
                        parentalMessage = "Enregistrez d'abord un code PIN."
                    } else if (parentalPin.length < 4 || !verifyParentalPin(parentalPin, savedHash)) {
                        parentalMessage = "Code PIN incorrect."
                    } else {
                        if (!savedHash.startsWith("pbkdf2-sha1" + '$')) {
                            prefs.edit().putString("pin_hash", hashParentalPin(parentalPin)).apply()
                        }
                        parentalEnabled = enabled
                        prefs.edit().putBoolean("adult_block", enabled).apply()
                        parentalMessage = if (enabled) "Blocage du contenu adulte activé." else "Blocage désactivé."
                        parentalPin = ""
                    }
                })
                Text("Bloquer adulte", color = SettingsWhite, fontSize = 11.sp)
            }
        }
        if (parentalMessage.isNotBlank()) Text(parentalMessage, color = SettingsGreen, fontSize = 11.sp)
        Text("HISTORIQUE DE LECTURE", color = SettingsWhite, fontSize = 15.sp)
        Text("$playbackHistoryCount position(s) de reprise enregistrée(s).", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        OutlinedButton(
            onClick = { showClearHistoryConfirm = true },
            enabled = playbackHistoryCount > 0,
            modifier = Modifier.fillMaxWidth()
        ) { Text("EFFACER L'HISTORIQUE DE LECTURE") }
        Text("MES ABONNEMENTS (${subscriptions.size})", color = SettingsWhite, fontSize = 15.sp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (subscriptions.isEmpty()) {
                Column(Modifier.fillMaxWidth().background(Color(0xFF191929), RoundedCornerShape(10.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AUCUN ABONNEMENT ENREGISTRÉ", color = SettingsWhite, fontSize = 13.sp)
                    Text("Ajoutez une source M3U, Xtream ou Stalker avec le formulaire ci-dessus. Elle apparaîtra ici après son enregistrement.", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
                }
            }
            subscriptions.forEach { item ->
                Row(Modifier.fillMaxWidth().background(Color(0xFF191929), RoundedCornerShape(10.dp)).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = SettingsWhite, fontSize = 14.sp)
                        Text(item.type + " • " + item.server, color = SettingsWhite.copy(alpha = .65f), fontSize = 10.sp, maxLines = 1)
                    }
                    Column {
                        Text("MODIFIER", color = SettingsPurple, fontSize = 10.sp,
                            modifier = Modifier.clickable {
                                editingSubscriptionKey = subscriptionKey(item)
                                name = item.name
                                type = item.type
                                server = item.server
                                username = item.username
                                password = item.password
                                passwordVisible = false
                                mac = item.mac
                                message = "Modification de : ${item.name}"
                                connectionMessage = ""
                                importSummary = null
                            }.padding(6.dp))
                        Text(if (activeSubscriptionKey == subscriptionKey(item) || (activeSubscriptionKey.isBlank() && activeServer == item.server)) "ACTIF" else "UTILISER",
                            color = if (activeSubscriptionKey == subscriptionKey(item) || (activeSubscriptionKey.isBlank() && activeServer == item.server)) SettingsGreen else SettingsWhite,
                            fontSize = 10.sp, modifier = Modifier.clickable {
                                activeServer = item.server
                                activeSubscriptionKey = subscriptionKey(item)
                                context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
                                    .edit().putString("active_server", activeServer).putString("active_subscription_key", activeSubscriptionKey).apply()
                            }.padding(6.dp))
                        Text("SUPPRIMER", color = Color(0xFFFF8A8A), fontSize = 10.sp,
                            modifier = Modifier.clickable { pendingDeleteSubscription = item }.padding(6.dp))
                    }
                }
            }
        }
        TextButton(onClick = onBack) { Text("RETOUR À L'ACCUEIL", color = SettingsGreen) }
    }
}

private fun loadSubscriptions(context: Context): List<SavedSubscription> {
    val prefs = context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
    val encrypted = prefs.getString("items_secure", null)
    val raw = if (encrypted != null) {
        runCatching { SubscriptionVault.decrypt(context, encrypted) }.getOrElse { return emptyList() }
    } else {
        prefs.getString("items", "[]") ?: "[]"
    }
    return try {
        val array = JSONArray(raw)
        val items = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            SavedSubscription(item.optString("name"), item.optString("type"), item.optString("server"),
                item.optString("username"), item.optString("password"), item.optString("mac"))
        }
        // One-time migration: encrypt credentials already stored by older app versions.
        if (encrypted == null) saveSubscriptions(context, items)
        items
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
    val encrypted = SubscriptionVault.encrypt(context, array.toString())
    context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).edit()
        .putString("items_secure", encrypted)
        .remove("items")
        .apply()
}


private fun localWifiAddress(): String? {
    return try {
        NetworkInterface.getNetworkInterfaces().toList().asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList().asSequence() }
            .firstOrNull { it is java.net.Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    } catch (_: Exception) { null }
}

private fun subscriptionKey(item: SavedSubscription): String = listOf(
    item.type.uppercase(), item.server.trim().trimEnd('/').lowercase(),
    item.username.trim(), item.mac.trim().uppercase()
).joinToString("|")
)) {
                            prefs.edit().putString("pin_hash", hashParentalPin(parentalPin)).apply()
                        }
                        parentalEnabled = enabled
                        prefs.edit().putBoolean("adult_block", enabled).apply()
                        parentalMessage = if (enabled) "Blocage du contenu adulte activé." else "Blocage désactivé."
                        parentalPin = ""
                    }
                })
                Text("Bloquer adulte", color = SettingsWhite, fontSize = 11.sp)
            }
        }
        if (parentalMessage.isNotBlank()) Text(parentalMessage, color = SettingsGreen, fontSize = 11.sp)
        Text("HISTORIQUE DE LECTURE", color = SettingsWhite, fontSize = 15.sp)
        Text("$playbackHistoryCount position(s) de reprise enregistrée(s).", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        OutlinedButton(
            onClick = { showClearHistoryConfirm = true },
            enabled = playbackHistoryCount > 0,
            modifier = Modifier.fillMaxWidth()
        ) { Text("EFFACER L'HISTORIQUE DE LECTURE") }
        Text("MES ABONNEMENTS (${subscriptions.size})", color = SettingsWhite, fontSize = 15.sp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (subscriptions.isEmpty()) {
                Column(Modifier.fillMaxWidth().background(Color(0xFF191929), RoundedCornerShape(10.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AUCUN ABONNEMENT ENREGISTRÉ", color = SettingsWhite, fontSize = 13.sp)
                    Text("Ajoutez une source M3U, Xtream ou Stalker avec le formulaire ci-dessus. Elle apparaîtra ici après son enregistrement.", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
                }
            }
            subscriptions.forEach { item ->
                Row(Modifier.fillMaxWidth().background(Color(0xFF191929), RoundedCornerShape(10.dp)).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = SettingsWhite, fontSize = 14.sp)
                        Text(item.type + " • " + item.server, color = SettingsWhite.copy(alpha = .65f), fontSize = 10.sp, maxLines = 1)
                    }
                    Column {
                        Text("MODIFIER", color = SettingsPurple, fontSize = 10.sp,
                            modifier = Modifier.clickable {
                                editingSubscriptionKey = subscriptionKey(item)
                                name = item.name
                                type = item.type
                                server = item.server
                                username = item.username
                                password = item.password
                                passwordVisible = false
                                mac = item.mac
                                message = "Modification de : ${item.name}"
                                connectionMessage = ""
                                importSummary = null
                            }.padding(6.dp))
                        Text(if (activeSubscriptionKey == subscriptionKey(item) || (activeSubscriptionKey.isBlank() && activeServer == item.server)) "ACTIF" else "UTILISER",
                            color = if (activeSubscriptionKey == subscriptionKey(item) || (activeSubscriptionKey.isBlank() && activeServer == item.server)) SettingsGreen else SettingsWhite,
                            fontSize = 10.sp, modifier = Modifier.clickable {
                                activeServer = item.server
                                activeSubscriptionKey = subscriptionKey(item)
                                context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
                                    .edit().putString("active_server", activeServer).putString("active_subscription_key", activeSubscriptionKey).apply()
                            }.padding(6.dp))
                        Text("SUPPRIMER", color = Color(0xFFFF8A8A), fontSize = 10.sp,
                            modifier = Modifier.clickable { pendingDeleteSubscription = item }.padding(6.dp))
                    }
                }
            }
        }
        TextButton(onClick = onBack) { Text("RETOUR À L'ACCUEIL", color = SettingsGreen) }
    }
}

private fun loadSubscriptions(context: Context): List<SavedSubscription> {
    val prefs = context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
    val encrypted = prefs.getString("items_secure", null)
    val raw = if (encrypted != null) {
        runCatching { SubscriptionVault.decrypt(context, encrypted) }.getOrElse { return emptyList() }
    } else {
        prefs.getString("items", "[]") ?: "[]"
    }
    return try {
        val array = JSONArray(raw)
        val items = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            SavedSubscription(item.optString("name"), item.optString("type"), item.optString("server"),
                item.optString("username"), item.optString("password"), item.optString("mac"))
        }
        // One-time migration: encrypt credentials already stored by older app versions.
        if (encrypted == null) saveSubscriptions(context, items)
        items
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
    val encrypted = SubscriptionVault.encrypt(context, array.toString())
    context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE).edit()
        .putString("items_secure", encrypted)
        .remove("items")
        .apply()
}


private fun localWifiAddress(): String? {
    return try {
        NetworkInterface.getNetworkInterfaces().toList().asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList().asSequence() }
            .firstOrNull { it is java.net.Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    } catch (_: Exception) { null }
}

private fun subscriptionKey(item: SavedSubscription): String = listOf(
    item.type.uppercase(), item.server.trim().trimEnd('/').lowercase(),
    item.username.trim(), item.mac.trim().uppercase()
).joinToString("|")
