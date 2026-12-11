# PROJECT_CONTEXT.md
# Proyecto UndertaleAI — Contexto Completo

## Objetivo Principal

Desarrollar una inteligencia artificial capaz de jugar a Undertale de forma autónoma en una Samsung Galaxy Tab A9+ (SM-X210) con Android 16, sin root. El objetivo final es que la IA pueda completar TODO Undertale por sí misma: exploración, combates normales, jefes, ataques de Sans, patrones especiales, esquivar ataques, elegir movimientos y acciones, aprender de sus propios errores y mejorar progresivamente hasta completar el juego entero.

No es una IA limitada a Sans; debe ser una IA general capaz de jugar el juego completo.

## Dispositivo de Destino

| Especificación | Valor |
|---|---|
| Modelo | Samsung Galaxy Tab A9+ (SM-X210) |
| Sistema operativo | Android 16 (API 36) |
| Arquitectura | ARM64 (arm64-v8a) |
| Root | No (sin root) |
| Almacenamiento | Limitado (~3.9 GB libres, 92% usado) |

## Restricciones del Proyecto

- **No root**: No se puede acceder a la memoria del juego directamente desde otra app.
- **Funcionamiento local**: Todo debe correr en el dispositivo, sin servidores externos.
- **Sin servicios externos de pago**: Preferiblemente gratuito.
- **No modificar el juego original**: Trabajar con copias de `game.droid` si es necesario.
- **No compilar APK por ahora**: No hay JDK, Android SDK ni Gradle instalados. Espacio limitado.
- **Compatible con Android 16**: Target SDK 36, MediaProjection, AccessibilityService.
- **Rendimiento y baja latencia**: Prioridad en el procesamiento de frames en tiempo real.

## Archivo del Juego (game.droid)

- Formato: GameMaker FORM/GEN8
- Bytecode: GMS 1.5, versión 0x0F01 (15)
- Tamaño: ~58,306,672 bytes (58.3 MB)
- SHA-256 documentado: e2b64fd9715e932130de6c8427a47d038d06305d2c246e5b914cac1b40dfc4e7
- Paquete: com.companyname.empty
- Actividad: com.companyname.empty.RunnerActivity
- Biblioteca nativa: lib/armeabi/libyoyo.so

## Objetos Conocidos del Juego

| Objeto | ID | Descripción |
|---|---|---|
| obj_heart | 743 | Corazón del jugador (alma) |
| obj_battlecontroller | 154 | Controlador de batalla |
| obj_gasterblaster | 498 | Gaster Blaster |
| obj_gasterbl_gen | 518 | Generador de Gaster Blasters |
| obj_sansb_body | 517 | Cuerpo de Sans |
| obj_heartshot | 739 | Disparo del corazón |

## Modos de Movimiento del Corazón

| Modo | Descripción |
|---|---|
| 0 | Movimiento normal (corazón rojo) |
| 1 | Movimiento alternativo |
| 2 | Gravedad vertical (corazón azul) |
| 11 | Gravedad hacia la derecha |
| 12 | Gravedad hacia arriba |
| 13 | Gravedad hacia la izquierda |

Velocidad normal: ~4 unidades por frame. Movimiento con Shift reducido.

## Arquitectura Deseada (6 capas)

1. **Sensor**: Extraer el estado del juego (captura de pantalla).
2. **Percepción**: Representar corazón, enemigos y proyectiles.
3. **Predicción**: Anticipar posiciones y colisiones.
4. **Planificador**: Seleccionar movimientos seguros.
5. **Controlador**: Enviar órdenes al juego.
6. **Aprendizaje**: Registrar resultados y optimizar decisiones.

## Protocolo UAI

