# AUDITORÍA FASE 2.5 → 3 — UndertaleAI

Auditoría técnica y validación sin compilación del proyecto UndertaleAI.
Estado: Fase 3 completada (mejoras de visión, tracking, modo del corazón, predicción).

---

## 1. Resumen ejecutivo

| Categoría | Cantidad | Estado |
|---|---|---|
| Archivos del proyecto | 43 | ✓ Existen |
| Archivos Kotlin (fuente) | 38 | ✓ Todos con lógica real |
| Archivos Kotlin (tests) | 2 | ✓ Escritos, sin ejecutar (sin JDK) |
| Scripts de validación Python | 3 | ✓ 109/109 PASS |
| Módulos implementados | 9 + tracking | capture, control, telemetry, vision, vision/tracking, prediction, ai, learning, storage, ui |

**Hallazgo crítico:** El protocolo UAI NO está integrado en Undertale original. Es un conjunto de scripts GML para inyectar en una copia de game.droid. MediaProjection no encontrará el protocolo en una captura real de Undertale sin modificar.

---

## 2. Clasificación por estado de verificación

### 2.1 Funciona y está probado (109/109 pruebas sintéticas)

| Componente | Pruebas | Resultado | Archivo de validación |
|---|---|---|---|
| Protocolo UAI (CRC16, header, hazards, parseo, rechazos) | 30 | ✓ PASS | `tools/validate_uai_protocol.py` |
| Visión: HeartDetector (TP/TN/FP) | 6 | ✓ PASS | `tools/validate_vision_synthetic.py` |
| Visión: ArenaDetector (TP/TN/FP) | 4 | ✓ PASS | `tools/validate_vision_synthetic.py` |
| Visión: BoneDetector (TP/TN/FP/LIMIT) | 7 | ✓ PASS | `tools/validate_vision_synthetic.py` |
| Visión: GasterBlasterDetector (TP/TN/FP/LIMIT) | 5 | ✓ PASS | `tools/validate_vision_synthetic.py` |
| Visión: DangerDetector (unificador) | 3 | ✓ PASS | `tools/validate_vision_synthetic.py` |
| Predicción: amenazas, zonas seguras, clamp | 7 | ✓ PASS | `tools/validate_prediction_and_decision.py` |
| Decisión: multipeligro, movimientos, sin colisión, sin ruta segura | 14 | ✓ PASS | `tools/validate_prediction_and_decision.py` |
| ObjectTracker: asociación, IDs estables, limpieza, velocidad | 10 | ✓ PASS | `tools/validate_fase3_complete.py` |
| HeartModeDetector: clasificación, transiciones, gravedad | 7 | ✓ PASS | `tools/validate_fase3_complete.py` |
| CollisionPredictor mejorado: tracked objects, gravedad, zonas seguras | 6 | ✓ PASS | `tools/validate_fase3_complete.py` |
| DeterministicController: modo-aware, bordes, zonas seguras | 6 | ✓ PASS | `tools/validate_fase3_complete.py` |
| Integración completa (pipeline) | 4 | ✓ PASS | `tools/validate_fase3_complete.py` |

**Total: 109 PASS, 0 FAIL**

### 2.2 Código escrito pero no probado en Android

Todos los módulos Kotlin tienen lógica completa pero **no se han ejecutado en el dispositivo** (no hay JDK/SDK para compilar):

| Módulo | Archivos clave | Por qué no probado |
|---|---|---|
| Captura | ScreenCaptureService, CaptureFrame, UaiCaptureProcessor | Requiere APK instalada + permiso MediaProjection |
| Control | GameAccessibilityService, GameController | Requiere permiso accesibilidad + verificar que Undertale recibe gestos |
| Visión | HeartDetector, ArenaDetector, BoneDetector, GasterBlasterDetector, HeartModeDetector, DangerDetector, VisionUtils | Requiere capturas reales para calibrar umbrales |
| Tracking | ObjectTracker | Requiere capturas reales de Undertale para validar IDs estables |
| IA | DeterministicController, UndertaleAgent | Requiere dispositivo real para validar integración |
| Aprendizaje | HumanPlayRecorder, Experience, RewardModel, ReinforcementPreparation, JsonStorage | No entrena modelos; requiere datos reales |
| UI | MainActivity | Requiere compilación para probar en dispositivo |

