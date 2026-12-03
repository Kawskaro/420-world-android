package app.world420.domain

import app.world420.data.model.Event420
import app.world420.data.model.World420Location
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Motor mundial 4:20. Sin offsets fijos: todo sale de la base tz real (java.time),
 * así que soporta husos de :30/:45 y cambios de horario de verano automáticamente.
 */
object CalculateNext420UseCase {

    val TIME_420: LocalTime = LocalTime.of(16, 20)
    private val DAY: Duration = Duration.ofHours(24)

    /** Próximo instante estrictamente posterior a [after] en que [zone] marca 16:20. */
    fun next420(zone: ZoneId, after: Instant): Instant {
        val local = after.atZone(zone)
        var candidate = ZonedDateTime.of(local.toLocalDate(), TIME_420, zone)
        while (!candidate.toInstant().isAfter(after)) {
            candidate = ZonedDateTime.of(candidate.toLocalDate().plusDays(1), TIME_420, zone)
        }
        return candidate.toInstant()
    }

    /** Último instante <= [atOrBefore] en que [zone] marcó 16:20. */
    fun previous420(zone: ZoneId, atOrBefore: Instant): Instant {
        val local = atOrBefore.atZone(zone)
        var candidate = ZonedDateTime.of(local.toLocalDate(), TIME_420, zone)
        while (candidate.toInstant().isAfter(atOrBefore)) {
            candidate = ZonedDateTime.of(candidate.toLocalDate().minusDays(1), TIME_420, zone)
        }
        return candidate.toInstant()
    }

    /** Eventos en (from, from + window], agrupados por instante y ordenados. */
    fun upcoming(
        locations: List<World420Location>,
        from: Instant,
        window: Duration = DAY,
    ): List<Event420> {
        val end = from.plus(window)
        val pairs = buildList {
            for (loc in locations) {
                var t = next420(loc.zoneId, from)
                while (!t.isAfter(end)) {
                    add(t to loc)
                    t = next420(loc.zoneId, t)
                }
            }
        }
        return group(pairs, locations)
    }

    /** Eventos en (now - window, now], del más reciente al más antiguo. */
    fun recent(
        locations: List<World420Location>,
        now: Instant,
        window: Duration = DAY,
    ): List<Event420> {
        val start = now.minus(window)
        val pairs = locations.mapNotNull { loc ->
            val t = previous420(loc.zoneId, now)
            if (t.isAfter(start)) t to loc else null
        }
        return group(pairs, locations).reversed()
    }

    /** Primer evento estrictamente posterior a [after], o null si no hay ciudades. */
    fun nextEvent(locations: List<World420Location>, after: Instant): Event420? {
        if (locations.isEmpty()) return null
        val first = locations.minOf { next420(it.zoneId, after) }
        return Event420(first, sortGroup(locations.filter { next420(it.zoneId, after) == first }, locations))
    }

    private fun group(
        pairs: List<Pair<Instant, World420Location>>,
        order: List<World420Location>,
    ): List<Event420> =
        pairs.groupBy({ it.first }, { it.second })
            .toSortedMap()
            .map { (instant, locs) -> Event420(instant, sortGroup(locs, order)) }

    /** Ciudad representativa: primero las clave, luego el orden del catálogo. */
    private fun sortGroup(
        locs: List<World420Location>,
        order: List<World420Location>,
    ): List<World420Location> {
        val idx = order.withIndex().associate { it.value.id to it.index }
        return locs.distinctBy { it.id }
            .sortedWith(compareBy({ !it.isKey }, { idx[it.id] ?: Int.MAX_VALUE }))
    }
}
