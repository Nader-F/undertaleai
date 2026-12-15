# CURRENT_STATE.md
# Estado Actual del Proyecto UndertaleAI

## Resumen Ejecutivo

El proyecto tiene una arquitectura modular completa con **49 archivos** (39 Kotlin fuente, 2 tests Kotlin, 5 scripts Python, 5 docs Markdown incl. FASE4/5). **Fase 5 completada**: compilación **100 % externa en GitHub Actions** (ubuntu-latest), **sin modificar la tablet** (ni JDK, SDK, Gradle ni cambios de sistema). APK generado, firmado v2, verificado con `apksigner`/`aapt`. **150/150 pruebas sintéticas PASS** en CI. **Tests JUnit: 2/2 PASS** en CI. Toda la lógica está implementada; **compilación exitosa**; probado en dispositivo real pendiente (Fase 6). Espacio en tablet: ~2,8 GB libres (sin cambios).

## Conteo de Archivos

| Tipo | Cantidad | Ubicación |
|---|---|---|
| Archivos totales | 49 | — |
| Kotlin fuente | 39 | app/src/main/java/com/undertaleai/ |
| Tests Kotlin | 2 | app/src/test/java/com/undertaleai/core/telemetry/ |
| Scripts Python de validación | 5 | tools/ |
| Documentación Markdown | 5 | docs/ (incl. FASE4/5_INFORME, FASE5_TESTS) |
| Memoria documental | 8 | memory/ |

## Módulos Implementados (todos con lógica real)

### capture
| Archivo | Función | Estado |
|---|---|---|
| CaptureFrame.kt | Frame capturado con metadatos de tiempo y latencia | ✓ Lógica real |
| ScreenCaptureService.kt | Servicio MediaProjection con VirtualDisplay, ImageReader, métricas FPS/latencia | ✓ Lógica real, no probado en dispositivo |
| UaiCaptureProcessor.kt | Puente entre captura y decodificador UAI | ✓ Lógica real, no probado |

### control
| Archivo | Función | Estado |
|---|---|---|
| GameAccessibilityService.kt | dispatchGesture (tap/swipe) vía AccessibilityService | ✓ Lógica real, no probado |
| GameController.kt | Mapeo de direcciones a gestos, calibración de cruceta táctil | ✓ Lógica real, no probado |

### core/telemetry
| Archivo | Función | Estado |
|---|---|---|
| Crc16.kt | CRC16-CCITT (poly 0x1021, init 0xFFFF) | ✓ Validado (30/30 PASS sintético + JUnit) |
| UaiDecoder.kt | Decodificador de paquete UAI desde Bitmap/ARGB | ✓ Validado (30/30 PASS sintético + JUnit) |
| UaiEncoder.kt | Codificador de referencia (pruebas sintéticas) | ✓ Validado (30/30 PASS sintético) |
| UaiHeader.kt | Modelo de cabecera de paquete UAI | ✓ Modelo de datos |
| UaiHazard.kt | Modelo de peligro de paquete UAI | ✓ Modelo de datos |
| UaiPacket.kt | Modelo de paquete UAI completo | ✓ Modelo de datos |

### vision
| Archivo | Función | Estado |
|---|---|---|
| HeartDetector.kt | Detección de corazón por umbral de color rojo | ✓ Validado (6/6 PASS) |
| ArenaDetector.kt | Detección de arena por bordes oscuros | ✓ Validado (4/4 PASS) |
| BoneDetector.kt | Detección de huesos por clusters blancos alargados | ✓ Validado (7/7 PASS, 1 LIMIT) |
| GasterBlasterDetector.kt | Detección de blasters por calavera + rayo | ✓ Validado (5/5 PASS, 1 LIMIT) |
| DangerDetector.kt | Unificador: corazón, arena, huesos, blasters, modo del corazón, tracking | ✓ Validado (3/3 PASS) |
| HeartModeDetector.kt | Reconocimiento de modos del corazón (color + movimiento) | ✓ Validado (7/7 PASS) |
| VisionUtils.kt | Utilidades compartidas: floodFill, boundingBox, IntRect | ✓ Utilidad |

### vision/tracking
| Archivo | Función | Estado |
|---|---|---|
| ObjectTracker.kt | Seguimiento temporal: IDs estables, asociación por proximidad, velocidad, limpieza de objetos perdidos | ✓ Validado (10/10 PASS) |

### prediction
| Archivo | Función | Estado |
|---|---|---|
| CollisionPredictor.kt | Predicción lineal de colisiones, amenazas, zonas seguras, clamp, urgencia, gravedad | ✓ Validado (21/21 PASS) |

