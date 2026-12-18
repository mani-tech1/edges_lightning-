package com.manish.edgelightning.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.manish.edgelightning.data.AppJson
import com.manish.edgelightning.data.AppRepository
import com.manish.edgelightning.model.AppRule
import com.manish.edgelightning.model.AppSettings
import com.manish.edgelightning.model.BuiltInPresets
import com.manish.edgelightning.model.ColorLibrary
import com.manish.edgelightning.model.EdgeEffect
import com.manish.edgelightning.model.EdgeStyle
import com.manish.edgelightning.model.ExportBundle
import com.manish.edgelightning.model.LightConfig
import com.manish.edgelightning.model.NotifLook
import com.manish.edgelightning.model.NotifSettings
import com.manish.edgelightning.model.Preset
import com.manish.edgelightning.model.SavedCombo
import com.manish.edgelightning.model.evenStops
import com.manish.edgelightning.overlay.OverlayController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.util.Random
import java.util.UUID

sealed interface LoadState {
    data object Loading : LoadState
    data class Ready(val notice: String?) : LoadState
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AppRepository.get(app)
    private val rnd = Random()

    val config: StateFlow<LightConfig> = repo.config
    val library: StateFlow<ColorLibrary> = repo.library
    val livePreview: StateFlow<Boolean> = repo.livePreview
    val settings: StateFlow<AppSettings> = repo.settings
    val overlayRunning: StateFlow<Boolean> = OverlayController.running
    val overlayPaused: StateFlow<Boolean> = OverlayController.paused

    /** Built-in presets (with their favourite flag) followed by the user's own presets. */
    val allPresets: StateFlow<List<Preset>> =
        combine(repo.presets, repo.settings) { user, s ->
            BuiltInPresets.all.map { it.copy(favourite = it.id in s.favouriteBuiltIns) } + user
        }.stateIn(viewModelScope, SharingStarted.Eagerly, BuiltInPresets.all)

    private val _loadState = MutableStateFlow<LoadState>(LoadState.Loading)
    val loadState: StateFlow<LoadState> = _loadState.asStateFlow()

    private val _restartKey = MutableStateFlow(0)
    val restartKey: StateFlow<Int> = _restartKey.asStateFlow()

    init {
        viewModelScope.launch {
            repo.awaitLoaded()
            _loadState.value = LoadState.Ready(repo.loadNotice)
        }
    }

    fun dismissNotice() {
        repo.loadNotice = null
        _loadState.update { if (it is LoadState.Ready) LoadState.Ready(null) else it }
    }

    // ---- lighting config (every change reaches the preview AND the overlay immediately) ----

    fun update(transform: (LightConfig) -> LightConfig) = repo.updateConfig(transform)

    fun resetPreview() {
        _restartKey.update { it + 1 }
    }

    /** Resets lighting to defaults, honouring the default effect / colour chosen in Settings. */
    fun resetConfig() {
        val st = settings.value
        var c = LightConfig(effect = st.defaultEffect)
        val col = st.defaultColor
        if (col != null) c = c.copy(colors = padColors(listOf(col)), colorCount = 1, stops = evenStops(1))
        repo.setConfig(c)
        resetPreview()
    }

    fun resetPresets() {
        repo.updatePresets { emptyList() }
        repo.updateSettings { it.copy(favouriteBuiltIns = emptyList()) }
    }

    /** Resets every behaviour / appearance setting (keeps whether lighting is currently on). */
    fun resetAppSettings() = repo.updateSettings { AppSettings(lightingEnabled = it.lightingEnabled) }

    fun setLivePreview(on: Boolean) = repo.setLivePreview(on)

    fun surprise() {
        val effects = EdgeEffect.values().filter { it != EdgeEffect.STROBE }
        val styles = EdgeStyle.values()
        val palette = randomPalette(rnd)
        update {
            it.copy(
                effect = effects[rnd.nextInt(effects.size)],
                style = styles[rnd.nextInt(styles.size)],
                colors = padColors(palette),
                colorCount = palette.size,
                stops = evenStops(palette.size)
            )
        }
    }

    // ---- app / overlay behaviour settings ----

    fun updateSettings(transform: (AppSettings) -> AppSettings) = repo.updateSettings(transform)

    fun updateNotif(transform: (NotifSettings) -> NotifSettings) =
        repo.updateSettings { it.copy(notif = transform(it.notif)) }

    fun setExcluded(pkg: String, excluded: Boolean) = repo.updateSettings { s ->
        s.copy(excludedApps = if (excluded) (s.excludedApps + pkg).distinct() else s.excludedApps - pkg)
    }

    fun addRule(pkg: String, label: String) = updateNotif { n ->
        if (n.rules.any { it.pkg == pkg }) n
        else n.copy(rules = n.rules + AppRule(pkg, label, true, n.default))
    }

    fun updateRule(pkg: String, transform: (AppRule) -> AppRule) = updateNotif { n ->
        n.copy(rules = n.rules.map { if (it.pkg == pkg) transform(it) else it })
    }

    fun removeRule(pkg: String) = updateNotif { n -> n.copy(rules = n.rules.filter { it.pkg != pkg }) }

    // ---- presets ----

