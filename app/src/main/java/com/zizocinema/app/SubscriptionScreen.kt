package com.zizocinema.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.DisposableEffect
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ZIZO_QR_RELAY_URL = "https://lili8k-subscription-relay.rokhoualin.workers.dev"

private val SettingsWhite = ZizoColors.IvoryText
private val SettingsBlue = ZizoColors.ChampagneGold
private val SettingsRoyalBlue = ZizoColors.ChampagneGold
private val SettingsAmethyst = ZizoColors.SilverText
private val SettingsGold = ZizoColors.ChampagneGold
private val SettingsOrange = ZizoColors.ChampagneBright
private val SettingsPink = ZizoColors.SapphireGlow
private val SettingsRed = ZizoColors.CrimsonError

private fun settingsCopy(language: String, french: String): String {
    val translations = mapOf(
        "Abonnements" to ("الاشتراكات" to "Subscriptions"),
        "Apparence" to ("المظهر" to "Appearance"),
        "Lecteur" to ("المشغّل" to "Player"),
        "Sécurité" to ("الأمان" to "Security"),
        "Données" to ("البيانات" to "Data"),
        "GESTION DES ABONNEMENTS" to ("إدارة الاشتراكات" to "SUBSCRIPTION MANAGEMENT"),
        "APPARENCE DE L'ACCUEIL" to ("مظهر الواجهة الرئيسية" to "HOME APPEARANCE"),
        "LANGUE ET AFFICHAGE" to ("اللغة والعرض" to "LANGUAGE & DISPLAY"),
        "PARAMÈTRES DU LECTEUR" to ("إعدادات المشغّل" to "PLAYER SETTINGS"),
        "TRANSFERT D'ABONNEMENT PAR QR" to ("نقل الاشتراك عبر QR" to "SUBSCRIPTION TRANSFER BY QR"),
        "CONTRÔLE PARENTAL" to ("الرقابة الأبوية" to "PARENTAL CONTROL"),
        "FAVORIS ET HISTORIQUE" to ("المفضلة والسجل" to "FAVORITES & HISTORY"),
        "MES ABONNEMENTS" to ("اشتراكاتي" to "MY SUBSCRIPTIONS"),
        "SAUVEGARDE ET RESTAURATION" to ("النسخ الاحتياطي والاستعادة" to "BACKUP & RESTORE"),
        "ÉTAT DE L'APPAREIL" to ("حالة الجهاز" to "DEVICE STATUS"),
        "INFORMATIONS DE L'APPLICATION" to ("معلومات التطبيق" to "APP INFORMATION"),
        "RÉINITIALISATION DES PARAMÈTRES" to ("إعادة ضبط الإعدادات" to "RESET SETTINGS"),
        "TESTER LA CONNEXION" to ("اختبار الاتصال" to "TEST CONNECTION"),
        "ENREGISTRER" to ("حفظ" to "SAVE"),
        "SAUVEGARDER" to ("إنشاء نسخة احتياطية" to "BACK UP"),
        "RESTAURER" to ("استعادة" to "RESTORE"),
        "EFFACER LES FAVORIS" to ("مسح المفضلة" to "CLEAR FAVORITES"),
        "EFFACER L'HISTORIQUE DE LECTURE" to ("مسح سجل المشاهدة" to "CLEAR PLAYBACK HISTORY"),
        "RÉINITIALISER LES PARAMÈTRES" to ("إعادة ضبط الإعدادات" to "RESET SETTINGS"),
        "RETOUR À L'ACCUEIL" to ("العودة إلى الرئيسية" to "BACK TO HOME"),
        "ACTUALISER LE DIAGNOSTIC" to ("تحديث التشخيص" to "REFRESH DIAGNOSTICS"),
        "AFFICHER LE QR DE RÉCEPTION" to ("إظهار رمز الاستقبال QR" to "SHOW QR TO RECEIVE"),
        "ARRÊTER LE TRANSFERT" to ("إيقاف النقل" to "STOP TRANSFER"),
        "TÉLÉCHARGER ET ANALYSER M3U" to ("تنزيل وتحليل M3U" to "DOWNLOAD & ANALYZE M3U"),
        "TEST EN COURS…" to ("جارٍ الاختبار…" to "TESTING…"),
        "ANALYSE EN COURS…" to ("جارٍ التحليل…" to "ANALYZING…"),
        "ACTIF" to ("نشط" to "ACTIVE"),
        "UTILISER" to ("استخدام" to "USE"),
        "MODIFIER" to ("تعديل" to "EDIT"),
        "SUPPRIMER" to ("حذف" to "DELETE"),
        "ANNULER" to ("إلغاء" to "CANCEL"),
        "ANNULER LA MODIFICATION" to ("إلغاء التعديل" to "CANCEL EDIT"),
        "Nom de l'abonnement" to ("اسم الاشتراك" to "Subscription name"),
        "Nom d'utilisateur" to ("اسم المستخدم" to "Username"),
        "Mot de passe" to ("كلمة المرور" to "Password"),
        "URL M3U / M3U8" to ("رابط M3U / M3U8" to "M3U / M3U8 URL"),
        "URL du serveur" to ("رابط الخادم" to "Server URL"),
        "URL du portail" to ("رابط البوابة" to "Portal URL"),
        "Adresse MAC de l'appareil" to ("عنوان MAC للجهاز" to "Device MAC address"),
        "Langue préférée" to ("اللغة المفضلة" to "Preferred language"),
        "Langue audio préférée" to ("لغة الصوت المفضلة" to "Preferred audio language"),
        "Langue des sous-titres" to ("لغة الترجمة" to "Subtitle language"),
        "Activer les sous-titres" to ("تفعيل الترجمة" to "Enable subtitles"),
        "Bloquer adulte" to ("حظر محتوى البالغين" to "Block adult content"),
        "Nouveau PIN (4 à 8 chiffres)" to ("رمز PIN جديد (4 إلى 8 أرقام)" to "New PIN (4 to 8 digits)"),
        "PIN actuel / vérification" to ("رمز PIN الحالي / التحقق" to "Current PIN / verification"),
        "Aucun abonnement enregistré" to ("لا يوجد اشتراك محفوظ" to "No subscription saved"),
        "Impossible de lire les abonnements enregistrés. Les données existantes sont conservées ; ne désinstallez pas l’application et n’effacez pas ses données. Vérifiez la sauvegarde ou restaurez-la." to ("تعذرت قراءة الاشتراكات المحفوظة. البيانات الحالية محفوظة؛ لا تحذف التطبيق ولا تمسح بياناته. تحقق من النسخة الاحتياطية أو استعدها." to "Saved subscriptions could not be read. Existing data is preserved; do not uninstall the app or clear its data. Check or restore a backup."),
        "Connexion Wi-Fi" to ("اتصال Wi-Fi" to "Wi-Fi connection"),
        "Préférence enregistrée. La traduction complète et le RTL nécessitent encore l'intégration des ressources multilingues." to ("تم حفظ تفضيل اللغة. بعض الرسائل الإضافية ما زالت قيد الترجمة." to "Language preference saved. Some additional messages are still being translated."),
        "Exportez les abonnements et préférences dans un fichier JSON. Les identifiants des abonnements sont inclus." to ("صدّر الاشتراكات والتفضيلات في ملف JSON. يتضمن الملف بيانات تسجيل الدخول." to "Export subscriptions and preferences to a JSON file. Subscription credentials are included."),
        "Le nouveau PIN doit contenir au moins 4 chiffres." to ("يجب أن يتكون رمز PIN الجديد من 4 أرقام على الأقل." to "The new PIN must contain at least 4 digits."),
        "Veuillez saisir le PIN actuel." to ("أدخل رمز PIN الحالي." to "Enter the current PIN."),
        "PIN incorrect." to ("رمز PIN غير صحيح." to "Incorrect PIN."),
        "PIN enregistré." to ("تم حفظ رمز PIN." to "PIN saved."),
        "Vitesse de lecture" to ("سرعة التشغيل" to "Playback speed"),
        "Auto" to ("تلقائي" to "Auto"),
        "Les favoris seront supprimés." to ("سيتم حذف العناصر من المفضلة." to "Favorites will be deleted."),
        "RÉINITIALISER LES PARAMÈTRES ?" to ("إعادة ضبط الإعدادات؟" to "RESET SETTINGS?"),
        "Les préférences de langue, apparence, lecteur et contrôle parental seront réinitialisées. Abonnements, favoris et historique seront conservés." to ("ستتم إعادة ضبط اللغة والمظهر والمشغل والحماية الأبوية. ستبقى الاشتراكات والمفضلة والسجل محفوظة." to "Language, appearance, player and parental settings will reset. Subscriptions, favorites and history will be kept."),
        "Cette action est irréversible." to ("هذا الإجراء لا يمكن التراجع عنه." to "This action cannot be undone."),
        "Voulez-vous vraiment supprimer " to ("هل تريد بالتأكيد حذف " to "Are you sure you want to delete "),
        "Ajoutez une source IPTV que vous êtes autorisé à utiliser." to ("أضف مصدر IPTV تملك حق استخدامه." to "Add an IPTV source you are authorized to use."),
        "PLAYLIST ANALYSÉE" to ("تم تحليل قائمة التشغيل" to "PLAYLIST ANALYZED"),
        "Les catégories sont estimées à partir des noms et groupes M3U." to ("يتم تقدير الفئات من الأسماء ومجموعات M3U." to "Categories are estimated from M3U names and groups."),
        "Choisissez l'ambiance de départ. Le fond continue de changer automatiquement chaque minute." to ("اختر خلفية البداية. تتغير الخلفية تلقائياً كل دقيقة." to "Choose the starting look. The background keeps changing every minute."),
        "SÉLECTIONNÉ" to ("محدد" to "SELECTED"),
        "Ce QR est réservé à Zizo Cinéma : l’abonnement sera enregistré dans cette application uniquement." to ("رمز QR هذا خاص بتطبيق Zizo Cinéma فقط، وسيُحفظ الاشتراك في هذا التطبيق وحده." to "This QR belongs to Zizo Cinéma only; the subscription will be saved in this app only."),
        "Bloquez les chaînes identifiées comme contenu adulte." to ("احظر القنوات المصنفة كمحتوى للبالغين." to "Block channels identified as adult content."),
        "ENREGISTRER LE PIN" to ("حفظ رمز PIN" to "SAVE PIN"),
        "HISTORIQUE DE LECTURE" to ("سجل المشاهدة" to "PLAYBACK HISTORY"),
        "AUCUN ABONNEMENT ENREGISTRÉ" to ("لا يوجد اشتراك محفوظ" to "NO SUBSCRIPTION SAVED"),
        "Réinitialise les préférences sans supprimer abonnements, favoris ou historique." to ("يعيد ضبط التفضيلات دون حذف الاشتراكات أو المفضلة أو السجل." to "Resets preferences without deleting subscriptions, favorites or history."),
        "EFFACER LES FAVORIS ?" to ("مسح المفضلة؟" to "CLEAR FAVORITES?"),
        "EFFACER L'HISTORIQUE ?" to ("مسح سجل المشاهدة؟" to "CLEAR HISTORY?"),
        "CONFIRMER LA SUPPRESSION ?" to ("تأكيد الحذف؟" to "CONFIRM DELETION?"),
        "EFFACER" to ("مسح" to "CLEAR"),
        "RÉINITIALISER" to ("إعادة ضبط" to "RESET"),
        "MASQUER" to ("إخفاء" to "HIDE"),
        "AFFICHER" to ("إظهار" to "SHOW"),
        "ENREGISTRER LES MODIFICATIONS" to ("حفظ التعديلات" to "SAVE CHANGES"),
        "Fichier illisible." to ("تعذرت قراءة الملف." to "The file could not be read."),
        "Abonnement enregistré sur cet appareil." to ("تم حفظ الاشتراك على هذا الجهاز." to "Subscription saved on this device."),
        "Modification annulée." to ("تم إلغاء التعديل." to "Edit cancelled."),
        "Ajoutez une source M3U/M3U8, Xtream ou Stalker avec le formulaire ci-dessus. Elle apparaîtra ici après son enregistrement." to ("أضف مصدر M3U أو Xtream أو Stalker من النموذج أعلاه. سيظهر هنا بعد حفظه." to "Add an M3U, Xtream or Stalker source using the form above. It will appear here after saving."),
        "La langue sélectionnée est appliquée à l'interface. Certaines chaînes et données externes peuvent conserver leur langue d'origine." to ("يُطبّق اختيار اللغة على الواجهة. قد تبقى بعض أسماء القنوات والبيانات الخارجية بلغتها الأصلية." to "The selected language is applied to the interface. Some channel names and external data may remain in their original language.")
    )
    val translated = translations[french] ?: return french
    return when (language) {
        "ar" -> translated.first
        "en" -> translated.second
        else -> french
    }
}


