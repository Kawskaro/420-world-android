package app.world420.domain

import app.world420.data.repository.LocationRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class CalculateNext420UseCaseTest {

    private val repo = LocationRepository.fromJson(File("src/main/assets/cities.json").readText(Charsets.UTF_8))

    @Test fun nextIsAlwaysLocal1620() {
        val now = Instant.parse("2026-12-03T14:00:00Z")
        for (loc in repo.locations) {
            val t = CalculateNext420UseCase.next420(loc.zoneId, now)
            assertEquals(loc.id, LocalTime.of(16, 20), t.atZone(loc.zoneId).toLocalTime())
            assertTrue(t.isAfter(now))
            assertTrue(Duration.between(now, t) <= Duration.ofHours(24))
        }
    }

    @Test fun quarterHourOffsets() {
        // Katmandú es UTC+5:45 → 16:20 local = 10:35 UTC
        val t = CalculateNext420UseCase.next420(ZoneId.of("Asia/Kathmandu"), Instant.parse("2026-12-03T00:00:00Z"))
        assertEquals(Instant.parse("2026-12-03T10:35:00Z"), t)
        // Chatham UTC+13:45 en verano austral → 16:20 local = 02:35 UTC
        val c = CalculateNext420UseCase.next420(ZoneId.of("Pacific/Chatham"), Instant.parse("2026-12-03T00:00:00Z"))
        assertEquals(Instant.parse("2026-12-03T02:35:00Z"), c)
    }

    @Test fun dstIsRespected() {
        // Nueva York: EST (UTC-5) en diciembre, EDT (UTC-4) en julio
        val ny = ZoneId.of("America/New_York")
        assertEquals(Instant.parse("2026-12-03T21:20:00Z"), CalculateNext420UseCase.next420(ny, Instant.parse("2026-12-03T12:00:00Z")))
        assertEquals(Instant.parse("2026-07-03T20:20:00Z"), CalculateNext420UseCase.next420(ny, Instant.parse("2026-07-03T12:00:00Z")))
    }

    @Test fun exactlyAt420MovesToNextDay() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val at = Instant.parse("2026-12-03T07:20:00Z")
        assertEquals(at.plus(Duration.ofDays(1)), CalculateNext420UseCase.next420(tokyo, at))
        assertEquals(at, CalculateNext420UseCase.previous420(tokyo, at))
    }

    @Test fun upcomingIsSortedGroupedAndCoversEveryCity() {
        val now = Instant.parse("2026-12-03T14:00:00Z")
        val events = CalculateNext420UseCase.upcoming(repo.locations, now)
        assertEquals(events.sortedBy { it.instant }, events)
        assertEquals(events.size, events.map { it.instant }.distinct().size)
        assertEquals(repo.locations.size, events.sumOf { it.locations.size })
        // Representativa: si hay una ciudad clave en el grupo, va primero
        events.forEach { e -> if (e.locations.any { it.isKey }) assertTrue(e.primary.isKey) }
    }

    @Test fun recentIsWithin24hNewestFirst() {
        val now = Instant.parse("2026-12-03T14:00:00Z")
        val events = CalculateNext420UseCase.recent(repo.locations, now)
        assertEquals(events.sortedByDescending { it.instant }, events)
        events.forEach { assertTrue(!it.instant.isAfter(now) && it.instant.isAfter(now.minus(Duration.ofHours(24)))) }
    }

    @Test fun allCatalogZonesLoaded() {
        assertTrue("ciudades cargadas: ${repo.locations.size}", repo.locations.size >= 60)
    }
}
