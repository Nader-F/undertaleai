# Estado del proyecto UndertaleAI

## Fase 5 — Compilación externa y primera APK verificada (COMPLETADA)

Ver `docs/FASE5_INFORME.md` y `docs/FASE5_TESTS.md`. Compilación **100 % externa en GitHub Actions** (ubuntu-latest), **sin modificar la tablet** (ni JDK, SDK, Gradle ni cambios de sistema). APK generado, firmado v2, verificado con apksigner/aapt. 150/150 sintéticas PASS en CI. Tests JUnit: 2/2 PASS.

## Resumen de verificación

| Categoría | Resultado |
|---|---|
| Archivos del proyecto | 43 archivos (38 Kotlin fuente, 2 Kotlin tests, 3 scripts Python, docs) |
| Pruebas sintéticas ejecutadas | **150/150 PASS** (30 UAI + 25 Visión + 21 Predicción/Decisión + 33 Fase 3 + 41 Fase 4) |
| Tests Kotlin (JUnit) | **2/2 PASS** (Crc16Test, UaiDecoderTest) en CI |
| APK generado | `artifacts/app-debug.apk` (9.1 MB, v2 signed, targetSdk 36) |
| Captura MediaProjection | Código completo, no probado en dispositivo |
| Control del juego | Código completo, no probado en dispositivo |
| Protocolo UAI en Undertale original | **NO integrado** (requiere inyección en copia de game.droid) |

---

## Módulos implementados (todos con lógica real, sin clases vacías)

| Módulo | Archivos | Estado |
|---|---|---|
| capture | CaptureFrame, ScreenCaptureService, UaiCaptureProcessor | Código completo, no probado en Android |
| control | GameAccessibilityService, GameController | Código completo, no probado en Android |
| telemetry | Crc16, UaiDecoder, UaiEncoder, UaiHeader, UaiHazard, UaiPacket | Lógica validada (30/30 PASS sintético) |
| vision | HeartDetector, ArenaDetector, BoneDetector, GasterBlasterDetector, DangerDetector, HeartModeDetector, VisionUtils | Lógica validada (25/25 PASS sintético) + tracking y modo del corazón |
| vision/tracking | ObjectTracker | Seguimiento temporal de objetos (33/33 PASS en validate_fase3_complete) |
| prediction | CollisionPredictor | Predicción con objetos rastreados, gravedad, zonas seguras (21+33 PASS) |
| ai | DeterministicController, UndertaleAgent | Controlador consciente de modos, orquestador completo |
| learning | Experience, HumanPlayRecorder, RewardModel, ReinforcementPreparation, AttackPatternRecord | Persistencia de patrones/decisiones, umbral de confianza, consulta de experiencias similares. Sin entrenamiento |
| storage | JsonStorage | Persistencia JSON de experiencias |
| ui | MainActivity (Compose, 3 modos) | Interfaz completa, no probada en dispositivo |

---

## Nuevos componentes en Fase 3

| Componente | Función |
|---|---|
| VisionUtils | Utilidades compartidas (floodFill, boundingBox, IntRect) — elimina duplicación |
| ObjectTracker | Seguimiento temporal: IDs estables, asociación por proximidad, limpieza de objetos perdidos, velocidad estimada |
| HeartMode | Enum: NORMAL, ALTERNATIVE, GRAVITY_DOWN, GRAVITY_RIGHT, GRAVITY_UP, GRAVITY_LEFT, UNKNOWN |
| HeartModeDetection | Resultado: modo, confianza, color, posición, frames en modo |
| HeartModeDetector | Reconoce modo del corazón por color (rojo=normal, azul=gravedad) y movimiento |
| VisionCalibration | Umbrales calibrables para todos los detectores |
| TrackedDangerFrame | Resultado unificado con corazón, modo, arena, peligros rastreados, zonas seguras |

---

## Mejoras clave en Fase 3

1. **Eliminación de duplicación**: `floodFill` y `boundingBox` movidos a `VisionUtils`, usados por `BoneDetector` y `GasterBlasterDetector`.
2. **Umbrales calibrables**: Todos los detectores tienen propiedades `var` para umbrales, ajustables vía `VisionCalibration`.
3. **Seguimiento temporal**: `ObjectTracker` mantiene identidad de peligros entre frames, estima velocidad, maneja detecciones perdidas.
4. **Modos del corazón**: `HeartModeDetector` clasifica NORMAL/ALTERNATIVE/GRAVITY_* por color y movimiento.
5. **Predictor mejorado**: Acepta `TrackedObject` con velocidad, considera modo gravedad, calcula urgencia de colisión.
6. **Controlador mejorado**: `DeterministicController` ajusta comportamiento según modo del corazón, usa zonas seguras.
7. **Agente integrado**: `UndertaleAgent` orquesta todo el pipeline con tracking y modo del corazón.

