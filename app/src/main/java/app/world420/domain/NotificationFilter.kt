package app.world420.domain

import app.world420.data.local.Settings
import app.world420.data.model.FrequencyMode
import app.world420.data.model.World420Location
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Reglas de qué ciudades notifican según la configuración. */
object NotificationFilter {

    fun notifiable(all: List<World420Location>, s: Settings): List<World420Location> {
        if (!s.notificationsEnabled) return emptyList()
        return when (s.mode) {
            FrequencyMode.ALL -> all
            // Los favoritos nunca se omiten.
            FrequencyMode.KEY_CITIES -> all.filter { it.isKey || it.id in s.favorites }
            FrequencyMode.FAVORITES -> all.filter { it.id in s.favorites }
        }
    }

    /** ¿El instante cae dentro del horario de descanso (hora del teléfono)? */
    fun inQuietHours(s: Settings, instant: Instant, deviceZone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (!s.quietHoursEnabled) return false
        val t = instant.atZone(deviceZone).toLocalTime()
        val start = LocalTime.of(s.quietStartHour, 0)
        val end = LocalTime.of(s.quietEndHour, 0)
        return if (start <= end) t >= start && t < end else t >= start || t < end
    }
}
