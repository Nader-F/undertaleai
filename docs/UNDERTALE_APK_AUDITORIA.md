# UNDERTALE — Informe de diagnóstico de incompatibilidad y parche de compatibilidad

**Dispositivo:** Samsung Galaxy Tab A9+ (SM-X210), Android 16 (SDK 36), aarch64, sin root.
**Restricción respetada:** no se instaló nada en la tablet; el APK original no se modificó.
**Scripts:** `tools/audit_undertale_apk.py`, `tools/prepare_undertale_copy.py`,
`tools/patch_undertale_target24.py`, `tools/verify_undertale_patched.py`.

---

## CAUSA EXACTA DE LA INCOMPATIBILIDAD

**Bloqueo principal (el que rechaza la instalación en Android 16): el suelo de `targetSdkVersion`.**
Desde Android 15 (y por tanto en Android 16) el sistema **no instala** apps con
`targetSdkVersion < 24` (`INSTALL_FAILED_DEPRECATED_SDK_VERSION`), sin importar la fuente
(sideload incluido). Este APK declara **`targetSdkVersion: 23`** → rechazo inmediato al intentar instalarlo.

**No es la arquitectura:** estos titulares se descartaron con evidencia:

| Hipótesis | Veredicto | Evidencia |
|---|---|---|
| ABI `armeabi` (32-bit) incompatible con el dispositivo | **Descartada** | `ro.product.cpu.abilist = arm64-v8a,armeabi-v7a,armeabi`: la tablet **sí** soporta procesos 32-bit (`armeabi` incluido) |
| Librerías corruptas / ELF inválido | **Descartada** | Ambas `.so` ELF 32-bit LE, ET_DYN, máquina ARM (40), `PT_LOAD` align 4096 = página del dispositivo (4096) |
| Firma inválida | **Descartada como causa** | Firma v1 válida (certificado AOSP de la época GM). Ojo: con `targetSdk ≥ 24` la v1-sola ya no bastaría — por eso se re-firmó v1+v2 |
| Formato APK / ZIP | **Descartada** | ZIP íntegro (238 entradas), libs DEFLATED (extracción legacy válida para target 24) |

Conclusión: **un solo número en el manifiesto** (`targetSdkVersion 23`) es el que impide instalar
un juego cuyas librerías 32-bit el dispositivo sí puede ejecutar.

## FASE A — Evidencias

| Pieza | Dato |
|---|---|
| APK original | `Download/Undertale(Esp)v3_ByRichardGames.apk`, 131,431,475 bytes (125.3 MB), SHA-256 `c4d9b659364d3fba8209589222acdb03fd956525a4c62ecbb7a57915a22d5dce` |
| Paquete / versión | `com.companyname.empty`, versionCode `1000000`, versionName `1.0.0` |
| Construido contra | platformBuild `4.1.1-eng.compiler.1366173375` (API 16, era GameMaker:Studio 1.x) |
| `minSdkVersion` / `targetSdkVersion` | 9 / **23** |
| Actividad | `com.companyname.empty.RunnerActivity` (launcher) |
| Permisos | solo `android.permission.BLUETOOTH` (normal, sin runtime) |
| `native-code` | `'armeabi'` (única ABI) |
| Librerías | `lib/armeabi/libyoyo.so` (4,862,512 B, runner GameMaker) y `lib/armeabi/libopenal.so` (312,924 B, audio); ambas ELF32-ARM, DEFLATED en el ZIP, align 4096 |
| Firma original | **solo v1** (`META-INF/CERT.SF/.RSA`), certificado `CN=Android…` (debug AOSP de la época), RSA-2048 |
| `game.droid` | suelto en Descargas ≡ `assets/game.droid` del APK: 58,306,672 bytes, SHA-256 `e2b64fd9715e932130de6c8427a47d038d06305d2c246e5b914cac1b40dfc4e7`, magic `FORM` — **íntegro, no se tocó** |
| Dispositivo | abilist `arm64-v8a,armeabi-v7a,armeabi`, PAGE_SIZE 4096, `com.companyname.empty` **no** instalado (`pm path` vacío) |

## FASE B — Viabilidad

- **Convertir `armeabi`→`arm64-v8a` automáticamente: imposible/no aplica.** `libyoyo.so` es el
  runtime compilado de GameMaker (C++); no existe conversión binaria. Tampoco hace falta:
  el dispositivo ejecuta procesos ARM 32-bit de forma nativa.
- **Solución viable (mínima):** sobre una **copia**, subir `targetSdkVersion` 23→24 (el mínimo
  que Android 16 acepta; cambio de comportamiento mínimo frente a saltar a 36) y re-firmar
  con **v1+v2** (obligatorio desde target 24). Recursos, dex, scripts (game.droid), escenas
  y librerías quedan **byte a byte idénticos** (verificado por hash de entradas).