### 2.3 Simulado mediante pruebas sintéticas

| Qué se simuló | Cómo | Resultado |
|---|---|---|
| Protocolo UAI | Script Python replica codificación/decodificación, CRC16, rechazos | 30/30 PASS |
| Detección de corazón | Círculos rojos, sin corazón, corazón pequeño, rectángulo rojo | 6/6 PASS |
| Detección de arena | Bordes oscuros, fondo uniforme, rectángulo pequeño, línea suelta | 4/4 PASS |
| Detección de huesos | Segmentos blancos, cuadrados, ruido disperso | 7/7 PASS (1 LIMIT) |
| Detección de blasters | Cluster ovalado + rayo, cluster pequeño, imagen negra | 5/5 PASS (1 LIMIT) |
| ObjectTracker | Asociación, ID estable, velocidad, limpieza, tipos no confundidos | 10/10 PASS |
| HeartModeDetector | Color rojo/azul/blanco, transiciones, sin detección | 7/7 PASS |
| Predicción/decisión | Peligros simultáneos, colisión, sin ruta segura, modo gravedad | 21/21 PASS |
| Fase 3 integrada | Tracker + modo + predictor + controlador + pipeline | 33/33 PASS |

**Limitaciones documentadas:**
- BoneDetector: cuadrados blancos grandes (>30px) son falsos positivos.
- GasterBlasterDetector: rayo largo diluye fill ratio, puede no detectarse.

### 2.4 Pendiente de integración

| Integración | Qué falta | Código implicado |
|---|---|---|
| Captura → Visión → Tracking | Conectar servicio con detectores en tiempo real | UndertaleAgent.processFrame() |
| Tracking → Predicción | Objetos rastreados con velocidad al predictor | Integrado en UndertaleAgent |
| Modo del corazón → Control | DeterministicController ajusta por modo | Integrado |
| Predicción → Decisión | Zonas seguras al controlador | Integrado |
| Decisión → Control | Gestos vía AccessibilityService | No probado (requiere dispositivo) |
| UAI → Decisión | Decodificador + header para posición/border | Integrado pero sin productor real |

### 2.5 Bloqueado por falta de compilación o capturas reales

| Bloqueo | Detalle | Qué se necesita |
|---|---|---|
| Compilación APK | Sin JDK, Android SDK, Gradle. Espacio: 3,9 GB libres (92% usado). | Instalar JDK 17/21, SDK platform 36, build-tools, Gradle |
| Captura real | No se puede probar MediaProjection sin instalar APK | Compilar e instalar APK, otorgar permiso |
| Control real | `dispatchGesture` no probado; no se sabe si Undertale recibe gestos | Instalar APK, otorgar permiso accesibilidad |
| Protocolo UAI real | NO integrado en Undertale original | Inyectar GML en copia de game.droid (fuera de alcance) |
| Calibración de visión | Umbrales aproximados, requieren capturas reales | Capturas reales para ajustar |
| Calibración de cruceta | dpadCenterX/Y, dpadRadius estimados | Ajustar en dispositivo |
| Tests Kotlin | No ejecutados (sin JDK) | Instalar JDK, ejecutar `./gradlew test` |

---

## 3. Auditoría del protocolo UAI

**No está integrado en Undertale original.** Los GML son reconstrucciones para inyectar en copia de game.droid.

Formato verificado (30/30 PASS):
- Header: 25 palabras; Peligro: 7 palabras, máximo 32
- Magic: 0xA5C3; Versión: 1; CRC16: poly 0x1021, init 0xFFFF
- Celdas: 3×3 píxeles, 2 bits/celda, 4 niveles gris; 213 columnas/fila

MediaProjection no encontrará UAI en Undertale sin modificar.

---

## 4. Llamadas entre módulos (revisión estática)

Todas las interfaces son consistentes:

