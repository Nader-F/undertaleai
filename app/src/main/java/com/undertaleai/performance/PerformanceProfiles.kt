package com.undertaleai.performance

import android.content.Context
import com.undertaleai.capture.ScreenCaptureService
import com.undertaleai.settings.CpuThrottle
import com.undertaleai.settings.ReasoningSpeed
import com.undertaleai.settings.Resolution
import com.undertaleai.settings.SaveFrequency
import com.undertaleai.settings.SettingsRepository
import com.undertaleai.settings.SettingsState
import com.undertaleai.vision.ArenaDetector
import com.undertaleai.vision.DangerDetector
import com.undertaleai.vision.HeartDetector
import com.undertaleai.prediction.CollisionPredictor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Perfiles de rendimiento predefinidos para Galaxy Tab A9+ (4 GB RAM).
 * Cada perfil ajusta múltiples parámetros del sistema para optimizar
 * según la prioridad: batería, equilibrio o rendimiento máximo.
 */
object PerformanceProfiles {

    /** Aplica un perfil de rendimiento a toda la aplicación */
    suspend fun applyProfile(
        context: Context,
        profile: CpuThrottle,
        repository: SettingsRepository,
        dangerDetector: DangerDetector,
        collisionPredictor: CollisionPredictor
    ) {
        val settings = when (profile) {
            CpuThrottle.POWER_SAVE -> POWER_SAVE_PROFILE
            CpuThrottle.BALANCED -> BALANCED_PROFILE
            CpuThrottle.PERFORMANCE -> PERFORMANCE_PROFILE
        }

        // 1. Actualizar configuración en DataStore
        repository.update { state ->
            SettingsState(
                captureFps = settings.captureFps,
                captureResolution = settings.captureResolution,
                imageQuality = settings.imageQuality,
                cpuThrottle = profile,
                maxMemoryMb = settings.maxMemoryMb,
                reasoningSpeed = settings.reasoningSpeed,
                memoryBudgetMb = settings.memoryBudgetMb,
                selectedGameId = state.selectedGameId,
                gameProfile = state.gameProfile,
                detectionMethod = state.detectionMethod,
                controlScheme = state.controlScheme,
                autoLearning = state.autoLearning,
                persistentMemory = state.persistentMemory,
                saveFrequency = state.saveFrequency,
                experienceRetentionDays = state.experienceRetentionDays,
                webResearchEnabled = state.webResearchEnabled,
                dataLimitMbPerDay = state.dataLimitMbPerDay,
                allowedDomains = state.allowedDomains,
                wifiOnly = state.wifiOnly,
                grantedPermissions = state.grantedPermissions,
                showFpsOverlay = state.showFpsOverlay,
                showLatencyOverlay = state.showLatencyOverlay,
                logLevel = state.logLevel,
                moduleStatus = state.moduleStatus,
                activeModel = state.activeModel,
                contextSize = state.contextSize,
                horizonFrames = state.horizonFrames
            )
        }
    }

    // ==================== PERFILES PREDEFINIDOS ====================

    data class ProfileConfig(
        val captureFps: Int,
        val captureResolution: Resolution,
        val imageQuality: Int,
        val maxMemoryMb: Int,
        val reasoningSpeed: ReasoningSpeed,
        val memoryBudgetMb: Int,
        val horizonFrames: Int,
        val roiRadius: Int,
        val arenaRecheckInterval: Int,
        val minArenaConfidence: Float,
        val boneBrightThreshold: Int,
        val blasterBrightThreshold: Int,
        val detectionTileSize: Int,
        val experienceBatchSize: Int
    )

    val POWER_SAVE_PROFILE = ProfileConfig(
        captureFps = 15,
        captureResolution = Resolution.HD720,
        imageQuality = 60,
        maxMemoryMb = 256,
        reasoningSpeed = ReasoningSpeed.FAST,
        memoryBudgetMb = 128,
        horizonFrames = 15,
        roiRadius = 80,
        arenaRecheckInterval = 60,
        minArenaConfidence = 0.4f,
        boneBrightThreshold = 210,
        blasterBrightThreshold = 190,
        detectionTileSize = 64,
        experienceBatchSize = 100
    )

    val BALANCED_PROFILE = ProfileConfig(
        captureFps = 30,
        captureResolution = Resolution.HD720,
        imageQuality = 80,
        maxMemoryMb = 512,
        reasoningSpeed = ReasoningSpeed.BALANCED,
        memoryBudgetMb = 256,
        horizonFrames = 30,
        roiRadius = 120,
        arenaRecheckInterval = 30,
        minArenaConfidence = 0.3f,
        boneBrightThreshold = 200,
        blasterBrightThreshold = 180,
        detectionTileSize = 32,
        experienceBatchSize = 50
    )

    val PERFORMANCE_PROFILE = ProfileConfig(
        captureFps = 60,
        captureResolution = Resolution.HD1080,
        imageQuality = 95,
        maxMemoryMb = 768,
        reasoningSpeed = ReasoningSpeed.DEEP,
        memoryBudgetMb = 384,
        horizonFrames = 60,
        roiRadius = 160,
        arenaRecheckInterval = 10,
        minArenaConfidence = 0.2f,
        boneBrightThreshold = 190,
        blasterBrightThreshold = 170,
        detectionTileSize = 16,
        experienceBatchSize = 10
    )

    /** Obtiene la configuración para un perfil */
    fun getProfile(profile: CpuThrottle): ProfileConfig = when (profile) {
        CpuThrottle.POWER_SAVE -> POWER_SAVE_PROFILE
        CpuThrottle.BALANCED -> BALANCED_PROFILE
        CpuThrottle.PERFORMANCE -> PERFORMANCE_PROFILE
    }

    /** Nombres legibles para UI */
    fun getProfileName(profile: CpuThrottle): String = when (profile) {
        CpuThrottle.POWER_SAVE -> "Ahorro de energía"
        CpuThrottle.BALANCED -> "Equilibrado"
        CpuThrottle.PERFORMANCE -> "Máximo rendimiento"
    }

    /** Descripción para UI */
    fun getProfileDescription(profile: CpuThrottle): String = when (profile) {
        CpuThrottle.POWER_SAVE -> "Prioriza batería y temperatura. 15 FPS, 720p, bajo uso de CPU/RAM."
        CpuThrottle.BALANCED -> "Balance recomendado. 30 FPS, 720p, uso moderado de recursos."
        CpuThrottle.PERFORMANCE -> "Máxima fluidez y precisión. 60 FPS, 1080p, mayor consumo."
    }
}
