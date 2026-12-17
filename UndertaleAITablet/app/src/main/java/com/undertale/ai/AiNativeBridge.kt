package com.undertale.ai

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.InputStream
import java.util.concurrent.Executors

data class TelemetryState(
    val roomId: Int,
    val inBattle: Boolean,
    val inDialog: Boolean,
    val isDodgeTurn: Boolean,
    val hp: Float,
    val maxHp: Float,
    val lv: Float,
    val playerX: Float,
    val playerY: Float,
    val heartX: Float,
    val heartY: Float,
    val bulletCount: Int,
    val aiActionMask: Int,
    val sampleCount: Int,
    val inferenceUs: Int,
    val neuralWeight: Float
)

data class TrainSummary(
    val epochs: Int,
    val samplesUsed: Int,
    val loss: Float,
    val accuracy: Float,
    val totalSteps: Int
)

object AiNativeBridge {
    const val MODE_HUMAN_RECORD = 0
    const val MODE_AI_PLAY = 1
    const val MODE_COPILOT = 2
    const val MODE_PASSIVE = 3

    private val trainExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile
    private var defaultBrainCache: ByteArray? = null

    external fun nativeInit(filesDir: String, defaultBrainBytes: ByteArray?): Boolean
    external fun nativeSetMode(mode: Int)
    external fun nativeOnGameFrame()
    external fun nativeTrainNow(epochs: Int): FloatArray
    external fun nativeExportBrain(destPath: String): Boolean
    external fun nativeImportBrain(srcPath: String): Boolean
    external fun nativeResetBrain(defaultBrainBytes: ByteArray?)
    external fun nativeSaveProgress()
    external fun nativeGetTelemetry(): FloatArray

    fun initEngine(context: Context): Boolean {
        val brainBytes = loadDefaultBrainAsset(context)
        return nativeInit(context.filesDir.absolutePath, brainBytes)
    }

    fun resetBrainToDefault(context: Context) {
        val brainBytes = loadDefaultBrainAsset(context)
        nativeResetBrain(brainBytes)
    }

    private fun loadDefaultBrainAsset(context: Context): ByteArray? {
        defaultBrainCache?.let { return it }
        return try {
            val stream: InputStream = context.assets.open("default_undertale_brain.utbrain")
            stream.use { it.readBytes() }.also { defaultBrainCache = it }
        } catch (_: Exception) {
            null
        }
    }

    fun onGameFrame() {
        nativeOnGameFrame()
    }

    fun getTelemetry(): TelemetryState {
        val d = nativeGetTelemetry()
        return TelemetryState(
            roomId = d.getOrElse(0) { 0f }.toInt(),
            inBattle = d.getOrElse(1) { 0f } > 0.5f,
            inDialog = d.getOrElse(2) { 0f } > 0.5f,
            isDodgeTurn = d.getOrElse(3) { 0f } > 0.5f,
            hp = d.getOrElse(4) { 20f },
            maxHp = d.getOrElse(5) { 20f },
            lv = d.getOrElse(6) { 1f },
            playerX = d.getOrElse(7) { 0f },
            playerY = d.getOrElse(8) { 0f },
            heartX = d.getOrElse(9) { 0f },
            heartY = d.getOrElse(10) { 0f },
            bulletCount = d.getOrElse(11) { 0f }.toInt(),
            aiActionMask = d.getOrElse(12) { 0f }.toInt(),
            sampleCount = d.getOrElse(13) { 0f }.toInt(),
            inferenceUs = d.getOrElse(14) { 0f }.toInt(),
            neuralWeight = d.getOrElse(15) { 0.45f }
        )
    }

    fun trainAsync(epochs: Int = 18, onComplete: (TrainSummary) -> Unit) {
        trainExecutor.execute {
            val res = nativeTrainNow(epochs)
            val summary = TrainSummary(
                epochs = res.getOrElse(0) { 0f }.toInt(),
                samplesUsed = res.getOrElse(1) { 0f }.toInt(),
                loss = res.getOrElse(2) { 0f },
                accuracy = res.getOrElse(3) { 0f },
                totalSteps = res.getOrElse(4) { 0f }.toInt()
            )
            mainHandler.post { onComplete(summary) }
        }
    }
}
