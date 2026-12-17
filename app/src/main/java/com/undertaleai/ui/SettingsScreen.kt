package com.undertaleai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextField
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
import com.undertaleai.settings.CpuThrottle
import com.undertaleai.settings.DetectionMethod
import com.undertaleai.settings.LogLevel
import com.undertaleai.settings.ModuleStatus
import com.undertaleai.settings.ReasoningSpeed
import com.undertaleai.settings.Resolution
import com.undertaleai.settings.SaveFrequency
import com.undertaleai.settings.SettingsState
import com.undertaleai.settings.SettingsViewModel
import com.undertaleai.settings.ControlScheme
import androidx.compose.material.icons.filled.ArrowBack as IconArrowBack
import androidx.compose.material.icons.filled.Restore as IconRestore
import androidx.compose.material.icons.filled.PlayArrow as IconPlayArrow
import androidx.compose.material.icons.filled.School as IconSchool
import androidx.compose.material.icons.filled.Public as IconPublic
import androidx.compose.material.icons.filled.Security as IconSecurity
import androidx.compose.material.icons.filled.BugReport as IconBugReport
import androidx.compose.material.icons.filled.Speed as IconSpeed
import androidx.compose.material.icons.filled.Psychology as IconPsychology
import androidx.compose.material.icons.filled.SportsEsports as IconSportsEsports
import androidx.compose.material.icons.filled.Download as IconDownload
import androidx.compose.material.icons.filled.Info as IconInfo
import androidx.compose.material.icons.filled.CheckCircle as IconCheckCircle
import androidx.compose.material.icons.filled.Warning as IconWarning
import androidx.compose.material.icons.filled.Error as IconError
import androidx.compose.material.icons.filled.Memory as IconMemory
import androidx.compose.material.icons.filled.Storage as IconStorage
import androidx.compose.material.icons.filled.Wifi as IconWifi
import androidx.compose.material.icons.filled.Language as IconLanguage
import androidx.compose.material.icons.filled.Build as IconBuild
import androidx.compose.material.icons.filled.Settings as IconSettings
import androidx.compose.material.icons.filled.ArrowDropDown as IconArrowDropDown

object Icons {
    val Speed = IconSpeed
    val Psychology = IconPsychology
    val SportsEsports = IconSportsEsports
    val School = IconSchool
    val Public = IconPublic
    val Security = IconSecurity
    val BugReport = IconBugReport
    val ArrowBack = IconArrowBack
    val Restore = IconRestore
    val PlayArrow = IconPlayArrow
    val Download = IconDownload
    val Info = IconInfo
    val CheckCircle = IconCheckCircle
    val Warning = IconWarning
    val Error = IconError
    val Memory = IconMemory
    val Storage = IconStorage
    val Wifi = IconWifi
    val Language = IconLanguage
    val Build = IconBuild
    val Settings = IconSettings
    val ArrowDropDown = IconArrowDropDown
}

@Immutable
data class TabItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }

    val tabs = listOf(
        TabItem("Rendimiento", Icons.Speed),
        TabItem("IA", Icons.Psychology),
        TabItem("Juego", Icons.SportsEsports),
        TabItem("Aprendizaje", Icons.School),
        TabItem("Internet", Icons.Public),
        TabItem("Privacidad", Icons.Security),
        TabItem("Diagnóstico", Icons.BugReport)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Configuración") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.ArrowBack, contentDescription = "Volver")
                }
            },
            actions = {
                IconButton(onClick = { viewModel.resetToDefaults() }) {
                    Icon(Icons.Restore, contentDescription = "Restaurar valores por defecto")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        )

        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                0 -> PerformanceSettingsPanel(settings, viewModel)
                1 -> AiSettingsPanel(settings, viewModel)
                2 -> GameSettingsPanel(settings, viewModel)
                3 -> LearningSettingsPanel(settings, viewModel)
                4 -> InternetSettingsPanel(settings, viewModel)
                5 -> PrivacySettingsPanel(settings, viewModel)
                6 -> DiagnosticsSettingsPanel(settings, viewModel)
            }
        }
    }
}

// ==================== PANEL: RENDIMIENTO ====================