@Composable
private fun SettingsSectionHeader(
    title: String,
    accent: Color = SettingsRoyalBlue,
    large: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth().padding(top = if (large) 6.dp else 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(3.dp).height(if (large) 25.dp else 19.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accent)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = SettingsWhite,
            fontSize = if (large) 18.sp else 13.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            letterSpacing = .65.sp
        )
    }
}
internal data class SavedSubscription(
    val name: String, val type: String, val server: String,
    val username: String, val password: String, val mac: String
)

@Composable
fun SubscriptionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var settingsTab by remember { mutableStateOf("ABONNEMENTS") }
    val settingsTabs = listOf("ABONNEMENTS" to "Abonnements", "APPARENCE" to "Apparence", "LECTEUR" to "Lecteur", "SECURITE" to "Sécurité", "DONNEES" to "Données")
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
    var subscriptionStorageWarning by remember { mutableStateOf(context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).getString("storage_load_error", "").orEmpty()) }
    var activeServer by remember { mutableStateOf(context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).getString("active_server", "").orEmpty()) }
    var activeSubscriptionKey by remember { mutableStateOf(context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).getString("active_subscription_key", "").orEmpty()) }
    var isImporting by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionMessage by remember { mutableStateOf("") }
    var importSummary by remember { mutableStateOf<M3uImportResult?>(null) }
    var smartText by remember { mutableStateOf("") }
    var smartMessage by remember { mutableStateOf("") }
    fun applySmartSubscription(raw: String, explicit: Boolean): Boolean {
        val parsed = UniversalSubscriptionParser.parse(raw) ?: run {
            if (explicit) smartMessage = "Aucun abonnement reconnu dans ce texte. Vérifiez le lien ou les informations."
            return false
        }
        if (parsed.type == "stalker" && (parsed.server.isBlank() || parsed.mac.isBlank())) {
            smartMessage = "Portail Stalker détecté : ajoutez l'adresse MAC indiquée par votre fournisseur."
            if (parsed.server.isNotBlank()) { type = "STALKER"; server = parsed.server }
            if (parsed.mac.isNotBlank()) mac = parsed.mac
            return false
        }
        if (parsed.type == "xtream" && (parsed.server.isBlank() || parsed.username.isBlank() || parsed.password.isBlank())) {
            smartMessage = "Informations Xtream incomplètes : vérifiez l'adresse, le nom d'utilisateur et le mot de passe."
            if (parsed.server.isNotBlank()) { type = "XTREAM"; server = parsed.server }
            if (parsed.username.isNotBlank()) username = parsed.username
            if (parsed.password.isNotBlank()) password = parsed.password
            return false
        }
        when (parsed.type) {
            "xtream" -> {
                type = "XTREAM"; server = parsed.server; username = parsed.username; password = parsed.password
                mac = ""; passwordVisible = false
            }
            "stalker" -> {
                type = "STALKER"; server = parsed.server; mac = parsed.mac; username = ""; password = ""
            }
            "m3u8" -> {
                type = "M3U8"; server = parsed.playlistUrl.ifBlank { parsed.server }; username = ""; password = ""; mac = ""
            }
            "m3u" -> {
                type = "M3U"; server = parsed.playlistUrl.ifBlank { parsed.server }; username = ""; password = ""; mac = ""
            }
            else -> {
                if (explicit) smartMessage = "Aucun abonnement reconnu dans ce texte. Vérifiez le lien ou les informations."
                return false
            }
        }
        if (name.isBlank()) {
            name = parsed.name.ifBlank {
                parsed.server.substringAfter("://").substringBefore('/').substringBefore(':').ifBlank { "Abonnement" }
            }.take(80)
        }
        smartMessage = when (parsed.type) {
            "xtream" -> "Abonnement Xtream détecté : les champs ont été remplis automatiquement."
            "stalker" -> "Portail Stalker détecté : l'adresse et l'adresse MAC ont été remplies."
            "m3u8" -> "Playlist M3U8 détectée : le champ a été rempli automatiquement."
            else -> "Playlist M3U détectée : le champ a été rempli automatiquement."
        }
        return true
    }
    var parentalPin by remember { mutableStateOf("") }
    var parentalNewPin by remember { mutableStateOf("") }
    var parentalEnabled by remember { mutableStateOf(context.getSharedPreferences("zizo_parental", Context.MODE_PRIVATE).getBoolean("adult_block", false)) }
    var parentalMessage by remember { mutableStateOf("") }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var playbackHistoryCount by remember {
        mutableIntStateOf(context.getSharedPreferences("zizo_playback_history", Context.MODE_PRIVATE)
            .all.keys.count { it.startsWith("position_") })
    }
    val homeBackgroundImages = remember { ZizoWallpapers.gallery }
    var selectedBackground by remember { mutableIntStateOf(context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE).getInt("background_index", 0).coerceIn(0, (homeBackgroundImages.size - 1).coerceAtLeast(0))) }
    var language by remember { mutableStateOf(context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE).getString("language", "fr").orEmpty()) }
    var playbackSpeed by remember { mutableFloatStateOf(context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getFloat("speed", 1f).coerceIn(0.5f, 2f)) }
    var audioLanguage by remember { mutableStateOf(context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getString("audio_language", "").orEmpty()) }
    var subtitleLanguage by remember { mutableStateOf(context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getString("subtitle_language", "").orEmpty()) }
    var subtitlesEnabled by remember { mutableStateOf(context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getBoolean("subtitles_enabled", true)) }
    var favoritesCount by remember { mutableIntStateOf(runCatching { JSONArray(context.getSharedPreferences("zizo_favorites", Context.MODE_PRIVATE).getString("urls", "[]")).length() }.getOrDefault(0)) }
    var showClearFavoritesConfirm by remember { mutableStateOf(false) }
    var showResetSettingsConfirm by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf("") }
    var showBackupPasswordDialog by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var showRestorePasswordDialog by remember { mutableStateOf(false) }
    var restorePassword by remember { mutableStateOf("") }
    var pendingEncryptedRestore by remember { mutableStateOf<String?>(null) }
    var diagnosticsText by remember { mutableStateOf(readZizoDiagnostics(context)) }
    var diagnosticsBusy by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var qrMessage by remember { mutableStateOf("Appuyez pour afficher le QR, puis scannez-le avec votre téléphone pour envoyer un abonnement.") }
    val qrEndpoint = ZIZO_QR_RELAY_URL
    var qrPollJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    DisposableEffect(qrPollJob) { onDispose { qrPollJob?.cancel() } }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            backupMessage = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(BackupCrypto.encrypt(createZizoBackup(context, subscriptions), backupPassword.toCharArray()).toByteArray(Charsets.UTF_8)) }
                    ?: error("Impossible d'écrire le fichier.")
                "Sauvegarde chiffrée créée. Conservez votre mot de passe : il sera nécessaire pour restaurer le fichier."
            }.getOrElse { "Échec de la sauvegarde : ${it.message ?: "erreur"}" }
        }
        backupPassword = ""
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) backupMessage = runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count.toLong()
                    require(total <= 2 * 1024 * 1024) { "Fichier de sauvegarde trop volumineux." }
                    output.write(buffer, 0, count)
                }
                require(total > 0) { "Fichier de sauvegarde vide." }
                output.toString(Charsets.UTF_8.name())
            } ?: error("Fichier illisible.")
            if (raw.startsWith("ZIZOCINEMA_ENCRYPTED_V1:")) {
                pendingEncryptedRestore = raw
                showRestorePasswordDialog = true
                "Sauvegarde chiffrée détectée. Saisissez son mot de passe pour continuer."
            } else {
                subscriptions = restoreZizoBackup(context, raw)
                selectedBackground = context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE).getInt("background_index", 0).coerceIn(0, (homeBackgroundImages.size - 1).coerceAtLeast(0))
                language = context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE).getString("language", "fr").orEmpty()
                playbackSpeed = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getFloat("speed", 1f).coerceIn(0.5f, 2f)
                audioLanguage = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getString("audio_language", "").orEmpty()
                subtitleLanguage = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getString("subtitle_language", "").orEmpty()
                subtitlesEnabled = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getBoolean("subtitles_enabled", true)
                favoritesCount = runCatching { JSONArray(context.getSharedPreferences("zizo_favorites", Context.MODE_PRIVATE).getString("urls", "[]")).length() }.getOrDefault(0)
                "Ancienne sauvegarde non chiffrée restaurée. Créez désormais des sauvegardes protégées par mot de passe."
            }
        }.getOrElse { "Échec de la restauration : ${it.message ?: "fichier invalide"}" }
    }

    if (showBackupPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showBackupPasswordDialog = false; backupPassword = "" },
            title = { Text("Protéger la sauvegarde") },
            text = {
                Column {
                    Text("Créez un mot de passe d'au moins 10 caractères. Il ne sera pas enregistré dans l'application.")
                    OutlinedTextField(
                        value = backupPassword,
                        onValueChange = { backupPassword = it },
                        label = { Text("Mot de passe de sauvegarde") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (backupPassword.length >= 10) {
                        showBackupPasswordDialog = false
                        backupLauncher.launch("ZizoCinema-sauvegarde.zizocinema")
                    } else backupMessage = "Le mot de passe doit contenir au moins 10 caractères."
                }) { Text("CHIFFRER ET ENREGISTRER") }
            },
            dismissButton = {
                TextButton(onClick = { showBackupPasswordDialog = false; backupPassword = "" }) { Text("ANNULER") }
            }
        )
    }
    if (showRestorePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showRestorePasswordDialog = false; restorePassword = ""; pendingEncryptedRestore = null },
            title = { Text("Déverrouiller la sauvegarde") },
            text = {
                OutlinedTextField(
                    value = restorePassword,
                    onValueChange = { restorePassword = it },
                    label = { Text("Mot de passe de sauvegarde") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        val plain = BackupCrypto.decrypt(pendingEncryptedRestore ?: error("Fichier manquant."), restorePassword.toCharArray())
                        subscriptions = restoreZizoBackup(context, plain)
                        selectedBackground = context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE).getInt("background_index", 0).coerceIn(0, (homeBackgroundImages.size - 1).coerceAtLeast(0))
                        language = context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE).getString("language", "fr").orEmpty()
                        playbackSpeed = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getFloat("speed", 1f).coerceIn(0.5f, 2f)
                        audioLanguage = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getString("audio_language", "").orEmpty()
                        subtitleLanguage = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getString("subtitle_language", "").orEmpty()
                        subtitlesEnabled = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).getBoolean("subtitles_enabled", true)
                        favoritesCount = runCatching { JSONArray(context.getSharedPreferences("zizo_favorites", Context.MODE_PRIVATE).getString("urls", "[]")).length() }.getOrDefault(0)
                    }.onSuccess {
                        backupMessage = "Restauration chiffrée terminée."
                        showRestorePasswordDialog = false
                        restorePassword = ""
                        pendingEncryptedRestore = null
                    }.onFailure {
                        backupMessage = "Échec du déverrouillage : ${it.message ?: "mot de passe incorrect"}"
                    }
                }) { Text("DÉCHIFFRER ET RESTAURER") }
            },
            dismissButton = {
                TextButton(onClick = { showRestorePasswordDialog = false; restorePassword = ""; pendingEncryptedRestore = null }) { Text("ANNULER") }
            }
        )
    }

    if (showClearFavoritesConfirm) {
        AlertDialog(onDismissRequest = { showClearFavoritesConfirm = false },
            title = { Text(settingsCopy(language, "EFFACER LES FAVORIS ?")) },
            text = { Text("$favoritesCount " + settingsCopy(language, "Les favoris seront supprimés.")) },
            confirmButton = { TextButton(onClick = {
                context.getSharedPreferences("zizo_favorites", Context.MODE_PRIVATE).edit().clear().apply()
                favoritesCount = 0
                showClearFavoritesConfirm = false
                message = "Favoris effacés."
            }) { Text(settingsCopy(language, "EFFACER"), color = SettingsRed) } },
            dismissButton = { TextButton(onClick = { showClearFavoritesConfirm = false }) { Text(settingsCopy(language, "ANNULER")) } })
    }
    if (showResetSettingsConfirm) {
        AlertDialog(onDismissRequest = { showResetSettingsConfirm = false },
            title = { Text(settingsCopy(language, "RÉINITIALISER LES PARAMÈTRES ?")) },
            text = { Text(settingsCopy(language, "Les préférences de langue, apparence, lecteur et contrôle parental seront réinitialisées. Abonnements, favoris et historique seront conservés.")) },
            confirmButton = { TextButton(onClick = {
                context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE).edit().clear().apply()
                context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE).edit().clear().apply()
                context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).edit().clear().apply()
                context.getSharedPreferences("zizo_parental", Context.MODE_PRIVATE).edit().clear().apply()
                selectedBackground = 0; language = "fr"; playbackSpeed = 1f
                audioLanguage = ""; subtitleLanguage = ""; subtitlesEnabled = true
                parentalEnabled = false; parentalPin = ""; parentalNewPin = ""
                parentalMessage = "Paramètres réinitialisés. Abonnements et favoris conservés."
                showResetSettingsConfirm = false
            }) { Text(settingsCopy(language, "RÉINITIALISER"), color = Color(0xFFFF8A8A)) } },
            dismissButton = { TextButton(onClick = { showResetSettingsConfirm = false }) { Text(settingsCopy(language, "ANNULER")) } })
    }
    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text(settingsCopy(language, "EFFACER L'HISTORIQUE ?")) },
            text = { Text("Les positions de reprise de $playbackHistoryCount film(s) ou épisode(s) seront supprimées. " + settingsCopy(language, "Cette action est irréversible.")) },
            confirmButton = {
                TextButton(onClick = {
                    context.getSharedPreferences("zizo_playback_history", Context.MODE_PRIVATE)
                        .edit().clear().apply()
                    playbackHistoryCount = 0
                    showClearHistoryConfirm = false
                    message = "Historique de lecture effacé."
                }) { Text(settingsCopy(language, "EFFACER"), color = Color(0xFFFF8A8A)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { Text(settingsCopy(language, "ANNULER")) }
            }
        )
    }

    pendingDeleteSubscription?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSubscription = null },
            title = { Text(settingsCopy(language, "CONFIRMER LA SUPPRESSION ?")) },
            text = { Text(settingsCopy(language, "Voulez-vous vraiment supprimer ") + target.name + " ? " + settingsCopy(language, "Cette action est irréversible.")) },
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
                        context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).edit()
                            .putString("active_server", activeServer)
                            .putString("active_subscription_key", activeSubscriptionKey).apply()
                    }
                    if (editingSubscriptionKey == subscriptionKey(target)) {
                        editingSubscriptionKey = null
                        name = ""; server = ""; username = ""; password = ""; mac = ""
                    }
                    pendingDeleteSubscription = null
                    message = "Abonnement supprimé."
                }) { Text(settingsCopy(language, "SUPPRIMER"), color = Color(0xFFFF8A8A)) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteSubscription = null }) { Text(settingsCopy(language, "ANNULER")) } }
        )
    }
    CompositionLocalProvider(LocalLayoutDirection provides if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
    ZizoBackdrop(drawableRes = R.drawable.img_hero_cinema, imageAlpha = 0.64f) {
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZizoBrandEmblem(size = 44.dp, ringWidth = 1.5.dp)
                    ZizoScreenTitle(
                        eyebrow = "Zizo Cinéma · Espace premium",
                        title = settingsCopy(language, "PARAMÈTRES"),
                        subtitle = settingsCopy(language, "Personnalisez votre expérience"),
                        modifier = Modifier.weight(1f)
                    )
                    ZizoBackPill(onClick = onBack)
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ZizoColors.GlassSurface).border(1.dp, ZizoColors.GlassBorder, RoundedCornerShape(14.dp)).padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    settingsTabs.forEach { (key, frenchLabel) ->
                        var tabFocused by remember(key) { mutableStateOf(false) }
                        val tabShape = RoundedCornerShape(10.dp)
                        Column(
                            Modifier.weight(1f).clip(tabShape)
                                .background(if (settingsTab == key || tabFocused) ZizoColors.ChampagneGold.copy(alpha = 0.20f) else Color.Transparent)
                                .border(if (tabFocused) 1.5.dp else 1.dp, if (tabFocused) SettingsGold else Color.Transparent, tabShape)
                                .onFocusChanged { tabFocused = it.isFocused }
                                .focusable()
                                .clickable { settingsTab = key }.padding(horizontal = 5.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(settingsCopy(language, frenchLabel),
                                color = if (settingsTab == key) ZizoColors.ChampagneBright else ZizoColors.MutedSlate,
                                fontFamily = ZizoFonts.Display,
                                fontSize = 10.sp,
                                fontWeight = if (settingsTab == key) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
                                maxLines = 1)
                            Box(Modifier.width(if (settingsTab == key) 22.dp else 0.dp).height(2.dp)
                                .background(SettingsGold, RoundedCornerShape(2.dp)))
                        }
                    }
                }
                if (settingsTab == "ABONNEMENTS") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SettingsSectionHeader(settingsCopy(language, "GESTION DES ABONNEMENTS"), SettingsRoyalBlue, large = true)
        Text(settingsCopy(language, "Ajoutez une source IPTV que vous êtes autorisé à utiliser."), color = SettingsWhite.copy(alpha = .7f), fontSize = 13.sp)
        Column(
            Modifier.fillMaxWidth().background(ZizoColors.GlassSurface, RoundedCornerShape(16.dp)).border(1.dp, ZizoColors.GlassBorder, RoundedCornerShape(16.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("LIRE UN ABONNEMENT (DÉTECTION AUTOMATIQUE)", color = ZizoColors.ChampagneGold, fontSize = 11.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text("Collez n'importe quel lien ou message : M3U, Xtream (get.php, player_api.php, xtream://), Stalker + MAC, JSON ou QR.", color = SettingsWhite.copy(alpha = .7f), fontSize = 11.sp)
            OutlinedTextField(
                value = smartText,
                onValueChange = { smartText = it; smartMessage = "" },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("http://host:8080/get.php?username=...&password=... ou message du fournisseur", fontSize = 11.sp) },
                maxLines = 4,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val clip = clipboardManager.getText()?.text.orEmpty()
                        if (clip.isNotBlank()) smartText = clip
                        applySmartSubscription(clip, true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZizoColors.BurnishedGold, contentColor = ZizoColors.IvoryText)
                ) { Text("COLLER ET REMPLIR", fontSize = 11.sp) }
                Button(
                    onClick = { applySmartSubscription(smartText, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = ZizoColors.ChampagneGold, contentColor = ZizoColors.Obsidian)
                ) { Text("ANALYSER", fontSize = 11.sp) }
            }
            if (smartMessage.isNotBlank()) Text(smartMessage, color = ZizoColors.SapphireGlow, fontSize = 11.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("M3U", "M3U8", "XTREAM", "STALKER").forEach { option ->
                Surface(color = if (type == option) SettingsRoyalBlue else Color(0xFF1B2638),
                    shape = RoundedCornerShape(20.dp), modifier = Modifier.clickable { type = option }) {
                    Text(option, color = if (type == option) ZizoColors.Obsidian else SettingsWhite, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
            }
        }
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(settingsCopy(language, "Nom de l'abonnement")) }, trailingIcon = { Row { TextButton(onClick = { clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(name)) }) { Text("COPIER") }; TextButton(onClick = { clipboardManager.getText()?.text?.let { name = it } }) { Text("COLLER") } } }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = server, onValueChange = { value -> val looksLikePaste = value.length - server.length > 20; server = value; if (looksLikePaste) applySmartSubscription(value, false) }, label = { Text(if (type == "M3U" || type == "M3U8") "URL M3U / M3U8" else if (type == "XTREAM") "URL du serveur" else "URL du portail") }, trailingIcon = { Row { TextButton(onClick = { clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(server)) }) { Text("COPIER") }; TextButton(onClick = { clipboardManager.getText()?.text?.let { clip -> server = clip.trim(); applySmartSubscription(clip, true) } }) { Text("COLLER") } } }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (type == "XTREAM") {
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(settingsCopy(language, "Nom d'utilisateur")) }, trailingIcon = { Row { TextButton(onClick = { clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(username)) }) { Text("COPIER") }; TextButton(onClick = { clipboardManager.getText()?.text?.let { username = it.trim() } }) { Text("COLLER") } } }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(settingsCopy(language, "Mot de passe")) }, visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { Row { TextButton(onClick = { clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(password)) }) { Text("COPIER") }; TextButton(onClick = { clipboardManager.getText()?.text?.let { password = it.trim() } }) { Text("COLLER") }; TextButton(onClick = { passwordVisible = !passwordVisible }) { Text(if (passwordVisible) "MASQUER" else "AFFICHER") } } }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        if (type == "STALKER") {
            OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text(settingsCopy(language, "Adresse MAC de l'appareil")) }, trailingIcon = { Row { TextButton(onClick = { clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(mac)) }) { Text("COPIER") }; TextButton(onClick = { clipboardManager.getText()?.text?.let { mac = it.trim() } }) { Text("COLLER") } } }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        if (type == "M3U" || type == "M3U8") {
            Button(
                enabled = !isImporting && server.isNotBlank(),
                onClick = {
                    isImporting = true
                    message = ""
                    scope.launch {
                        try {
                            val fixed = normalizeSubscriptionInput(type, server, username, password, mac)
                            server = fixed.server
                            val result = withContext(Dispatchers.IO) { M3uImporter.downloadAndParse(fixed.server, forceRefresh = true) }
                            importSummary = result
                            val entryName = name.trim().ifBlank { "Playlist M3U" }
                            val m3uKey = listOf(type, fixed.server.trimEnd('/').lowercase(), "", "").joinToString("|")
                            val existing = subscriptions.filterNot { subscriptionKey(it) == m3uKey || subscriptionKey(it) == editingSubscriptionKey }
                            subscriptions = existing + SavedSubscription(entryName, type, fixed.server, "", "", "")
                            saveSubscriptions(context, subscriptions)
                            activeServer = fixed.server
                            activeSubscriptionKey = subscriptionKey(subscriptions.last())
                            context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).edit()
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
                colors = ButtonDefaults.buttonColors(containerColor = SettingsRoyalBlue, contentColor = SettingsWhite)
            ) { Text(if (isImporting) "ANALYSE EN COURS…" else "TÉLÉCHARGER ET ANALYSER M3U") }
        }
        Button(
            enabled = !isTestingConnection && server.isNotBlank() && (type != "XTREAM" || (username.isNotBlank() && password.isNotBlank()) || server.contains("username=", ignoreCase = true)) && (type != "STALKER" || mac.isNotBlank()),
            onClick = {
                isTestingConnection = true
                connectionMessage = ""
                val fixed = normalizeSubscriptionInput(type, server, username, password, mac)
                server = fixed.server
                if (type == "XTREAM") { username = fixed.username; password = fixed.password }
                if (type == "STALKER") mac = fixed.mac
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            when (type) {
                                "XTREAM" -> {
                                    XtreamImporter.testConnection(XtreamAccount(fixed.server, fixed.username, fixed.password))
                                    "Connexion Xtream réussie. Identifiants acceptés."
                                }
                                "STALKER" -> {
                                    StalkerImporter.testConnection(StalkerAccount(fixed.server, fixed.mac))
                                    "Connexion Stalker réussie. Portail accessible."
                                }
                                else -> {
                                    val parsed = M3uImporter.downloadAndParse(fixed.server)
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
            colors = ButtonDefaults.buttonColors(containerColor = SettingsRoyalBlue, contentColor = Color(0xFFFFFFFF))
        ) { Text(if (isTestingConnection) "TEST EN COURS…" else "TESTER LA CONNEXION") }
        if (connectionMessage.isNotBlank()) {
            Text(connectionMessage, color = if (connectionMessage.startsWith("Échec")) Color(0xFFFF8A8A) else SettingsBlue, fontSize = 11.sp)
        }
        Button(onClick = {
            val fixed = normalizeSubscriptionInput(type, server, username, password, mac)
            val validation = validateSubscriptionFields(type, name, fixed.server, fixed.username, fixed.password, fixed.mac)
            if (validation != null) {
                message = validation
            } else {
                val newItem = SavedSubscription(name.trim(), type, fixed.server, fixed.username, fixed.password, fixed.mac)
                subscriptions = subscriptions.filterNot { subscriptionKey(it) == editingSubscriptionKey || subscriptionKey(it) == subscriptionKey(newItem) } + newItem
                saveSubscriptions(context, subscriptions)
                activeServer = fixed.server
                activeSubscriptionKey = subscriptionKey(newItem)
                context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).edit()
                    .putString("active_server", activeServer).putString("active_subscription_key", activeSubscriptionKey).apply()
                name = ""; server = ""; username = ""; password = ""; passwordVisible = false; mac = ""
                editingSubscriptionKey = null
                message = "Abonnement enregistré sur cet appareil."
            }
        }, colors = ButtonDefaults.buttonColors(containerColor = SettingsBlue, contentColor = Color(0xFF252B3A))) {
            Text(if (editingSubscriptionKey == null) "ENREGISTRER" else "ENREGISTRER LES MODIFICATIONS")
        }
        if (editingSubscriptionKey != null) {
            TextButton(onClick = {
                name = ""; server = ""; username = ""; password = ""; mac = ""
                type = "M3U"
                editingSubscriptionKey = null
                message = "Modification annulée."
            }) { Text(settingsCopy(language, "ANNULER LA MODIFICATION"), color = Color(0xFFFF8A8A)) }
        }
        if (message.isNotBlank()) Text(message, color = if (message.startsWith("Échec")) Color(0xFFFF8A8A) else SettingsBlue, fontSize = 12.sp)
        importSummary?.let { result ->
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ZizoColors.GlassSurface.copy(alpha = 0.94f))
                    .border(1.dp, ZizoColors.ChampagneGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(settingsCopy(language, "PLAYLIST ANALYSÉE"), color = ZizoColors.ChampagneGold, fontFamily = ZizoFonts.Display, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.0.sp)
                Text("${result.channels.size} flux au total", color = SettingsWhite, fontFamily = ZizoFonts.Display, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 15.sp)
                Text("Live : ${result.liveCount}  •  Films : ${result.movieCount}  •  Séries : ${result.seriesCount}", color = ZizoColors.EmeraldLive, fontSize = 11.sp)
                Text(settingsCopy(language, "Les catégories sont estimées à partir des noms et groupes M3U."), color = SettingsWhite.copy(alpha = .6f), fontSize = 10.sp)
            }
        }
                    }
                }
                if (settingsTab == "APPARENCE") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionHeader(settingsCopy(language, "APPARENCE DE L'ACCUEIL"), SettingsRoyalBlue)
        Text(settingsCopy(language, "Choisissez l'ambiance de départ. Le fond continue de changer automatiquement chaque minute."), color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            items(homeBackgroundImages.indices.toList()) { index ->
                val isSelectedWallpaper = selectedBackground == index
                Column(
                    Modifier.width(124.dp).clickable {
                        selectedBackground = index
                        context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE)
                            .edit().putInt("background_index", index).apply()
                    },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AsyncImage(
                        model = homeBackgroundImages[index],
                        contentDescription = "Fond cinéma ${index + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(70.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                if (isSelectedWallpaper) 2.dp else 1.dp,
                                if (isSelectedWallpaper) SettingsBlue else ZizoColors.GlassSubtleBorder,
                                RoundedCornerShape(14.dp)
                            )
                    )
                    Text(
                        "AMBIANCE ${index + 1}",
                        color = if (isSelectedWallpaper) ZizoColors.IvoryText else ZizoColors.MutedSlate,
                        fontFamily = ZizoFonts.Display,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        fontSize = 9.sp
                    )
                    if (isSelectedWallpaper) Text(settingsCopy(language, "SÉLECTIONNÉ"), color = SettingsBlue, fontSize = 8.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
            }
        }
        HorizontalDivider(color = ZizoColors.GlassSubtleBorder)
        SettingsSectionHeader(settingsCopy(language, "LANGUE ET AFFICHAGE"), SettingsGold)
        Text(settingsCopy(language, "Langue préférée"), color = SettingsWhite.copy(alpha = .7f), fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("fr" to "Français", "ar" to "العربية", "en" to "English").forEach { (code, label) ->
                FilterChip(selected = language == code, onClick = {
                    language = code
                    context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE).edit().putString("language", code).apply()
                }, label = { Text(label) })
            }
        }
        Text(settingsCopy(language, "La langue sélectionnée est appliquée à l'interface. Certaines chaînes et données externes peuvent conserver leur langue d'origine."), color = SettingsWhite.copy(alpha = .5f), fontSize = 10.sp)
                    }
                }
                if (settingsTab == "LECTEUR") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionHeader(settingsCopy(language, "PARAMÈTRES DU LECTEUR"), SettingsRoyalBlue)
        Text("Vitesse : ${"%.2f".format(java.util.Locale.US, playbackSpeed)}×", color = SettingsWhite.copy(alpha = .75f), fontSize = 12.sp)
        Slider(value = playbackSpeed, onValueChange = { playbackSpeed = it }, valueRange = 0.5f..2f, steps = 5,
            onValueChangeFinished = { context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).edit().putFloat("speed", playbackSpeed).apply() })
        Text(settingsCopy(language, "Langue audio préférée"), color = SettingsWhite.copy(alpha = .7f), fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("" to "Auto", "fr" to "FR", "ar" to "AR", "en" to "EN").forEach { (code, label) ->
                FilterChip(selected = audioLanguage == code, onClick = {
                    audioLanguage = code
                    context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).edit().putString("audio_language", code).apply()
                }, label = { Text(label) })
            }
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(settingsCopy(language, "Activer les sous-titres"), color = SettingsWhite, fontSize = 12.sp)
            Switch(checked = subtitlesEnabled, onCheckedChange = {
                subtitlesEnabled = it
                context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).edit().putBoolean("subtitles_enabled", it).apply()
            })
        }
        Text(settingsCopy(language, "Langue des sous-titres"), color = SettingsWhite.copy(alpha = .7f), fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("" to "Auto", "fr" to "FR", "ar" to "AR", "en" to "EN").forEach { (code, label) ->
                FilterChip(selected = subtitleLanguage == code, onClick = {
                    subtitleLanguage = code
                    context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).edit().putString("subtitle_language", code).apply()
                }, label = { Text(label) })
            }
        }
                    }
                }
                if (settingsTab == "SECURITE") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionHeader(settingsCopy(language, "TRANSFERT D'ABONNEMENT PAR QR"), SettingsRoyalBlue)
        Text(settingsCopy(language, "Ce QR est réservé à Zizo Cinéma : l’abonnement sera enregistré dans cette application uniquement."), color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        Button(
            onClick = {
                scope.launch {
                    try {
                        qrPollJob?.cancel()
                        qrBitmap = null
                        qrMessage = "Création d'une session sécurisée…"
                        val endpoint = qrEndpoint.trim().trimEnd('/')
                        val session = withContext(Dispatchers.IO) {
                            val connection = (java.net.URL("$endpoint/api/sessions").openConnection() as java.net.HttpURLConnection).apply {
                                requestMethod = "POST"
                                connectTimeout = 10000
                                readTimeout = 10000
                                doOutput = true
                                setRequestProperty("Content-Type", "application/json")
                                setRequestProperty("Accept", "application/json")
                                setRequestProperty("Cache-Control", "no-store")
                            }
                            try {
                                connection.setFixedLengthStreamingMode(2)
                                connection.outputStream.use { it.write("{}".toByteArray(Charsets.UTF_8)) }
                                val code = connection.responseCode
                                val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                                check(code == 201) { "Relais indisponible (HTTP $code). ${body.take(160)}" }
                                JSONObject(body).also {
                                    require(it.getString("phoneToken").matches(Regex("[a-f0-9]{64}")))
                                    require(it.getString("tvSecret").matches(Regex("[a-f0-9]{64}")))
                                    require(it.getString("url").startsWith("https://"))
                                }
                            } finally { connection.disconnect() }
                        }
                        val phoneToken = session.getString("phoneToken")
                        val tvSecret = session.getString("tvSecret")
                        val url = session.getString("url")
                        val matrix = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 640, 640)
                        qrBitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).also { bitmap ->
                            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                                bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                            }
                        }
                        qrMessage = "QR Internet prêt. Scannez-le avec le téléphone ; le lien expire après 10 minutes et n'accepte qu'un seul abonnement.\nSi le scan échoue, ouvrez ce lien sur le téléphone :\n$url"
                        qrPollJob = scope.launch {
                            try {
                                repeat(300) {
                                    delay(2000)
                                    val result = withContext(Dispatchers.IO) {
                                        val connection = (java.net.URL("$endpoint/api/take").openConnection() as java.net.HttpURLConnection).apply {
                                            requestMethod = "POST"
                                            connectTimeout = 8000
                                            readTimeout = 8000
                                            doOutput = true
                                            setRequestProperty("Content-Type", "application/json")
                                            setRequestProperty("Accept", "application/json")
                                            setRequestProperty("Cache-Control", "no-store")
                                        }
                                        try {
                                            connection.outputStream.use {
                                                it.write(JSONObject().put("phoneToken", phoneToken).put("tvSecret", tvSecret).toString().toByteArray(Charsets.UTF_8))
                                            }
                                            val code = connection.responseCode
                                            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                                                ?.bufferedReader()?.use { it.readText() }.orEmpty()
                                            code to body
                                        } finally { connection.disconnect() }
                                    }
                                    when (result.first) {
                                        202 -> Unit
                                        200 -> {
                                            val incoming = JSONObject(result.second).getJSONObject("subscription")
                                            val rawIncoming = incoming.optString("server") + incoming.optString("username").let { if (it.isNotBlank()) "\nUsername: $it" else "" } + incoming.optString("password").let { if (it.isNotBlank()) "\nPassword: $it" else "" } + incoming.optString("mac").let { if (it.isNotBlank()) "\nMAC: $it" else "" }
                                            val parsedIncoming = UniversalSubscriptionParser.parse(rawIncoming) ?: UniversalSubscriptionParser.parse(incoming.optString("server"))
                                            val item = if (parsedIncoming != null && parsedIncoming.type != "unknown") SavedSubscription(
                                                incoming.optString("name").ifBlank { parsedIncoming.name.ifBlank { "Abonnement QR" } },
                                                when (parsedIncoming.type) {
                                                    "xtream" -> "XTREAM"
                                                    "stalker" -> "STALKER"
                                                    "m3u8" -> "M3U8"
                                                    else -> "M3U"
                                                },
                                                if (parsedIncoming.type == "m3u" || parsedIncoming.type == "m3u8") parsedIncoming.playlistUrl.ifBlank { parsedIncoming.server } else parsedIncoming.server,
                                                parsedIncoming.username,
                                                parsedIncoming.password,
                                                parsedIncoming.mac
                                            ) else SavedSubscription(
                                                incoming.getString("name"), incoming.getString("type"),
                                                incoming.getString("server"), incoming.optString("username"),
                                                incoming.optString("password"), incoming.optString("mac")
                                            )
                                            require(validateSubscriptionFields(item.type, item.name, item.server, item.username, item.password, item.mac) == null) {
                                                "Abonnement reçu mais validation locale refusée."
                                            }
                                            subscriptions = subscriptions.filterNot { subscriptionKey(it) == subscriptionKey(item) } + item
                                            saveSubscriptions(context, subscriptions)
                                            activeServer = item.server
                                            activeSubscriptionKey = subscriptionKey(item)
                                            context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).edit()
                                                .putString("active_server", activeServer)
                                                .putString("active_subscription_key", activeSubscriptionKey).apply()
                                            qrBitmap = null
                                            qrMessage = "Abonnement reçu et enregistré : ${item.name}. Le QR a été consommé."
                                            return@launch
                                        }
                                        410 -> error("La session QR a expiré. Générez un nouveau code.")
                                        else -> error("Erreur du relais (HTTP ${result.first}). ${result.second.take(160)}")
                                    }
                                }
                                qrMessage = "Délai dépassé : générez un nouveau QR."
                            } catch (error: Exception) {
                                qrMessage = "Réception interrompue : ${error.message ?: "erreur réseau"}"
                            }
                        }
                    } catch (error: Exception) {
                        qrBitmap = null
                        qrMessage = "Impossible de créer le QR Internet : ${error.message ?: "erreur réseau"}"
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsRoyalBlue, contentColor = SettingsWhite)
        ) { Text(settingsCopy(language, "AFFICHER LE QR DE RÉCEPTION")) }
        qrBitmap?.let { bitmap ->
            Image(bitmap = bitmap.asImageBitmap(), contentDescription = "QR de transfert Zizo Cinéma",
                modifier = Modifier.size(240.dp).align(Alignment.CenterHorizontally))
        }
        if (qrMessage.isNotBlank()) Text(qrMessage, color = SettingsBlue, fontSize = 10.sp)

        SettingsSectionHeader(settingsCopy(language, "CONTRÔLE PARENTAL"), SettingsAmethyst)
        Text(settingsCopy(language, "Bloquez les chaînes identifiées comme contenu adulte."), color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        OutlinedTextField(
            value = parentalPin,
            onValueChange = { parentalPin = it.filter(Char::isDigit).take(8) },
            label = { Text(settingsCopy(language, "PIN actuel / vérification")) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = parentalNewPin,
            onValueChange = { parentalNewPin = it.filter(Char::isDigit).take(8) },
            label = { Text(settingsCopy(language, "Nouveau PIN (4 à 8 chiffres)")) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                val prefs = context.getSharedPreferences("zizo_parental", Context.MODE_PRIVATE)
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
            }) { Text(settingsCopy(language, "ENREGISTRER LE PIN")) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Switch(checked = parentalEnabled, onCheckedChange = { enabled ->
                    val prefs = context.getSharedPreferences("zizo_parental", Context.MODE_PRIVATE)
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
                Text(settingsCopy(language, "Bloquer adulte"), color = SettingsWhite, fontSize = 11.sp)
            }
        }
        if (parentalMessage.isNotBlank()) Text(parentalMessage, color = SettingsBlue, fontSize = 11.sp)
                    }
                }
                if (settingsTab == "DONNEES") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionHeader(settingsCopy(language, "FAVORIS ET HISTORIQUE"), SettingsRoyalBlue)
        Text("$favoritesCount favori(s) enregistré(s).", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        OutlinedButton(onClick = { showClearFavoritesConfirm = true }, enabled = favoritesCount > 0, modifier = Modifier.fillMaxWidth()) { Text(settingsCopy(language, "EFFACER LES FAVORIS")) }
        SettingsSectionHeader(settingsCopy(language, "HISTORIQUE DE LECTURE"), SettingsPink)
        Text("$playbackHistoryCount position(s) de reprise enregistrée(s).", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        OutlinedButton(
            onClick = { showClearHistoryConfirm = true },
            enabled = playbackHistoryCount > 0,
            modifier = Modifier.fillMaxWidth()
        ) { Text(settingsCopy(language, "EFFACER L'HISTORIQUE DE LECTURE")) }
                    }
                }
                if (settingsTab == "ABONNEMENTS") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionHeader("MES ABONNEMENTS (${subscriptions.size})", SettingsRoyalBlue)
        if (subscriptionStorageWarning.isNotBlank()) {
            Text(settingsCopy(language, subscriptionStorageWarning), color = ZizoColors.CrimsonError, fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ZizoColors.CrimsonError.copy(alpha = 0.14f))
                    .border(1.dp, ZizoColors.CrimsonError.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(10.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (subscriptions.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ZizoColors.GlassSurface)
                        .border(1.dp, ZizoColors.GlassSubtleBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(settingsCopy(language, "AUCUN ABONNEMENT ENREGISTRÉ"), color = SettingsWhite, fontFamily = ZizoFonts.Display, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 13.sp)
                    Text("Ajoutez une source M3U, Xtream ou Stalker avec le formulaire ci-dessus. Elle apparaîtra ici après son enregistrement.", color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
                }
            }
            subscriptions.forEach { item ->
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ZizoColors.GlassSurface)
                        .border(1.dp, ZizoColors.GlassSubtleBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, color = SettingsWhite, fontSize = 14.sp)
                        Text(item.type + " • " + item.server, color = SettingsWhite.copy(alpha = .65f), fontSize = 10.sp, maxLines = 1)
                        Text("Expiration inconnue • Vérification fournisseur requise", color = SettingsOrange, fontSize = 9.sp, maxLines = 1)
                    }
                    Column {
                        Text(settingsCopy(language, "MODIFIER"), color = SettingsRoyalBlue, fontSize = 10.sp,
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
                        val isSelectedSubscription = activeSubscriptionKey == subscriptionKey(item) ||
                            (activeSubscriptionKey.isBlank() && activeServer == item.server)
                        Text(if (isSelectedSubscription) "ACTIF" else "UTILISER",
                            color = if (isSelectedSubscription) SettingsBlue else SettingsWhite,
                            fontSize = 10.sp, modifier = Modifier.clickable {
                                if (!isSelectedSubscription) {
                                    activeServer = item.server
                                    activeSubscriptionKey = subscriptionKey(item)
                                } else {
                                    activeServer = ""
                                    activeSubscriptionKey = ""
                                }
                                context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE)
                                    .edit().putString("active_server", activeServer).putString("active_subscription_key", activeSubscriptionKey).apply()
                            }.padding(6.dp))
                        Text(settingsCopy(language, "SUPPRIMER"), color = Color(0xFFFF8A8A), fontSize = 10.sp,
                            modifier = Modifier.clickable { pendingDeleteSubscription = item }.padding(6.dp))
                    }
                }
            }
        }
                    }
                }
                if (settingsTab == "DONNEES") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSectionHeader(settingsCopy(language, "SAUVEGARDE ET RESTAURATION"), SettingsRoyalBlue)
        Text("Les sauvegardes sont chiffrées avec AES-GCM. Choisissez un mot de passe d’au moins 10 caractères et conservez-le séparément : il est indispensable pour restaurer le fichier. Les anciennes sauvegardes JSON non chiffrées restent lisibles.", color = SettingsWhite.copy(alpha = .75f), fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { backupPassword = ""; showBackupPasswordDialog = true }, modifier = Modifier.weight(1f)) { Text(settingsCopy(language, "SAUVEGARDER")) }
            OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/json")) }, modifier = Modifier.weight(1f)) { Text(settingsCopy(language, "RESTAURER")) }
        }
        if (backupMessage.isNotBlank()) Text(backupMessage, color = if (backupMessage.startsWith("Échec")) Color(0xFFFF8A8A) else SettingsBlue, fontSize = 11.sp)
        HorizontalDivider(color = Color(0xFF42516A))
        SettingsSectionHeader(settingsCopy(language, "ÉTAT DE L'APPAREIL"), SettingsRoyalBlue)
        Text(diagnosticsText, color = SettingsWhite.copy(alpha = .72f), fontSize = 11.sp, lineHeight = 17.sp)
        OutlinedButton(
            enabled = !diagnosticsBusy,
            onClick = {
                diagnosticsBusy = true
                diagnosticsText = "Diagnostic complet en cours…"
                scope.launch {
                    diagnosticsText = runZizoDiagnostics(context, subscriptions, activeSubscriptionKey)
                    diagnosticsBusy = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (diagnosticsBusy) "DIAGNOSTIC EN COURS…" else settingsCopy(language, "ACTUALISER LE DIAGNOSTIC"))
        }
        SettingsSectionHeader(settingsCopy(language, "INFORMATIONS DE L'APPLICATION"), SettingsAmethyst)
        Text("Zizo Cinéma • Version ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})", color = SettingsWhite, fontSize = 12.sp)
        Text("Android API ${Build.VERSION.SDK_INT} • ${context.packageName}", color = SettingsWhite.copy(alpha = .6f), fontSize = 10.sp)
        HorizontalDivider(color = Color(0xFF42516A))
        SettingsSectionHeader(settingsCopy(language, "RÉINITIALISATION DES PARAMÈTRES"), SettingsRed)
        Text(settingsCopy(language, "Réinitialise les préférences sans supprimer abonnements, favoris ou historique."), color = SettingsWhite.copy(alpha = .65f), fontSize = 11.sp)
        OutlinedButton(onClick = { showResetSettingsConfirm = true }, modifier = Modifier.fillMaxWidth()) { Text(settingsCopy(language, "RÉINITIALISER LES PARAMÈTRES")) }
                    }
                }
                TextButton(onClick = onBack) { Text(settingsCopy(language, "RETOUR À L'ACCUEIL"), color = SettingsGold, fontFamily = ZizoFonts.Display, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
            }
        }
    }
}


