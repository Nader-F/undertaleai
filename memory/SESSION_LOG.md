# SESSION_LOG.md — Registro de sesiones de UndertaleAI

## Sesión Fase 5 — Parte 1: Auditoría externa y plan (sin tocar la tablet)

- **Regla nueva del usuario**: la Galaxy Tab A9+ no se modifica en nada. Nada de
  JDK/SDK/Gradle/Termux en la tablet. Compilación solo en PC/entorno externo
  (AGP 8.11.1 + Gradle 8.11.1 + JDK 21 + Kotlin 2.0.20 + SDK 36). Instalación
  real del APK en tablet = fuera de esta fase, autorización independiente.
- Auditoría de entorno externo realizada en solo lectura:
  - Workspace SSH/PC conectado: **no existe** (único workspace local en la tablet).
  - GitHub: el proyecto **no es repo git** y el token configurado es rechazado
    (**401 Bad credentials**, vía `doctor`). Vía Actions bloqueada hasta
    re-autenticar en Ajustes → GitHub y aprobar crear repo + push.
  - PC del usuario: sin acceso del agente; requiere workspace SSH o ejecución
    manual por el usuario con el script que se le entregue.
- Verificación del proyecto (solo lectura, `PYTHONDONTWRITEBYTECODE=1`):
  **150/150 sintéticas PASS** (30+25+21+33+41). Proyecto: 53 archivos, 510 KB.
- **Sin instalaciones ni cambios de sistema en la tablet.** Único cambio:
  documentación (`docs/FASE5_PLAN.md` §9, este log).
- Pendiente de decisión del usuario: vía externa A (GitHub Actions),
  B (PC por SSH) o C (PC manual con script). Detalle en `docs/FASE5_PLAN.md` §9
  y en `memory/NEXT_SESSION.md`.

---

## Sesión Fase 5 — Parte 2: Compilación en GitHub Actions (COMPLETADA)

**Fecha:** 2026-12-11  
**Usuario re-autenticó GitHub** (token válido como Nader-F, scopes `repo` + `workflow`).  
**Repositorio creado:** https://github.com/Nader-F/undertaleai (privado).  
**Run CI final:** `48796187008` (2m 5s, success).

### Cambios para compilar (5 commits incrementales, cada uno probado en CI)

| Commit | Qué se arregló |
|---|---|
| `0b852cb` | Definir `Danger`/`DangerType` (nunca existían), `var` en tracker, bucle `findRayAngle` sin desestructurar, `Byte.toInt()`, `it.value` vs `it.second` |
| `7d750d8` | `MediaProjection` callback nullable-safe, `coerceIn` con `Int`, `cluster.size.toFloat()`, `s.hx/s.hy` en closure, `Pair` explícito, import `Decision` |
| `737cdd3` | `Action.name` → `actionName` (colisión con `Enum.name`) |
| `2a739fd` | `@JvmName` en 3 sobrecargas `threats`, eliminar getters redundantes `getActiveDangers`/`getActiveObjects` |
| `a896ddc` | `DangerDetector` usa propiedades `activeObjects`/`activeDangers` |

**Total:** 10 archivos modificados, ~70 líneas. Sin cambios de lógica, solo arreglos de sintaxis/tipos para que el compilador acepte el código existente.

### Configuración de compilación (externa)

| Herramienta | Versión | Nota |
|---|---|---|
| JDK | Temurin 21 | `setup-java@v4` |
| Gradle | 8.13 (wrapper) | AGP 8.11.1 **exige ≥ 8.13** (plan inicial 8.11.1 corregido por error real) |
| AGP | 8.11.1 | Primer AGP con compileSdk 36 (8.5.2 ≤ API 35) |
| Kotlin | 2.0.20 | Sin cambios; compatible |
| Android SDK | Platform 36 + Build Tools 36.0.0 | `sdkmanager` en CI |

### Resultados