- Formato "in-band": el juego dibuja el estado en la esquina superior izquierda de la pantalla.
- Celdas de 3×3 píxeles, 213 columnas por fila.
- Cada palabra de 16 bits ocupa 8 celdas; cada celda codifica 2 bits (0..3).
- Nivel de gris = lv × 85 (0, 85, 170, 255).
- Header de 25 palabras + 7 palabras por peligro (máximo 32).
- CRC16-CCITT (polinomio 0x1021, init 0xFFFF).

**IMPORTANTE**: El protocolo UAI NO está integrado en Undertale Android original. Los archivos GML (uai_init.gml, uai_beginstep.gml, uai_haz.gml, uai_draw.gml, uai_s16.gml) son reconstrucciones para inyectar en una copia de game.droid. MediaProjection no encontrará el paquete UAI en Undertale sin modificar.

## Tecnologías Elegidas

- Kotlin + Jetpack Compose para la app Android.
- MediaProjection para captura de pantalla (requiere autorización del usuario).
- AccessibilityService para control de gestos (dispatchGesture).
- OpenCV opcional (no instalado, no requerido por el código actual).
- Python para experimentación y análisis de validación sintética.
- JSON para almacenamiento persistente de experiencias.

## Archivos Clave del Proyecto

| Ruta | Descripción |
|---|---|
| UndertaleAI/app/src/main/java/com/undertaleai/MainActivity.kt | UI principal, 3 modos (JUGAR/APRENDER/ENTRENAR) |
| UndertaleAI/app/src/main/java/com/undertaleai/capture/ScreenCaptureService.kt | Captura MediaProjection |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/HeartDetector.kt | Detección del corazón rojo |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/ArenaDetector.kt | Detección de arena de combate |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/BoneDetector.kt | Detección de huesos |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/GasterBlasterDetector.kt | Detección de Gaster Blasters |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/DangerDetector.kt | Unificador de detectores con tracking |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/HeartModeDetector.kt | Reconocimiento de modos del corazón |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/VisionUtils.kt | Utilidades compartidas (floodFill, boundingBox) |
| UndertaleAI/app/src/main/java/com/undertaleai/vision/tracking/ObjectTracker.kt | Seguimiento temporal de objetos |
| UndertaleAI/app/src/main/java/com/undertaleai/prediction/CollisionPredictor.kt | Predicción de colisiones y zonas seguras |
| UndertaleAI/app/src/main/java/com/undertaleai/ai/DeterministicController.kt | Controlador determinista de esquiva |
| UndertaleAI/app/src/main/java/com/undertaleai/ai/UndertaleAgent.kt | Orquestador del pipeline completo |
| UndertaleAI/app/src/main/java/com/undertaleai/control/GameAccessibilityService.kt | Servicio de accesibilidad para gestos |
| UndertaleAI/app/src/main/java/com/undertaleai/control/GameController.kt | Controlador de alto nivel del corazón |
| UndertaleAI/app/src/main/java/com/undertaleai/learning/Experience.kt | Modelo de experiencia |
| UndertaleAI/app/src/main/java/com/undertaleai/learning/HumanPlayRecorder.kt | Registro de partidas humanas |
| UndertaleAI/app/src/main/java/com/undertaleai/learning/RewardModel.kt | Modelo de recompensas |
| UndertaleAI/app/src/main/java/com/undertaleai/learning/ReinforcementPreparation.kt | Arquitectura RL (buffer, estados, acciones) |
| UndertaleAI/app/src/main/java/com/undertaleai/storage/JsonStorage.kt | Almacenamiento persistente JSON |
| UndertaleAI/app/src/main/AndroidManifest.xml | Manifiesto con permisos y servicios |

## Reglas del Proyecto

- No modificar archivos originales del juego.
- No compilar APK ni instalar SDK sin autorización.
- No afirmar funcionamiento real no probado en dispositivo.
- No duplicar módulos ya implementados.
- Todo el código debe tener lógica real (no clases vacías).
- Las pruebas sintéticas se ejecutan en Python; los tests Kotlin están escritos pero no ejecutados (sin JDK).
