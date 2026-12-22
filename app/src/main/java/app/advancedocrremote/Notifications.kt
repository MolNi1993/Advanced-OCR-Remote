package app.advancedocrremote

import android.Manifest
import android.app.Notification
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
import app.advancedocrremote.net.PcState
import app.advancedocrremote.ui.formatDuration
import app.advancedocrremote.ui.stageText

object Notifications {
    const val PROGRESS_ID = 1
    private const val DONE_ID = 2
    private const val CH_PROGRESS = "fortschritt"
    private const val CH_DONE = "fertig"

    fun createChannels(context: Context) {
        val c = Language.wrap(context)
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CH_PROGRESS, c.getString(R.string.ch_progress), NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(CH_DONE, c.getString(R.string.ch_done), NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun open(c: Context, tab: String) = PendingIntent.getActivity(
        c, tab.hashCode(),
        Intent(c, MainActivity::class.java).putExtra(MainActivity.TAB, tab).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun progress(context: Context, uploads: List<Upload>, s: PcState?, online: Boolean): Notification {
        val c = Language.wrap(context)
        val b = NotificationCompat.Builder(c, CH_PROGRESS)
            .setSmallIcon(R.drawable.ic_status)
            .setColor(0xFF2563EB.toInt())
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setContentIntent(open(c, MainActivity.TAB_JOB))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        val up = uploads.firstOrNull { it.status == UploadStatus.SENDING }
        when {
            up != null -> b.setContentTitle(c.getString(R.string.n_sending)).setContentText(up.name)
                .setProgress(100, if (up.size > 0) (up.sent * 100 / up.size).toInt() else 0, false)
            s?.running == true -> {
                val p = s.progress
                b.setContentTitle(if (s.paused) c.getString(R.string.paused) else c.getString(R.string.n_running, (p.fraction * 100).toInt()))
                val rest = p.remaining?.let { c.getString(R.string.remaining, formatDuration(it)) }
                b.setContentText(if (!online) c.getString(R.string.link_offline) else listOfNotNull(stageText(c, p.stage), rest).joinToString(" · "))
                b.setProgress(100, (p.fraction * 100).toInt(), p.stage == "init")
            }
            else -> b.setContentTitle(c.getString(R.string.n_waiting)).setProgress(0, 0, true)
        }
        return b.build()
    }

    fun finished(context: Context, f: Finished) {
        val c = Language.wrap(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val title = when {
            f.kind == "cancelled" -> c.getString(R.string.done_cancelled)
            f.kind == "failed" -> c.getString(R.string.done_failed)
            f.ok < f.n -> c.getString(R.string.done_errors)
            else -> c.getString(R.string.done_ok)
        }
        val text = when {
            f.kind == "failed" -> f.message
            f.single != null -> f.single.name
            else -> c.resources.getQuantityString(R.plurals.done_count, f.n, f.ok, f.n)
        }
        val n = NotificationCompat.Builder(c, CH_DONE)
            .setSmallIcon(R.drawable.ic_status).setColor(0xFF2563EB.toInt())
            .setContentTitle(title).setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(open(c, MainActivity.TAB_JOB))
            .build()
        runCatching { NotificationManagerCompat.from(c).notify(DONE_ID, n) }
    }

    fun clearFinished(c: Context) = NotificationManagerCompat.from(c).cancel(DONE_ID)
}