private fun readZizoDiagnostics(context: Context): String {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val network = manager?.activeNetwork
    val capabilities = if (network != null) manager.getNetworkCapabilities(network) else null
    val connection = when {
        capabilities == null -> "Hors ligne"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi connecté"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet connecté"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Réseau mobile connecté"
        else -> "Réseau connecté"
    }
    val appBytes = runCatching {
        (context.filesDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) +
            (context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
    }.getOrDefault(0L)
    val appMb = appBytes / (1024L * 1024L)
    val subscriptionCount = loadSubscriptions(context).size
    val favoriteCount = runCatching {
        JSONArray(context.getSharedPreferences("zizo_favorites", Context.MODE_PRIVATE).getString("urls", "[]")).length()
    }.getOrDefault(0)
    val historyCount = context.getSharedPreferences("zizo_playback_history", Context.MODE_PRIVATE)
        .all.keys.count { it.startsWith("position_") }
    val activeKey = context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE)
        .getString("active_subscription_key", "").orEmpty()
    val activeState = if (activeKey.isBlank()) "Aucun abonnement sélectionné" else "Abonnement sélectionné : oui (état fournisseur à vérifier)"
    val expiryState = if (subscriptionCount == 0) "Expiration : aucun abonnement" else "Expiration : inconnue tant que le fournisseur ne communique pas sa date"
    return "Connexion : $connection\\nAbonnements enregistrés : $subscriptionCount\\n$activeState\\n$expiryState\\nFavoris : $favoriteCount\\nReprises de lecture : $historyCount\\nDonnées locales de l’application : $appMb Mo"
}

