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

## Tareas Pendientes (Fase 5 — Integración y Pruebas Reales)

| # | Tarea | Descripción | Prioridad | Bloqueado por |
|---|---|---|---|---|
| 1 | Compilar APK | Instalar JDK 17/21, Android SDK platform 36, build-tools, Gradle. Ejecutar `./gradlew assembleDebug`. | Alta | Espacio (3.9 GB libres, 92% usado), autorización para instalar herramientas |
| 2 | Instalar APK en dispositivo | Samsung Galaxy Tab A9+, Android 16. | Alta | Compilación exitosa |
| 3 | Probar MediaProjection | Verificar captura real en tiempo real (≥15 FPS, latencia ≤100 ms). | Alta | APK instalada + permiso del usuario |
| 4 | Probar AccessibilityService | Verificar que gestos llegan a Undertale. | Alta | APK instalada + permiso de accesibilidad |
| 5 | Calibrar visión | Ajustar umbrales de corazón, arena, huesos, blasters con capturas reales. | Media | Capturas reales disponibles |
| 6 | Calibrar cruceta táctil | Ajustar dpadCenterX/Y, dpadRadius en GameController. | Media | Capturas reales disponibles |
| 7 | Ejecutar tests Kotlin JUnit | Crc16Test, UaiDecoderTest. | Media | JDK instalado |
| 8 | Validar ObjectTracker con capturas reales | Verificar IDs estables y velocidad en Undertale real. | Media | Capturas reales disponibles |

## Tareas Pendientes (Fase 6 — Entrenamiento y Aprendizaje)

| # | Tarea | Descripción | Prioridad | Bloqueado por |
|---|---|---|---|---|
| 1 | Entrenar modelo de refuerzo | Usar ReinforcementPreparation con datos reales. Solo tras verificar observación y control. | Baja | Fase 5 completada |
| 2 | Implementar aprendizaje por imitación | Usar HumanPlayRecorder con demostraciones humanas. | Baja | Fase 5 completada |
| 3 | Comparar versiones de modelo | Guardar checkpoints, versionado, recuperación. | Baja | Entrenamiento inicial |

## Limitaciones Conocidas del Proyecto

1. **No se puede compilar**: Sin JDK, Android SDK, Gradle. Espacio limitado.
2. **No se puede probar en dispositivo**: Sin APK instalada.
3. **Protocolo UAI no integrado**: Requiere modificación de copia de game.droid (fuera de alcance actual).
4. **Detección visual no calibrada**: Umbrales son aproximados, requieren capturas reales.
5. **~2,8 GB libres (95% usado, verificado con `df` en Fase 4)**: Espacio limitado para instalar herramientas de compilación.

## Siguiente Paso Concreto (Inmediato)

Fase 4 cerrada (150/150 sintéticas PASS; ver `docs/FASE4_INFORME.md`). Siguiente paso: **Fase 5**, que requiere autorización expresa para instalar JDK 17/21 + Android SDK 36 + Gradle, compilar `./gradlew assembleDebug`, ejecutar JUnit y probar en dispositivo (MediaProjection, AccessibilityService, calibraciones). No instalar nada sin esa autorización.
