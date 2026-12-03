package app.world420.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Reprograma tras reinicio, actualización de la app, cambio de hora/zona
 * horaria o cuando el usuario concede el permiso de alarmas exactas.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                NotificationFactory.createChannels(context)
                NotificationScheduler.reschedule(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}
