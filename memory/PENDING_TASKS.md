# PENDING_TASKS.md
# Trabajo Pendiente — UndertaleAI

## Errores Conocidos

| # | Archivo | Línea | Descripción | Severidad | Estado |
|---|---|---|---|---|---|
| 1 | `learning/ReinforcementPreparation.kt` | 236 | Supuesto bug `[redacted].lowercase()` | Alta | **FALSO POSITIVO**: verificado byte a byte en Fase 4; en disco es `patternDescription.lowercase()`. `[redacted]` era el sanitizador de salida del harness, no el contenido del archivo. Sin acción de código. |
| 2 | `storage/JsonStorage.kt` | 4 | Importa `AttackPatternRecord` no definido | Alta | **CORREGIDO en Fase 4**: creada `learning/AttackPatternRecord.kt` y métodos save/load en JsonStorage. |

## Tareas Pendientes (Fase 4 — Aprendizaje y Autonomía)

| # | Tarea | Descripción | Prioridad |
|---|---|---|---|
| 1 | Crear `AttackPatternRecord.kt` | Clase de datos para registros de patrones de ataque (descripción, frame, peligros, resultado, confianza). Importada por JsonStorage pero no existe. | Alta | ✓ Hecho (Fase 4) |
| 2 | Corregir bug en ReinforcementPreparation.kt | Línea 236: cambiar `[redacted].lowercase()` por `patternDescription.lowercase()` | Alta | ✓ Cerrado: falso positivo (ver arriba); la línea ya era correcta |
| 3 | Integrar experiencias previas en UndertaleAgent | Usar ReinforcementPreparation para consultar experiencias similares antes de decidir. | Alta | ✓ Hecho (Fase 4): consulta informativa en AgentOutput; la decisión sigue siendo determinista |
| 4 | Pruebas sintéticas de Fase 4 | Recuperación de datos JSON, aprendizaje, memoria, patrones de ataque, decisiones alternativas. | Alta | ✓ Hecho: `tools/validate_fase4_complete.py` 41/41 PASS |
| 5 | Crear docs/FASE4_INFORME.md | Informe de la Fase 4 con archivos creados, modificados, errores, pruebas, bloqueos. | Media | ✓ Hecho |
| 6 | Actualizar docs/ESTADO.md | Reflejar el estado post-Fase 4. | Media | ✓ Hecho |

## Fase 5 — Compilación externa y primera APK (COMPLETADA)

| # | Tarea | Descripción | Prioridad | Estado |
|---|---|---|---|---|
| 1 | Configurar compilación externa | GitHub Actions, AGP 8.11.1, Gradle 8.13, JDK 21, SDK 36 | Alta | ✓ Hecho |
| 2 | Corregir errores de compilación Kotlin | Definir `Danger`/`DangerType`, `@JvmName`, `MediaProjection` callback, etc. | Alta | ✓ Hecho (5 commits) |
| 3 | Ejecutar tests JUnit + sintéticas en CI | `./gradlew testDebugUnitTest assembleDebug` + 5 scripts Python | Alta | ✓ 2/2 JUnit + 150/150 sintéticas PASS |
| 4 | Verificar APK (apksigner, aapt badging) | Firma v2, targetSdk 36, permisos correctos | Alta | ✓ Verificado en CI |
| 5 | Documentar Fase 5 | `docs/FASE5_INFORME.md`, `docs/FASE5_TESTS.md` | Media | ✓ Hecho |
| 6 | **Tablet intacta** | Sin JDK/SDK/Gradle/paquetes en la tablet | Absoluta | ✓ Cumplido |

## Tareas Pendientes (Fase 6 — Integración en dispositivo real)

| # | Tarea | Descripción | Prioridad | Bloqueado por |
|---|---|---|---|---|
| 1 | Instalar APK en tablet | `adb install artifacts/app-debug.apk` en Galaxy Tab A9+ (SM-X210, Android 16) | Alta | Autorización explícita del usuario para instalar APK |
| 2 | Conceder permiso MediaProjection | Diálogo del sistema al iniciar captura | Alta | APK instalada |
| 3 | Conceder permiso AccessibilityService | Ajustes → Accesibilidad → Undertale AI → ON | Alta | APK instalada |
| 4 | Probar MediaProjection | Verificar captura real en tiempo real (≥15 FPS, latencia ≤100 ms) | Alta | Permisos concedidos |
| 5 | Probar AccessibilityService | Verificar que `dispatchGesture` llega a Undertale y mueve el corazón | Alta | Permisos concedidos |
| 6 | Calibrar visión | Ajustar umbrales de corazón, arena, huesos, blasters con capturas reales | Media | Capturas reales disponibles |
| 7 | Calibrar cruceta táctil | Ajustar `dpadCenterX/Y`, `dpadRadius` en GameController | Media | Capturas reales disponibles |
| 8 | Validar ObjectTracker | Verificar IDs estables y velocidad en Undertale real | Media | Capturas reales disponibles |
| 9 | Ciclo completo | Captura → visión → tracking → predicción → decisión → control → siguiente frame | Alta | 4–8 completados |
| 10 | Métricas de rendimiento | FPS, latencia decisión, RAM/CPU, temperatura, frames perdidos | Media | Ciclo completo funcional |

## Tareas Pendientes (Fase 7 — Entrenamiento y Aprendizaje)

| # | Tarea | Descripción | Prioridad | Bloqueado por |
|---|---|---|---|---|
| 1 | Entrenar modelo de refuerzo | Usar ReinforcementPreparation con datos reales. Solo tras verificar observación y control. | Baja | Fase 6 completada |
| 2 | Implementar aprendizaje por imitación | Usar HumanPlayRecorder con demostraciones humanas. | Baja | Fase 6 completada |
| 3 | Comparar versiones de modelo | Guardar checkpoints, versionado, recuperación. | Baja | Entrenamiento inicial |

## Limitaciones Conocidas del Proyecto

1. **Protocolo UAI no integrado**: Requiere modificación de copia de game.droid (fuera de alcance actual).
2. **Detección visual no calibrada**: Umbrales son aproximados, requieren capturas reales (Fase 6).
3. **BoneDetector**: Cuadrados blancos grandes (>30px) son falsos positivos (no hay filtro de delgadez).
4. **GasterBlasterDetector**: Rayo largo diluye fill ratio, puede no detectarse (umbral 0.3).
5. **ReinforcementPreparation.kt línea 236**: NO es un bug. Verificado byte a byte en Fase 4: en disco es `patternDescription.lowercase()` (correcto). `[redacted]` era el sanitizador de salida del harness; los docs anteriores lo diagnosticaron mal (corregidos).
6. **Tablet intacta**: ~2,8 GB libres (sin cambios desde el inicio; nada instalado).

## Siguiente Paso Concreto (Inmediato)

**Fase 5 completada** (150/150 sintéticas PASS + 2/2 JUnit PASS en CI; APK generado y verificado; ver `docs/FASE5_INFORME.md` y `docs/FASE5_TESTS.md`).

**Próximo: Fase 6** — Integración en dispositivo real. Requiere autorización explícita del usuario para:
1. Instalar `artifacts/app-debug.apk` en la Galaxy Tab A9+ (SM-X210, Android 16)
2. Conceder permisos MediaProjection y AccessibilityService
3. Ejecutar pruebas progresivas de captura, visión, predicción, control y ciclo completo

No instalar nada ni conceder permisos sin esa autorización.
