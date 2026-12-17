package com.undertaleai.vision

import android.graphics.Bitmap
import com.undertaleai.vision.tracking.ObjectTracker

/** Tipo de peligro visual detectado. */
enum class DangerType { BONE, BLASTER, OTHER }

/**
 * Peligro visual plano (posición + tipo + confianza).
 * Definido en Fase 5: se usaba en todo el proyecto pero nunca se había definido
 * (el código nunca había sido compilado).
 */
data class Danger(
    val x: Float,
    val y: Float,
    val type: DangerType,
    val confidence: Float
)

/**
 * Parámetros calibrables para cada detector visual.
 *
 * Permite ajustar los umbrales tras verificar con capturas reales del juego,
 * sin modificar el código de los detectores.
 *
 * Parámetros añadidos para perfiles de rendimiento:
 *  - roiRadius: radio de búsqueda ROI para corazón
 *  - arenaRecheckInterval: frames entre re-detecciones de arena
 *  - minArenaConfidence: confidence mínimo para mantener arena en caché
 *  - detectionTileSize: tamaño de tile para detección por tiles
 *  - experienceBatchSize: batch size para escritura de experiencias
 */
data class VisionCalibration(
    val heartRedMin: Int = 180,
    val heartGreenMax: Int = 80,
    val heartBlueMax: Int = 80,
    val heartMinPixels: Int = 20,
    val arenaEdgeThreshold: Int = 40,
    val arenaMinWidth: Int = 100,
    val arenaMinHeight: Int = 60,
    val boneBrightThreshold: Int = 200,
    val boneMinLength: Float = 30f,
    val blasterBrightThreshold: Int = 180,
    val blasterMinArea: Int = 200,
    val trackerMaxDistance: Float = 40f,
    val trackerMaxMissingFrames: Int = 5,
    // Performance profile params
    val roiRadius: Int = 120,
    val arenaRecheckInterval: Int = 30,
    val minArenaConfidence: Float = 0.3f,
    val detectionTileSize: Int = 32,
    val experienceBatchSize: Int = 50
)

/**
 * Resultado enriquecido de detección con tracking temporal.
 *
 * Incluye los peligros rastreados (con identidad estable entre frames)
 * y las detecciones brutas del frame actual.
 */
data class TrackedDangerFrame(
    /** Posición y modo del corazón en este frame. */
    val heart: HeartDetector.Detection?,
    /** Modo del corazón detectado. */
    val heartMode: HeartModeDetection?,
    /** Arena detectada en este frame. */
    val arena: ArenaDetector.Arena?,
    /** Peligros rastreados (con ID estable entre frames). */
    val trackedDangers: List<com.undertaleai.vision.tracking.TrackedObject>,
    /** Peligros como lista plana [Danger] para el predictor. */
    val allDangers: List<Danger>,
    /** Timestamp del frame. */
    val timestampNs: Long,
    /** Número de frame (se incrementa en cada detect()). */
    val frameNumber: Int
)

/**
 * Unificador de detectores visuales con seguimiento temporal.
 *
 * Ejecuta todos los detectores sobre un bitmap, asocia las detecciones
 * entre frames usando ObjectTracker, y devuelve un TrackedDangerFrame.
 */
class DangerDetector(
    val heartDetector: HeartDetector = HeartDetector(),
    val arenaDetector: ArenaDetector = ArenaDetector(),
    val boneDetector: BoneDetector = BoneDetector(),
    val blasterDetector: GasterBlasterDetector = GasterBlasterDetector(),
    val modeDetector: HeartModeDetector = HeartModeDetector(),
    val tracker: ObjectTracker = ObjectTracker(),
    private var calibration: VisionCalibration = VisionCalibration()
) {

    private var frameNumber = 0

    /**
     * Ejecuta todos los detectores y rastrea objetos entre frames.
     */
    fun detect(
        bitmap: Bitmap,
        timestampNs: Long = System.currentTimeMillis() * 1_000_000
    ): TrackedDangerFrame {
        frameNumber++

        // 1. Detectar corazón (con ROI) y arena (con caché)
        val heart = heartDetector.detect(bitmap, useRoi = true)
        val arena = arenaDetector.detect(bitmap)
        val heartMode = modeDetector.detect(heart, arena)

        // 2. Detectar peligros visuales (huesos y blasters) solo en ROI de arena
        val bones = boneDetector.detect(bitmap, arena)
        val blasters = blasterDetector.detect(bitmap, arena)

        // 3. Convertir a lista plana de Danger para el tracker
        val rawDangers = bones.map { b ->
            Danger(b.x, b.y, DangerType.BONE, b.confidence)
        } + blasters.map { b ->
            Danger(b.x, b.y, DangerType.BLASTER, b.confidence)
        }

        // 4. Actualizar tracker con las detecciones de este frame
        tracker.update(rawDangers, timestampNs)

        // 5. Construir resultado
        val trackedDangers = tracker.activeObjects
        val allDangers = tracker.activeDangers

        return TrackedDangerFrame(
            heart = heart,
            heartMode = heartMode,
            arena = arena,
            trackedDangers = trackedDangers,
            allDangers = allDangers,
            timestampNs = timestampNs,
            frameNumber = frameNumber
        )
    }

    /** Devuelve los parámetros de calibración actuales. */
    fun getCalibration(): VisionCalibration = calibration

    /** Actualiza los parámetros de calibración (para ajustar tras capturas reales). */
    fun setCalibration(newCalibration: VisionCalibration) {
        calibration = newCalibration
        // Aplicar a detectores individuales
        heartDetector.redMin = newCalibration.heartRedMin
        heartDetector.greenMax = newCalibration.heartGreenMax
        heartDetector.blueMax = newCalibration.heartBlueMax
        heartDetector.minPixels = newCalibration.heartMinPixels
        heartDetector.setRoiRadius(newCalibration.roiRadius)

        arenaDetector.edgeThreshold = newCalibration.arenaEdgeThreshold
        arenaDetector.minWidth = newCalibration.arenaMinWidth
        arenaDetector.minHeight = newCalibration.arenaMinHeight
        arenaDetector.recheckInterval = newCalibration.arenaRecheckInterval
        arenaDetector.minConfidenceToKeep = newCalibration.minArenaConfidence

        boneDetector.brightThreshold = newCalibration.boneBrightThreshold
        boneDetector.minLength = newCalibration.boneMinLength

        blasterDetector.brightThreshold = newCalibration.blasterBrightThreshold
        blasterDetector.minSkullArea = newCalibration.blasterMinArea

        // Actualizar tracker
        tracker.maxAssociationDistance = newCalibration.trackerMaxDistance
        tracker.maxMissingFrames = newCalibration.trackerMaxMissingFrames
    }

    /** Reinicia el estado de todos los detectores y el tracker. */
    fun reset() {
        frameNumber = 0
        modeDetector.reset()
        tracker.reset()
    }

    /** Cantidad de peligros rastreados actualmente. */
    val activeDangerCount: Int get() = tracker.count
}
