# FASE 10 — Informe: Agente Local y Arquitectura GameAdapter

**Estado: IMPLEMENTADO (Arquitectura) / PENDIENTE (Modelo Local)**

---

## Parte A: Arquitectura GameAdapter

### Archivos Creados

| Archivo | Descripción |
|---------|-------------|
| `app/src/main/java/com/undertaleai/game/GameAdapter.kt` | Interfaces centrales del adapter modular |
| `app/src/main/java/com/undertaleai/game/GameRegistry.kt` | Registro de adaptadores con auto-registro |
| `app/src/main/java/com/undertaleai/game/undertale/UndertaleAdapter.kt` | Adapter de Undertale (migración del código existente) |

### Interfaces del Adapter

Cada juego puede definir:
- `GameObserver` — Cómo observar el estado del juego
- `GameDetector` — Cómo detectar entidades visuales
- `PlayerTracker` — Cómo rastrear al jugador
- `DangerAnalyzer` — Cómo reconocer peligros
- `ObjectiveEvaluator` — Cómo interpretar objetivos
- `GameControllerAdapter` — Qué controles están disponibles
- `ProgressTracker` — Cómo guardar el progreso

### Adapter de Undertale

El `UndertaleAdapter` envuelve el código existente (Fases 1-5):
- `DangerDetector` → `UndaleDetector`
- `HeartDetector` + `HeartModeDetector` → `HeartPlayerTracker`
- `BoneDetector`, `GasterBlasterDetector` → `UndertaleDangerAnalyzer`
- `CollisionPredictor` + `DeterministicController` → `SurvivalObjective`
- `GameController` → `UndertaleControllerAdapter`

Se auto-registra en `GameRegistry` al inicializarse.

### Limitaciones
- No se afirma compatibilidad con juegos no probados
- Cada adapter requiere calibración en dispositivo real
- Sin protocolo UAI inyectado, no hay acceso a variables internas

---

## Parte B: Agente de IA Local para Programación

### Archivos Creados

| Archivo | Descripción |
|---------|-------------|
| `app/src/main/java/com/undertaleai/agent/local/LocalCodeAgent.kt` | Agente principal con componentes |

### Componentes

| Componente | Responsabilidad |
|------------|-----------------|
| `ModelManager` | Carga e inferencia de modelos locales |
| `ContextAnalyzer` | Analiza archivos de juego |
| `CodeGenerator` | Genera código Kotlin para adapters |
| `TestRunner` | Ejecuta pruebas sobre código generado |
| `ChangeLogger` | Registro inmutable de cambios |

### Modelo Local Recomendado

| Modelo | Parámetros | Cuantización | Tamaño | RAM estimada |
|--------|-----------|--------------|--------|--------------|
| CodeQwen 1.5B | 1.5B | Q4_K_M | ~0.9 GB | ~1.4 GB |
| CodeGemma 2B | 2.7B | Q4_K_M | ~1.6 GB | ~2.2 GB |
| DeepSeek Coder 1.3B | 1.3B | Q4_K_M | ~0.8 GB | ~1.3 GB |

**Recomendación:** CodeQwen 1.5B Q4_K_M (Apache 2.0, cabe en 4 GB RAM)

### Límites de Seguridad

| Límite | Valor | Razón |
|--------|-------|-------|
| Auto-modificación de código principal | NO PERMITIDO | Seguridad |
| Solicitar nuevos permisos | NO PERMITIDO | Seguridad |
| Directorio de salida | `generated/adapters/` y `generated/tests/` | Aislamiento |
| Tests requeridos | SÍ (antes de considerar válido) | Calidad |

### Integración Híbrida

El agente puede delegar tareas complejas a un sistema externo autorizado, pero la aplicación sigue funcionando sin conexión para funciones básicas (decisión determinista geométrica).

---

**Nota:** El modelo local no está descargado ni instalado (el usuario debe autorizar descargas grandes). La arquitectura está lista para integrar un modelo cuantizado cuando esté disponible.
