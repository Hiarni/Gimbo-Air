package dev.hiarni.gimbo.air

import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build

/**
 * Abgleich ohne offene App und ohne Google-Dienste: beim Betreten eines WLANs (Netzwerk-Rückruf per PendingIntent, auch ohne
 * laufende App) und etwa alle 15 Minuten bei WLAN (JobScheduler, übersteht Neustarts).
 */
object Background {
    private const val PERIODIC = 1
    private const val NOW = 2
    private const val ACTION_NET = "dev.hiarni.gimbo.air.WLAN"

    fun setup(ctx: Context) {
        val js = ctx.getSystemService(JobScheduler::class.java)
        if (js.getPendingJob(PERIODIC) == null) {
            js.schedule(
                JobInfo.Builder(PERIODIC, ComponentName(ctx, SyncJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED) // shortcut: WLAN, das Android als „getaktet“ führt, gleicht nur bei offener App ab
                    .setPeriodic(15 * 60_000L)
                    .setPersisted(true)
                    .build(),
            )
        }
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, 0, Intent(ctx, NetReceiver::class.java).setAction(ACTION_NET),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0), // das System hängt das Netz an
        )
        runCatching { cm.unregisterNetworkCallback(pi) }
        cm.registerNetworkCallback(NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), pi)
    }

    /** Einmal abgleichen, sobald WLAN da ist (sofort, wenn es schon da ist). */
    fun now(ctx: Context) {
        ctx.getSystemService(JobScheduler::class.java).schedule(
            JobInfo.Builder(NOW, ComponentName(ctx, SyncJob::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).build(),
        )
    }

    class NetReceiver : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            if (Air.pc(ctx) != null) {
                Air.kick() // „Immer verbunden“ wartet ohne WLAN, bis dieses Signal kommt
                now(ctx)
                AlwaysService.update(ctx) // falls das System den Dienst beendet hat; aus dem Hintergrund klappt das nicht immer
            }
        }
    }

    /** Nach Neustart oder Update: Rückruf neu anmelden (der Job selbst übersteht Neustarts). */
    class BootReceiver : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            if (!isStart(intent.action)) return // exportiert: andere Apps könnten ihn sonst beliebig oft auslösen
            if (Air.pc(ctx) != null) {
                setup(ctx)
                now(ctx)
                AlwaysService.update(ctx) // nach Neustart oder Update von selbst wieder „immer verbunden“
            }
        }
    }

    class SyncJob : JobService() {
        override fun onStartJob(params: JobParameters): Boolean {
            Thread {
                Air.sync(applicationContext)
                jobFinished(params, false)
            }.start()
            return true
        }

        override fun onStopJob(params: JobParameters) = true // abgebrochen (WLAN weg): später erneut
    }
}

/** Kachel in den Schnelleinstellungen: Tippen gleicht ab, darunter steht der Zustand. */
class AirTile : android.service.quicksettings.TileService() {
    override fun onStartListening() = show()

    // Kein eigener Thread: nach dem Schließen der Schnelleinstellungen würde Android ihn einfrieren. „Immer verbunden“ weckt der Kick, sonst ein Job.
    override fun onClick() {
        show(t("Gleicht ab …", "Syncing …"))
        Air.kick()
        Background.now(applicationContext)
    }

    private fun show(text: String? = null) {
        val tile = qsTile ?: return
        val paired = Air.pc(this) != null
        val ready = paired && Air.hasStorage(this)
        val s = Air.status.value
        tile.state = if (!ready) android.service.quicksettings.Tile.STATE_UNAVAILABLE else android.service.quicksettings.Tile.STATE_ACTIVE
        if (android.os.Build.VERSION.SDK_INT >= 29) tile.subtitle = text ?: when {
            !paired -> t("Nicht gekoppelt", "Not paired")
            !ready -> t("Erst in der App einrichten", "Set up in the app first")
            s.phase == Phase.Syncing -> t("Gleicht ab …", "Syncing …")
            s.phase == Phase.Synced && s.noSpace > 0 -> t("Speicher voll", "Storage full")
            s.phase == Phase.Synced && s.failed > 0 -> t("${s.failed} nicht übertragen", "${s.failed} not transferred")
            s.phase == Phase.Synced -> t("Alles aktuell", "Up to date")
            s.phase == Phase.Offline -> t("Nicht erreichbar", "Not reachable")
            s.phase == Phase.Paused -> t("Am PC angehalten", "Paused on the PC")
            s.phase == Phase.NoPcFolder -> t("Ordner am PC fehlt", "PC folder missing")
            else -> t("Tippen zum Abgleichen", "Tap to sync")
        }
        tile.updateTile()
    }
}

/** Nur echte Start-Signale des Systems (Neustart, App-Update) lösen den Start-Empfänger aus. */
fun isStart(action: String?) = action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED
