@file:OptIn(ExperimentalMaterial3Api::class)

package com.undertaleai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.undertaleai.ai.UndertaleAgent
import com.undertaleai.settings.SettingsViewModel
import com.undertaleai.ui.SettingsScreen
import com.undertaleai.ui.Icons
import com.undertaleai.capture.CaptureFrame
import com.undertaleai.capture.ScreenCaptureService
import com.undertaleai.control.GameController
import com.undertaleai.vision.HeartDetector

class MainActivity : ComponentActivity() {

    private lateinit var projectionManager: MediaProjectionManager
    private var captureIntent: Intent? = null
    private var captureResultCode: Int = 0

    private val heartDetector = HeartDetector()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    UndertaleAiApp()
                }
            }
        }
    }

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            captureResultCode = result.resultCode
            captureIntent = result.data
            startCaptureService()
        }
    }

    private fun startCaptureService() {
        val intent = Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_START
            putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, captureResultCode)
            putExtra(ScreenCaptureService.EXTRA_DATA, captureIntent)
        }
        startForegroundService(intent)
    }

    @Composable
    private fun UndertaleAiApp() {
        var mode by remember { mutableStateOf(Mode.JUGAR) }
        var connected by remember { mutableStateOf(false) }
        var lastFrame by remember { mutableStateOf<CaptureFrame?>(null) }
        var fps by remember { mutableStateOf(0f) }
        var latency by remember { mutableStateOf(0.0) }
        var frames by remember { mutableStateOf(0L) }
        var heart by remember { mutableStateOf<HeartDetector.Detection?>(null) }
        var events by remember { mutableStateOf(listOf<String>()) }
        var agentOutput by remember { mutableStateOf<UndertaleAgent.AgentOutput?>(null) }
        var controlAvailable by remember { mutableStateOf(false) }
        var showSettings by remember { mutableStateOf(false) }

        val settingsViewModel: SettingsViewModel = viewModel()

        fun log(msg: String) {
            events = (events + msg).takeLast(50)
        }

        val agent = remember { UndertaleAgent(gameController = GameController()) }

        DisposableEffect(Unit) {
            val listener = object : ScreenCaptureService.Listener {
                override fun onFrame(frame: CaptureFrame) {
                    lastFrame = frame
                    fps = ScreenCaptureService.instance?.lastFps ?: 0f
                    latency = ScreenCaptureService.instance?.lastLatencyMs ?: 0.0
                    frames = ScreenCaptureService.instance?.frameCount ?: 0
                    heart = heartDetector.detect(frame.bitmap)

                    // Procesar frame con el agente en modo JUGAR
                    if (mode == Mode.JUGAR && connected) {
                        val output = agent.processFrame(frame)
                        agentOutput = output
                        controlAvailable = agent.isControlAvailable()
                    }
                }
                override fun onCaptureStopped() {
                    connected = false
                    log("Captura detenida")
                }
            }
            ScreenCaptureService.addListener(listener)
            onDispose { ScreenCaptureService.removeListener(listener) }
        }

        if (showSettings) {
            SettingsScreen(onBack = { showSettings = false }, viewModel = settingsViewModel)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                TopAppBar(
                    title = { Text("UNDERTALE AI") },
                    actions = {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Settings, contentDescription = "Configuración")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
                Text("Agente autónomo · Android 16 · sin root", fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(8.dp))

                ModeSelector(mode) { mode = it }
                Spacer(Modifier.height(8.dp))

                StatusRow(connected, fps, latency, frames)
                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (!connected) {
                            captureLauncher.launch(projectionManager.createScreenCaptureIntent())
                            connected = true
                            log("Permiso de captura solicitado")
                        } else {
                            connected = false
                            log("Captura pausada (manual)")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (connected) "Detener captura" else "Iniciar captura")
                }

                Spacer(Modifier.height(12.dp))
                CapturePreview(lastFrame, heart)
                Spacer(Modifier.height(12.dp))

                ModePanel(mode, heart, events, agentOutput, controlAvailable)
            }
        }
    }

    @Composable
    private fun ModeSelector(mode: Mode, onSelect: (Mode) -> Unit) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Mode.entries.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { onSelect(m) },
                    label = { Text(m.label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    @Composable
    private fun StatusRow(connected: Boolean, fps: Float, latency: Double, frames: Long) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Estado", fontSize = 11.sp, color = Color.Gray)
                    Text(if (connected) "CONECTADO" else "DESCONECTADO",
                        color = if (connected) Color(0xFF2E7D32) else Color.Red,
                        fontWeight = FontWeight.Bold)
                }
                Column { Text("FPS", fontSize = 11.sp, color = Color.Gray); Text(String.format("%.1f", fps)) }
                Column { Text("Latencia", fontSize = 11.sp, color = Color.Gray); Text(String.format("%.1f ms", latency)) }
                Column { Text("Frames", fontSize = 11.sp, color = Color.Gray); Text(frames.toString()) }
            }
        }
    }

    @Composable
    private fun CapturePreview(frame: CaptureFrame?, heart: HeartDetector.Detection?) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.fillMaxWidth().height(220.dp).background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (frame != null) {
                    Image(
                        bitmap = frame.bitmap.asImageBitmap(),
                        contentDescription = "Captura",
                        modifier = Modifier.fillMaxSize()
                    )
                    if (heart != null) {
                        Text(
                            "♥ x=%.0f y=%.0f (%.0f%%)".format(heart.x, heart.y, heart.confidence * 100),
                            color = Color.Yellow,
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                        )
                    }
                } else {
                    Text("Sin captura", color = Color.Gray)
                }
            }
        }
    }

    @Composable
    private fun ModePanel(
        mode: Mode,
        heart: HeartDetector.Detection?,
        events: List<String>,
        agentOutput: UndertaleAgent.AgentOutput?,
        controlAvailable: Boolean
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(mode.label, fontWeight = FontWeight.Bold)
                when (mode) {
                    Mode.JUGAR -> {
                        Text(
                            "La IA observa y controla el juego.",
                            color = if (controlAvailable) Color(0xFF2E7D32) else Color(0xFFD32F2F)
                        )
                        agentOutput?.let { out ->
                            Column(modifier = Modifier.padding(top = 4.dp)) {
                                Text("Acción: ${out.directionName}  (frame ${out.frameNumber})", fontWeight = FontWeight.Bold)
                                Text("Corazón: (%.0f, %.0f)  Modo: %s (%.0f%%)"
                                    .format(out.heartX, out.heartY, out.heartMode?.name ?: "UNKNOWN", out.heartModeConfidence * 100))
                                Text("Peligros rastreados: ${out.trackedDangers.size}  Zonas seguras: ${out.safeZones.size}")
                                out.experienceSuggestion?.let {
                                    Text("Sugerencia (experiencia): $it  (exps: ${out.similarExperiences})", color = Color(0xFF6A1B9A))
                                }
                            }
                        }
                    }
                    Mode.APRENDER -> Text("Modo aprendizaje: registra tus acciones. (En construcción)")
                    Mode.ENTRENAR -> Text("Modo entrenamiento: aprende de experiencias. (En construcción)")
                }
                if (heart != null) {
                    Text("Corazón detectado en (%.0f, %.0f)".format(heart.x, heart.y), color = Color(0xFF2E7D32))
                }
                Spacer(Modifier.height(8.dp))
                Text("Registro de eventos", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                events.takeLast(8).forEach { Text(it, fontSize = 11.sp, color = Color.Gray) }
            }
        }
    }

    private enum class Mode(val label: String) {
        JUGAR("JUGAR"), APRENDER("APRENDER"), ENTRENAR("ENTRENAR")
    }
}