private suspend fun runZizoDiagnostics(
    context: Context,
    subscriptions: List<SavedSubscription>,
    activeSubscriptionKey: String
): String = withContext(Dispatchers.IO) {
    val base = readZizoDiagnostics(context)
    if (subscriptions.isEmpty()) return@withContext "$base\nDiagnostic fournisseur : aucun abonnement à tester."
    val report = StringBuilder(base)
    report.append("\n\nTESTS FOURNISSEURS")
    subscriptions.take(12).forEachIndexed { index, item ->
        val selected = activeSubscriptionKey == subscriptionKey(item)
        val result = runCatching {
            kotlinx.coroutines.withTimeout(45_000L) {
                when (item.type.uppercase()) {
                    "XTREAM" -> XtreamImporter.testConnection(XtreamAccount(item.server, item.username, item.password))
                    "STALKER" -> StalkerImporter.testConnection(StalkerAccount(item.server, item.mac))
                    "M3U", "M3U8" -> M3uImporter.downloadAndParse(item.server)
                    else -> error("Type d'abonnement non reconnu")
                }
            }
        }
        val status = if (result.isSuccess) "ACCESSIBLE" else "ERREUR : ${result.exceptionOrNull()?.message?.take(140) ?: "test impossible"}"
        report.append("\n${index + 1}. ${item.name} (${item.type}) — ${if (selected) "SÉLECTIONNÉ / " else ""}$status")
    }
    if (subscriptions.size > 12) report.append("\nAutres abonnements non testés dans cette session : ${subscriptions.size - 12}.")
    report.append("\nExpiration : inconnue si le fournisseur ne fournit pas de date vérifiable.")
    report.append("\nQR Internet : relais Cloudflare configuré ; le transfert réel téléphone-TV reste à tester.")
    report.toString()
}

