# FASE 5 — Pruebas ejecutadas y resultados

**Entorno de pruebas:** GitHub Actions `ubuntu-latest` (compilación externa).  
**Fecha:** 2026-12-11.  
**Run CI:** `48796187008` (2m 5s).

---

## 1. Pruebas unitarias Kotlin (JUnit)

| Test | Clase | Métodos | Resultado |
|---|---|---|---|
| CRC16 | `Crc16Test` | 1 | ✅ PASS |
| UAI Decoder | `UaiDecoderTest` | 1 | ✅ PASS |
| **Total JUnit** | | **2** | **2/2 PASS** |

Ejecución: `./gradlew :app:testDebugUnitTest` (≈ 12 s en CI).

---

## 2. Pruebas sintéticas Python (150/150 PASS)

Todas re-ejecutadas en CI como paso final del workflow. Ninguna falló.

| Script | Pruebas | Cobertura |
|---|---|---|
| `validate_uai_protocol.py` | 30 | CRC16, header, hazards, parseo, rechazos, encoder/decoder roundtrip |
| `validate_vision_synthetic.py` | 25 | HeartDetector (TP/TN/FP), ArenaDetector (TP/TN/FP), BoneDetector (TP/TN/FP/LIMIT), GasterBlasterDetector (TP/TN/FP/LIMIT), DangerDetector unificador |
| `validate_prediction_and_decision.py` | 21 | `predict`, `dangers_threats`, `danger_at`, `safe_zones`, `clamp_to_arena`, `decide`, multipeligro, sin ruta, gravedad |
| `validate_fase3_complete.py` | 33 | `ObjectTracker` (asociación, IDs estables, limpieza, velocidad), `HeartModeDetector` (color, transición, gravedad), `CollisionPredictor` (tracked + gravedad + zonas seguras), `DeterministicController` (conciencia de modo), integración completa |
| `validate_fase4_complete.py` | 41 | `AttackPatternRecord` (clave, toMap, JSON), `ReinforcementPreparation` (patrones, ±, umbral 0.6, `actionsNear`, `suggestedActionNear`, `compareAlternatives`), `Experience` (constructor secundario), `DecisionRecord` (JSON), `HumanPlayRecorder.toExperiences` (recompensas), orden consulta→registro en agente |
| **Total** | **150** | **150/150 PASS** |

Tiempo total Python: ≈ 3 s.

---

## 3. Verificación del APK (en CI)

| Verificación | Comando | Resultado |
|---|---|---|
| Existencia y tamaño | `ls -lh app/build/outputs/apk/debug/app-debug.apk` | 9.1 MB |
| Firma v2 | `apksigner verify --verbose` | ✅ Verified using v2 scheme |
| Badging / manifiesto | `aapt dump badging` | package=com.undertaleai, versionCode=1, versionName=0.1.0, compileSdk=36, targetSdk=36, permisos FOREGROUND_SERVICE_MEDIA_PROJECTION, POST_NOTIFICATIONS, AccessibilityService declarado |

---

## 4. Pruebas NO realizadas (requieren dispositivo real)

| Funcionalidad | Qué se probaría | Bloqueo |
|---|---|---|
| MediaProjection | Captura real de frames de Undertale en la tablet | Requiere instalar APK + conceder permiso en dispositivo |
| HeartDetector en real | Detección de corazón rojo con umbrales calibrados | Capturas reales |
| ArenaDetector en real | Detección de bordes de la caja de batalla | Capturas reales |
| BoneDetector / GasterBlasterDetector en real | Detección de huesos y blasters; ajustar umbrales (falsos positivos conocidos) | Capturas reales |
| DangerDetector + ObjectTracker | IDs estables entre frames, velocidad estimada | Secuencia de frames reales |
| HeartModeDetector | Cambio NORMAL ↔ GRAVITY_* por color/movimiento | Partidas con modo gravedad |
| CollisionPredictor | Predicción de colisión con velocidades reales | Tracking real |
| DeterministicController | Decisiones de esquiva que eviten colisiones | Pipeline completo |
| GameAccessibilityService | `dispatchGesture` llega a Undertale y mueve el corazón | Instalación + permiso accesibilidad |
| GameController | Calibración cruceta (`dpadCenterX/Y`, `dpadRadius`) | Coordenadas reales de pantalla |
| UndertaleAgent ciclo completo | Frame → captura → visión → tracking → predicción → decisión → control → siguiente frame | Todo lo anterior |

---

## 5. Resumen de estado por módulo (tras compilación exitosa)

| Módulo | Compila | Tests unitarios | Sintéticas | Listo para dispositivo |
|---|---|---|---|---|
| `core/telemetry` (CRC16, UAI codec) | ✅ | 2/2 PASS | 30/30 PASS | ✅ (no necesita dispositivo) |
| `vision` (detectores) | ✅ | — | 25/25 PASS | ⚠️ umbrales sin calibrar |
| `vision/tracking` (ObjectTracker) | ✅ | — | 33/33 PASS (en fase3) | ⚠️ IDs/velocidad sin validar |
| `prediction` (CollisionPredictor) | ✅ | — | 21/21 PASS | ⚠️ sin velocidades reales |
| `ai` (DeterministicController, UndertaleAgent) | ✅ | — | 33/33 PASS (fase3) + 41/41 PASS (fase4) | ⚠️ decisión sin control real |
| `control` (GameController, AccessibilityService) | ✅ | — | — | ❌ gestos sin probar |
| `learning` (Experience, ReinforcementPreparation) | ✅ | — | 41/41 PASS | ⚠️ memoria sin recompensas reales |
| `capture` (ScreenCaptureService) | ✅ | — | — | ❌ MediaProjection sin probar |

---

## 6. Conclusión de pruebas

**Fase 5 cumple sus criterios de finalización:**

- ✅ Proyecto compila externamente (GitHub Actions)
- ✅ APK válido generado, firmado v2, verificado con `apksigner` y `aapt`
- ✅ Tests unitarios Kotlin: 2/2 PASS
- ✅ Pruebas sintéticas Python: 150/150 PASS (re-ejecutadas en CI)
- ✅ Integración documentada (este archivo + `FASE5_INFORME.md`)
- ✅ Funciones verificadas (compilación, lógica pura, sintéticas) **claramente distinguidas** de las no probadas en dispositivo (captura, visión real, control, pipeline completo)

La tablet no ha sido modificada. La APK está lista para la **Fase 6: integración en dispositivo real**, que requerirá autorización explícita independiente.
