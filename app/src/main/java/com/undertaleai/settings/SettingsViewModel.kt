package com.undertaleai.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel para la pantalla de configuración.
 * Expone el estado reactivo y acciones para modificar la configuración.
 */
class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    private val _settings = MutableStateFlow<SettingsState>(SettingsState.DEFAULT)
    val settings = _settings.asStateFlow()

    init {
        loadSettings()
    }

    /** Carga la configuración inicial desde el repositorio */
    private fun loadSettings() {
        viewModelScope.launch {
            _settings.value = repository.getCurrent()
            repository.settingsFlow
                .toFlow()
                .collect { state ->
                    _settings.value = state
                }
        }
    }

    /** Actualiza un campo específico de la configuración */
    fun updateSetting(block: SettingsState.() -> SettingsState) {
        viewModelScope.launch {
            repository.update(block)
        }
    }

    /** Restaura la configuración por defecto */
    fun resetToDefaults() {
        viewModelScope.launch {
            repository.reset()
        }
    }

    /** Exporta configuración a JSON */
    suspend fun exportSettings(): String = repository.exportJson()

    /** Importa configuración desde JSON */
    suspend fun importSettings(json: String) {
        repository.importJson(json)
    }

    // ==================== ACCESORES POR SECCIÓN ====================

    // Rendimiento
    fun setCaptureFps(fps: Int) = updateSetting { copy(captureFps = fps.coerceIn(10, 60)) }
    fun setCaptureResolution(res: Resolution) = updateSetting { copy(captureResolution = res) }
    fun setImageQuality(quality: Int) = updateSetting { copy(imageQuality = quality.coerceIn(10, 100)) }
    fun setCpuThrottle(throttle: CpuThrottle) = updateSetting { copy(cpuThrottle = throttle) }
    fun setMaxMemoryMb(mb: Int) = updateSetting { copy(maxMemoryMb = mb.coerceIn(128, 1024)) }

    // IA
    fun setActiveModel(model: String) = updateSetting { copy(activeModel = model) }
    fun setContextSize(size: Int) = updateSetting { copy(contextSize = size.coerceIn(512, 8192)) }
    fun setReasoningSpeed(speed: ReasoningSpeed) = updateSetting { copy(reasoningSpeed = speed) }
    fun setMemoryBudgetMb(mb: Int) = updateSetting { copy(memoryBudgetMb = mb.coerceIn(64, 512)) }

    // Juego
    fun setSelectedGameId(id: String) = updateSetting { copy(selectedGameId = id) }
    fun setGameProfile(profile: String) = updateSetting { copy(gameProfile = profile) }
    fun setDetectionMethod(method: DetectionMethod) = updateSetting { copy(detectionMethod = method) }
    fun setControlScheme(scheme: ControlScheme) = updateSetting { copy(controlScheme = scheme) }

    // Aprendizaje
    fun setAutoLearning(enabled: Boolean) = updateSetting { copy(autoLearning = enabled) }
    fun setPersistentMemory(enabled: Boolean) = updateSetting { copy(persistentMemory = enabled) }
    fun setSaveFrequency(freq: SaveFrequency) = updateSetting { copy(saveFrequency = freq) }
    fun setExperienceRetentionDays(days: Int) = updateSetting { copy(experienceRetentionDays = days.coerceIn(1, 365)) }

    // Internet
    fun setWebResearchEnabled(enabled: Boolean) = updateSetting { copy(webResearchEnabled = enabled) }
    fun setDataLimitMbPerDay(mb: Int) = updateSetting { copy(dataLimitMbPerDay = mb.coerceIn(10, 500)) }
    fun setAllowedDomains(domains: List<String>) = updateSetting { copy(allowedDomains = domains) }
    fun setWifiOnly(enabled: Boolean) = updateSetting { copy(wifiOnly = enabled) }

    // Privacidad
    fun setGrantedPermissions(perms: Set<String>) = updateSetting { copy(grantedPermissions = perms) }

    // Diagnóstico
    fun setShowFpsOverlay(show: Boolean) = updateSetting { copy(showFpsOverlay = show) }
    fun setShowLatencyOverlay(show: Boolean) = updateSetting { copy(showLatencyOverlay = show) }
    fun setLogLevel(level: LogLevel) = updateSetting { copy(logLevel = level) }
    fun setModuleStatus(status: Map<String, ModuleStatus>) = updateSetting { copy(moduleStatus = status) }
}
