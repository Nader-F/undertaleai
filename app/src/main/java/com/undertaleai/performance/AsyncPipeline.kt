package com.undertaleai.performance

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Pipeline asíncrono por etapas para procesamiento de frames.
 * Cada etapa corre en su propio dispatcher para maximizar paralelismo.
 * 
 * Etapas:
 * 1. CAPTURE (Main) -> Frame capturado
 * 2. VISION (IO) -> Detección visual (corazón, arena, peligros)
 * 3. TRACKING (Default) -> ObjectTracker actualiza IDs y velocidades
 * 4. PREDICTION (Default) -> CollisionPredictor calcula amenazas/zonas seguras
 * 5. DECISION (Default) -> DeterministicController decide acción
 * 6. CONTROL (Main) -> GameController ejecuta gesto
 * 7. UI (Main) -> Actualiza estado observable
 */
class AsyncPipeline(
    private val visionProcessor: VisionProcessor,
    private val tracker: TrackerProcessor,
    private val predictor: PredictionProcessor,
    private val decisionMaker: DecisionProcessor,
    private val controller: ControlProcessor,
    private val uiUpdater: UiUpdater
) : DefaultLifecycleObserver {

    // Canales entre etapas (buffered para backpressure)
    private val visionChannel = Channel<FrameInput>(capacity = 4)
    private val trackingChannel = Channel<VisionOutput>(capacity = 4)
    private val predictionChannel = Channel<TrackingOutput>(capacity = 4)
    private val decisionChannel = Channel<PredictionOutput>(capacity = 4)
    private val controlChannel = Channel<DecisionOutput>(capacity = 4)

    // Flow para UI
    private val _uiState = MutableSharedFlow<UiState>(replay = 1, extraBufferCapacity = 4)
    val uiState: SharedFlow<UiState> = _uiState

    // Jobs por etapa
    private val visionJob = SupervisorJob()
    private val trackingJob = SupervisorJob()
    private val predictionJob = SupervisorJob()
    private val decisionJob = SupervisorJob()
    private val controlJob = SupervisorJob()

    private var running = false

    fun start() {
        if (running) return
        running = true

        // Etapa 1: VISION (IO dispatcher para operaciones de bitmap)
        CoroutineScope(Dispatchers.IO + visionJob).launch {
            for (input in visionChannel) {
                val output = visionProcessor.process(input)
                trackingChannel.trySend(output)
            }
        }

        // Etapa 2: TRACKING (Default dispatcher)
        CoroutineScope(Dispatchers.Default + trackingJob).launch {
            for (visionOut in trackingChannel) {
                val output = tracker.process(visionOut)
                predictionChannel.trySend(output)
            }
        }

        // Etapa 3: PREDICTION (Default dispatcher)
        CoroutineScope(Dispatchers.Default + predictionJob).launch {
            for (trackingOut in predictionChannel) {
                val output = predictor.process(trackingOut)
                decisionChannel.trySend(output)
            }
        }

        // Etapa 4: DECISION (Default dispatcher)
        CoroutineScope(Dispatchers.Default + decisionJob).launch {
            for (predictionOut in decisionChannel) {
                val output = decisionMaker.process(predictionOut)
                controlChannel.trySend(output)
            }
        }

        // Etapa 5: CONTROL (Main dispatcher para AccessibilityService)
        CoroutineScope(Dispatchers.Main + controlJob).launch {
            for (decisionOut in controlChannel) {
                controller.process(decisionOut)
                // Emitir estado final a UI
                _uiState.tryEmit(UiState(
                    frameNumber = decisionOut.frameNumber,
                    heartX = decisionOut.heartX,
                    heartY = decisionOut.heartY,
                    direction = decisionOut.direction,
                    dangersCount = decisionOut.dangersCount,
                    trackedCount = decisionOut.trackedCount,
                    safeZonesCount = decisionOut.safeZonesCount,
                    fps = decisionOut.fps,
                    latencyMs = decisionOut.latencyMs
                ))
            }
        }
    }

    fun stop() {
        if (!running) return
        running = false
        visionChannel.close()
        trackingChannel.close()
        predictionChannel.close()
        decisionChannel.close()
        controlChannel.close()
        visionJob.cancel()
        trackingJob.cancel()
        predictionJob.cancel()
        decisionJob.cancel()
        controlJob.cancel()
    }

    /** Envía un frame al pipeline (no bloqueante) */
    fun submitFrame(input: FrameInput) {
        if (running) visionChannel.trySend(input)
    }

    override fun onDestroy(owner: LifecycleOwner) {
        stop()
    }
}

// ==================== TIPOS DE DATOS DEL PIPELINE ====================

data class FrameInput(
    val bitmap: android.graphics.Bitmap,
    val captureTimeNanos: Long,
    val frameNumber: Int,
    val settings: PipelineSettings
)

data class VisionOutput(
    val heart: com.undertaleai.vision.HeartDetector.Detection?,
    val heartMode: com.undertaleai.vision.HeartModeDetection?,
    val arena: com.undertaleai.vision.ArenaDetector.Arena?,
    val dangers: List<com.undertaleai.vision.Danger>,
    val frameNumber: Int,
    val captureTimeNanos: Long
)

data class TrackingOutput(
    val trackedDangers: List<com.undertaleai.vision.tracking.TrackedObject>,
    val allDangers: List<com.undertaleai.vision.Danger>,
    val heart: com.undertaleai.vision.HeartDetector.Detection?,
    val heartMode: com.undertaleai.vision.HeartModeDetection?,
    val arena: com.undertaleai.vision.ArenaDetector.Arena?,
    val frameNumber: Int,
    val captureTimeNanos: Long
)

data class PredictionOutput(
    val threats: List<com.undertaleai.prediction.CollisionPredictor.Threat>,
    val safeZones: List<com.undertaleai.prediction.CollisionPredictor.SafeZone>,
    val trackedDangers: List<com.undertaleai.vision.tracking.TrackedObject>,
    val heartX: Float,
    val heartY: Float,
    val heartMode: com.undertaleai.vision.HeartMode,
    val arenaLeft: Float,
    val arenaTop: Float,
    val arenaRight: Float,
    val arenaBottom: Float,
    val frameNumber: Int,
    val captureTimeNanos: Long
)

data class DecisionOutput(
    val direction: com.undertaleai.control.GameController.Direction,
    val danger: Float,
    val reason: String,
    val heartX: Float,
    val heartY: Float,
    val dangersCount: Int,
    val trackedCount: Int,
    val safeZonesCount: Int,
    val frameNumber: Int,
    val fps: Float,
    val latencyMs: Double
)

data class UiState(
    val frameNumber: Int,
    val heartX: Float,
    val heartY: Float,
    val direction: com.undertaleai.control.GameController.Direction,
    val dangersCount: Int,
    val trackedCount: Int,
    val safeZonesCount: Int,
    val fps: Float,
    val latencyMs: Double
)

data class PipelineSettings(
    val captureFps: Int,
    val roiEnabled: Boolean,
    val roiRadius: Int,
    val horizonFrames: Int,
    val arenaRecheckInterval: Int
)

// ==================== INTERFACES DE PROCESADORES ====================

interface VisionProcessor {
    fun process(input: FrameInput): VisionOutput
}

interface TrackerProcessor {
    fun process(input: VisionOutput): TrackingOutput
}

interface PredictionProcessor {
    fun process(input: TrackingOutput): PredictionOutput
}

interface DecisionProcessor {
    fun process(input: PredictionOutput): DecisionOutput
}

interface ControlProcessor {
    fun process(output: DecisionOutput)
}

interface UiUpdater {
    fun update(state: UiState)
}
