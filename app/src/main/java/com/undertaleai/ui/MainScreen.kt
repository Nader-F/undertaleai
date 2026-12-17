package com.undertaleai.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.canvas.Canvas
import androidx.compose.foundation.canvas.drawCircle
import androidx.compose.foundation.canvas.drawLine
import androidx.compose.foundation.canvas.drawRect
import androidx.compose.foundation.image.ImageBitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomNavigation
import androidx.compose.material3.BottomNavigationItem
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.px
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.filled.Settings as IconSettings
import androidx.compose.material.icons.filled.ArrowBack as IconArrowBack
import androidx.compose.material.icons.filled.Restore as IconRestore
import androidx.compose.material.icons.filled.PlayArrow as IconPlayArrow
import androidx.compose.material.icons.filled.School as IconSchool
import androidx.compose.material.icons.filled.FitnessCenter as IconFitnessCenter
import androidx.compose.material.icons.filled.Pause as IconPause
import androidx.compose.material.icons.filled.Stop as IconStop
import com.undertaleai.ai.UndertaleAgent
import com.undertaleai.ai.UndertaleAgent.AgentOutput
import com.undertaleai.capture.CaptureFrame
import com.undertaleai.capture.ScreenCaptureService
import com.undertaleai.control.GameController
import com.undertaleai.settings.SettingsViewModel
import com.undertaleai.vision.Danger
import com.undertaleai.vision.DangerDetector
import com.undertaleai.vision.HeartDetector
import com.undertaleai.vision.HeartMode
import com.undertaleai.vision.HeartModeDetection
import com.undertaleai.vision.tracking.TrackedObject

/**
 * Pantalla principal renovada con Scaffold, BottomNavigation y GamePreview.
 * Tres pestañas: JUGAR, APRENDER, ENTRENAR.
 */
