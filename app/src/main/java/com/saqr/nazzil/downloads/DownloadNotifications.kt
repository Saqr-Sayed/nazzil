package com.saqr.nazzil.downloads

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.saqr.nazzil.MainActivity
import com.saqr.nazzil.R
import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskStatus
import java.util.Locale

object DownloadNotifications {
    const val CHANNEL_ID = "nazzil_downloads"
    const val PROGRESS_NOTIFICATION_ID = 1001
    private const val TAG = "nazzil_task"

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_downloads),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_downloads_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun canNotify(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

    private fun openDownloadsIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_downloads", true)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun formatSpeed(bytesPerSec: Long): String {
        val mib = bytesPerSec / (1024.0 * 1024.0)
        return if (mib >= 1.0) String.format(Locale.US, "%.1f MiB/s", mib)
        else String.format(Locale.US, "%.0f KiB/s", bytesPerSec / 1024.0)
    }

    fun buildProgress(context: Context, tasks: List<DownloadTask>): NotificationCompat.Builder {
        val active = tasks.filter { it.status.isActive }
        val queued = tasks.count { it.status == TaskStatus.QUEUED }
        val primary = active.firstOrNull()
        val avg = if (active.isEmpty()) 0 else {
            (active.sumOf { it.progress.coerceIn(0f, 100f).toDouble() } / active.size).toInt().coerceIn(0, 100)
        }
        val title = when {
            primary != null -> primary.title.ifBlank { primary.url }.take(60)
            queued > 0 -> context.getString(R.string.notification_preparing)
            else -> context.getString(R.string.notification_progress_title)
        }
        val parts = mutableListOf<String>()
        if (primary != null) {
            parts += String.format(Locale.US, "%d%%", avg)
            primary.speedBytesPerSec?.takeIf { it > 0 }?.let { parts += formatSpeed(it) }
            if (primary.itemCount != null && primary.itemCount!! > 1 && primary.itemIndex != null) {
                parts += String.format(Locale.US, "%d/%d", primary.itemIndex, primary.itemCount)
            }
        }
        if (queued > 0) parts += String.format(Locale.US, "+%d", queued)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_nazzil)
            .setColor(ContextCompat.getColor(context, R.color.terracotta))
            .setContentTitle(title)
            .setContentText(parts.joinToString(" · "))
            .setContentIntent(openDownloadsIntent(context, 0))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(100, avg, primary == null)
    }

    fun updateProgress(context: Context, tasks: List<DownloadTask>) {
        if (!canNotify(context)) return
        runCatching {
            NotificationManagerCompat.from(context).notify(PROGRESS_NOTIFICATION_ID, buildProgress(context, tasks).build())
        }
    }

    fun notifyFinished(context: Context, taskId: String, title: String, success: Boolean) {
        if (!canNotify(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_nazzil)
            .setColor(ContextCompat.getColor(context, R.color.terracotta))
            .setContentTitle(context.getString(if (success) R.string.notification_done_title else R.string.notification_failed_title))
            .setContentText(title.ifBlank { context.getString(R.string.app_name) }.take(80))
            .setContentIntent(openDownloadsIntent(context, taskId.hashCode()))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val id = 2000 + ((taskId.hashCode() and 0x7fffffff) % 100_000)
        runCatching { NotificationManagerCompat.from(context).notify(TAG, id, notification) }
    }
}
