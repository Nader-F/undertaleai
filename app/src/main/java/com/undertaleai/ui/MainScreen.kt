@file:OptIn(ExperimentalMaterial3Api::class)

package com.undertaleai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.undertaleai.ai.UndertaleAgent
import com.undertaleai.ai.UndertaleAgent.AgentOutput
import com.undertaleai.capture.CaptureFrame
import com.undertaleai.capture.ScreenCaptureService
import com.undertaleai.control.GameController
import com.undertaleai.settings.SettingsViewModel
import com.undertaleai.vision.DangerDetector
import com.undertaleai.vision.HeartDetector
import com.undertaleai.vision.HeartMode

/**
 * Pantalla principal con tres pestañas: JUGAR, APRENDER, ENTRENAR.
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
    var fps by remember { mutableStateOf(0f) }
    var latency by remember { mutableStateOf(0.0) }
    var frames by remember { mutableStateOf(0L) }
    var heart by remember { mutableStateOf<HeartDetector.Detection?>(null) }
    var events by remember { mutableStateOf(listOf<String>()) }
    var agentOutput by remember { mutableStateOf<AgentOutput?>(null) }
    var controlAvailable by remember { mutableStateOf(false) }

    fun log(msg: String) {
        events = (events + msg).takeLast(50)
    }

    Scaffold(
        topBar = {
            if (!showSettings) {
                TopAppBar(
                    title = { Text("UNDERTALE AI", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(
                                imageVector = Icons.Settings,
                                contentDescription = "Configuración"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Agente autónomo · Android 16 · sin root", fontSize = 12.sp, color = Color.Gray)

            Spacer(Modifier.height(8.dp))

            Text(
                "Modo: " + when (selectedTab) {
                    0 -> "JUGAR"
                    1 -> "APRENDER"
                    else -> "ENTRENAR"
                },
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Conectado: $connected  FPS: $fps  Latencia: ${latency.toString()}ms  Frames: $frames",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Corazón: " + if (heart != null) "${heart?.x?.toInt()}, ${heart?.y?.toInt()}" else "No detectado",
                fontSize = 12.sp,
                color = if (heart != null) Color.Green else Color.Gray
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Acciones rastreadas: ${agentOutput?.trackedDangers?.size ?: 0}  Zonas seguras: ${agentOutput?.safeZones?.size ?: 0}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            Text("Registro de eventos", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            events.takeLast(8).forEach {
                Text(it, fontSize = 11.sp, color = Color.Gray)
            }

            Spacer(Modifier.height(16.dp))

            if (showSettings) {
                SettingsScreen(onBack = { showSettings = false }, viewModel = settingsViewModel)
            }
        }
    }
}
