# TECHNICAL_DECISIONS.md
# Decisiones Técnicas — UndertaleAI

## 1. Arquitectura Modular por Capas

### Decisión
Organizar el código en módulos separados: capture, control, telemetry, vision, vision/tracking, prediction, ai, learning, storage, ui.

### Motivo
Permite desarrollo incremental, pruebas independientes por módulo, y fácil reemplazo de componentes (ej. reemplazar visión por telemetría interna cuando esté disponible).

### Alternativas Descartadas
- Arquitectura monolítica: difícil de probar y mantener.
- Microservicios: sobrecarga innecesaria para una app local en Android.

### Limitaciones
Requiere coordinación cuidadosa entre módulos (UndertaleAgent como orquestador).

## 2. Visión Artificial sobre Capturas de Pantalla (MediaProjection)

### Decisión
Usar MediaProjection para capturar la pantalla y procesar con visión artificial ligera (sin OpenCV obligatorio) en lugar de leer memoria del juego.

### Motivo
- Sin root: no se puede leer memoria de otra app.
- MediaProjection es la vía estándar de Android para captura de pantalla.
- Funciona con cualquier app sin integración específica.

### Alternativas Descartadas
- Lectura de memoria del juego: imposible sin root.
- Inyección de código en el juego: requiere modificación del APK original (prohibida).
- Acceso a archivos internos del juego: bloqueado por sandbox de Android.

### Limitaciones
- Requiere autorización del usuario (diálogo del sistema).
- Latencia de captura depende del dispositivo.
- No hay acceso a datos internos del juego (posición exacta, temporizadores) a menos que se inyecte el protocolo UAI.

## 3. Control vía AccessibilityService (dispatchGesture)

### Decisión
Usar AccessibilityService con dispatchGesture para simular gestos táctiles en lugar de ADB input o inyección de eventos de teclado.

### Motivo
- Sin root: AccessibilityService es la vía oficial de Android para automatización de interfaz.
- `canPerformGestures="true"` permite dispatchGesture.
- No requiere modificar el juego.

### Alternativas Descartadas
- ADB input: requiere depuración USB y computadora externa, no funciona de forma autónoma en el dispositivo.
- Inyección de eventos de teclado: requiere root o permisos especiales.
- AccessibilityService con performClick: limitado a elementos de interfaz, no funciona para gestos libres en juegos.

### Limitaciones
- Requiere que el usuario otorgue el permiso de accesibilidad en Configuración.
- No se sabe si Undertale responde a gestos de accesibilidad (debe verificarse en dispositivo real).
- Algunos juegos bloquean o ignoran eventos de accesibilidad.

## 4. Protocolo UAI como Sistema Opcional

### Decisión
Mantener el decodificador UAI como sistema opcional. La vía principal es visión artificial sobre capturas normales.

### Motivo
- El protocolo UAI NO está integrado en Undertale Android original.
- Requiere inyección de scripts GML en una copia de game.droid (fuera de alcance actual).
- MediaProjection no encontrará el paquete UAI en Undertale sin modificar.

### Alternativas Descartadas
- Depender exclusivamente de UAI: no funcionaría con Undertale original.
- Modificar el APK original del juego: prohibido por las reglas del proyecto.

### Limitaciones
- Sin UAI, no hay acceso a datos internos (temporizadores, estado de Sans, patrón actual).
- La visión artificial tiene limitada precisión y puede tener falsos positivos/negativos.

## 5. Procesamiento de Imagen Ligero (Sin OpenCV Obligatorio)

### Decisión
Implementar detección de objetos con procesamiento de imagen puro sobre arrays ARGB (Bitmap.getPixels), sin depender de OpenCV ni Pillow.

### Motivo
- Evitar dependencias grandes y pesadas.
- Funciona en dispositivos con recursos limitados.
- Más fácil de compilar y mantener.

### Alternativas Descartadas
- OpenCV Android SDK: dependencia grande, aumenta el tamaño del APK, requiere compilación nativa.
- TensorFlow Lite: sobrecarga innecesaria para detección simple por color y forma.

### Limitaciones
- Menos robusto que OpenCV para detección compleja.
- Requiere calibración de umbrales con capturas reales.

## 6. Seguimiento Temporal con ObjectTracker

### Decisión
Implementar ObjectTracker con IDs estables, asociación por proximidad y tipo, estimación de velocidad, y limpieza de objetos perdidos después de maxMissingFrames.

