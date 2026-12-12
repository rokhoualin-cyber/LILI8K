package com.lili8k.app
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

private const val UPDATE_PREFS = "lili8k_update_download"
private const val UPDATE_ID = "download_id"
private const val UPDATE_FILE = "file_name"

internal fun downloadLiliUpdate(context: Context, url: String, version: String) {
    if (!url.startsWith("https://")) {
        Toast.makeText(context, "Lien de mise à jour non sécurisé.", Toast.LENGTH_LONG).show()
        return
    }
    val fileName = "LILI8K-update-$version.apk"
    val request = DownloadManager.Request(Uri.parse(url))
        .setTitle("Mise à jour LILI8K $version")
        .setDescription("Téléchargement de la mise à jour…")
        .setMimeType("application/vnd.android.package-archive")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
        .setAllowedOverMetered(true).setAllowedOverRoaming(false)
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val id = manager.enqueue(request)
    context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE).edit()
        .putLong(UPDATE_ID, id).putString(UPDATE_FILE, fileName).apply()
    Toast.makeText(context, "Téléchargement de LILI8K $version lancé.", Toast.LENGTH_LONG).show()
}

class LiliUpdateDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        val prefs = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
        if (id == -1L || id != prefs.getLong(UPDATE_ID, -2L)) return
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (!cursor.moveToFirst() || cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) != DownloadManager.STATUS_SUCCESSFUL) {
                Toast.makeText(context, "Échec du téléchargement. Réessayez.", Toast.LENGTH_LONG).show()
                return
            }
        }
        val name = prefs.getString(UPDATE_FILE, null) ?: return
        val apk = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), name)
        if (!apk.isFile || apk.length() == 0L) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settings)
            Toast.makeText(context, "Autorisez l'installation pour LILI8K, puis ouvrez le fichier téléchargé.", Toast.LENGTH_LONG).show()
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(install)
    }
}