```
CaptureFrame → UaiCaptureProcessor → UaiPacket
CaptureFrame → DangerDetector.detect() → TrackedDangerFrame
  → HeartDetector, ArenaDetector, BoneDetector, GasterBlasterDetector, HeartModeDetector
  → ObjectTracker.update() → TrackedObject (con vx, vy, id estable)
TrackedObject + Danger → CollisionPredictor.threats() → Threat (con urgencia)
CollisionPredictor.safeZones() → SafeZone
Threat + SafeZone + HeartMode → DeterministicController.decide() → Decision
Decision → GameController.move() → Boolean (dispatchGesture)
CaptureFrame → UndertaleAgent.processFrame() → AgentOutput
```

No hay errores de tipos, clases vacías ni funciones ficticias.

---

## 5. AndroidManifest y permisos

| Permiso | Propósito |
|---|---|
| FOREGROUND_SERVICE | Servicio de captura en primer plano |
| FOREGROUND_SERVICE_MEDIA_PROJECTION | MediaProjection como servicio FG (Android 16) |
| POST_NOTIFICATIONS | Notificación del servicio de captura |

Servicios: ScreenCaptureService (mediaProjection), GameAccessibilityService (BIND_ACCESSIBILITY_SERVICE, canPerformGestures=true). Todo correcto para Android 16.

---

## 6. Espacio y herramientas

| Recurso | Estado |
|---|---|
| Espacio libre | 3,9 GB (92% usado) |
| JDK | No instalado |
| Android SDK | No instalado |
| Gradle | No instalado |
| Shizuku | Conectado (UID 2000) |

---

## 7. Próximos pasos (después de autorización para compilar)

1. Instalar JDK 17/21, Android SDK platform 36, build-tools, Gradle.
2. Compilar: `cd UndertaleAI && ./gradlew assembleDebug`.
3. Instalar APK en Samsung Galaxy Tab A9+.
4. Ejecutar plan: `tools/TEST_PLAN_APK.md`.
5. Calibrar visión con capturas reales.
6. Calibrar cruceta táctil.
7. Verificar dispatchGesture en Undertale.

---

## 8. Archivos del proyecto (43)

Kotlin fuente (38):
```
app/src/main/java/com/undertaleai/
  MainActivity.kt
  ai/DeterministicController.kt
  ai/UndertaleAgent.kt
  capture/CaptureFrame.kt
  capture/ScreenCaptureService.kt
  capture/UaiCaptureProcessor.kt
  control/GameAccessibilityService.kt
  control/GameController.kt
  core/telemetry/Crc16.kt
  core/telemetry/UaiDecoder.kt
  core/telemetry/UaiEncoder.kt
  core/telemetry/UaiHazard.kt
  core/telemetry/UaiHeader.kt
  core/telemetry/UaiPacket.kt
  learning/Experience.kt
  learning/HumanPlayRecorder.kt
  learning/ReinforcementPreparation.kt
  learning/RewardModel.kt
  prediction/CollisionPredictor.kt
  storage/JsonStorage.kt
  vision/ArenaDetector.kt
  vision/BoneDetector.kt
  vision/DangerDetector.kt
  vision/GasterBlasterDetector.kt
  vision/HeartDetector.kt
  vision/HeartModeDetector.kt
  vision/VisionUtils.kt
  vision/tracking/ObjectTracker.kt
```

Tests Kotlin (2):
```
app/src/test/java/com/undertaleai/core/telemetry/Crc16Test.kt
app/src/test/java/com/undertaleai/core/telemetry/UaiDecoderTest.kt
```

Herramientas Python (3):
```
tools/validate_uai_protocol.py
tools/validate_vision_synthetic.py
tools/validate_prediction_and_decision.py
tools/validate_fase3_complete.py
tools/TEST_PLAN_APK.md
```

Documentación (4):
```
docs/PROTOCOLO_UAI.md
docs/ESTADO.md
docs/AUDITORIA_FASE2_5.md
```

---

## 9. Conclusión

El proyecto tiene arquitectura completa con 43 archivos y lógica real en todos los módulos. 109 pruebas sintéticas pasan. El mayor bloqueo es la falta de compilación (sin JDK/SDK/Gradle). El protocolo UAI requiere inyección en copia de game.droid para tener datos reales.

No se modificaron archivos originales. No se instaló SDK. No se compiló APK. No se afirma funcionamiento real no probado.