@Composable
fun PerformanceSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSection("Captura de pantalla") {
            SettingRow(
                label = "FPS de captura",
                description = "Frames por segundo de captura (10-60)",
                control = {
                    Slider(
                        value = settings.captureFps.toFloat(),
                        onValueChange = { viewModel.setCaptureFps(it.toInt()) },
                        valueRange = 10f..60f,
                        steps = 10
                    )
                },
                valueText = "${settings.captureFps} FPS"
            )

            SettingRow(
                label = "Resolución de captura",
                description = "Resolución de la captura de pantalla",
                control = {
                    Slider(
                        value = when (settings.captureResolution) {
                            Resolution.HD720 -> 1f
                            Resolution.HD1080 -> 2f
                            Resolution.CUSTOM -> 3f
                        },
                        onValueChange = { },
                        valueRange = 1f..3f,
                        steps = 2
                    )
                },
                valueText = settings.captureResolution.name
            )

            SettingRow(
                label = "Calidad de imagen",
                description = "Compresión JPEG (10-100)",
                control = {
                    Slider(
                        value = settings.imageQuality.toFloat(),
                        onValueChange = { viewModel.setImageQuality(it.toInt()) },
                        valueRange = 10f..100f,
                        steps = 9
                    )
                },
                valueText = "${settings.imageQuality}%"
            )
        }

        SettingsSection("Rendimiento del sistema") {
            SettingRow(
                label = "Perfil de CPU",
                description = "Balance entre rendimiento y batería",
                control = {
                    Slider(
                        value = when (settings.cpuThrottle) {
                            CpuThrottle.POWER_SAVE -> 0f
                            CpuThrottle.BALANCED -> 1f
                            CpuThrottle.PERFORMANCE -> 2f
                        },
                        onValueChange = { },
                        valueRange = 0f..2f,
                        steps = 2
                    )
                },
                valueText = settings.cpuThrottle.name
            )

            SettingRow(
                label = "Límite de memoria RAM",
                description = "Máximo MB que puede usar la app (128-1024)",
                control = {
                    Slider(
                        value = settings.maxMemoryMb.toFloat(),
                        onValueChange = { viewModel.setMaxMemoryMb(it.toInt()) },
                        valueRange = 128f..1024f,
                        steps = 9
                    )
                },
                valueText = "${settings.maxMemoryMb} MB"
            )
        }
    }
}

// ==================== PANEL: IA ====================

@Composable
fun AiSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSection("Modelo de IA") {
            SettingRow(
                label = "Modelo activo",
                description = "Modelo de IA utilizado para decisiones",
                control = {
                    Slider(
                        value = if (settings.activeModel == "deterministic") 0f else 1f,
                        onValueChange = { },
                        valueRange = 0f..1f,
                        steps = 1
                    )
                },
                valueText = settings.activeModel
            )

            SettingRow(
                label = "Velocidad de razonamiento",
                description = "Profundidad de análisis de la IA",
                control = {
                    Slider(
                        value = when (settings.reasoningSpeed) {
                            ReasoningSpeed.FAST -> 0f
                            ReasoningSpeed.BALANCED -> 1f
                            ReasoningSpeed.DEEP -> 2f
                        },
                        onValueChange = { },
                        valueRange = 0f..2f,
                        steps = 2
                    )
                },
                valueText = settings.reasoningSpeed.name
            )
        }
    }
}

// ==================== PANEL: JUEGO ====================

@Composable
fun GameSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSection("Configuración de juego") {
            SettingRow(
                label = "Juego seleccionado",
                description = "ID del juego actualmente seleccionado",
                control = {
                    TextField(
                        value = settings.selectedGameId,
                        onValueChange = { viewModel.setSelectedGameId(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                valueText = ""
            )
        }
    }
}

// ==================== PANEL: APRENDIZAJE ====================

@Composable
fun LearningSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSection("Configuración de aprendizaje") {
            SettingRow(
                label = "Aprendizaje automático",
                description = "Permitir que la IA aprenda de la experiencia",
                control = {
                    Switch(
                        checked = settings.autoLearning,
                        onCheckedChange = { viewModel.setAutoLearning(it) }
                    )
                },
                valueText = ""
            )

            SettingRow(
                label = "Memoria persistente",
                description = "Guardar experiencias entre sesiones",
                control = {
                    Switch(
                        checked = settings.persistentMemory,
                        onCheckedChange = { viewModel.setPersistentMemory(it) }
                    )
                },
                valueText = ""
            )
        }
    }
}