### Motivo
- Evitar crear objetos nuevos cada frame para el mismo peligro.
- Estimar velocidad para predicción de colisiones.
- Manejar detecciones perdidas temporalmente sin perder el rastro.

### Alternativas Descartadas
- Kalman Filter: más preciso pero más complejo y costoso computacionalmente.
- Simple re-detección cada frame: pierde identidad y no permite estimar velocidad.

### Limitaciones
- La asociación por proximidad puede fallar si dos peligros se cruzan.
- La velocidad estimada es una aproximación lineal.

## 7. Reconocimiento de Modos del Corazón por Color y Movimiento

### Decisión
Clasificar modos del corazón (NORMAL, GRAVITY_DOWN, GRAVITY_RIGHT, etc.) basado en color visual (rojo=normal, azul=gravedad) y patrón de movimiento (caída continua).

### Motivo
- Sin acceso a memoria del juego, el modo debe inferirse visualmente.
- El color del corazón en Undertale indica el modo (rojo=normal, azul=gravedad).

### Alternativas Descartadas
- Leer variable `movement` del juego directamente: imposible sin root o protocolo UAI.
- Clasificador de ML: sobrecarga innecesaria para clasificación binaria simple.

### Limitaciones
- No es 100% preciso sin datos internos del juego.
- Requiere calibración de umbrales de color con capturas reales.

## 8. Controlador Determinista (Sin ML por Ahora)

### Decisión
Implementar controlador determinista basado en predicción geométrica de colisiones y zonas seguras, sin redes neuronales ni entrenamiento.

### Motivo
- Primero demostrar que observación y control funcionan antes de entrenar.
- Menos coste computacional, más fácil de depurar.
- Cumple la regla: "No entrenar modelos complejos hasta que la observación y el control real funcionen."

### Alternativas Descartadas
- DQN/PPO desde el inicio: requeriría datos de entrenamiento y dispositivo capaz de ejecutar inferencia.
- Árboles de decisión: menos flexible que el enfoque geométrico para este dominio.

### Limitaciones
- No se adapta a patrones nuevos sin intervención manual.
- Reglas geométricas pueden fallar en situaciones complejas.

## 9. Almacenamiento JSON Local (JsonStorage)

### Decisión
Usar JSON para persistencia de experiencias, sesiones, patrones de ataque y decisiones en el almacenamiento interno de la app.

### Motivo
- Simple, legible, no requiere base de datos externa.
- Compatible con Android sin permisos especiales (context.filesDir).
- Fácil de depurar y exportar.

### Alternativas Descartadas
- SQLite: más complejo, sobrecarga para el volumen de datos esperado.
- SharedPreferences: no adecuado para listas estructuradas grandes.
- Base de datos externa/remota: viola la restricción de funcionamiento local.

### Limitaciones
- No es adecuado para consultas complejas ni grandes volúmenes de datos.
- No tiene transacciones ACID.

## 10. Umbral de Confianza para Aprendizaje

### Decisión
Decisiones con confianza por debajo de CONFIDENCE_THRESHOLD (0.6) no se convierten en reglas automáticas de aprendizaje.

### Motivo
- Evitar que decisiones de baja confianza o incorrectas se consoliden como conocimiento.
- Permitir revisión humana de decisiones dudosas.
- Cumple la regla: "No permitir que decisiones de baja confianza se conviertan automáticamente en reglas."

### Alternativas Descartadas
- Umbral fijo de 0.0 (todas las decisiones son válidas): riesgo de aprender comportamientos incorrectos.
- Umbral adaptativo: más complejo, requiere más datos para calibrar.

### Limitaciones
- Umbral fijo puede ser demasiado restrictivo o permisivo según el contexto.
- Requiere calibración con datos reales.

## 11. No Entrenar Modelos de ML Hasta Verificar Observación y Control

### Decisión
Posponer el entrenamiento de redes neuronales (DQN, PPO, etc.) hasta que la captura, detección y control funcionen en dispositivo real.

### Motivo
- Cumple la regla del proyecto: "No entrenar todavía hasta demostrar que la observación y el control real funcionan."
- Evita invertir esfuerzo en entrenamiento que podría ser inútil si el pipeline de entrada/salida no funciona.

### Alternativas Descartadas
- Entrenamiento simultáneo con desarrollo: riesgo de entrenar con datos incorrectos.

### Limitaciones
- El aprendizaje por refuerzo se retrasa hasta la Fase 5 o posterior.
