package app.world420.data.repository

import android.content.Context
import app.world420.data.model.PhrasePools
import app.world420.data.model.World420Location
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZoneId

/**
 * Ciudades y frases viven en assets/cities.json para poder sumar países,
 * variantes y tonos sin tocar la UI.
 */
class LocationRepository private constructor(
    val locations: List<World420Location>,
    val pools: PhrasePools,
) {
    private val byId = locations.associateBy { it.id }

    fun byId(id: String): World420Location? = byId[id]

    companion object {
        @Volatile private var instance: LocationRepository? = null

        fun get(context: Context): LocationRepository =
            instance ?: synchronized(this) {
                instance ?: fromJson(
                    context.applicationContext.assets.open("cities.json")
                        .bufferedReader(Charsets.UTF_8).use { it.readText() }
                ).also { instance = it }
            }

        fun fromJson(json: String): LocationRepository {
            val root = JSONObject(json)
            val generic = root.getJSONObject("generic")
            val pools = PhrasePools(
                meme = generic.getJSONArray("meme").strings(),
                relaxed = generic.getJSONArray("relaxed").strings(),
                minimal = generic.getJSONArray("minimal").strings(),
            )
            val arr = root.getJSONArray("cities")
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val zone = runCatching { ZoneId.of(o.getString("zone")) }.getOrNull()
                    ?: return@mapNotNull null // zona desconocida en este dispositivo: se omite
                World420Location(
                    id = o.getString("id"),
                    city = o.getString("city"),
                    country = o.getString("country"),
                    flag = o.getString("flag"),
                    zoneId = zone,
                    lat = o.getDouble("lat"),
                    lon = o.getDouble("lon"),
                    isKey = o.optBoolean("key", false),
                    memePhrases = o.optJSONArray("meme")?.strings().orEmpty(),
                    relaxedPhrases = o.optJSONArray("relaxed")?.strings().orEmpty(),
                )
            }
            return LocationRepository(list, pools)
        }

        private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
    }
}