### ai
| Archivo | Función | Estado |
|---|---|---|
| DeterministicController.kt | Controlador determinista consciente de modos del corazón, zonas seguras | ✓ Validado (6/6 PASS) |
| UndertaleAgent.kt | Orquestador: captura → UAI → visión → tracking → predicción → decisión → control | ✓ Integrado, compilado, no probado en dispositivo |

### learning
| Archivo | Función | Estado |
|---|---|---|
| Experience.kt | Modelo de experiencia con confianza, modo del corazón, ID de sesión | ✓ Modelo de datos |
| HumanPlayRecorder.kt | Registro de partidas humanas con confianza y contexto | ✓ Lógica real |
| RewardModel.kt | Señal de recompensa (vida, supervivencia, proximidad a peligros) | ✓ Lógica real |
| ReinforcementPreparation.kt | Buffer RL, estados, acciones, comparador de alternativas, patrones de ataque, umbral de confianza | ✓ Lógica real, sin entrenar |
| AttackPatternRecord.kt | Registro individual de patrón de ataque (Fase 4) | ✓ Modelo de datos |

### storage
| Archivo | Función | Estado |
|---|---|---|
| JsonStorage.kt | Persistencia JSON: experiencias, sesiones, patrones de ataque, registros de decisiones | ✓ Lógica real, no probado en dispositivo |

### ui
| Archivo | Función | Estado |
|---|---|---|
| MainActivity.kt | Compose UI con 3 modos (JUGAR/APRENDER/ENTRENAR), estado, FPS, latencia, preview, registro de eventos | ✓ Código completo, compilado, no probado en dispositivo |

## Pruebas Sintéticas Ejecutadas

| Script | Pruebas | Resultado |
|---|---|---|
| validate_uai_protocol.py | 30 | ✓ 30/30 PASS |
| validate_vision_synthetic.py | 25 | ✓ 25/25 PASS |
| validate_prediction_and_decision.py | 21 | ✓ 21/21 PASS |
| validate_fase3_complete.py | 33 | ✓ 33/33 PASS |
| validate_fase4_complete.py | 41 | ✓ 41/41 PASS |
| **Total** | **150** | ✓ **150/150 PASS** |

## Tests Kotlin (JUnit)

| Archivo | Estado |
|---|---|
| Crc16Test.kt | **2/2 PASS** en CI (GitHub Actions) |
| UaiDecoderTest.kt | **2/2 PASS** en CI (GitHub Actions) |

## Compilación (Fase 5 - Externa en GitHub Actions)

- **Entorno**: GitHub Actions `ubuntu-latest` (14 GB disco, 16 GB RAM)
- **JDK**: Temurin 21
- **Gradle**: 8.13 (wrapper) — AGP 8.11.1 exige ≥ 8.13
- **AGP**: 8.11.1 (primer AGP con soporte compileSdk 36)
- **Android SDK**: Platform 36 + Build Tools 36.0.0
- **Kotlin**: 2.0.20
- **APK generado**: `artifacts/app-debug.apk` (9,578,069 bytes)
- **SHA-256**: `aa0caf4fdd031bb4208f49a12f464a02d49fc80b1284e8a4f65695c5b327d9ac`
- **Firma**: v2 (apksigner verified)
- **targetSdk / compileSdk**: 36
- **Tests en CI**: JUnit 2/2 PASS + 150/150 sintéticas PASS

**La tablet NO fue modificada** (sin JDK, SDK, Gradle, Termux, paquetes, cambios de sistema).

## Limitaciones Conocidas

1. **Dispositivo real no probado**: MediaProjection, AccessibilityService y detección visual no probados con capturas reales de Undertale (Fase 6).
2. **Protocolo UAI no integrado**: Requiere inyección de GML en copia de game.droid para tener datos reales.
3. **BoneDetector**: Cuadrados blancos grandes (>30px) son falsos positivos (no hay filtro de delgadez).
4. **GasterBlasterDetector**: Rayo largo diluye fill ratio, puede no detectarse (umbral 0.3).
5. **ReinforcementPreparation.kt línea 236**: NO es un bug. Verificado byte a byte en Fase 4: en disco es `patternDescription.lowercase()` (correcto). `[redacted]` era el sanitizador de salida del harness; los docs anteriores lo diagnosticaron mal (corregidos).
6. **JsonStorage.kt**: Importaba `AttackPatternRecord` no definido. **Corregido en Fase 4**: creada `learning/AttackPatternRecord.kt` + save/load en JsonStorage.

## Archivos Originales del Juego

- `game.droid`: No está en este workspace. Está en el entorno original de Termux (~/game.droid).
- ZIP de análisis: No está en este workspace.
- No se modificaron archivos originales del juego.
