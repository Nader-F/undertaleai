package com.undertaleai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Menu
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.undertaleai.R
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
import androidx.compose.foundation.clickable
import androidx.compose.material3.Menu

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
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

    Column(Modifier.fillMaxSize()) {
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

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            onTabClick = { selectedTab = it },
            tabs = tabs.map { tab ->
                { Tab(text = { Text(tab.title) }, icon = { Icon(tab.icon, "") }) }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            divider = { androidx.compose.material3.Divider(color = MaterialTheme.colorScheme.outlineVariant) }
        )

        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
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

// ==================== ITEM DE TAB ====================

@Immutable
data class TabItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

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
    val Memory = androidx.compose.material.icons.filled.Memory
    val Storage = androidx.compose.material.icons.filled.Storage
    val Wifi = androidx.compose.material.icons.filled.Wifi
    val Language = androidx.compose.material.icons.filled.Language
    val Build = IconBuild
    val Settings = IconSettings
    val ArrowDropDown = IconArrowDropDown
}

// ==================== PANEL: RENDIMIENTO ====================

@Composable
fun PerformanceSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    ScrollableColumn {
        SettingsSection("Captura de pantalla") {
            SettingRow(
                label = "FPS de captura",
                description = "Frames por segundo de captura (10-60)",
                control = {
                    Slider(
                        value = settings.captureFps.toFloat(),
                        onValueChange = { viewModel.setCaptureFps(it.roundToInt()) },
                        valueRange = 10f..60f,
                        steps = 10
                    )
                },
                valueText = "${settings.captureFps} FPS"
            )

            SettingRow(
                label = "Resolución de captura",
                description = "Resolución del frame capturado",
                control = {
                    ResolutionDropdown(
                        selected = settings.captureResolution,
                        onClick = { viewModel.setCaptureResolution(it) }
                    )
                }
            )

            SettingRow(
                label = "Calidad de imagen",
                description = "Compresión JPEG (10-100)",
                control = {
                    Slider(
                        value = settings.imageQuality.toFloat(),
                        onValueChange = { viewModel.setImageQuality(it.roundToInt()) },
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
                    EnumDropdown(
                        selected = settings.cpuThrottle,
                        onClick = { viewModel.setCpuThrottle(it) },
                        labels = mapOf(
                            CpuThrottle.POWER_SAVE to "Ahorro de energía",
                            CpuThrottle.BALANCED to "Equilibrado",
                            CpuThrottle.PERFORMANCE to "Máximo rendimiento"
                        )
                    )
                }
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

        SettingsSection("Acciones") {
            ActionRow(
                label = "Ejecutar benchmark",
                description = "Mide FPS, latencia, memoria y CPU durante 60s",
                icon = Icons.PlayArrow,
                onClick = { /* TODO: lanzar benchmark */ }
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
    ScrollableColumn {
        SettingsSection("Modelo activo") {
            SettingRow(
                label = "Modelo de IA",
                description = "Motor de decisión utilizado",
                control = {
                    Text(settings.activeModel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )

            SettingRow(
                label = "Tamaño de contexto",
                description = "Tokens de contexto para modelos LLM (512-8192)",
                control = {
                    Slider(
                        value = settings.contextSize.toFloat(),
                        onValueChange = { viewModel.setContextSize(it.toInt()) },
                        valueRange = 512f..8192f,
                        steps = 10
                    )
                },
                valueText = "${settings.contextSize} tokens"
            )
        }

        SettingsSection("Comportamiento") {
            SettingRow(
                label = "Velocidad de razonamiento",
                description = "Profundidad vs rapidez de decisión",
                control = {
                    Text(settings.reasoningSpeed.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )

            SettingRow(
                label = "Presupuesto de memoria IA",
                description = "MB reservados para modelo local (64-512)",
                control = {
                    Slider(
                        value = settings.memoryBudgetMb.toFloat(),
                        onValueChange = { viewModel.setMemoryBudgetMb(it.roundToInt()) },
                        valueRange = 64f..512f,
                        steps = 6
                    )
                },
                valueText = "${settings.memoryBudgetMb} MB"
            )
        }

        SettingsSection("Acciones") {
            ActionRow(
                label = "Descargar modelo local",
                description = "Descarga CodeQwen 1.5B Q4_K_M (~1.4 GB)",
                icon = Icons.Download,
                onClick = { /* TODO: descargar modelo */ }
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
    ScrollableColumn {
        SettingsSection("Juego seleccionado") {
            SettingRow(
                label = "Juego",
                description = "Juego al que se conecta la IA",
                control = {
                    // TODO: obtener lista de GameRegistry
                    Text("Undertale (hardcoded)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )

            SettingRow(
                label = "Perfil de juego",
                description = "Configuración específica para este juego",
                control = {
                    Text(settings.gameProfile, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )
        }

        SettingsSection("Detección y control") {
            SettingRow(
                label = "Método de detección",
                description = "Cómo observa la IA el estado del juego",
                control = {
                    Text(settings.detectionMethod.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )

            SettingRow(
                label = "Esquema de control",
                description = "Tipo de entrada táctil simulada",
                control = {
                    Text(settings.controlScheme.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )
        }

        SettingsSection("Calibración") {
            ActionRow(
                label = "Calibrar cruceta táctil",
                description = "Ajusta posición y radio de la DPAD en pantalla",
                icon = Icons.Default.Build,
                onClick = { /* TODO: abrir calibración */ }
            )
            ActionRow(
                label = "Auto-detectar juego",
                description = "Busca juego instalado compatible",
                icon = Icons.Info,
                onClick = { /* TODO: auto-detect */ }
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
    ScrollableColumn {
        SettingsSection("Aprendizaje automático") {
            SettingRow(
                label = "Aprendizaje automático",
                description = "La IA aprende de sus experiencias (requiere control real verificado)",
                control = {
                    Switch(
                        checked = settings.autoLearning,
                        onCheckedChange = { viewModel.setAutoLearning(it) }
                    )
                }
            )

            SettingRow(
                label = "Memoria persistente",
                description = "Guarda experiencias entre sesiones",
                control = {
                    Switch(
                        checked = settings.persistentMemory,
                        onCheckedChange = { viewModel.setPersistentMemory(it) }
                    )
                }
            )
        }

        SettingsSection("Frecuencia de guardado") {
            SettingRow(
                label = "Guardar experiencias",
                description = "Cada cuántos frames persistir a disco",
                control = {
                    Text(settings.saveFrequency.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )

            SettingRow(
                label = "Retención de experiencias",
                description = "Días antes de purgar experiencias antiguas (1-365)",
                control = {
                    Slider(
                        value = settings.experienceRetentionDays.toFloat(),
                        onValueChange = { viewModel.setExperienceRetentionDays(it.toInt()) },
                        valueRange = 1f..365f,
                        steps = 10
                    )
                },
                valueText = "${settings.experienceRetentionDays} días"
            )
        }

        SettingsSection("Gestión de datos") {
            ActionRow(
                label = "Exportar experiencias",
                description = "Genera JSON/CSV con todas las experiencias guardadas",
                icon = Icons.Download,
                onClick = { /* TODO: exportar */ }
            )
            ActionRow(
                label = "Limpiar memoria",
                description = "Elimina todas las experiencias y patrones guardados",
                icon = Icons.Warning,
                onClick = { /* TODO: confirmar y limpiar */ }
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
    ScrollableColumn {
        SettingsSection("Investigación web") {
            SettingRow(
                label = "Activar investigación web",
                description = "Permite a la IA buscar información de juegos en Internet",
                control = {
                    Switch(
                        checked = settings.webResearchEnabled,
                        onCheckedChange = { viewModel.setWebResearchEnabled(it) }
                    )
                }
            )

            SettingRow(
                label = "Límite de datos por día",
                description = "Máximo MB de descarga diaria (10-500)",
                control = {
                    Slider(
                        value = settings.dataLimitMbPerDay.toFloat(),
                        onValueChange = { viewModel.setDataLimitMbPerDay(it.toInt()) },
                        valueRange = 10f..500f,
                        steps = 10
                    )
                },
                valueText = "${settings.dataLimitMbPerDay} MB/día"
            )

            SettingRow(
                label = "Solo WiFi",
                description = "Solo investigar cuando hay conexión WiFi",
                control = {
                    Switch(
                        checked = settings.wifiOnly,
                        onCheckedChange = { viewModel.setWifiOnly(it) }
                    )
                }
            )
        }

        SettingsSection("Dominios permitidos") {
            SettingRow(
                label = "Lista de dominios",
                description = "Dominios autorizados para investigación (uno por línea)",
                control = {
                    Text("wikipedia.org\nfandom.com\ngithub.com\nreddit.com\nsteamcommunity.com",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }

        SettingsSection("Consumo actual") {
            ActionRow(
                label = "Ver consumo de hoy",
                description = "Muestra MB descargados en las últimas 24h",
                icon = Icons.Info,
                onClick = { /* TODO: mostrar consumo */ }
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
    ScrollableColumn {
        SettingsSection("Permisos concedidos") {
            PermissionRow("Captura de pantalla (MediaProjection)", "Requerido para ver el juego")
            PermissionRow("Accesibilidad (AccessibilityService)", "Requerido para controlar el juego")
            PermissionRow("Internet", "Requerido para investigación web")
            PermissionRow("Almacenamiento", "Requerido para guardar experiencias y logs")
        }

        SettingsSection("Política de datos") {
            Text(
                "• Los datos de juego (experiencias, patrones) se guardan SOLO localmente en el almacenamiento interno de la app.\n" +
                "• La investigación web SOLO usa dominios autorizados y respeta el límite de datos.\n" +
                "• No se envían datos personales, credenciales ni claves API a servidores externos.\n" +
                "• El modelo local (si se usa) se ejecuta 100% en el dispositivo.\n" +
                "• Puedes eliminar todos los datos locales en cualquier momento.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsSection("Acciones") {
            ActionRow(
                label = "Abrir ajustes de permisos del sistema",
                description = "Gestiona permisos en Ajustes de Android",
                icon = Icons.Settings,
                onClick = { /* TODO: intent a settings */ }
            )
            ActionRow(
                label = "Eliminar todos los datos locales",
                description = "Borra experiencias, patrones, logs y configuración",
                icon = Icons.Warning,
                onClick = { /* TODO: confirmar y borrar */ }
            )
        }
    }
}

// ==================== PANEL: DIAGNÓSTICO ====================

@Composable
fun DiagnosticsSettingsPanel(
    settings: SettingsState,
    viewModel: SettingsViewModel
) {
    ScrollableColumn {
        SettingsSection("Overlays en pantalla") {
            SettingRow(
                label = "Mostrar FPS",
                description = "Overlay con FPS de captura y decisión",
                control = {
                    Switch(
                        checked = settings.showFpsOverlay,
                        onCheckedChange = { viewModel.setShowFpsOverlay(it) }
                    )
                }
            )

            SettingRow(
                label = "Mostrar latencia",
                description = "Overlay con latencia frame→decisión→gesto",
                control = {
                    Switch(
                        checked = settings.showLatencyOverlay,
                        onCheckedChange = { viewModel.setShowLatencyOverlay(it) }
                    )
                }
            )
        }

        SettingsSection("Logging") {
            SettingRow(
                label = "Nivel de log",
                description = "Verbosity de logs internos",
                control = {
                    Text(settings.logLevel.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            )
        }

        SettingsSection("Estado de módulos") {
            ModuleStatusRow("Captura (MediaProjection)", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Visión (Heart/Arena/Bone/Blaster)", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Tracking (ObjectTracker)", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Predicción (CollisionPredictor)", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Decisión (DeterministicController)", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Control (AccessibilityService)", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Telemetría UAI", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Aprendizaje (ReinforcementPrep)", ModuleStatus.UNKNOWN)
            ModuleStatusRow("Almacenamiento (JsonStorage)", ModuleStatus.UNKNOWN)
        }

        SettingsSection("Pruebas") {
            ActionRow(
                label = "Ejecutar auto-test completo",
                description = "Corre validaciones sintéticas en dispositivo (150+ tests)",
                icon = Icons.PlayArrow,
                onClick = { /* TODO: lanzar tests */ }
            )
            ActionRow(
                label = "Exportar log completo",
                description = "Genera ZIP con logs, configuración y métricas",
                icon = Icons.Download,
                onClick = { /* TODO: exportar log */ }
            )
        }
    }
}

// ==================== COMPONENTES REUTILIZABLES ====================

@Composable
fun ScrollableColumn(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        content()
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Column(Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
fun SettingRow(
    label: String,
    description: String,
    control: @Composable () -> Unit,
    valueText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, fontWeight = FontWeight.Medium)
            Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            control()
            valueText?.let {
                Text(it, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ActionRow(
    label: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, fontWeight = FontWeight.Medium)
            Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun PermissionRow(name: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(name, fontWeight = FontWeight.Medium)
            Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.material3.Checkbox(
            checked = true,
            onCheckedChange = { /* no editable desde aquí */ },
            colors = androidx.compose.material3.CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary
            )
        )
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
            androidx.compose.foundation.shape.CircleShape(
                modifier = Modifier.size(8.dp),
                color = color
            )
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
        }
    }
}