private fun createZizoBackup(context: Context, subscriptions: List<SavedSubscription>): String {
    val root = JSONObject().put("format", "ZIZOCINEMA_BACKUP").put("version", 1)
    val array = JSONArray()
    subscriptions.forEach { item -> array.put(JSONObject().put("name", item.name).put("type", item.type)
        .put("server", item.server).put("username", item.username).put("password", item.password).put("mac", item.mac)) }
    root.put("subscriptions", array)
    val appearance = context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE)
    val ui = context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE)
    val player = context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE)
    val parental = context.getSharedPreferences("zizo_parental", Context.MODE_PRIVATE)
    root.put("settings", JSONObject().put("background_index", appearance.getInt("background_index", 0))
        .put("language", ui.getString("language", "fr")).put("speed", player.getFloat("speed", 1f).toDouble())
        .put("audio_language", player.getString("audio_language", "")).put("subtitle_language", player.getString("subtitle_language", ""))
        .put("subtitles_enabled", player.getBoolean("subtitles_enabled", true)).put("adult_block", parental.getBoolean("adult_block", false)))
    root.put("favorites", JSONArray(context.getSharedPreferences("zizo_favorites", Context.MODE_PRIVATE).getString("urls", "[]") ?: "[]"))
    val history = JSONObject()
    context.getSharedPreferences("zizo_playback_history", Context.MODE_PRIVATE).all.filterKeys { it.startsWith("position_") }
        .forEach { (key, value) -> history.put(key, value as? Number ?: 0) }
    root.put("history", history)
    return root.toString(2)
}