---

## Fase 4 — Aprendizaje y autonomía

1. **AttackPatternRecord creado**: registro individual de patrón de ataque (descripción, frame, peligros, resultado, confianza, sesión, timestamp). Resuelve el import roto de `JsonStorage`, que además gana `saveAttackPatternRecords`/`loadAttackPatternRecords` (formato v2).
2. **ReinforcementPreparation**: guarda la lista de registros además del contador; `actionsNear()`/`suggestedActionNear()` consultan solo experiencias positivas con confianza ≥ 0.6 cerca del corazón.
3. **UndertaleAgent integrado**: parámetro opcional `learning`; consulta sugerencia por experiencia y registra `Experience` + `DecisionRecord` por frame. La decisión ejecutada sigue siendo la del controlador determinista; la sugerencia viaja en `AgentOutput` como información.
4. **41 pruebas sintéticas nuevas PASS**; las 109 anteriores re-ejecutadas sin regresión.

---

## Hallazgo crítico: Protocolo UAI

El protocolo UAI **NO está integrado en Undertale Android original**. Los archivos GML son reconstrucciones para inyectar en una copia de game.droid. MediaProjection no encontrará el paquete UAI en Undertale sin modificar.

---

## Pendiente de verificación real (requiere instalar APK en tablet — Fase 6)

1. MediaProjection con captura real en dispositivo.
2. Control del juego: comprobar que los gestos de accesibilidad llegan a Undertale.
3. Ajuste de umbrales de visión con capturas reales.
4. Calibración de cruceta táctil.
5. Validar ObjectTracker con capturas reales de Undertale.
6. Ejecutar ciclo completo: captura → visión → predicción → decisión → control.

---

## Compilación (EJECUTADA EXTERNAMENTE en Fase 5)

**No se instaló nada en la tablet.** Compilación en GitHub Actions (ubuntu-latest):
- JDK: Temurin 21
- Gradle: 8.13 (wrapper) — AGP 8.11.1 exige ≥ 8.13
- AGP: 8.11.1 (primer AGP con compileSdk 36)
- Android SDK: Platform 36 + Build Tools 36.0.0 (sdkmanager en CI)
- Kotlin: 2.0.20
- Comando: `./gradlew :app:testDebugUnitTest :app:assembleDebug`

APK: `artifacts/app-debug.apk` (9,578,069 bytes, SHA-256 `aa0caf4fdd031bb4208f49a12f464a02d49fc80b1284e8a4f65695c5b327d9ac`).

Espacio en tablet: ~2,8 GB libres (sin cambios, nada instalado).

## Ajuste de seguridad post-Fase 5 — AccessibilityService mínimo privilegio

`accessibility_service_config.xml` reducido (commit `c743822`) tras auditar que el servicio solo despacha gestos y no consume eventos: `accessibilityEventTypes` de `typeAllMask` a `typeWindowsChanged` (mínimo válido según doc oficial: ≥1 tipo), eliminados `flagReportViewIds` y `notificationTimeout`, `canRetrieveWindowContent=false`. `canPerformGestures=true` intacto (obligatorio para `dispatchGesture`). Verificado en CI (run `49544909472`, 150/150 sintéticas + JUnit PASS) y dentro del APK con `aapt2 dump xmltree`. **Sin instalar en la tablet**; la validación en dispositivo es el primer paso de la Fase 6.

---

## Reglas respetadas

- No se modificaron los archivos originales (`game.droid`, ZIP).
- No se instaló SDK ni herramientas pesadas **en la tablet**.
- APK compilado **externamente en GitHub Actions** (no en la tablet).
- No se afirma funcionamiento real no probado.
- No hay clases vacías; todos los módulos tienen lógica implementada.
- Pruebas automatizadas ejecutadas: 150/150 PAST sintéticas + 2/2 JUnit en CI.
- Documentación actualizada: ESTADO.md, FASE4_INFORME.md, FASE5_INFORME.md, FASE5_TESTS.md, PROTOCOLO_UAI.md, AUDITORIA_FASE2_5.md, TEST_PLAN_APK.md.
