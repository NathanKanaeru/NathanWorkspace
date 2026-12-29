package com.nathan.workspace.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nathan.workspace.MainActivity
import com.nathan.workspace.R

/**
 * Notifikasi sistem saat run yang dipantau selesai.
 *
 * Dipanggil dari [com.nathan.workspace.viewmodel.WorkflowViewModel.detectCompletions]
 * tepat saat event selesai diterbitkan — sekali per run, karena run yang sudah selesai
 * langsung keluar dari daftar aktif. Mengetuk notifikasi membuka aplikasi.
 */
object RunNotifier {
    private const val CHANNEL_ID = "run_selesai"
    private const val NOTIFICATION_ID_BASE = 40_000

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Run selesai",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Beri tahu saat workflow yang dipantau selesai berjalan"
            }
        )
    }

    fun notifyRunFinished(context: Context, runNumber: Int, success: Boolean, conclusion: String?) {
        ensureChannel(context)
        val appContext = context.applicationContext
        val openApp = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hasil = if (success) "Sukses" else "Gagal (${conclusion ?: "tidak diketahui"})"
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_github_mark)
            .setContentTitle("Run #$runNumber selesai")
            .setContentText("Workflow: $hasil")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(appContext)
                .notify(NOTIFICATION_ID_BASE + runNumber, notification)
        }
    }
}