// ==================== PANEL: INTERNET ====================

@Composable
fun InternetSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSection("Configuración de internet") {
            SettingRow(
                label = "Investigación web",
                description = "Permitir investigación de juegos en internet",
                control = {
                    Switch(
                        checked = settings.webResearchEnabled,
                        onCheckedChange = { viewModel.setWebResearchEnabled(it) }
                    )
                },
                valueText = ""
            )

            SettingRow(
                label = "Límite de datos (MB/día)",
                description = "Límite de datos móviles por día",
                control = {
                    Slider(
                        value = settings.dataLimitMbPerDay.toFloat(),
                        onValueChange = { viewModel.setDataLimitMbPerDay(it.toInt()) },
                        valueRange = 10f..500f,
                        steps = 10
                    )
                },
                valueText = "${settings.dataLimitMbPerDay} MB"
            )

            SettingRow(
                label = "Solo Wi-Fi",
                description = "Usar investigación solo en Wi-Fi",
                control = {
                    Switch(
                        checked = settings.wifiOnly,
                        onCheckedChange = { viewModel.setWifiOnly(it) }
                    )
                },
                valueText = ""
            )
        }
    }
}

// ==================== PANEL: PRIVACIDAD ====================

@Composable
fun PrivacySettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSection("Permisos concedidos") {
            Text("Permisos: ${settings.grantedPermissions.size}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ==================== PANEL: DIAGNÓSTICO ====================

@Composable
fun DiagnosticsSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsSection("Diagnóstico") {
            SettingRow(
                label = "Mostrar FPS",
                description = "Mostrar overlay de FPS en pantalla",
                control = {
                    Switch(
                        checked = settings.showFpsOverlay,
                        onCheckedChange = { viewModel.setShowFpsOverlay(it) }
                    )
                },
                valueText = ""
            )

            SettingRow(
                label = "Mostrar latencia",
                description = "Mostrar overlay de latencia en pantalla",
                control = {
                    Switch(
                        checked = settings.showLatencyOverlay,
                        onCheckedChange = { viewModel.setShowLatencyOverlay(it) }
                    )
                },
                valueText = ""
            )

            SettingRow(
                label = "Nivel de log",
                description = "Nivel mínimo de mensajes de log",
                control = {
                    Slider(
                        value = when (settings.logLevel) {
                            LogLevel.DEBUG -> 0f
                            LogLevel.INFO -> 1f
                            LogLevel.WARN -> 2f
                            LogLevel.ERROR -> 3f
                        },
                        onValueChange = { },
                        valueRange = 0f..3f,
                        steps = 3
                    )
                },
                valueText = settings.logLevel.name
            )
        }
    }
}

// ==================== COMPONENTES COMPARTIDOS ====================

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        content()
    }
}

@Composable
fun SettingRow(
    label: String,
    description: String,
    control: @Composable () -> Unit,
    valueText: String = ""
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontWeight = FontWeight.Medium)
                Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(modifier = Modifier.weight(1f)) {
                control()
                if (valueText.isNotEmpty()) {
                    Text(valueText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ModuleStatusRow(name: String, status: ModuleStatus) {
    val (color, text) = when (status) {
        ModuleStatus.RUNNING -> MaterialTheme.colorScheme.primary to "ACTIVO"
        ModuleStatus.DEGRADED -> MaterialTheme.colorScheme.tertiary to "DEGRADADO"
        ModuleStatus.FAILED -> MaterialTheme.colorScheme.error to "FALLO"
        ModuleStatus.INITIALIZING -> MaterialTheme.colorScheme.secondary to "INICIANDO"
        else -> MaterialTheme.colorScheme.onSurfaceVariant to "DESCONOCIDO"
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(name, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.size(8.dp),
                shape = RoundedCornerShape(4.dp),
                color = color
            )
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
        }
    }
}
