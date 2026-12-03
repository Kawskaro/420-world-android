package app.world420.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.world420.data.local.PreferencesDataStore
import app.world420.data.repository.LocationRepository
import app.world420.domain.CalculateNext420UseCase
import app.world420.domain.NotificationFilter
import java.time.Duration
import java.time.Instant

/**
 * Agenda UNA sola alarma: la del próximo evento notificable. Al dispararse se
 * publica y se agenda la siguiente. Como siempre es el mismo PendingIntent,
 * reprogramar nunca deja alarmas duplicadas.
 */
object NotificationScheduler {

    private const val REQUEST_CODE = 420
    private val LOOKAHEAD: Duration = Duration.ofSeconds(60)
    /** Si la alarma llega tarde (Doze, fabricante), igual avisamos eventos de hasta 15 min atrás. */
    private val MAX_LATE: Duration = Duration.ofMinutes(15)

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQUEST_CODE,
            Intent(context, NotificationReceiver::class.java).setAction(NotificationReceiver.ACTION_FIRE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Recalcula y agenda la próxima alarma; actualiza la notificación persistente. */
    suspend fun reschedule(context: Context) {
        val prefs = PreferencesDataStore(context)
        val settings = prefs.current()
        val repo = LocationRepository.get(context)
        val notifiable = NotificationFilter.notifiable(repo.locations, settings)
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(context)

        val now = Instant.now()
        val lastHandled = prefs.lastHandledEpochSec()?.let { Instant.ofEpochSecond(it) }
        val after = if (lastHandled != null && lastHandled.isAfter(now)) lastHandled else now
        val next = CalculateNext420UseCase.nextEvent(notifiable, after)

        if (next == null) {
            am.cancel(pi)
            NotificationFactory.hidePersistent(context)
            return
        }

        val at = next.instant.toEpochMilli()
        if (canScheduleExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }

        if (settings.persistent) NotificationFactory.showPersistent(context, next, settings)
        else NotificationFactory.hidePersistent(context)
    }

    /** Se llama cuando suena la alarma: publica lo pendiente (sin duplicar) y agenda lo siguiente. */
    suspend fun onAlarm(context: Context) {
        val prefs = PreferencesDataStore(context)
        val settings = prefs.current()
        val repo = LocationRepository.get(context)
        val notifiable = NotificationFilter.notifiable(repo.locations, settings)

        val now = Instant.now()
        val upper = now.plus(LOOKAHEAD)
        val floor = now.minus(MAX_LATE)
        val last = prefs.lastHandledEpochSec()?.let { Instant.ofEpochSecond(it) }
        val lower = if (last != null && last.isAfter(floor)) last else floor

        if (upper.isAfter(lower)) {
            val due = CalculateNext420UseCase.upcoming(notifiable, lower, Duration.between(lower, upper))
            if (!NotificationFilter.inQuietHours(settings, now)) {
                due.forEach { NotificationFactory.post420(context, it, settings) }
            }
            prefs.setLastHandledEpochSec(upper.epochSecond)
        }
        reschedule(context)
    }
}
