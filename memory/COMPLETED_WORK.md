# COMPLETED_WORK.md
# Trabajo Completado — UndertaleAI

## Fase 1 — Auditoría (Solo Lectura)

### Objetivo
Examinar el ZIP de análisis, game.droid, herramientas disponibles, archivos GML/JSON, códec Python, y discrepancias de direcciones de funciones. Sin modificar ningún archivo.

### Archivos Examinados
- ZIP `Undertale ai.zip` (34.782 bytes, 13 archivos): corazon.gml, sans_control.gml, sans_proyectiles.gml, dano_genericos.gml, scripts_prioritarios.gml, hazards.json, sans_attack_catalog.json, uai_beginstep.gml, uai_draw.gml, uai_s16.gml, uai_haz.gml, uai_codec.py
- `game.droid` (58.306.672 bytes): GameMaker FORM/GEN8, bytecode 0x0F01, SHA-256 verificado: e2b64fd9…dfc4e7

### Resultados
- Cabecera FORM/GEN8 confirmada. Bytecode 15 (0x0F01).
- Secciones localizadas: CODE (0x6f9364–0xa51984), VARI, STRG, TXTR, AUDO.
- Discrepancia de direcciones documentadas vs GML: ambas apuntan a bytecode distinto dentro de CODE. Se usaron las direcciones de los GML (verificadas contra el binario actual).
- Protocolo UAI: header 25 palabras + 7 palabras/peligro, CRC16-CCITT, máximo 32 peligros.

### Estado
✓ Completado. Sin modificar archivos originales.

## Fase 2 — Construcción del Proyecto (Sin Compilación)

### Objetivo
Crear el proyecto Android UndertaleAI con arquitectura modular, implementar núcleo de telemetría UAI, pruebas sintéticas, y documentación.

### Archivos Creados
- settings.gradle.kts, build.gradle.kts, gradle.properties
- app/build.gradle.kts, AndroidManifest.xml
- app/src/main/res/values/strings.xml, themes.xml
- app/src/main/res/xml/accessibility_service_config.xml
- app/src/main/java/com/undertaleai/MainActivity.kt
- app/src/main/java/com/undertaleai/capture/CaptureFrame.kt, ScreenCaptureService.kt
- app/src/main/java/com/undertaleai/core/telemetry/Crc16.kt, UaiDecoder.kt, UaiEncoder.kt, UaiHeader.kt, UaiHazard.kt, UaiPacket.kt
- app/src/test/java/com/undertaleai/core/telemetry/Crc16Test.kt, UaiDecoderTest.kt
- docs/PROTOCOLO_UAI.md, docs/ESTADO.md

### Pruebas Sintéticas
- `tools/validate_uai_protocol.py`: 30/30 PASS (ida/vuelta 0/1/32 hazards, offsets, rechazos de magic/CRC/>32 hazards, detección de origen automática)

### Estado
✓ Completado. No se compiló APK. No se instaló SDK.

## Fase 2.5 — Auditoría Técnica y Validación (Sin Compilar)

### Objetivo
Auditar el proyecto existente, verificar protocolo UAI, validar visión artificial con pruebas sintéticas, validar predicción y decisiones, preparar pruebas futuras para APK.

### Archivos Creados/Modificados
- `tools/validate_vision_synthetic.py` (nuevo)
- `tools/validate_prediction_and_decision.py` (reemplazado con versión ampliada)
- `docs/AUDITORIA_FASE2_5.md` (nuevo, reemplaza borrador anterior)
- `tools/TEST_PLAN_APK.md` (nuevo)

### Resultados de Pruebas
- Protocolo UAI: 30/30 PASS
- Visión (Heart, Arena, Bone, Blaster, DangerDetector): 25/25 PASS
- Predicción/Decisión (multipeligro, colisión, zonas seguras, clamp): 21/21 PASS
- Total Fase 2.5: 76/76 PASS

