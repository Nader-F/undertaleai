# NEXT_SESSION.md — Punto de continuidad de UndertaleAI

## Dónde estamos

- **Fases 1–5 completadas.**
  - Fases 1–4: código con 150/150 sintéticas PASS (30 UAI + 25 Visión + 21 Predicción + 33 Fase 3 + 41 Fase 4).
  - **Fase 5 COMPLETADA**: compilación 100 % externa en GitHub Actions (ubuntu-latest).
    - **Tablet intacta**: sin JDK, SDK, Gradle, Termux, paquetes, cambios de sistema.
    - APK generado: `artifacts/app-debug.apk` (9.1 MB, v2 signed, targetSdk 36).
    - Tests en CI: **2/2 JUnit PASS** + **150/150 sintéticas PASS**.

- **Fases 7–11 IMPLEMENTADAS** (código escrito, documentación creada):
  - **Fase 7 — Panel de configuración:** SettingsState, SettingsRepository (DataStore), SettingsViewModel, SettingsScreen con 7 tabs (Rendimiento, IA, Juego, Aprendizaje, Internet, Privacidad, Diagnóstico). Integrado en MainActivity.
  - **Fase 8 — Optimización rendimiento:** ObjectPool, PrimitiveArrayPool, AsyncPipeline, PerformanceProfiles (3 perfiles), ROI en detectores, caché de Arena, frame rate limiting en ScreenCaptureService.
  - **Fase 9 — Renovación estética:** Tema Material3 oscuro/claro, paleta Undertale, icono vectorial original, MainScreen con Scaffold + BottomNavigation + GamePreview, animaciones ligeras.
  - **Fase 10 — Arquitectura GameAdapter:** Interfaces modulares (GameAdapter, GameObserver, GameDetector, PlayerTracker, DangerAnalyzer, ObjectiveEvaluator, GameControllerAdapter, ProgressTracker), GameRegistry con auto-registro, UndertaleAdapter que envuelve código existente.
  - **Fase 10 — Agente IA local:** LocalCodeAgent con ModelManager, ContextAnalyzer, CodeGenerator, TestRunner, ChangeLogger. Límites de seguridad (no auto-modificación, no nuevos permisos).
  - **Fase 11 — Investigación web:** WebResearchModule, KnowledgeEntity (Room), KnowledgeDao, KnowledgeDatabase. Buscar, extraer, estructurar conocimiento de juegos nuevos.

- **Fase 6 PENDIENTE:** Integración en dispositivo real (requiere instalación manual de APKs en Galaxy Tab A9+).
- **Fase 12 PENDIENTE (parcial):** Tests en dispositivo, benchmarks reales, APK final.

## Datos clave verificados

- Tablet SM-X210, Android 16 / SDK 36, aarch64, RAM 3,3 GiB (variante 4 GB).
- Espacio libre: 2,8 GB en total.
- Proyecto usa AGP 8.11.1 + Gradle 8.13 + JDK 21 + Kotlin 2.0.20 + SDK 36.
- **Gradle NO funciona en este dispositivo** (error: libnative-platform.so para aarch64). Compilación debe hacerse externamente (GitHub Actions o PC).
- SHA-256 actual de app-debug.apk: `afe21fd26bf2c5f2f702770ef6d1bad005072f5c89f9de38050112a62221a496`
- SHA-256 actual de Undertale-target24.apk: `c45a1019a3e97d300cab4384c205e68ad278e91099eef063e7d7c4a21d86cc90`

## Reglas que siguen vigentes

- No modificar archivos originales del juego (`game.droid`, ZIP).
- No compilar/instalar en la tablet (Fase 6 requiere autorización manual del usuario).
- No entrenar modelos hasta verificar captura y control reales.
- No afirmar funcionamiento real no probado en dispositivo.
- Distinguir claramente: código escrito ≠ compilado y probado en dispositivo.

## Archivos nuevos creados en esta sesión

```
app/src/main/java/com/undertaleai/settings/SettingsState.kt
app/src/main/java/com/undertaleai/settings/SettingsRepository.kt
app/src/main/java/com/undertaleai/settings/SettingsViewModel.kt
app/src/main/java/com/undertaleai/ui/SettingsScreen.kt
app/src/main/java/com/undertaleai/ui/MainScreen.kt
app/src/main/java/com/undertaleai/ui/Type.kt
app/src/main/java/com/undertaleai/performance/ObjectPool.kt
app/src/main/java/com/undertaleai/performance/AsyncPipeline.kt
app/src/main/java/com/undertaleai/performance/PerformanceProfiles.kt
app/src/main/java/com/undertaleai/game/GameAdapter.kt
app/src/main/java/com/undertaleai/game/GameRegistry.kt
app/src/main/java/com/undertaleai/game/undertale/UndertaleAdapter.kt
app/src/main/java/com/undertaleai/agent/local/LocalCodeAgent.kt
app/src/main/java/com/undertaleai/research/WebResearchModule.kt
app/src/main/java/com/undertaleai/research/KnowledgeEntity.kt
app/src/main/java/com/undertaleai/research/KnowledgeDao.kt
app/src/main/java/com/undertaleai/research/KnowledgeDatabase.kt
```

## Archivos modificados

```
app/build.gradle.kts          → DataStore, Room, Coroutines, Serialization, KSP
app/src/main/AndroidManifest.xml → permiso INTERNET, icono launcher
app/src/main/res/values/themes.xml → Tema Material3 oscuro/claro
app/src/main/res/values/colors.xml → Paleta Undertale (nuevo)
app/src/main/res/drawable/ic_launcher.xml → Icono vectorial (nuevo)
app/src/main/res/drawable/ic_launcher_round.xml → Icono vectorial redondo (nuevo)
app/src/main/java/com/undertaleai/MainActivity.kt → Integración SettingsScreen + MainScreen
app/src/main/java/com/undertaleai/vision/HeartDetector.kt → ROI, pooling
app/src/main/java/com/undertaleai/vision/ArenaDetector.kt → Caché, pooling
app/src/main/java/com/undertaleai/vision/BoneDetector.kt → ROI arena, pooling
app/src/main/java/com/undertaleai/vision/GasterBlasterDetector.kt → ROI arena, pooling
app/src/main/java/com/undertaleai/vision/VisionUtils.kt → floodFillInt optimizado
app/src/main/java/com/undertaleai/vision/DangerDetector.kt → ROI peligros, calibración
app/src/main/java/com/undertaleai/capture/ScreenCaptureService.kt → FPS limit, downscale
app/src/main/java/com/undertaleai/prediction/CollisionPredictor.kt → HORIZON_FRAMES mutable
```

## Documentación creada

```
docs/FASE6_INFORME.md, docs/FASE6_TESTS.md
docs/FASE7_INFORME.md, docs/FASE8_INFORME.md, docs/FASE9_INFORME.md
docs/FASE10_INFORME.md, docs/FASE11_INFORME.md, docs/FASE12_INFORME.md
docs/FASE12_TESTS.md, docs/ARCHITECTURE.md, docs/DESIGN_TOKENS.md
```

## Próxima acción

**Fase 6 — Instalar APKs manualmente en Galaxy Tab A9+ y validar pipeline real.** Requiere autorización explícita del usuario para instalar app-debug.apk y Undertale-target24.apk, conceder MediaProjection + AccessibilityService, y ejecutar pruebas progresivas.
