package app.world420.domain

import app.world420.data.model.PhraseStyle
import app.world420.data.repository.LocationRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.Instant

class PhrasePickerTest {

    private val repo = LocationRepository.fromJson(File("src/main/assets/cities.json").readText(Charsets.UTF_8))

    @Test fun everyCityHasJokes() {
        repo.locations.forEach {
            assertTrue("${it.id} meme", it.memePhrases.size >= 3)
            assertTrue("${it.id} relaxed", it.relaxedPhrases.isNotEmpty())
        }
    }

    @Test fun sameDaySamePhrase_andRotatesAcrossDays() {
        val loc = repo.byId("santiago")!!
        val t = Instant.parse("2026-12-03T19:20:00Z")
        val a = PhrasePicker.pick(loc, PhraseStyle.MEME, t, repo.pools)
        assertEquals(a, PhrasePicker.pick(loc, PhraseStyle.MEME, t.plusSeconds(30), repo.pools))
        val week = (0L until 7).map { PhrasePicker.pick(loc, PhraseStyle.MEME, t.plus(Duration.ofDays(it)), repo.pools) }
        assertTrue("debería variar en una semana: $week", week.distinct().size >= 3)
    }
}
