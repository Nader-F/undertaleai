# NEXT_SESSION.md — Punto de continuidad de UndertaleAI

## Dónde estamos

- **Fases 1–5 completadas.**
  - Fases 1–4: código con 150/150 sintéticas PASS (30 UAI + 25 Visión + 21 Predicción + 33 Fase 3 + 41 Fase 4).
  - **Fase 5 COMPLETADA**: compilación 100 % externa en GitHub Actions (ubuntu-latest).
    - **Tablet intacta**: sin JDK, SDK, Gradle, Termux, paquetes, cambios de sistema.
    - APK generado: `artifacts/app-debug.apk` (9.1 MB, v2 signed, targetSdk 36, SHA-256 `aa0caf4fdd031bb4208f49a12f464a02d49fc80b1284e8a4f65695c5b327d9ac`).
    - Tests en CI: **2/2 JUnit PASS** + **150/150 sintéticas PASS**.
    - Run CI final: `48796187008` (success, 2m 5s).
    - Repo: https://github.com/Nader-F/undertaleai (privado).

## Datos clave verificados (no re-auditar sin motivo)

- Tablet SM-X210, Android 16 / SDK 36, aarch64, **RAM 3,3 GiB** (variante 4 GB).
- **Espacio libre: 2,8 GB** en total (mismo volumen para /data y compartido).
- Proyecto usa AGP 8.11.1 + Gradle 8.13 + JDK 21 + Kotlin 2.0.20 + SDK 36 (compilación externa).
- El supuesto bug `ReinforcementPreparation.kt:236` es **falso positivo** (el sanitizador del harness oculta `patternDescription`). No tocar esa línea.
- APK ya existe y está verificado (`artifacts/app-debug.apk`).

## Próxima acción: Fase 6 — Integración en dispositivo real

**Requiere autorización explícita del usuario** para:

1. **Instalar APK** en la Galaxy Tab A9+ (SM-X210, Android 16):
   `adb install artifacts/app-debug.apk` (o transferencia manual + instalador).
2. **Conceder permisos** al iniciar la app:
   - MediaProjection (diálogo del sistema "¿Permitir que Undertale AI capture la pantalla?")
   - AccessibilityService (Ajustes → Accesibilidad → Undertale AI → ON)
3. **Pruebas progresivas** (sin autonomía larga hasta verificar cada etapa):
   - Abrir app → conceder permisos → capturar frames reales de Undertale
   - Detectar corazón y arena → ajustar umbrales (`VisionCalibration`)
   - Detectar peligros (huesos, blasters) → calibrar detectores
   - Validar `ObjectTracker` (IDs estables, velocidad) con frames reales
   - Verificar `CollisionPredictor` (predicciones vs realidad)
   - Probar `GameController` / `GameAccessibilityService` (cruceta táctil, gestos llegan a Undertale)
   - Conectar ciclo completo: captura → visión → tracking → predicción → decisión → control → siguiente frame
   - Medir métricas: FPS, latencia decisión, RAM/CPU, temperatura, frames perdidos
4. **Documentar** en `docs/FASE6_INFORME.md` y `docs/FASE6_TESTS.md`.

## Reglas que siguen vigentes

- No modificar archivos originales del juego (`game.droid`, ZIP).
- No compilar/instalar en la tablet (la Fase 5 ya terminó; la tablet no cambió).
- No entrenar modelos hasta verificar captura y control reales (Fase 6 completada).
- No afirmar funcionamiento real no probado en dispositivo.
- Distinguir claramente: código compilado + tests sintéticos PASS ≠ funcionamiento real en Android.

## Documentación de referencia para la siguiente sesión

- `docs/FASE5_INFORME.md` — detalle completo de compilación externa
- `docs/FASE5_TESTS.md` — resultados de todas las pruebas en CI
- `docs/ESTADO.md` — estado actual consolidado
- `memory/CURRENT_STATE.md`, `COMPLETED_WORK.md`, `PENDING_TASKS.md` — actualizados
- `artifacts/app-debug.apk` — APK listo para instalar (**actualizado**: recompilado tras el ajuste de mínimo privilegio del AccessibilityService, commit `c743822`; el APK de Fase 5 sin ajustar quedó guardado como `artifacts/app-debug-fase5-v1.apk`. El hash exacto vigente es el del último artefacto descargado en `artifacts/` (verificar con `sha256sum`; varía por build).
