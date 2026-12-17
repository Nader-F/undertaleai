# FASE 8 — Informe: Optimización de Rendimiento

**Estado: IMPLEMENTADO**

---

## Resumen

Se optimizaron los componentes críticos de la aplicación para reducir consumo de RAM y CPU en Galaxy Tab A9+ (4 GB RAM física).

## Optimizaciones Implementadas

### 1. Object Pooling (`performance/ObjectPool.kt`)
- Pool genérico thread-safe para objetos reutilizables (TrackedObject, Danger, Detection, etc.)
- `PrimitiveArrayPool` para reutilización de arrays int[], float[], long[]
- Reduce presión del GC y asignaciones por frame

### 2. ROI (Region of Interest) en Visión
- **HeartDetector**: Solo escanea región ±120px alrededor de última posición conocida; escaneo completo cada 30 frames
- **BoneDetector**: Solo escanea dentro del área de arena + margen de 50px
- **GasterBlasterDetector**: Solo escanea dentro del área de arena + margen de 50px

### 3. Caché de Arena (`ArenaDetector.kt`)
- Arena se cachea entre frames
- Re-detección solo si confidence < 0.3 o cada 30 frames (configurable)
- Arrays reutilizados via pool

### 4. Flood Fill Optimizado (`VisionUtils.kt`)
- `floodFillInt()` versión optimizada para IntArray con límites de región
- Evita asignaciones de arrays temporales

### 5. Frame Rate Limiting (`ScreenCaptureService.kt`)
- Limita captura al FPS configurado (evita procesar frames innecesarios)
- Downscale temprano (resolución configurable, no nativa de pantalla)

### 6. Async Pipeline (`performance/AsyncPipeline.kt`)
- Pipeline por etapas: Visión → Tracking → Predicción → Decisión → Control → UI
- Cada etapa en su propio dispatcher (IO para bitmap, Default para cómputo, Main para control)
- Canales con backpressure (capacity = 4)

### 7. Almacenamiento Eficiente
- JsonStorage usa batch writes (configurable por perfil)
- Object pooling reduce asignaciones

## Perfiles de Rendimiento (`performance/PerformanceProfiles.kt`)

| Parámetro | Ahorro | Equilibrado | Máximo |
|-----------|--------|-------------|--------|
| captureFps | 15 | 30 | 60 |
| captureResolution | 640×480 | 1280×720 | 1920×1080 |
| imageQuality | 50 | 80 | 95 |
| maxMemoryMb | 256 | 512 | 768 |
| reasoningSpeed | FAST | BALANCED | DEEP |
| memoryBudgetMb | 128 | 256 | 384 |
| horizonFrames | 20 | 40 | 60 |
| roiRadius | 80 | 120 | 160 |
| arenaRecheckInterval | 60 | 30 | 10 |
| minArenaConfidence | 0.4 | 0.3 | 0.2 |
| boneBrightThreshold | 210 | 200 | 190 |
| blasterBrightThreshold | 190 | 180 | 170 |
| detectionTileSize | 64 | 32 | 16 |
| experienceBatchSize | 100 | 50 | 10 |

## Métricas Objetivo (Galaxy Tab A9+)

| Métrica | Objetivo (Equilibrado) | Objetivo (Máximo) |
|---------|------------------------|-------------------|
| FPS captura | 30 estable | 60 estable |
| Latencia decisión | < 50 ms | < 30 ms |
| RAM usada | < 100 MB | < 150 MB |
| CPU promedio | < 15% | < 25% |
| Frames perdidos/min | < 5 | < 2 |
| Temperatura (30 min) | < 40°C | < 42°C |

---

**Nota:** Las métricas reales requieren prueba en dispositivo (Fase 6). Los valores objetivos son estimaciones basadas en las optimizaciones implementadas.
