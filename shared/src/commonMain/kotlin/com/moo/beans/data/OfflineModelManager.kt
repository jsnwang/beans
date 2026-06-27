package com.moo.beans.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Readiness of the on-device scanning model. */
sealed interface ModelState {
    /** Never downloaded (or on a platform with no on-device backend). */
    data object NotReady : ModelState
    data class Downloading(val fraction: Float) : ModelState
    data object Ready : ModelState
    data class Error(val message: String) : ModelState
}

/**
 * Single source of truth for whether the on-device model is downloaded, and the download lifecycle.
 * The heavy fetch is delegated to a platform [OnDeviceModelLoader]; this class just tracks state and
 * persists the "ready" flag so the first-launch splash shows only until the model is in place.
 */
class OfflineModelManager(
    private val dataStore: DataStore<Preferences>,
    private val config: ModelConfig,
    private val loader: OnDeviceModelLoader?,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow<ModelState>(ModelState.NotReady)
    val state: StateFlow<ModelState> = _state.asStateFlow()

    private var job: Job? = null

    /**
     * Seed [state] from the persisted flag before first composition (called from initKoin). Ready
     * only if the *currently configured* model was the one downloaded — so changing the model in
     * [ModelConfig] re-triggers the first-launch download instead of silently using a missing file.
     */
    suspend fun preload() {
        val prefs = dataStore.data.first()
        val ready = (prefs[PreferencesKeys.OFFLINE_MODEL_READY] ?: false) &&
            prefs[PreferencesKeys.OFFLINE_MODEL_ID] == config.modelUrl
        if (ready && _state.value is ModelState.NotReady) _state.value = ModelState.Ready
    }

    /** Idempotently start (or resume) the download. No-op while downloading or already ready. */
    fun startDownload() {
        when (_state.value) {
            is ModelState.Ready, is ModelState.Downloading -> return
            else -> {}
        }
        val loader = loader ?: run {
            _state.value = ModelState.Error("On-device scanning isn't available on this device.")
            return
        }
        job = scope.launch {
            _state.value = ModelState.Downloading(0f)
            try {
                loader.download { fraction ->
                    _state.value = ModelState.Downloading(fraction.coerceIn(0f, 1f))
                }
                dataStore.edit {
                    it[PreferencesKeys.OFFLINE_MODEL_READY] = true
                    it[PreferencesKeys.OFFLINE_MODEL_ID] = config.modelUrl
                }
                _state.value = ModelState.Ready
            } catch (e: CancellationException) {
                _state.value = ModelState.NotReady
                throw e
            } catch (e: Exception) {
                _state.value = ModelState.Error(e.message ?: "Download failed. Check your connection.")
            }
        }
    }

    fun retry() {
        _state.value = ModelState.NotReady
        startDownload()
    }
}