private fun restoreZizoBackup(context: Context, raw: String): List<SavedSubscription> {
    val root = JSONObject(raw)
    require(root.optString("format") == "ZIZOCINEMA_BACKUP" && root.optInt("version") == 1) { "Format de sauvegarde Zizo Cinéma non reconnu." }

    // Validate the complete document before changing any local data.
    val array = root.optJSONArray("subscriptions")
        ?: throw IllegalArgumentException("Liste des abonnements absente ou invalide.")
    require(array.length() <= 500) { "Trop d'abonnements dans le fichier." }
    val restored = (0 until array.length()).map { i ->
        val item = array.optJSONObject(i)
            ?: throw IllegalArgumentException("Abonnement invalide dans le fichier.")
        val requiredFields = listOf("name", "type", "server", "username", "password", "mac")
        require(requiredFields.all { item.has(it) && !item.isNull(it) && item.opt(it) is String }) {
            "Champs d'abonnement invalides."
        }
        SavedSubscription(item.getString("name"), item.getString("type"), item.getString("server"),
            item.getString("username"), item.getString("password"), item.getString("mac"))
    }
    require(restored.all { validateSubscriptionFields(it.type, it.name, it.server, it.username, it.password, it.mac) == null }) {
        "Le fichier contient un abonnement invalide."
    }

    val settings = if (root.has("settings")) root.optJSONObject("settings")
        ?: throw IllegalArgumentException("Paramètres de sauvegarde invalides.") else JSONObject()
    if (settings.has("background_index")) require(settings.opt("background_index") is Number) { "Fond invalide." }
    if (settings.has("language")) require(settings.opt("language") in listOf("fr", "ar", "en")) { "Langue invalide." }
    if (settings.has("speed")) {
        val speed = (settings.opt("speed") as? Number)?.toDouble()
            ?: throw IllegalArgumentException("Vitesse de lecture invalide.")
        require(speed.isFinite() && speed in 0.5..2.0) { "Vitesse de lecture invalide." }
    }
    listOf("audio_language", "subtitle_language").forEach { key ->
        if (settings.has(key)) require(settings.opt(key) is String) { "Préférence audio invalide." }
    }
    listOf("subtitles_enabled", "adult_block").forEach { key ->
        if (settings.has(key)) require(settings.opt(key) is Boolean) { "Option de sécurité invalide." }
    }

    val favoriteArray = if (root.has("favorites")) root.optJSONArray("favorites")
        ?: throw IllegalArgumentException("Liste des favoris invalide.") else JSONArray()
    require(favoriteArray.length() <= 10_000) { "Trop de favoris dans le fichier." }
    for (i in 0 until favoriteArray.length()) {
        val favorite = favoriteArray.opt(i)
        require(favorite is String && favorite.isNotBlank() && favorite.length <= 8192) {
            "Favori invalide dans le fichier."
        }
    }

    val history = if (root.has("history")) root.optJSONObject("history")
        ?: throw IllegalArgumentException("Historique invalide.") else JSONObject()
    require(history.length() <= 5_000) { "Historique trop volumineux." }
    history.keys().forEach { key ->
        val value = history.opt(key)
        require(key.matches(Regex("position_[0-9]+")) && value is Number &&
            value.toDouble().isFinite() && value.toDouble() >= 0.0) {
            "Entrée d'historique invalide."
        }
    }

    saveSubscriptions(context, restored)
    val active = restored.lastOrNull()
    val subscriptionPrefs = context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE)
    subscriptionPrefs.edit()
        .putString("active_server", active?.server.orEmpty())
        .putString("active_subscription_key", active?.let { subscriptionKey(it) }.orEmpty())
        .apply()
    context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE).edit().putInt("background_index", settings.optInt("background_index", 0).coerceIn(0, 59)).apply()
    context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE).edit().putString("language", settings.optString("language", "fr").takeIf { it in listOf("fr", "ar", "en") } ?: "fr").apply()
    context.getSharedPreferences("zizo_player", Context.MODE_PRIVATE).edit()
        .putFloat("speed", settings.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 2f))
        .putString("audio_language", settings.optString("audio_language", ""))
        .putString("subtitle_language", settings.optString("subtitle_language", ""))
        .putBoolean("subtitles_enabled", settings.optBoolean("subtitles_enabled", true)).apply()
    context.getSharedPreferences("zizo_parental", Context.MODE_PRIVATE).edit().putBoolean("adult_block", settings.optBoolean("adult_block", false)).apply()
    context.getSharedPreferences("zizo_favorites", Context.MODE_PRIVATE).edit().putString("urls", favoriteArray.toString()).apply()
    val editor = context.getSharedPreferences("zizo_playback_history", Context.MODE_PRIVATE).edit().clear()
    history.keys().forEach { key -> editor.putLong(key, history.optLong(key, 0L)) }
    editor.apply()
    return restored
}

