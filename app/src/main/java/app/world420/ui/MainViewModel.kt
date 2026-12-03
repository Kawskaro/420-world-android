package app.world420.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.world420.data.local.PreferencesDataStore
import app.world420.data.local.Settings
import app.world420.data.model.Event420
import app.world420.data.model.World420Location
import app.world420.data.repository.LocationRepository
import app.world420.domain.CalculateNext420UseCase
import app.world420.domain.NotificationFilter
import app.world420.domain.PhrasePicker
import app.world420.notifications.NotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class MainViewModel(app: Application) : AndroidViewModel(app) {

    val repo = LocationRepository.get(app)
    private val prefs = PreferencesDataStore(app)

    val settings: StateFlow<Settings> =
        prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val onboarded: StateFlow<Boolean?> =
        flow<Boolean?> { prefs.onboarded.collect { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Reloj de la UI: solo late mientras la pantalla está visible (WhileSubscribed). */
    val now: StateFlow<Instant> = flow {
        while (true) {
            emit(Instant.now())
            delay(1000L - (System.currentTimeMillis() % 1000L))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), Instant.now())

    /** Ciudad a resaltar en el Feed (al tocar una notificación). */
    private val _highlight = MutableStateFlow<String?>(null)
    val highlight = _highlight.asStateFlow()
    fun setHighlight(id: String?) { _highlight.value = id }

    /**
     * Lugares que alimentan Inicio: los mismos que notifican, para que el countdown
     * coincida con la próxima alerta real. Si no hay ninguno, se muestra el mundo entero.
     */
    fun homeLocations(s: Settings): List<World420Location> =
        NotificationFilter.notifiable(repo.locations, s).ifEmpty { repo.locations }

    fun upcoming(s: Settings, now: Instant): List<Event420> =
        CalculateNext420UseCase.upcoming(homeLocations(s), now)

    fun recent(now: Instant): List<Event420> = CalculateNext420UseCase.recent(repo.locations, now)

    fun phrase(loc: World420Location, s: Settings, at: Instant) =
        PhrasePicker.pick(loc, s.style, at, repo.pools)

    fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.update(transform)
            NotificationScheduler.reschedule(getApplication())
        }
    }

    fun toggleFavorite(id: String) = update {
        it.copy(favorites = if (id in it.favorites) it.favorites - id else it.favorites + id)
    }

    fun finishOnboarding() {
        viewModelScope.launch(Dispatchers.IO) { prefs.setOnboarded() }
    }

    fun reschedule() {
        viewModelScope.launch(Dispatchers.IO) { NotificationScheduler.reschedule(getApplication()) }
    }
}
