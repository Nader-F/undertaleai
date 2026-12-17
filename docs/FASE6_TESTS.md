# FASE 6 — Tests: Validación en Dispositivo Real

**Estado: PENDIENTE — Requiere instalación manual en Galaxy Tab A9+**

---

## Plan de Pruebas Progresivas

| # | Prueba | Criterio de Éxito | Estado | Evidencia |
|---|--------|-------------------|--------|-----------|
| 6.1 | Instalar app-debug.apk | App aparece en launcher | ⏳ Pendiente | — |
| 6.2 | Instalar Undertale-target24.apk | Juego aparece en launcher | ⏳ Pendiente | — |
| 6.3 | Conceder MediaProjection | Diálogo sistema aceptado, ScreenCaptureService.instance != null | ⏳ Pendiente | — |
| 6.4 | Activar AccessibilityService | GameAccessibilityService.instance != null | ⏳ Pendiente | — |
| 6.5 | Abrir Undertale target24 | Juego inicia, se ve arena | ⏳ Pendiente | — |
| 6.6 | Capturar frames reales | Preview muestra juego, FPS > 0 | ⏳ Pendiente | — |
| 6.7 | Detectar corazón | ♥ detectado, confianza > 0.5 | ⏳ Pendiente | — |
| 6.8 | Detectar arena | Arena detectada, confidence > 0.3 | ⏳ Pendiente | — |
| 6.9 | Detectar peligros | Huesos/blasters detectados | ⏳ Pendiente | — |
| 6.10 | ObjectTracker IDs estables | Mismo ID entre frames consecutivos | ⏳ Pendiente | — |
| 6.11 | CollisionPredictor | Zonas seguras calculadas | ⏳ Pendiente | — |
| 6.12 | Calibrar DPAD | Gestos mueven corazón en juego | ⏳ Pendiente | — |
| 6.13 | Ciclo completo | Captura → visión → decisión → control | ⏳ Pendiente | — |
| 6.14 | Medir métricas | FPS, latencia, RAM, CPU registrados | ⏳ Pendiente | — |

## Métricas a Registrar

| Métrica | Valor Objetivo | Valor Medido | Unidad |
|---------|---------------|--------------|--------|
| FPS captura (equilibrado) | 30 estable | Pendiente | FPS |
| Latencia frame→decisión | < 50 ms | Pendiente | ms |
| RAM usada | < 100 MB | Pendiente | MB |
| CPU promedio | < 15% | Pendiente | % |
| Frames perdidos/min | < 5 | Pendiente | count |
| Temperatura (30 min) | < 40°C | Pendiente | °C |

## Resultados por Prueba

### 6.1-6.2: Instalación
*Pendiente de instalación manual.*

### 6.3: MediaProjection
*Pendiente de prueba en dispositivo.*

### 6.4: AccessibilityService
*Pendiente de prueba en dispositivo.*

### 6.5-6.14: Pipeline Completo
*Pendiente de prueba en dispositivo.*

---

**Nota:** Todos los resultados están pendientes de instalación manual en la Galaxy Tab A9+. No se afirman resultados sin pruebas reales.
