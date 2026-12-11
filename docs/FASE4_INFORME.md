# FASE 4 — Informe: Aprendizaje y Autonomía (sin compilación)

## Resumen

Fase 4 cerrada sobre el código existente de Fases 1–3. Sistema persistente de
experiencias, registro de decisiones, reconocimiento de patrones de ataque,
comparador de alternativas, umbral de confianza y consulta de experiencias
previas en `UndertaleAgent`. **Sin entrenamiento de modelos** (regla del
proyecto: no entrenar hasta verificar observación y control reales).

| Categoría | Resultado |
|---|---|
| Pruebas sintéticas Fase 4 | **41/41 PASS** (`tools/validate_fase4_complete.py`) |
| Total acumulado | **150/150 PASS** (30 UAI + 25 Visión + 21 Predicción + 33 Fase 3 + 41 Fase 4) |
| Tests Kotlin (JUnit) | Escritos, no ejecutados (sin JDK) |
| Compilación APK | NO ejecutada (sin JDK/SDK/Gradle; ~2,8 GB libres) |

---

## Hallazgo previo: el «bug» de la línea 236 no existe

`memory/PENDING_TASKS.md` y `memory/CURRENT_STATE.md` documentaban un supuesto
bug en `ReinforcementPreparation.kt:236` (`[redacted].lowercase()`). Verificación
byte a byte (longitud y códigos de los caracteres del token): en disco la línea
es `val key = patternDescription.lowercase()`, correcta. El texto `[redacted]`
era el sanitizador de salida del harness ocultando el identificador, mal
interpretado como contenido del archivo en sesiones anteriores.

**Acción:** no se modificó esa línea. Se corrigió la documentación en
`memory/PENDING_TASKS.md`, `memory/CURRENT_STATE.md`, `memory/COMPLETED_WORK.md`,
`memory/ARCHITECTURE.md` y `memory/PENDING_TASKS.md` (tareas 1–2 de Fase 4 marcadas
según su estado real).

El segundo error documentado sí era real: `JsonStorage.kt` importaba
`com.undertaleai.learning.AttackPatternRecord` y la clase no existía en ningún
archivo Kotlin.

---

## Archivos creados

| Archivo | Descripción |
|---|---|
| `app/src/main/java/com/undertaleai/learning/AttackPatternRecord.kt` | Registro individual de patrón de ataque: descripción, frame, nº de peligros, resultado, confianza, sesión y timestamp. `normalizedKey` en minúsculas y `toMap()`, alineado con `Experience`/`DecisionRecord`. |
| `tools/validate_fase4_complete.py` | 41 pruebas sintéticas (réplica Python de la lógica Kotlin). |
| `docs/FASE4_INFORME.md` | Este informe. |

## Archivos modificados

| Archivo | Cambio |
|---|---|
| `learning/ReinforcementPreparation.kt` | Lista `attackPatternRecordList` + `recordAttackPatternRecord()` (actualiza contador y lista); `recordAttackPattern()` acepta `confidence`/`sessionId` opcionales y delega; `attackPatternRecords` expuesto; `clearAttackPatterns()` limpia también la lista. Nuevas consultas: `actionsNear()`, `suggestedActionNear()`, `similarExperienceCount()` — solo experiencias **positivas** y con `predictionConfidence >= CONFIDENCE_THRESHOLD (0.6)`, dentro de un radio. |
| `storage/JsonStorage.kt` | Nuevos `saveAttackPatternRecords()` / `loadAttackPatternRecords()` (formato v2, `items`). El import de `AttackPatternRecord` ya resuelve y se usa. Los métodos previos por mapa (`saveAttackPatterns`) se conservan por compatibilidad. |
| `ai/UndertaleAgent.kt` | Parámetro opcional `learning: ReinforcementPreparation? = null`. En `processFrame()`: consulta la sugerencia por experiencia **antes** de registrar el frame actual, añade la `Experience` (recompensa 0/`unknown`, confianza = confianza del modo del corazón, hazards serializados igual que `HumanPlayRecorder`) y el `DecisionRecord`. `AgentOutput` gana `experienceSuggestion: String?` y `similarExperiences: Int` (con valores por defecto). **La decisión ejecutada sigue siendo la del `DeterministicController`**; la sugerencia es informativa para UI/análisis. |
| `docs/ESTADO.md` | Estado post-Fase 4: 150/150, módulo learning actualizado, sección Fase 4. |
| `memory/*.md` | Corregido el falso bug de la línea 236; `AttackPatternRecord` y consultas marcados como completados. |

