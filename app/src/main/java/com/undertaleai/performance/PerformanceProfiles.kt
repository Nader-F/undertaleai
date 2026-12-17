package com.undertaleai.performance

import android.content.Context
import com.undertaleai.capture.ScreenCaptureService
import com.undertaleai.settings.CpuThrottle
import com.undertaleai.settings.ReasoningSpeed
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
            state.copy(
                captureFps = settings.captureFps,
                captureResolution = settings.captureResolution,
                imageQuality = settings.imageQuality,
                cpuThrottle = profile,
                maxMemoryMb = settings.maxMemoryMb,
                reasoningSpeed = settings.reasoningSpeed,
                memoryBudgetMb = settings.memoryBudgetMb,
                horizonFrames = settings.horizonFrames
            )
        }

        // 2. Aplicar a ScreenCaptureService
        ScreenCaptureService.instance?.updateCaptureConfig(
            width = settings.captureResolution.width,
            height = settings.captureResolution.height,
            fps = settings.captureFps,
            downscale = settings.captureResolution != Resolution.CUSTOM
        )

        // 3. Aplicar a detectores visuales
        withContext(Dispatchers.Default) {
            dangerDetector.heartDetector.setRoiRadius(settings.roiRadius)
            dangerDetector.arenaDetector.recheckInterval = settings.arenaRecheckInterval
            dangerDetector.arenaDetector.minConfidenceToKeep = settings.minArenaConfidence
            dangerDetector.boneDetector.brightThreshold = settings.boneBrightThreshold
            dangerDetector.blasterDetector.brightThreshold = settings.blasterBrightThreshold
        }

        // 4. Aplicar a predictor
        collisionPredictor.HORIZON_FRAMES = settings.horizonFrames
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
        imageQuality = 50,
        maxMemoryMb = 256,
        reasoningSpeed = ReasoningSpeed.FAST,
        memoryBudgetMb = 128,
        horizonFrames = 20,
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
        horizonFrames = 40,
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
