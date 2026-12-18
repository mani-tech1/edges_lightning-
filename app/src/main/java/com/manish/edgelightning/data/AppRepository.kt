package com.manish.edgelightning.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.manish.edgelightning.model.AppSettings
import com.manish.edgelightning.model.ColorLibrary
import com.manish.edgelightning.model.LightConfig
import com.manish.edgelightning.model.Preset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "edge_lightning_prefs")

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
}

/**
 * Single source of truth, shared by the UI (via the ViewModel) and by the overlay / notification
 * services. All state lives in memory as StateFlows (so changes reach the overlay instantly) and is
 * saved to DataStore a moment after the last change.
 */
@OptIn(FlowPreview::class)
class AppRepository private constructor(context: Context) {

    companion object {
        @Volatile
        private var instance: AppRepository? = null

        fun get(context: Context): AppRepository =
            instance ?: synchronized(this) {
                instance ?: AppRepository(context.applicationContext).also { instance = it }
            }

        private val KEY_CONFIG = stringPreferencesKey("config_json")
        private val KEY_LIBRARY = stringPreferencesKey("library_json")
        private val KEY_PRESETS = stringPreferencesKey("presets_json")
        private val KEY_SETTINGS = stringPreferencesKey("settings_json")
        private val KEY_LIVE = booleanPreferencesKey("live_preview")
    }

    private val appContext = context
    private val store = context.dataStore
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _config = MutableStateFlow(LightConfig())
    val config: StateFlow<LightConfig> = _config.asStateFlow()

    private val _library = MutableStateFlow(ColorLibrary())
    val library: StateFlow<ColorLibrary> = _library.asStateFlow()

    private val _presets = MutableStateFlow<List<Preset>>(emptyList())
    val presets: StateFlow<List<Preset>> = _presets.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _livePreview = MutableStateFlow(true)
    val livePreview: StateFlow<Boolean> = _livePreview.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    @Volatile
    var loadNotice: String? = null

    init {
        scope.launch {
            load()
            _loaded.value = true
            startPersisting()
        }
    }

    suspend fun awaitLoaded() {
        _loaded.first { it }
    }

    // ---- updates (all take effect immediately) ----

    fun updateConfig(f: (LightConfig) -> LightConfig) = _config.update(f)
    fun setConfig(c: LightConfig) {
        _config.value = c
    }

    fun updateLibrary(f: (ColorLibrary) -> ColorLibrary) = _library.update(f)
    fun setLibrary(l: ColorLibrary) {
        _library.value = l
    }

    fun updatePresets(f: (List<Preset>) -> List<Preset>) = _presets.update(f)
    fun updateSettings(f: (AppSettings) -> AppSettings) = _settings.update(f)

    fun setLivePreview(on: Boolean) {
        _livePreview.value = on
        scope.launch { store.edit { it[KEY_LIVE] = on } }
    }

    // ---- persistence ----

    private suspend fun load() {
        try {
            val p = store.data.first()
            var notice: String? = null
            fun <T> decode(key: Preferences.Key<String>, what: String, parse: (String) -> T): T? {
                val raw = p[key] ?: return null
                return try {
                    parse(raw)
                } catch (e: Exception) {
                    notice = notice ?: "Saved $what could not be read, so it was reset."
                    null
                }
            }
            _config.value = decode(KEY_CONFIG, "lighting settings") { AppJson.decodeFromString<LightConfig>(it) } ?: LightConfig()
            _config.value = _config.value.copy(paused = false)
            _library.value = decode(KEY_LIBRARY, "colour library") { AppJson.decodeFromString<ColorLibrary>(it) } ?: ColorLibrary()
            _presets.value = decode(KEY_PRESETS, "presets") { AppJson.decodeFromString<List<Preset>>(it) } ?: emptyList()
            _settings.value = decode(KEY_SETTINGS, "app settings") { AppJson.decodeFromString<AppSettings>(it) } ?: AppSettings()
            _livePreview.value = p[KEY_LIVE] ?: true
            loadNotice = notice
        } catch (e: Exception) {
            loadNotice = "Settings could not be loaded, so defaults are in use."
        }
    }

    private fun startPersisting() {
        scope.launch {
            _config.debounce(300).collect { v -> save(KEY_CONFIG, AppJson.encodeToString(v)) }
        }
        scope.launch {
            _library.debounce(300).collect { v -> save(KEY_LIBRARY, AppJson.encodeToString(v)) }
        }
        scope.launch {
            _presets.debounce(300).collect { v -> save(KEY_PRESETS, AppJson.encodeToString(v)) }
        }
        scope.launch {
            _settings.debounce(300).collect { v ->
                save(KEY_SETTINGS, AppJson.encodeToString(v))
                // tiny synchronous flag so the boot receiver does not need DataStore
                appContext.getSharedPreferences("boot", Context.MODE_PRIVATE)
                    .edit().putBoolean("start_on_boot", v.startOnBoot).apply()
            }
        }
    }

    private suspend fun save(key: Preferences.Key<String>, value: String) {
        try {
            store.edit { it[key] = value }
        } catch (e: Exception) {
            // best effort; the in-memory state stays correct
        }
    }
}
