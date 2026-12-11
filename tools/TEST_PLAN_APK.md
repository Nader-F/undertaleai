# Plan de pruebas para APK (UndertaleAI)

Estas pruebas se ejecutarán **en el dispositivo real** (Samsung Galaxy Tab A9+, Android 16)
una vez que se pueda compilar e instalar la APK. Hasta entonces, la lógica se valida
con los scripts sintéticos en `tools/`.

---

## 1. Captura de pantalla (MediaProjection)

**Objetivo:** Verificar que la app puede capturar la pantalla de Undertale en tiempo real.

**Prueba:**
1. Instalar la APK en la tablet.
2. Abrir Undertale y entrar en una batalla contra Sans.
3. Lanzar Undertale AI y tocar "Iniciar captura".
4. Aparecerá el diálogo del sistema de MediaProjection: tocar "Empezar ahora".
5. Verificar que el preview de la UI muestra la captura real del juego (no una imagen negra ni estática).

**Criterios de éxito:**
- El preview se actualiza a ≥ 15 FPS (medido por el servicio).
- La latencia de captura (captureTime → entrega) es ≤ 100 ms.
- El servicio detecta interrupción de captura (cuando el usuario cancela o la app pasa a segundo plano).

**Código implicado:** `ScreenCaptureService`, `CaptureFrame`, `MainActivity`.

---

## 2. Detección del corazón (HeartDetector)

**Objetivo:** Verificar que el corazón rojo de Undertale se detecta en la captura real.

**Prueba:**
1. Con la captura activa, observar el preview de la UI.
2. Verificar que aparece el marcador del corazón con coordenadas (x, y) y confianza.
3. Mover el corazón con los controles del juego y verificar que las coordenadas se actualizan.

**Criterios de éxito:**
- El corazón se detecta en ≥ 90% de los frames cuando está visible.
- La posición detectada está dentro de ±10 px de la posición real.
- La confianza es > 0.5 cuando el corazón está claramente visible.

**Código implicado:** `HeartDetector`, `DangerDetector`.

---

## 3. Detección de ataques (ArenaDetector, BoneDetector, GasterBlasterDetector)

**Objetivo:** Verificar que se detectan la arena, los huesos y los Gaster Blasters.

**Prueba:**
1. Durante una batalla contra Sans, verificar que:
   - La arena se detecta como un rectángulo con límites válidos.
   - Los huesos blancos se detectan como objetos alargados.
   - Los Gaster Blasters se detectan como clusters con rayo.
2. Verificar que no hay falsos positivos excesivos (por ejemplo, el texto del diálogo no se detecta como hueso).

**Criterios de éxito:**
- La arena se detecta en ≥ 90% de los frames de batalla.
- Al menos un tipo de peligro (hueso o blaster) se detecta cuando está en pantalla.
- Los falsos positivos son < 20% de las detecciones (a juzgar por inspección visual del preview).

**Código implicado:** `ArenaDetector`, `BoneDetector`, `GasterBlasterDetector`, `DangerDetector`.

---

## 4. Control táctil (GameAccessibilityService, GameController)

**Objetivo:** Verificar que los gestos de accesibilidad llegan a Undertale.

**Prueba:**
1. Otorgar el permiso de accesibilidad a Undertale AI en Configuración del sistema.
2. Con Undertale en primer plano y la captura activa, activar el modo JUGAR.
3. Observar si el corazón se mueve en respuesta a las decisiones del controlador determinista.
4. Verificar que el movimiento corresponde a la dirección decidida (izquierda, derecha, arriba, abajo).

**Criterios de éxito:**
- El servicio de accesibilidad está vinculado (`isServiceAvailable() == true`).
- Al menos el 50% de los gestos despachados resultan en movimiento visible del corazón.
- La cruceta táctil está calibrada (dpadCenterX/Y, dpadRadius) para que el movimiento sea preciso.

**Código implicado:** `GameAccessibilityService`, `GameController`, `UndertaleAgent`.

---

## 5. Latencia completa (captura → decisión → control)

**Objetivo:** Medir el tiempo total desde que se captura un frame hasta que se ejecuta un gesto.

**Prueba:**
1. Con todos los módulos activos (captura + visión + predicción + decisión + control).
2. Leer las métricas expuestas por la UI:
   - FPS de captura.
   - Latencia de decodificación UAI (si el protocolo está disponible).
   - Tiempo de procesamiento del frame en `UndertaleAgent.processFrame`.
3. Verificar que el bucle completo (captura → detección → decisión → gesto) se completa en < 200 ms.

**Criterios de éxito:**
- Latencia total < 200 ms (ideal < 100 ms para reaccionar a ataques rápidos de Sans).
- FPS de captura ≥ 15.
- No se pierden frames (el servicio no se bloquea).

**Código implicado:** `ScreenCaptureService`, `UaiCaptureProcessor`, `DangerDetector`, `CollisionPredictor`, `DeterministicController`, `UndertaleAgent`.

---

## 6. Protocolo UAI (condicional)

**Objetivo:** Solo si se ha inyectado el código UAI en una copia de game.droid.

**Prueba:**
1. Usar una copia modificada de Undertale que dibuje el paquete UAI en pantalla.
2. Verificar que el decodificador extrae el paquete correctamente (posición del corazón, border, peligros).
3. Comparar la posición del corazón del paquete UAI con la detectada por visión.

**Criterios de éxito:**
- El paquete UAI se decodifica con CRC válido en ≥ 90% de los frames.
- La posición del corazón del paquete UAI coincide con la detección visual dentro de ±5 px.

**Código implicado:** `UaiDecoder`, `UaiCaptureProcessor`, `Crc16`.

---

## Cómo ejecutar

1. Compilar: `cd UndertaleAI && ./gradlew assembleDebug`
2. Instalar: `adb install app/build/outputs/apk/debug/app-debug.apk`
3. Otorgar permisos: MediaProjection (diálogo) y Accesibilidad (Configuración del sistema).
4. Ejecutar las pruebas en orden (1 a 6).

---

## Archivos de referencia

- `tools/validate_uai_protocol.py` — lógica del protocolo (30/30 PASS sintético)
- `tools/validate_vision_synthetic.py` — lógica de visión (25/25 PASS sintético)
- `tools/validate_prediction_and_decision.py` — lógica de decisión (21/21 PASS sintético)
- `docs/PROTOCOLO_UAI.md` — especificación del protocolo
- `docs/ESTADO.md` — estado del proyecto
