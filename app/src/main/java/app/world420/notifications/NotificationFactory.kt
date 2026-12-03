package app.world420.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.world420.MainActivity
import app.world420.R
import app.world420.data.local.Settings
import app.world420.data.model.Event420
import app.world420.data.repository.LocationRepository
import app.world420.domain.PhrasePicker

object NotificationFactory {

    const val CHANNEL_ALERTS = "alerts_420"
    const val CHANNEL_SILENT = "alerts_420_silent"
    const val CHANNEL_NEXT = "next_420"

    private const val ID_PERSISTENT = 4200
    const val EXTRA_CITY_ID = "city_id"
    private const val GROUP = "world420.alerts"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_ALERTS, "420 Alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Aviso cada vez que una ciudad llega a las 4:20."
                    enableVibration(true)
                },
                NotificationChannel(CHANNEL_SILENT, "420 Alerts (silencioso)", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Las mismas alertas, sin sonido ni vibración."
                    setSound(null, null)
                    enableVibration(false)
                },
                NotificationChannel(CHANNEL_NEXT, "Próxima 4:20", NotificationManager.IMPORTANCE_MIN).apply {
                    description = "Notificación fija con la cuenta regresiva a la próxima 4:20."
                    setShowBadge(false)
                },
            )
        )
    }

    private fun openIntent(context: Context, cityId: String?, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (cityId != null) putExtra(EXTRA_CITY_ID, cityId)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Publica la alerta de un evento. El id es estable por instante: re-publicar reemplaza, no duplica. */
    fun post420(context: Context, event: Event420, settings: Settings) {
        val nmc = NotificationManagerCompat.from(context)
        if (!nmc.areNotificationsEnabled()) return
        val pools = LocationRepository.get(context).pools
        val p = event.primary
        val title = "Son las 4:20 en ${p.city} ${p.flag}"
        val phrase = PhrasePicker.pick(p, settings.style, event.instant, pools)
        val others = event.locations.drop(1)
        val big = if (others.isEmpty()) phrase
        else phrase + "\nTambién: " + others.joinToString(", ") { "${it.city} ${it.flag}" }

        val id = (event.instant.epochSecond / 60).toInt()
        val n = NotificationCompat.Builder(context, if (settings.silent) CHANNEL_SILENT else CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_leaf)
            .setColor(0xFF39E87A.toInt())
            .setContentTitle(title)
            .setContentText(phrase)
            .setStyle(NotificationCompat.BigTextStyle().bigText(big))
            .setWhen(event.instant.toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setGroup(GROUP)
            .setTimeoutAfter(2 * 60 * 60 * 1000L)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openIntent(context, p.id, id))
            .apply { if (settings.silent) setSilent(true) }
            .build()
        try {
            nmc.notify(id, n)
        } catch (_: SecurityException) {
            // Permiso revocado entre el chequeo y el notify.
        }
    }

    /** Notificación fija con cuenta regresiva nativa (cronómetro): no requiere servicio en primer plano. */
    fun showPersistent(context: Context, next: Event420, settings: Settings) {
        val nmc = NotificationManagerCompat.from(context)
        if (!nmc.areNotificationsEnabled()) return
        val pools = LocationRepository.get(context).pools
        val p = next.primary
        val n = NotificationCompat.Builder(context, CHANNEL_NEXT)
            .setSmallIcon(R.drawable.ic_stat_leaf)
            .setColor(0xFF39E87A.toInt())
            .setContentTitle("Próxima 4:20: ${p.city} ${p.flag}")
            .setContentText(PhrasePicker.pick(p, settings.style, next.instant, pools))
            .setWhen(next.instant.toEpochMilli())
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent(context, null, ID_PERSISTENT))
            .build()
        try {
            nmc.notify(ID_PERSISTENT, n)
        } catch (_: SecurityException) {
        }
    }

    fun hidePersistent(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_PERSISTENT)
    }
}