Sin cambios en: captura, control, telemetría UAI, visión, tracking, predicción.

---

## Verificación ejecutada

```
$ python3 tools/validate_fase4_complete.py
RESULTADO FASE 4: 41 PASS, 0 FAIL

$ (las 4 baterías anteriores, re-ejecutadas)
RESULTADO: 30 PASS, 0 FAIL
RESULTADO VISIÓN: 25 PASS, 0 FAIL
RESULTADO PREDICCIÓN/DECISIÓN: 21 PASS, 0 FAIL
RESULTADO FASE 3: 33 PASS, 0 FAIL
```

Cobertura Fase 4 (41): clave normalizada y `toMap()` de `AttackPatternRecord`;
conteo de patrones insensible a mayúsculas; patrón más frecuente; limpieza total;
roundtrip JSON de registros de patrones (incl. confianza/sesión); clasificación
positivo/negativo con frontera exacta en −0.5; umbral de confianza 0.6
(0.6 válido, 0.59 no); `actionsNear` excluye lejos, baja confianza y negativas;
sugerencia por mayoría y `None` sin similares; constructor secundario de
`Experience` (`dangerCount = hazards.size`, `nearestDangerDist = −1` sin peligros);
roundtrip JSON de `Experience` y `DecisionRecord` con campos Fase 4;
`compareAlternatives` (excluye la elegida, clamp a border `[left,right,top,bottom]`,
peligro máximo 1000·confianza en posición coincidente); mapeo de recompensa de
`HumanPlayRecorder` (hit −1.0 / safe 0.1 / unknown 0.0); orden de consulta en el
agente (el frame actual no se cuenta a sí mismo).

**No ejecutado (sin JDK/SDK):** compilación Kotlin, tests JUnit, APK en dispositivo.
El código Kotlin nuevo no ha sido compilado; la sintaxis se verificó por inspección
contra las firmas existentes (`dangerAt`, campos de `Danger`, `packet.header.hp`,
mapeo de tipos de `HumanPlayRecorder`).

---

## Decisiones de esta fase

1. **La sugerencia de experiencias no gobierna la decisión.** Hasta que captura y
   control estén verificados en dispositivo, `DeterministicController` manda y la
   memoria solo informa (`AgentOutput.experienceSuggestion`). Así se cumple
   «no permitir que decisiones de baja confianza se conviertan en reglas»:
   además, `actionsNear` ignora todo lo que esté bajo `CONFIDENCE_THRESHOLD`.
2. **Recompensa registrada como 0/`unknown` en el momento de decidir.** La
   recompensa real exige observar el frame siguiente; se deja como trabajo de la
   fase de integración real, no se inventa una señal.
3. **Compatibilidad hacia atrás:** constructor del agente y `AgentOutput` amplían
   con valores por defecto; `recordAttackPattern` amplía con parámetros opcionales;
   los métodos JSON anteriores no cambian.

## Bloqueos restantes (sin cambio respecto a Fase 3)

- Sin JDK/Android SDK/Gradle en el entorno (comprobado: `java` no presente) y
  ~2,8 GB libres (95 % usado): no se instaló nada, como manda la regla del proyecto.
- Protocolo UAI sigue sin integrar en el juego original (requiere inyección en una
  copia de `game.droid`).
- Captura, visión y control sin probar en dispositivo; umbrales y cruceta sin calibrar
  con capturas reales.

## Siguiente paso

Fase 5 (integración real): requiere autorización para instalar JDK 17/21 + Android
SDK 36 + Gradle, compilar `./gradlew assembleDebug`, ejecutar los JUnit y probar en
la Galaxy Tab A9+ (MediaProjection, AccessibilityService, calibración de visión y
cruceta). Con el pipeline real verificado, asignar recompensas observadas entre
frames y recién entonces entrenar (Fase 6).