| Métrica | Valor |
|---|---|
| APK | `artifacts/app-debug.apk` (9,578,069 bytes) |
| SHA-256 | `aa0caf4fdd031bb4208f49a12f464a02d49fc80b1284e8a4f65695c5b327d9ac` |
| Firma | v2 (apksigner verified) |
| targetSdk / compileSdk | 36 |
| JUnit tests | **2/2 PASS** (`Crc16Test`, `UaiDecoderTest`) |
| Sintéticas Python | **150/150 PASS** (en CI) |
| Run CI | `48796187008` (success, 2m 5s) |
| Tablet | **Intacta** (sin JDK, SDK, Gradle, cambios) |

### Documentación generada

- `docs/FASE5_INFORME.md` — informe completo de compilación
- `docs/FASE5_TESTS.md` — detalle de pruebas y resultados
- `docs/ESTADO.md` — actualizado a Fase 5 completada
- `memory/CURRENT_STATE.md`, `COMPLETED_WORK.md`, `PENDING_TASKS.md`, `NEXT_SESSION.md` — actualizados

---

## Próxima sesión: Fase 6 (integración en dispositivo real)

Requiere autorización explícita del usuario para:
1. Instalar `artifacts/app-debug.apk` en la Galaxy Tab A9+ (SM-X210, Android 16)
2. Conceder permisos MediaProjection y AccessibilityService
3. Ejecutar pruebas progresivas: captura → visión → tracking → predicción → decisión → control → ciclo completo
4. Calibrar umbrales y cruceta con capturas reales

La tablet no se ha modificado en nada durante toda la Fase 5.

---

## Sesión Fase 6 (preparación) — Mínimo privilegio en AccessibilityService

- Auditoría (solo lectura) de `GameAccessibilityService.kt` + `accessibility_service_config.xml`:
  el código **consume cero eventos** (`onAccessibilityEvent` vacío, línea 29) y solo
  despacha gestos (`dispatchGesture` líneas 43/51). Sin uso de nodos/contenido en todo el proyecto.
- Cambio aplicado **solo en el XML** (commit `c743822`, 1 archivo): `typeAllMask` →
  `typeWindowsChanged` (mínimo válido: la doc oficial exige ≥1 tipo), fuera
  `flagReportViewIds` y `notificationTimeout`, `canRetrieveWindowContent=false`.
  `canPerformGestures=true` intacto (obligatorio para `dispatchGesture`).
- Recompilación CI run `49544909472`: **success** — JUnit + 150/150 sintéticas PASS,
  firma v2 verificada. Config compilada dentro del APK verificada con `aapt2 dump xmltree`
  (viejo: eventTypes=`0xffffffff`, flags=`0x11`, canRetrieve=`true`; nuevo: `0x00400000`, `0x01`, `false`).
- **Nada instalado en la tablet** (por orden expresa en esta tarea). La validación en
  dispositivo (que el servicio conecta y los swipes llegan) queda para la instalación
  manual autorizada de la Fase 6.

---

## Compatibilidad Undertale → Android 16 (auditoría + parche sobre copia, SIN instalar)

- Causa exacta del rechazo: `targetSdkVersion 23` < suelo de Android 15/16 (mínimo 24,
  `INSTALL_FAILED_DEPRECATED_SDK_VERSION`). Descartado el problema de arquitectura: la tablet
  declara abilist `arm64-v8a,armeabi-v7a,armeabi` (ejecuta 32-bit nativo) y ambas `.so`
  (`libyoyo`, `libopenal`, ELF32-ARM) tienen align 4096 = página del dispositivo.
- Solución aplicada sobre COPIA (original en Descargas intacto, hash `c4d9b659…` pre/post):
  parche binario de 1 entero en el manifiesto compilado (`targetSdkVersion 23→24`, offset 2712),
  ZIP reescrito conservando todo lo demás byte a byte y re-firma local v1+v2.
- Resultado: `artifacts/Undertale-target24.apk` (131,350,777 bytes,
  SHA-256 `c45a1019a3e97d300cab4384c205e68ad278e91099eef063e7d7c4a21d86cc90`).
  Badging idéntico salvo la línea de targetSdk; entradas iguales salvo manifiesto y META-INF.
- **No instalado en la tablet por restricción de la tarea.** Instalable en principio según el
  análisis estático; el arranque real del runner de 2013 queda pendiente de la instalación
  manual autorizada. Detalle completo en `docs/UNDERTALE_APK_AUDITORIA.md`.
