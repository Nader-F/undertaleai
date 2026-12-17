package com.undertale.ai

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.companyname.empty.R
import java.io.File
import java.util.Locale

/**
 * Tablet floating HUD for controlling local AI learning, inference, telemetry inspection,
 * and brain transfer (.utbrain) between tablets.
 */
class AiHudOverlay(
    private val activity: Activity,
    private val gamepadOverlay: TabletGamepadOverlay
) {
    companion object {
        const val REQ_EXPORT_BRAIN = 9001
        const val REQ_IMPORT_BRAIN = 9002
    }

    private val handler = Handler(Looper.getMainLooper())
    private var rootView: View? = null
    private var telemetryCard: LinearLayout? = null
    private var tvStatusBadge: TextView? = null
    private var tvTelemetry: TextView? = null
    private var btnModeRecord: Button? = null
    private var btnModeAi: Button? = null
    private var btnModeCopilot: Button? = null
    private var btnTrain: Button? = null

    private var currentMode = AiNativeBridge.MODE_HUMAN_RECORD
    private var showTelemetry = false
    private var isTraining = false

    private val refreshRunnable = object : Runnable {
        override fun run() {
            updateHud()
            handler.postDelayed(this, 100L)
        }
    }

    fun attach(container: android.view.ViewGroup) {
        val view = LayoutInflater.from(activity).inflate(R.layout.overlay_ai_hud, container, false)
        container.addView(view)
        rootView = view

        telemetryCard = view.findViewById(R.id.ai_telemetry_card)
        tvStatusBadge = view.findViewById(R.id.tv_ai_status)
        tvTelemetry = view.findViewById(R.id.tv_ai_telemetry)

        btnModeRecord = view.findViewById(R.id.btn_mode_record)
        btnModeAi = view.findViewById(R.id.btn_mode_ai)
        btnModeCopilot = view.findViewById(R.id.btn_mode_copilot)
        btnTrain = view.findViewById(R.id.btn_train_ai)
        val btnToggleVars = view.findViewById<Button>(R.id.btn_toggle_vars)
        val btnTogglePad = view.findViewById<Button>(R.id.btn_toggle_pad)
        val btnTransfer = view.findViewById<Button>(R.id.btn_transfer_ai)

        btnModeRecord?.setOnClickListener { setMode(AiNativeBridge.MODE_HUMAN_RECORD) }
        btnModeAi?.setOnClickListener { setMode(AiNativeBridge.MODE_AI_PLAY) }
        btnModeCopilot?.setOnClickListener { setMode(AiNativeBridge.MODE_COPILOT) }

        btnTrain?.setOnClickListener { triggerTraining() }
        btnToggleVars?.setOnClickListener {
            showTelemetry = !showTelemetry
            telemetryCard?.visibility = if (showTelemetry) View.VISIBLE else View.GONE
        }
        btnTogglePad?.setOnClickListener {
            val next = !gamepadOverlay.isControlsVisible()
            gamepadOverlay.setControlsVisible(next)
            btnTogglePad.text = if (next) "Pad: ON" else "Pad: OFF"
        }
        btnTransfer?.setOnClickListener { showTransferDialog() }

        updateModeButtons()
        handler.post(refreshRunnable)
    }

    fun detach() {
        handler.removeCallbacks(refreshRunnable)
    }

    private fun setMode(mode: Int) {
        currentMode = mode
        AiNativeBridge.nativeSetMode(mode)
        updateModeButtons()
    }

    private fun updateModeButtons() {
        val activeBg = 0xFF1F6FEB.toInt()
        val inactiveBg = 0xCC1E2433.toInt()
        btnModeRecord?.setBackgroundColor(if (currentMode == AiNativeBridge.MODE_HUMAN_RECORD) activeBg else inactiveBg)
        btnModeAi?.setBackgroundColor(if (currentMode == AiNativeBridge.MODE_AI_PLAY) activeBg else inactiveBg)
        btnModeCopilot?.setBackgroundColor(if (currentMode == AiNativeBridge.MODE_COPILOT) activeBg else inactiveBg)
    }

    private fun triggerTraining() {
        if (isTraining) return
        isTraining = true
        btnTrain?.text = "Entrenando..."
        AiNativeBridge.trainAsync(epochs = 20) { summary ->
            isTraining = false
            btnTrain?.text = "Entrenar"
            if (summary.samplesUsed < 8) {
                Toast.makeText(activity, "Juega un poco en modo Grabar primero (${summary.samplesUsed} muestras)", Toast.LENGTH_SHORT).show()
            } else {
                val msg = String.format(
                    Locale.US,
                    "IA entrenada: %d muestras | Precisión: %.1f%% | Loss: %.3f",
                    summary.samplesUsed,
                    summary.accuracy * 100f,
                    summary.loss
                )
                Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateHud() {
        val t = AiNativeBridge.getTelemetry()
        gamepadOverlay.setAiMask(if (currentMode == AiNativeBridge.MODE_HUMAN_RECORD) 0 else t.aiActionMask)

        val phase = when {
            t.inDialog -> "DIÁLOGO"
            t.inBattle && t.isDodgeTurn -> "ESQUIVAR"
            t.inBattle -> "MENÚ BATALLA"
            else -> "EXPLORAR"
        }
        val modeTag = when (currentMode) {
            AiNativeBridge.MODE_HUMAN_RECORD -> "GRABANDO"
            AiNativeBridge.MODE_AI_PLAY -> "IA AUTO"
            AiNativeBridge.MODE_COPILOT -> "CO-PILOTO"
            else -> "LIBRE"
        }

        tvStatusBadge?.text = String.format(
            Locale.US,
            "%s | %s | HP %.0f/%.0f | %d muestras | %d µs",
            modeTag, phase, t.hp, t.maxHp, t.sampleCount, t.inferenceUs
        )

        if (showTelemetry) {
            tvTelemetry?.text = String.format(
                Locale.US,
                "Room ID: %d  |  Fase: %s (Sin Visión)\n" +
                    "HP: %.0f / %.0f  |  LV: %.0f\n" +
                    "Overworld: (%.0f, %.0f)  |  Alma: (%.0f, %.0f)\n" +
                    "Balas activas: %d  |  Peso Red Neuronal: %.0f%%\n" +
                    "Muestras grabadas: %d  |  Inferencia: %d µs",
                t.roomId, phase,
                t.hp, t.maxHp, t.lv,
                t.playerX, t.playerY, t.heartX, t.heartY,
                t.bulletCount, t.neuralWeight * 100f,
                t.sampleCount, t.inferenceUs
            )
        }
    }

    private fun showTransferDialog() {
        val options = arrayOf(
            "Exportar cerebro (.utbrain) para pasar a otra tablet",
            "Importar cerebro (.utbrain) desde archivo",
            "Guardar progreso ahora",
            "Reiniciar IA a base pre-entrenada"
        )
        AlertDialog.Builder(activity)
            .setTitle("Cerebro IA Local (.utbrain)")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> launchExportBrain()
                    1 -> launchImportBrain()
                    2 -> {
                        AiNativeBridge.nativeSaveProgress()
                        Toast.makeText(activity, "Progreso guardado localmente", Toast.LENGTH_SHORT).show()
                    }
                    3 -> {
                        AiNativeBridge.resetBrainToDefault(activity)
                        Toast.makeText(activity, "IA reiniciada con conocimiento base", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun launchExportBrain() {
        try {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_TITLE, "undertale_ai_brain.utbrain")
            }
            activity.startActivityForResult(intent, REQ_EXPORT_BRAIN)
        } catch (_: Exception) {
            val dl = File(activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "undertale_ai_brain.utbrain")
            val ok = AiNativeBridge.nativeExportBrain(dl.absolutePath)
            Toast.makeText(activity, if (ok) "Exportado en: ${dl.absolutePath}" else "Error exportando", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchImportBrain() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        activity.startActivityForResult(intent, REQ_IMPORT_BRAIN)
    }

    fun handleActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK || data?.data == null) return
        val uri: Uri = data.data!!

        if (requestCode == REQ_EXPORT_BRAIN) {
            val tmp = File(activity.cacheDir, "export_tmp.utbrain")
            if (AiNativeBridge.nativeExportBrain(tmp.absolutePath)) {
                activity.contentResolver.openOutputStream(uri)?.use { out ->
                    tmp.inputStream().use { inp -> inp.copyTo(out) }
                }
                Toast.makeText(activity, "IA exportada lista para pasar a otra tablet", Toast.LENGTH_LONG).show()
            }
        } else if (requestCode == REQ_IMPORT_BRAIN) {
            val tmp = File(activity.cacheDir, "import_tmp.utbrain")
            activity.contentResolver.openInputStream(uri)?.use { inp ->
                tmp.outputStream().use { out -> inp.copyTo(out) }
            }
            val ok = AiNativeBridge.nativeImportBrain(tmp.absolutePath)
            Toast.makeText(activity, if (ok) "Cerebro IA cargado correctamente" else "Archivo .utbrain inválido", Toast.LENGTH_LONG).show()
        }
    }
}