- Alternativa descartada: re-exportar con GameMaker moderno — requiere el proyecto fuente
  (`.gmy/.yyp`), que no existe aquí; solo hay el juego compilado.
- Riesgos residuales a target 24 (a confirmar solo instalando): cambios de comportamiento de
  Android 7+ (multiventana, permisos en tiempo de ejecución ya vigentes desde 23, rutas de
  almacenamiento directo). El runner GM 1.x es de 2013: su arranque real en Android 16
  (contexto OpenGL ES 2.0, OpenAL, escritura de saves) **no está probado** hasta instalarlo.

## FASE C — Implementación sobre copia (original intacto)

1. Copia verificada por hash → `artifacts/undertale-original-copy.apk` (mismo SHA-256 que el original).
2. Parche quirúrgico del **manifiesto compilado**: atributo `targetSdkVersion` del elemento
   `uses-sdk` localizado en el string pool (índice 5 de 61) y en el chunk de elemento;
   entero INT_DEC en el offset **2712** del `AndroidManifest.xml` binario: **23 → 24**
   (con aserción de valor previo y relectura de verificación; `minSdkVersion=9` intacto).
   Script: `tools/patch_undertale_target24.py`.
3. ZIP reescrito conservando compresión/metadatos por entrada; comparación por hashes:
   **solo difiere `AndroidManifest.xml`** fuera de `META-INF`.
4. Re-firma local v1+v2 con keystore nuevo (`artifacts/undertale-compat.keystore`, alias
   `undertale-compat`; contraseña en `artifacts/keystore-password.txt`, **no** commiteada).

### APK resultante

| Campo | Valor |
|---|---|
| Ruta | `UndertaleAI/artifacts/Undertale-target24.apk` |
| Tamaño | 131,350,777 bytes |
| SHA-256 | `c45a1019a3e97d300cab4384c205e68ad278e91099eef063e7d7c4a21d86cc90` |
| Firma | v1+v2 verificadas (`apksigner verify`: v1 true, v2 true); certificado nuevo `CN=Undertale Compat Local…` SHA-256 `b75103545dd4c41042bddd3e97d1df74711889038ae903adde9213e717fc69ea` |
| Badging vs original | **única línea distinta**: `targetSdkVersion:'23'` → `'24'` |

## FASE D — Pruebas realizadas (sin instalar)

- ✅ Hash del original en Descargas al inicio y al final: `c4d9b659…` idéntico → **original intacto**.
- ✅ Auditoría ELF/badging/manifiesto/firma del original (script reproducible).
- ✅ Parche: relectura interna 23→24; diff de entradas ZIP (solo manifiesto fuera de META-INF);
  `libyoyo.so`/`libopenal.so`/`game.droid` con hash idéntico (`game.droid e2b64fd9…`).
- ✅ `aapt2 dump badging` del parcheado: solo cambia la línea de targetSdk.
- ✅ `apksigner verify --verbose` del parcheado: **Verifies** (v1+v2).
- ⏳ **Pendiente (requiere instalación manual autorizada):** instalar `Undertale-target24.apk`,
  abrir el juego y comprobar arranque del `RunnerActivity` en Android 16. Hasta entonces
  **no se afirma que funcione**: está demostrado que el instalador ya no debe rechazarlo por
  `targetSdk`, y que el dispositivo puede ejecutar sus librerías 32-bit; el arranque real
  del runner de 2013 (GL/audio/saves) solo se sabrá instalándolo.
- Nota de instalación futura: al tener firma distinta, el sistema lo tratará como app nueva
  con el mismo paquete `com.companyname.empty`; como el original no está instalado, no hay
  conflicto de actualización. Play Protect puede mostrar avisos a apps sideload/modificadas:
  no se recomienda ni hace falta desactivarlo para esta prueba (decisión del usuario).

## Archivos

- **Intacto:** `Download/Undertale(Esp)v3_ByRichardGames.apk`, `Download/game.droid`
- **Copia de trabajo:** `artifacts/undertale-original-copy.apk`
- **Resultado:** `artifacts/Undertale-target24.apk` (+ intermedios y keystore en `artifacts/`, fuera de git)
- **Scripts:** `tools/audit_undertale_apk.py`, `tools/prepare_undertale_copy.py`,
  `tools/patch_undertale_target24.py`, `tools/verify_undertale_patched.py`
- **UndertaleAI (app):** sin cambios de código (`app/` intacto); solo se añade este informe y los scripts.