@Composable
fun MainScreen(
    dangerDetector: DangerDetector = DangerDetector(),
    settingsViewModel: SettingsViewModel = viewModel()
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    val agent = remember { UndertaleAgent(gameController = GameController()) }
    val heartDetector = remember { HeartDetector() }

    var connected by remember { mutableStateOf(false) }
    var lastFrame by remember { mutableStateOf<CaptureFrame?>(null) }
    var fps by remember { mutableStateOf(0f) }
    var latency by remember { mutableStateOf(0.0) }
    var frames by remember { mutableStateOf(0L) }
    var heart by remember { mutableStateOf<HeartDetector.Detection?>(null) }
    var heartMode by remember { mutableStateOf<HeartModeDetection?>(null) }
    var events by remember { mutableStateOf(listOf<String>()) }
    var agentOutput by remember { mutableStateOf<AgentOutput?>(null) }
    var controlAvailable by remember { mutableStateOf(false) }

    fun log(msg: String) {
        events = (events + msg).takeLast(50)
    }

    // Listener de captura
    androidx.compose.runtime.DisposableEffect(Unit) {
        val listener = object : ScreenCaptureService.Listener {
            override fun onFrame(frame: CaptureFrame) {
                lastFrame = frame
                fps = ScreenCaptureService.instance?.lastFps ?: 0f
                latency = ScreenCaptureService.instance?.lastLatencyMs ?: 0.0
                frames = ScreenCaptureService.instance?.frameCount ?: 0
                heart = heartDetector.detect(frame.bitmap, useRoi = true)

                if (selectedTab == 0 && connected) { // Solo en JUGAR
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

    Scaffold(
        topBar = {
            if (!showSettings) {
                TopAppBar(
                    title = { Text("UNDERTALE AI", fontWeight = FontWeight.Bold) },
                    actions = {
                        // Indicador de estado de captura
                        CaptureStatusIndicator(connected)
                        // Botón de configuración
                        androidx.compose.material3.IconButton(onClick = { showSettings = true }) {
                            Icon(IconSettings, contentDescription = "Configuración")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            } else {
                TopAppBar(
                    title = { Text("Configuración") },
                    navigationIcon = {
                        androidx.compose.material3.IconButton(onClick = { showSettings = false }) {
                            Icon(IconArrowBack, contentDescription = "Volver")
                        }
                    },
                    actions = {
                        androidx.compose.material3.IconButton(onClick = { settingsViewModel.resetToDefaults() }) {
                            Icon(IconRestore, contentDescription = "Restaurar valores por defecto")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            }
        },
        bottomBar = {
            if (!showSettings) {
                BottomNavigation(
                    backgroundColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    BottomNavigationItem(
                        icon = { Icon(IconPlayArrow, "") },
                        label = "JUGAR",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 }
                    )
                    BottomNavigationItem(
                        icon = { Icon(IconSchool, "") },
                        label = "APRENDER",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 }
                    )
                    BottomNavigationItem(
                        icon = { Icon(IconFitnessCenter, "") },
                        label = "ENTRENAR",
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 }
                    )
                }
            }
        }
    ) { innerPadding ->
        if (showSettings) {
            SettingsScreen(onBack = { showSettings = false }, viewModel = settingsViewModel)
        } else {
            when (selectedTab) {
                0 -> PlayTab(
                    modifier = Modifier.padding(innerPadding),
                    connected = connected,
                    onConnectClick = {
                        if (!connected) {
                            val mpm = android.app.Application().getSystemService(android.content.Context.MEDIA_PROJECTION_SERVICE) as android.media.projection.MediaProjectionManager
                            // Nota: en implementación real, usar ActivityResultContracts
                            connected = true
                            log("Permiso de captura solicitado")
                        } else {
                            connected = false
                            log("Captura pausada")
                        }
                    },
                    fps = fps,
                    latency = latency,
                    frames = frames,
                    lastFrame = lastFrame,
                    heart = heart,
                    heartMode = heartMode,
                    agentOutput = agentOutput,
                    controlAvailable = controlAvailable,
                    events = events
                )
                1 -> LearnTab(
                    modifier = Modifier.padding(innerPadding),
                    dangerDetector = dangerDetector,
                    events = events
                )
                2 -> TrainTab(
                    modifier = Modifier.padding(innerPadding),
                    agent = agent,
                    events = events
                )
            }
        }
    }
}

// ==================== INDICADOR DE ESTADO DE CAPTURA ====================

@Composable
fun CaptureStatusIndicator(connected: Boolean) {
    val color by animateColorAsState(
        targetValue = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )
    val scale by animateFloatAsState(
        targetValue = if (connected) 1.2f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )

    androidx.compose.material3.IconButton(onClick = {}) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .size(12.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .background(color, androidx.compose.foundation.shape.CircleShape)
        )
    }
}

// ==================== TAB: JUGAR ====================

@Composable
fun PlayTab(
    modifier: Modifier,
    connected: Boolean,
    onConnectClick: () -> Unit,
    fps: Float,
    latency: Double,
    frames: Long,
    lastFrame: CaptureFrame?,
    heart: HeartDetector.Detection?,
    heartMode: HeartModeDetection?,
    agentOutput: AgentOutput?,
    controlAvailable: Boolean,
    events: List<String>
) {
    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Status bar
        StatusCard(connected, fps, latency, frames, controlAvailable)

        // Game preview con overlays
        GamePreviewCard(lastFrame, heart, heartMode, agentOutput)

        // Agent output
        AgentOutputCard(agentOutput, controlAvailable)

        // Events log
        EventsCard(events)

        // Connect button
        androidx.compose.material3.Button(
            onClick = onConnectClick,
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = if (connected) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Text(if (connected) "Detener captura" else "Iniciar captura", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StatusCard(
    connected: Boolean,
    fps: Float,
    latency: Double,
    frames: Long,
    controlAvailable: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.size(10.dp)
                            .background(
                                if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                androidx.compose.foundation.shape.CircleShape
                            )
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    Text(
                        if (connected) "CONECTADO" else "DESCONECTADO",
                        fontWeight = FontWeight.Bold,
                        color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("${fps:.1f} FPS · ${latency:.1f} ms · Frame #$frames", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Control: ${if (controlAvailable) "DISPONIBLE" else "NO DISPONIBLE"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (controlAvailable) MaterialTheme.colorScheme.success else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun GamePreviewCard(
    lastFrame: CaptureFrame?,
    heart: HeartDetector.Detection?,
    heartMode: HeartModeDetection?,
    agentOutput: AgentOutput?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f),
        colors = CardDefaults.cardColors(containerColor = Color.Black)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Frame capturado
            lastFrame?.let { frame ->
                Image(
                    imageBitmap = frame.bitmap.asImageBitmap(),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
            }

            // Overlays visuales
            if (lastFrame != null) {
                GameOverlay(
                    frameWidth = lastFrame.width.toFloat(),
                    frameHeight = lastFrame.height.toFloat(),
                    heart = heart,
                    heartMode = heartMode,
                    agentOutput = agentOutput
                )
            } else {
                // Placeholder
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sin captura", color = Color.White.copy(alpha = 0.5f), fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
fun GameOverlay(
    frameWidth: Float,
    frameHeight: Float,
    heart: HeartDetector.Detection?,
    heartMode: HeartModeDetection?,
    agentOutput: AgentOutput?
) {
    val scaleX = 1f // Se ajustará en DrawScope
    val scaleY = 1f

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Escalado real
        val scaleX = size.width / frameWidth
        val scaleY = size.height / frameHeight

        // Corazón detectado (pulsante)
        heart?.let { h ->
            val cx = h.x * scaleX
            val cy = h.y * scaleY
            val pulse = (System.currentTimeMillis() % 1000) / 1000f
            val radius = (12f + pulse * 4f).dp.toPx()

            drawCircle(
                color = Color.Yellow.copy(alpha = 0.8f),
                center = Offset(cx, cy),
                radius = radius,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color.Yellow.copy(alpha = 0.3f),
                center = Offset(cx, cy),
                radius = (radius * 1.5f)
            )
            // Coordenadas
            drawText("♥ ${h.x.toInt()},${h.y.toInt()} (${(h.confidence * 100).toInt()}%)",
                Offset(cx + 16, cy - 16),
                color = Color.Yellow,
                fontSize = 12.dp.toPx()
            )
        }

        // Modo del corazón
        heartMode?.let { hm ->
            drawText("Modo: ${hm.mode.name} (${(hm.confidence * 100).toInt()}%)",
                Offset(16.dp.toPx(), 32.dp.toPx()),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.dp.toPx(),
                fontWeight = FontWeight.Bold
            )
        }

        // Acción del agente
        agentOutput?.let { out ->
            val directionColor = when (out.directionName) {
                "NONE" -> Color.Gray
                "UP", "DOWN", "LEFT", "RIGHT" -> MaterialTheme.colorScheme.primary
                else -> Color.White
            }
            drawText("Acción: ${out.directionName}  (Frame ${out.frameNumber})",
                Offset(16.dp.toPx(), size.height - 48.dp.toPx()),
                color = directionColor,
                fontSize = 16.dp.toPx(),
                fontWeight = FontWeight.Bold
            )

            // Zonas seguras (sombra)
            out.safeZones.forEach { zone ->
                val zx = zone.x * scaleX
                val zy = zone.y * scaleY
                drawCircle(
                    color = MaterialTheme.colorScheme.success.copy(alpha = 0.15f),
                    center = Offset(zx, zy),
                    radius = 30.dp.toPx()
                )
            }

            // Peligros rastreados
            out.trackedDangers.forEach { td ->
                val tx = td.x * scaleX
                val ty = td.y * scaleY
                val dangerColor = when (td.type) {
                    DangerType.BONE -> Color.Red
                    DangerType.BLASTER -> Color.Magenta
                    else -> Color.Orange
                }
                drawCircle(
                    color = dangerColor.copy(alpha = 0.6f),
                    center = Offset(tx, ty),
                    radius = 8.dp.toPx()
                )
                // Vector de velocidad
                if (td.vx != 0f || td.vy != 0f) {
                    drawLine(
                        color = dangerColor.copy(alpha = 0.4f),
                        start = Offset(tx, ty),
                        end = Offset(tx + td.vx * 5, ty + td.vy * 5),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }
    }
}

@Composable
fun AgentOutputCard(output: AgentOutput?, controlAvailable: Boolean) {
    output?.let { out ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Decisión del Agente", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .padding(8.dp)
                            .background(
                                if (controlAvailable) MaterialTheme.colorScheme.success else MaterialTheme.colorScheme.error,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (controlAvailable) "CONTROL ACTIVO" else "SOLO OBSERVA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Text("Acción: ${out.directionName}  (Frame ${out.frameNumber})", fontWeight = FontWeight.Bold)
                Text("Corazón: (${out.heartX.toInt()}, ${out.heartY.toInt()})  Modo: ${out.heartMode?.name ?: "?"} (${(out.heartModeConfidence * 100).toInt()}%)")
                Text("Peligros: ${out.trackedDangers.size}  Zonas seguras: ${out.safeZones.size}")
                out.experienceSuggestion?.let {
                    Text("💡 Sugerencia (experiencia): $it  (${out.similarExperiences} exps)", color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@Composable
fun EventsCard(events: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Registro de eventos", fontWeight = FontWeight.Bold)
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            events.takeLast(10).reversed().forEach { event ->
                Text(event, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ==================== TAB: APRENDER ====================

@Composable
fun LearnTab(
    modifier: Modifier,
    dangerDetector: DangerDetector,
    events: List<String>
) {
    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Modo Aprendizaje", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("Graba tus partidas para que la IA aprenda de tus decisiones.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
                Row {
                    androidx.compose.material3.Button(onClick = { /* TODO: start recording */ }) {
                        Text("Iniciar grabación")
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Button(onClick = { /* TODO: stop recording */ }, enabled = false) {
                        Text("Detener")
                    }
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Experiencias guardadas: ${dangerDetector.tracker.count}", fontWeight = FontWeight.Medium)
                Text("Patrones de ataque: ${dangerDetector.tracker.count}", fontWeight = FontWeight.Medium)
            }
        }
        EventsCard(events)
    }
}

// ==================== TAB: ENTRENAR ====================

@Composable
fun TrainTab(
    modifier: Modifier,
    agent: UndertaleAgent,
    events: List<String>
) {
    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Modo Entrenamiento", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("La IA practica y mejora sus estrategias usando experiencias guardadas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
                Row {
                    androidx.compose.material3.Button(onClick = { /* TODO: start training */ }) {
                        Text("Iniciar entrenamiento")
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Button(onClick = { /* TODO: stop training */ }, enabled = false) {
                        Text("Detener")
                    }
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Experiencias en buffer: ${agent.activeDangerCount}", fontWeight = FontWeight.Medium)
            }
        }
        EventsCard(events)
    }
}
