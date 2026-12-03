package app.world420.domain

import app.world420.data.model.PhrasePools
import app.world420.data.model.PhraseStyle
import app.world420.data.model.World420Location
import java.time.Instant

/**
 * Elige una frase de forma determinista por (ciudad, día): la notificación,
 * el Feed y la vista previa muestran siempre la misma frase para el mismo evento,
 * y cambia de un día a otro.
 */
object PhrasePicker {

    fun pick(
        location: World420Location,
        style: PhraseStyle,
        instant: Instant,
        pools: PhrasePools,
    ): String {
        val day = instant.atZone(location.zoneId).toLocalDate().toEpochDay()
        val seed = (location.id.hashCode() * 31L + day).let { if (it < 0) -it else it }
        val cityPool = when (style) {
            PhraseStyle.MEME -> location.memePhrases
            PhraseStyle.RELAXED -> location.relaxedPhrases
            PhraseStyle.MINIMAL -> emptyList()
        }
        val genericPool = when (style) {
            PhraseStyle.MEME -> pools.meme
            PhraseStyle.RELAXED -> pools.relaxed
            PhraseStyle.MINIMAL -> pools.minimal
        }
        // 4 de cada 5 días usa una frase local (rotando día a día); el resto, una genérica.
        val useGeneric = cityPool.isEmpty() || Math.floorMod(seed * 7 + 3, 5L) == 0L
        val pool = if (useGeneric) genericPool else cityPool
        if (pool.isEmpty()) return "Son las 4:20."
        return pool[Math.floorMod(seed, pool.size.toLong()).toInt()]
    }
}
