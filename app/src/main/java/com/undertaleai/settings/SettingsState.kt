package com.undertaleai.settings

import kotlinx.serialization.Serializable

/**
 * Estado completo de configuración de UndertaleAI.
 * Persistido vía DataStore (Preferences Proto).
 */
@Serializable
data class SettingsState(
    // ==================== RENDIMIENTO ====================
    val captureFps: Int = 30,
    val captureResolution: Resolution = Resolution.HD720,
    val imageQuality: Int = 80,
    val cpuThrottle: CpuThrottle = CpuThrottle.BALANCED,
    val maxMemoryMb: Int = 512,

    // ==================== IA ====================
    val activeModel: String = "deterministic",
    val contextSize: Int = 1024,
    val reasoningSpeed: ReasoningSpeed = ReasoningSpeed.FAST,
    val memoryBudgetMb: Int = 256,

    // ==================== JUEGO ====================
    val selectedGameId: String = "undertale",
    val gameProfile: String = "default",
    val detectionMethod: DetectionMethod = DetectionMethod.VISION,
    val controlScheme: ControlScheme = ControlScheme.DPAD,

    // ==================== APRENDIZAJE ====================
    val autoLearning: Boolean = false,
    val persistentMemory: Boolean = true,
    val saveFrequency: SaveFrequency = SaveFrequency.EVERY_100_FRAMES,
    val experienceRetentionDays: Int = 30,

    // ==================== INTERNET ====================
    val webResearchEnabled: Boolean = false,
    val dataLimitMbPerDay: Int = 50,
    val allowedDomains: List<String> = emptyList(),
    val wifiOnly: Boolean = true,

    // ==================== PRIVACIDAD ====================
    val grantedPermissions: Set<String> = emptySet(),

    // ==================== DIAGNÓSTICO ====================
    val showFpsOverlay: Boolean = true,
    val showLatencyOverlay: Boolean = true,
    val logLevel: LogLevel = LogLevel.INFO,
    val moduleStatus: Map<String, ModuleStatus> = emptyMap()
) {
    companion object {
        val DEFAULT = SettingsState()
    }
}

// ==================== ENUMS ====================

enum class Resolution(val width: Int, val height: Int) {
    HD720(1280, 720),
    HD1080(1920, 1080),
    CUSTOM(0, 0)
}

enum class CpuThrottle {
    POWER_SAVE, BALANCED, PERFORMANCE
}

enum class ReasoningSpeed {
    FAST, BALANCED, DEEP
}

enum class DetectionMethod {
    VISION, UAI_TELEMETRY, HYBRID
}

enum class ControlScheme {
    DPAD, SWIPE, VIRTUAL_JOYSTICK
}

enum class SaveFrequency {
    EVERY_FRAME, EVERY_10_FRAMES, EVERY_100_FRAMES, MANUAL
}

enum class LogLevel {
    DEBUG, INFO, WARN, ERROR
}

enum class ModuleStatus {
    UNKNOWN, INITIALIZING, RUNNING, DEGRADED, FAILED
}
