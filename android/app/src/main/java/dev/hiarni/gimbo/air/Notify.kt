package dev.hiarni.gimbo.air

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/** Fortschritt im Hintergrund als Benachrichtigung mit Balken; verschwindet nach dem Abgleich von selbst. */
object Notify {
    private const val CHANNEL = "progress"
    private const val ID = 1

    @Volatile
    private var last = 0L

    fun progress(ctx: Context, s: Status) {
        val p = s.current ?: return
        val now = System.currentTimeMillis()
        if (now - last < 700) return // nicht bei jedem Datenblock
        last = now
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, t("Fortschritt", "Progress"), NotificationManager.IMPORTANCE_LOW))
        val pct = if (p.total > 0) (p.done * 100 / p.total).toInt() else 0
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(
            ID,
            Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_air)
                .setContentTitle(progressTitle(s))
                .setContentText("${p.name} · $pct %")
                .setProgress(100, pct, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(open)
                .build(),
        )
    }

    fun cancel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).cancel(ID)
    }
}

/** „Überträgt 3 von 12“ oder bei einer einzelnen Datei die Richtung. */
fun progressTitle(s: Status): String = when {
    s.total > 1 -> t("Überträgt ${minOf(s.done + 1, s.total)} von ${s.total}", "Transferring ${minOf(s.done + 1, s.total)} of ${s.total}")
    s.current?.dir == Dir.Up -> t("Zum PC", "To PC")
    else -> t("Vom PC", "From PC")
}
