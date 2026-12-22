package app.advancedocrremote

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

/** Hält Übertragung und Fortschritt am Leben, während die App im Hintergrund ist. Endet von selbst. */
class RemoteService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repo get() = (application as App).repo
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    @OptIn(FlowPreview::class)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val r = repo
        try {
            ServiceCompat.startForeground(
                this, Notifications.PROGRESS_ID,
                Notifications.progress(this, r.uploads.value, r.state.value, r.link.value == Link.ONLINE),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
            )
        } catch (e: Exception) {
            Protocol.error("Background service", e)       // z. B. Tageskontingent von Android ausgeschöpft
            stopSelf()
            return START_NOT_STICKY
        }
        if (started) return START_NOT_STICKY
        started = true
        r.attach()
        scope.launch {
            combine(r.uploads, r.state, r.link) { u, s, l -> Triple(u, s, l == Link.ONLINE) }.sample(700).collect { (u, s, on) ->
                runCatching {
                    getSystemService(android.app.NotificationManager::class.java)
                        .notify(Notifications.PROGRESS_ID, Notifications.progress(this@RemoteService, u, s, on))
                }
            }
        }
        scope.launch { r.finished.collect { if (!MainActivity.visible) Notifications.finished(this@RemoteService, it) } }
        scope.launch {
            r.busy.collectLatest { busy ->
                if (!busy) { delay(3000); stopSelf() }     // kurze Lücken zwischen Senden und Start überbrücken
            }
        }
        scope.launch {
            r.link.collectLatest { if (it != Link.ONLINE) { delay(15 * 60_000L); stopSelf() } }
        }
        return START_NOT_STICKY
    }

    /** Android begrenzt solche Dienste auf sechs Stunden am Tag. */
    override fun onTimeout(startId: Int, fgsType: Int) = stopSelf()

    override fun onDestroy() {
        if (started) repo.detach()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun start(c: Context) {
            runCatching { ContextCompat.startForegroundService(c, Intent(c, RemoteService::class.java)) }
                .onFailure { Protocol.error("Background service", it) }
        }
    }
}