### Hallazgo Crítico
El protocolo UAI NO está integrado en Undertale original. Requiere inyección de GML en copia de game.droid.

### Estado
✓ Completado. Sin compilación.

## Fase 3 — Mejoras de Visión, Tracking, Modo del Corazón y Predicción

### Objetivo
Implementar seguimiento temporal de objetos, reconocimiento de modos del corazón, calibración de detectores, predictor mejorado con tracking, controlador consciente de modos, integración completa en UndertaleAgent.

### Archivos Creados
- app/src/main/java/com/undertaleai/vision/VisionUtils.kt (nuevo)
- app/src/main/java/com/undertaleai/vision/HeartModeDetector.kt (nuevo)
- app/src/main/java/com/undertaleai/vision/tracking/ObjectTracker.kt (nuevo)
- tools/validate_fase3_complete.py (nuevo)

### Archivos Modificados
- app/src/main/java/com/undertaleai/vision/DangerDetector.kt (reescrito: tracking, modo, calibración)
- app/src/main/java/com/undertaleai/vision/HeartDetector.kt (umbrales mutables)
- app/src/main/java/com/undertaleai/vision/ArenaDetector.kt (umbrales mutables)
- app/src/main/java/com/undertaleai/vision/BoneDetector.kt (usa VisionUtils, sin duplicación)
- app/src/main/java/com/undertaleai/vision/GasterBlasterDetector.kt (usa VisionUtils, sin duplicación)
- app/src/main/java/com/undertaleai/prediction/CollisionPredictor.kt (tracking, gravedad, urgencia)
- app/src/main/java/com/undertaleai/ai/DeterministicController.kt (modo-aware, zonas seguras)
- app/src/main/java/com/undertaleai/ai/UndertaleAgent.kt (integración completa)
- docs/ESTADO.md (actualizado)
- docs/AUDITORIA_FASE2_5.md (actualizado)

### Resultados de Pruebas
- Fase 3 completa: 33/33 PASS (tracker, modo del corazón, predictor, controlador, integración)
- Total acumulado: 109/109 PASS

### Limitaciones Documentadas
- BoneDetector: cuadrados blancos grandes son falsos positivos.
- GasterBlasterDetector: rayo largo diluye fill ratio.

### Estado
✓ Completado. Sin compilación.

## Fase 4 — Aprendizaje y Autonomía (En Progreso)

### Objetivo
Sistema persistente de experiencias, registro de estados/movimientos/peligros/decisiones/resultados/confianza, aprendizaje basado en recompensas con umbral de confianza, reconocimiento de patrones de ataques, comparación de decisiones alternativas, integración en UndertaleAgent.

### Archivos Modificados (Fase 4)
- app/src/main/java/com/undertaleai/learning/Experience.kt (confianza, modo, sesión, timestamp, dangerCount, nearestDangerDist, DecisionRecord)
- app/src/main/java/com/undertaleai/learning/HumanPlayRecorder.kt (confianza, corazón, arena, sesión, toMaps)
- app/src/main/java/com/undertaleai/learning/ReinforcementPreparation.kt (experiencias +/- , comparador de alternativas, patrones de ataque, umbral de confianza, DecisionRecord)
- app/src/main/java/com/undertaleai/storage/JsonStorage.kt (versión 2, sesiones, patrones, decisiones)

### Archivos Creados (Fase 4, cierre)
- app/src/main/java/com/undertaleai/learning/AttackPatternRecord.kt (clase que faltaba; importada por JsonStorage)
- tools/validate_fase4_complete.py (41/41 PASS)
- docs/FASE4_INFORME.md

### Errores Conocidos (Fase 4)
- ReinforcementPreparation.kt línea 236: **falso positivo**. Verificación byte a byte: en disco es `patternDescription.lowercase()` (correcto); `[redacted]` era el sanitizador de salida del harness. Documentación anterior corregida.
- JsonStorage.kt importaba `AttackPatternRecord` no definido → corregido creando la clase.