private fun loadSubscriptions(context: Context): List<SavedSubscription> {
    val prefs = context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE)
    val encrypted = prefs.getString("items_secure", null)
    val raw = if (encrypted != null) {
        runCatching { SubscriptionVault.decrypt(context, encrypted) }.getOrElse {
            prefs.edit().putString("storage_load_error", "Impossible de lire les abonnements enregistrés. Les données existantes sont conservées ; ne désinstallez pas l’application et n’effacez pas ses données. Vérifiez la sauvegarde ou restaurez-la.").apply()
            return emptyList()
        }
    } else {
        prefs.getString("items", "[]") ?: "[]"
    }
    return try {
        val array = JSONArray(raw)
        val storedItems = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            SavedSubscription(item.optString("name"), item.optString("type"), item.optString("server"),
                item.optString("username"), item.optString("password"), item.optString("mac"))
        }
        // One-time migration: encrypt credentials already stored by older app versions.
        if (encrypted == null) saveSubscriptions(context, storedItems)

        // Install SilverVPN as a preconfigured Stalker source exactly once. Existing
        // subscriptions and the user's current active selection are preserved.
        val seeded = !prefs.getBoolean(SILVERVPN_SEED_PREF_KEY, false)
        val items = if (seeded) ensureSilverVpnSubscription(storedItems) else storedItems
        if (seeded) {
            if (items != storedItems) saveSubscriptions(context, items)
            val activeKey = prefs.getString("active_subscription_key", "").orEmpty()
            val activeServer = prefs.getString("active_server", "").orEmpty()
            if (shouldActivateSilverVpn(activeKey, activeServer)) {
                // A seed must never crash Settings if a future preset is invalid or unavailable.
                // Keep every existing subscription and leave activation unchanged when absent.
                val silverVpn = items.firstOrNull(::isSilverVpnSubscription)
                if (silverVpn != null) {
                    prefs.edit()
                        .putString("active_server", silverVpn.server)
                        .putString("active_subscription_key", subscriptionKey(silverVpn))
                        .apply()
                }
            }
            prefs.edit().putBoolean(SILVERVPN_SEED_PREF_KEY, true).apply()
        }
        prefs.edit().remove("storage_load_error").apply()
        items
    } catch (_: Exception) {
        prefs.edit().putString("storage_load_error", "Impossible de lire les abonnements enregistrés. Les données existantes sont conservées ; ne désinstallez pas l’application et n’effacez pas ses données. Vérifiez la sauvegarde ou restaurez-la.").apply()
        emptyList()
    }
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
    context.getSharedPreferences("zizo_subscriptions", Context.MODE_PRIVATE).edit()
        .putString("items_secure", encrypted)
        .remove("items")
        .remove("storage_load_error")
        .apply()
}


private fun subscriptionKey(item: SavedSubscription): String = listOf(
    item.type.uppercase(), item.server.trim().trimEnd('/').lowercase(),
    item.username.trim(), item.mac.trim().uppercase()
).joinToString("|")
