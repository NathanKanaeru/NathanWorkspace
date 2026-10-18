package com.nathan.workspace.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Intent keluar dari aplikasi: buka tautan, salin teks, dan pasang APK.
 *
 * Pemasangan APK lewat FileProvider harus memakai path yang sama dengan tempat unduhan
 * disimpan (`getExternalFilesDir(DIRECTORY_DOWNLOADS)`) — lihat `res/xml/file_paths.xml`.
 */
object AppIntents {

    fun openUrl(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrDefault(false)
    }

    fun copyText(context: Context, label: String, text: String) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }

    /** Membuka pemasang paket Android untuk file APK hasil unduhan. */
    fun installApk(context: Context, file: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /** Bagikan file hasil unduhan (mis. kirim APK ke perangkat lain). */
    fun shareFile(context: Context, file: File, mimeType: String): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (mimeType.isBlank()) "*/*" else mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan ${file.name}"))
            true
        }.getOrDefault(false)
    }
}