### Integración adicional (Fase 4)
- ReinforcementPreparation: lista de AttackPatternRecord, actionsNear/suggestedActionNear/similarExperienceCount (solo positivas con confianza ≥ 0.6).
- JsonStorage: save/loadAttackPatternRecords (v2).
- UndertaleAgent: parámetro opcional `learning`, consulta informativa + registro por frame (sin gobernar la decisión).

### Estado
✓ Completado (código). 150/150 sintéticas PASS. Sin compilación (sin JDK/SDK; ~2,8 GB libres).

## Fase 5 — Compilación externa en GitHub Actions y primera APK verificada

### Objetivo
Compilar UndertaleAI **fuera de la tablet** (regla absoluta: tablet no se modifica), generar APK válido, ejecutar tests unitarios y sintéticas en CI, documentar todo.

### Entorno de compilación
- **GitHub Actions** `ubuntu-latest` (14 GB disco, 16 GB RAM, aarch64 nativo para aapt2/D8)
- JDK: Temurin 21
- Gradle: 8.13 (wrapper) — AGP 8.11.1 exige ≥ 8.13
- AGP: 8.11.1 (primer AGP con soporte compileSdk 36)
- Android SDK: Platform 36 + Build Tools 36.0.0 (instalado por `sdkmanager` en CI)
- Kotlin: 2.0.20

### Archivos Creados/Modificados para compilar
- `build.gradle.kts` (raíz): AGP 8.5.2 → **8.11.1**
- `.github/workflows/build.yml` (nuevo): workflow CI completo
- `.gitignore` (nuevo): excluye outputs, `.gradle`, `local.properties`, etc.
- Correcciones de código Kotlin (nunca compilado antes) en 5 commits incrementales:
  1. `0b852cb`: definir `Danger`/`DangerType`, `var` en tracker, `findRayAngle`, `Byte.toInt`, `it.value`
  2. `7d750d8`: `MediaProjection` callback nullable-safe, `coerceIn` Int, `cluster.size.toFloat()`, `s.hx/s.hy`, `Pair` explícito, import `Decision`
  3. `737cdd3`: `Action.name` → `actionName` (colisión con `Enum.name`)
  4. `2a739fd`: `@JvmName` en 3 sobrecargas `threats`, eliminar getters redundantes
  5. `a896ddc`: `DangerDetector` usa propiedades `activeObjects`/`activeDangers`
- **Total**: 10 archivos modificados, ~70 líneas cambiadas. Sin cambios de lógica.

### Resultado de compilación
| Métrica | Valor |
|---|---|
| APK | `artifacts/app-debug.apk` (9,578,069 bytes) |
| SHA-256 | `aa0caf4fdd031bb4208f49a12f464a02d49fc80b1284e8a4f65695c5b327d9ac` |
| Firma | v2 (apksigner verified) |
| targetSdk / compileSdk | 36 |
| minSdk | 26 |
| JUnit tests | **2/2 PASS** (`Crc16Test`, `UaiDecoderTest`) |
| Sintéticas Python | **150/150 PASS** (en CI) |
| Run CI final | `48796187008` (2m 5s) |
| Repo | https://github.com/Nader-F/undertaleai (privado) |

### Verificación del APK (en CI)
- `apksigner verify --verbose` → ✅ Verified using v2 scheme
- `aapt dump badging` → package=com.undertaleai, versionCode=1, compileSdk=36, targetSdk=36, permisos correctos

### Reglas cumplidas
- **Tablet intacta**: cero instalaciones, cero cambios de sistema, cero paquetes.
- Compilación 100 % externa en la nube.
- No se modificó el APK original de Undertale.
- No se afirmaron funciones reales no probadas en dispositivo.

### Estado
✓ **Completado**. APK compilado, firmado, verificado. Tests pasando. Documentación creada (`FASE5_INFORME.md`, `FASE5_TESTS.md`). Próximo: Fase 6 (integración en dispositivo real, autorización independiente).
