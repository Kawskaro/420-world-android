package app.world420.data.model

import java.time.Instant
import java.time.ZoneId

/** Ciudad representativa asociada a una zona horaria real. */
data class World420Location(
    val id: String,
    val city: String,
    val country: String,
    val flag: String,
    val zoneId: ZoneId,
    val lat: Double,
    val lon: Double,
    /** Ciudad "clave" para el modo Ciudades clave. */
    val isKey: Boolean,
    val memePhrases: List<String>,
    val relaxedPhrases: List<String>,
)

/** Pools genéricos de frases por estilo (para variar y como respaldo). */
data class PhrasePools(
    val meme: List<String>,
    val relaxed: List<String>,
    val minimal: List<String>,
)

/** Un momento 4:20: el instante exacto en que [locations] llegan a las 16:20 local. */
data class Event420(
    val instant: Instant,
    /** Ciudades que comparten exactamente este instante; la primera es la representativa. */
    val locations: List<World420Location>,
) {
    val primary: World420Location get() = locations.first()
}

enum class PhraseStyle { MEME, RELAXED, MINIMAL }

enum class FrequencyMode { ALL, KEY_CITIES, FAVORITES }
