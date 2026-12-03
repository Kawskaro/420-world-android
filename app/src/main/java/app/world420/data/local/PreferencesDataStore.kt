package app.world420.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.world420.data.model.FrequencyMode
import app.world420.data.model.PhraseStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class Settings(
    val notificationsEnabled: Boolean = true,
    val mode: FrequencyMode = FrequencyMode.ALL,
    val persistent: Boolean = false,
    val silent: Boolean = false,
    val style: PhraseStyle = PhraseStyle.MEME,
    val favorites: Set<String> = emptySet(),
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 0,
    val quietEndHour: Int = 8,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "world420")

class PreferencesDataStore(context: Context) {
    private val store = context.applicationContext.dataStore

    private object K {
        val enabled = booleanPreferencesKey("notifications_enabled")
        val mode = stringPreferencesKey("mode")
        val persistent = booleanPreferencesKey("persistent")
        val silent = booleanPreferencesKey("silent")
        val style = stringPreferencesKey("style")
        val favorites = stringSetPreferencesKey("favorites")
        val quiet = booleanPreferencesKey("quiet_enabled")
        val quietStart = intPreferencesKey("quiet_start")
        val quietEnd = intPreferencesKey("quiet_end")
        val lastHandled = longPreferencesKey("last_handled_epoch_sec")
        val onboarded = booleanPreferencesKey("onboarded")
    }

    private fun read(p: Preferences) = Settings(
        notificationsEnabled = p[K.enabled] ?: true,
        mode = p[K.mode]?.let { runCatching { FrequencyMode.valueOf(it) }.getOrNull() } ?: FrequencyMode.ALL,
        persistent = p[K.persistent] ?: false,
        silent = p[K.silent] ?: false,
        style = p[K.style]?.let { runCatching { PhraseStyle.valueOf(it) }.getOrNull() } ?: PhraseStyle.MEME,
        favorites = p[K.favorites] ?: emptySet(),
        quietHoursEnabled = p[K.quiet] ?: false,
        quietStartHour = p[K.quietStart] ?: 0,
        quietEndHour = p[K.quietEnd] ?: 8,
    )

    val settings: Flow<Settings> = store.data.map(::read)

    val onboarded: Flow<Boolean> = store.data.map { it[K.onboarded] ?: false }

    suspend fun current(): Settings = settings.first()

    suspend fun lastHandledEpochSec(): Long? = store.data.first()[K.lastHandled]

    suspend fun setLastHandledEpochSec(v: Long) {
        store.edit { it[K.lastHandled] = v }
    }

    suspend fun setOnboarded() {
        store.edit { it[K.onboarded] = true }
    }

    suspend fun update(transform: (Settings) -> Settings) {
        store.edit { p ->
            val n = transform(read(p))
            p[K.enabled] = n.notificationsEnabled
            p[K.mode] = n.mode.name
            p[K.persistent] = n.persistent
            p[K.silent] = n.silent
            p[K.style] = n.style.name
            p[K.favorites] = n.favorites
            p[K.quiet] = n.quietHoursEnabled
            p[K.quietStart] = n.quietStartHour
            p[K.quietEnd] = n.quietEndHour
        }
    }
}