    fun savePreset(name: String) {
        val p = Preset(UUID.randomUUID().toString(), name.trim().ifEmpty { "My preset" }, "Custom", config.value)
        repo.updatePresets { it + p }
    }

    fun renamePreset(id: String, name: String) = repo.updatePresets { list ->
        list.map { if (it.id == id) it.copy(name = name.trim().ifEmpty { it.name }) else it }
    }

    fun updatePresetFromCurrent(id: String) = repo.updatePresets { list ->
        list.map { if (it.id == id) it.copy(config = config.value) else it }
    }

    fun duplicatePreset(p: Preset) {
        val copy = Preset(UUID.randomUUID().toString(), "${p.name} copy", "Custom", p.config)
        repo.updatePresets { it + copy }
    }

    fun deletePreset(id: String) = repo.updatePresets { list -> list.filter { it.id != id } }

    fun togglePresetFavourite(p: Preset) {
        if (p.id.startsWith("builtin_")) {
            repo.updateSettings { s ->
                s.copy(
                    favouriteBuiltIns = if (p.id in s.favouriteBuiltIns) s.favouriteBuiltIns - p.id
                    else s.favouriteBuiltIns + p.id
                )
            }
        } else {
            repo.updatePresets { list -> list.map { if (it.id == p.id) it.copy(favourite = !it.favourite) else it } }
        }
    }

    /** Applies a preset but keeps device-specific values (notch, calibration, frame-rate limit). */
    fun applyPreset(p: Preset) {
        update { cur ->
            p.config.copy(
                notchEnabled = cur.notchEnabled,
                notchWidth = cur.notchWidth,
                notchHeight = cur.notchHeight,
                notchOffsetX = cur.notchOffsetX,
                calibLeft = cur.calibLeft,
                calibTop = cur.calibTop,
                calibRight = cur.calibRight,
                calibBottom = cur.calibBottom,
                fpsLimit = cur.fpsLimit,
                paused = cur.paused
            )
        }
        resetPreview()
    }

    // ---- import / export ----

    fun exportJson(): String {
        val userPresets = allPresets.value.filter { !it.id.startsWith("builtin_") }
        val bundle = ExportBundle(
            config = config.value,
            presets = userPresets,
            library = library.value,
            settings = settings.value
        )
        return AppJson.encodeToString(bundle)
    }

    /** Returns null on success, or a message describing why the file was rejected. */
    fun importJson(text: String): String? {
        val b = try {
            AppJson.decodeFromString<ExportBundle>(text)
        } catch (e: Exception) {
            return "That file is not a valid Edge Lightning backup."
        }
        if (b.app != "EdgeLightning") return "That file is not an Edge Lightning backup."
        if (b.version > 1) return "That backup was made by a newer version of the app."
        repo.setConfig(b.config.copy(paused = false))
        repo.updatePresets { cur ->
            cur.filter { c -> b.presets.none { it.id == c.id } } + b.presets.filter { !it.id.startsWith("builtin_") }
        }
        repo.updateLibrary { cur ->
            ColorLibrary(
                favourites = (cur.favourites + b.library.favourites).distinct(),
                custom = (cur.custom + b.library.custom).distinct(),
                history = (b.library.history + cur.history).distinct().take(24),
                combos = (cur.combos + b.library.combos).distinctBy { it.name to it.colors }
            )
        }
        repo.updateSettings { cur -> b.settings.copy(lightingEnabled = cur.lightingEnabled) }
        resetPreview()
        return null
    }

    // ---- colour library ----

    fun addHistory(color: Int) {
        repo.updateLibrary { l -> l.copy(history = (listOf(color) + l.history.filter { it != color }).take(24)) }
    }

    fun clearHistory() = repo.updateLibrary { it.copy(history = emptyList()) }

    fun toggleFavourite(color: Int) = repo.updateLibrary { l ->
        l.copy(favourites = if (color in l.favourites) l.favourites - color else (l.favourites + color).takeLast(48))
    }

    fun removeFavourite(color: Int) = repo.updateLibrary { it.copy(favourites = it.favourites - color) }

    fun addCustom(color: Int) = repo.updateLibrary { l ->
        if (color in l.custom) l else l.copy(custom = (l.custom + color).takeLast(48))
    }

    fun removeCustom(color: Int) = repo.updateLibrary { it.copy(custom = it.custom - color) }

    fun saveCombo(name: String) {
        val c = config.value
        val n = c.colorCount.coerceIn(1, 4)
        val combo = SavedCombo(
            name = name.trim().ifEmpty { "Combination" },
            colors = c.colors.take(n),
            stops = c.stops.take(n),
            angle = c.gradientAngle
        )
        repo.updateLibrary { it.copy(combos = (it.combos + combo).takeLast(30)) }
    }

    fun deleteCombo(index: Int) = repo.updateLibrary { l ->
        l.copy(combos = l.combos.filterIndexed { i, _ -> i != index })
    }

    fun applyCombo(combo: SavedCombo) {
        val n = combo.colors.size.coerceIn(1, 4)
        update {
            it.copy(
                colors = padColors(combo.colors),
                colorCount = n,
                stops = List(4) { i -> combo.stops.getOrElse(i) { 1f } },
                gradientAngle = combo.angle
            )
        }
    }

    fun resetLibrary() = repo.setLibrary(ColorLibrary())
}
