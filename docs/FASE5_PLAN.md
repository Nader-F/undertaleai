# FASE 5 — Plan de integración Android y primera compilación

Estado: **plan presentado; el usuario decidió detener aquí la Fase 5 (2026)**. Instalación NO ejecutada; nada instalado en el dispositivo. Para retomarla: confirmar el plan en `memory/NEXT_SESSION.md` y ejecutar desde el Paso 0 de §6.

---

## 9. Rectificación: compilación EXTERNA (orden posterior del usuario)

El usuario sustituyó la vía «compilar en la tablet» por una regla absoluta:
**la Galaxy Tab A9+ no se modifica en nada** (sin JDK/SDK/Gradle/Termux/paquetes
ni cambios de sistema o almacenamiento). Toda la compilación se hará en un PC o
entorno Linux externo, con la configuración objetivo AGP 8.11.1 + Gradle 8.11.1
+ JDK 21 + Kotlin 2.0.20 inicial + SDK Platform 36. La instalación/prueba real
del APK en la tablet queda fuera de esta fase y necesitará autorización
independiente. Interpretación registrada: los edits de archivos del propio
proyecto (docs/build) y las comprobaciones en solo lectura no son «modificar el
sistema de la tablet»; instalar herramientas y compilar allí sí está prohibido.

### Auditoría del entorno externo (hecha sin tocar la tablet)

| Posible entorno externo | ¿Accesible? | Evidencia |
|---|---|---|
| Workspace SSH / PC conectado al harness | **No** | El único workspace es local en la tablet (`env_status`); no hay host SSH configurado |
| PC del usuario (acceso directo del agente) | **No** | Sin conexión alguna; el agente no puede auditarlo ni instalar en él sin que el usuario lo conecte (workspace SSH) o ejecute él mismo los comandos |
| GitHub (Actions como Linux externo) | **No todavía** | El proyecto **no es un repo git** (sin `.git`, sin remotos) y el `doctor` de GitHub devuelve **401 Bad credentials** (token rechazado). Hace falta: re-autenticar GitHub en los ajustes del harness + crear repo + push (con aprobación expresa; decidir público/privado) |
| Userspace Linux de la propia tablet | Prohibido por orden del usuario | — |

Verificación en solo lectura (sin bytecode, `PYTHONDONTWRITEBYTECODE=1`):
**150/150 sintéticas PASS** re-ejecutadas; proyecto completo = 53 archivos,
510 KB. El acceso a los archivos del proyecto desde el harness es total
(lectura/edición del árbol), que es lo que necesitan ambas vías externas:
subir el árbol a GitHub o entregarlo al PC del usuario.

### Espacio/recursos necesarios en el entorno externo (a comprobar allí antes de instalar)

Toolchain completo estimado: JDK 21 ~300 MB, Gradle 8.11.1 ~480 MB (dist),
SDK Platform 36 + Build Tools ~700 MB–1 GB, caché de dependencias
(Kotlin 2.0.20 + Compose BOM + AndroidX) ~0,5–1 GB, build ~0,4 GB.
**Total ≈ 2,5–3,5 GB de disco y ≥ 4 GB RAM recomendados** (8 GB cómodo).
En GitHub Actions (`ubuntu-latest`: ~14 GB libres, 16 GB RAM, 4 vCPU) cabe
de sobra; en el PC del usuario se audita con el script del Paso 0 antes de
instalar nada.

### Estado tras la auditoría

**Bloqueado por entorno externo no disponible.** No se instala nada hasta que
el usuario elija y habilite una vía: (A) GitHub Actions (re-autenticar + repo +
push aprobados), (B) PC propio conectado como workspace SSH, o (C) PC propio
con script de compilación ejecutado por el usuario y resultados devueltos.
Autorización del usuario para Fase 5: sí (explícita), con la condición de auditar
espacio y presentar este plan antes de instalar nada.

---

## 1. Auditoría del entorno (verificada, no supuesta)

| Dato | Valor real | Cómo se comprobó |
|---|---|---|
| Dispositivo | Samsung Galaxy Tab A9+ SM-X210 | `getprop ro.product.model` → `SM-X210` |
| Android | 16 (release 16, SDK 36) | `getprop ro.build.version.*` |
| Arquitectura | aarch64 (arm64-v8a) | `uname -m` |
| RAM total | 3.498.244 kB ≈ **3,3 GiB** (variante 4 GB) | `/proc/meminfo` MemTotal |
| RAM disponible en el momento | ~913 MB (MemAvailable) | `/proc/meminfo` |
| Espacio libre | **2,8 GB** (disco 48G, 95 % usado) | `df -h . $HOME` (emulated y /data = mismo volumen) |
| Java / Gradle / aapt2 / D8 / kotlinc | **Ninguno instalado** | `which` vacío; `env_status`: "Java not installed" |
| Android SDK | **No instalado** (`$HOME/android-sdk` inexistente) | `ls` |
| Wrapper de Gradle | **No existe** en el proyecto (sin `gradlew` ni `gradle/wrapper`) | `ls` |
| Linux userspace del harness | Instalado ✓ (bash, git, python3, node) | `env_status` |
| Shizuku | Conectado ✓ (no necesario para compilar) | `env_status` |
| Root | No usado ni solicitado (regla del proyecto) | `env_status` |

Implicación RAM: el proyecto declara `-Xmx2048m` en `gradle.properties`. Con
3,3 GiB totales y ~0,9 GiB disponibles en reposo, ese heap + daemon de Kotlin
puede matar el proceso (exit 137). El plan de compilación reduce heap y
paralelismo (ver §5).

Implicación espacio: `/data` y el almacenamiento compartido son el mismo volumen
de 48 GB. Todo (JDK, SDK, cachés de Gradle, outputs) compite por los mismos
2,8 GB. No se borrará ningún archivo personal ni APK original para liberar
espacio; si se necesita más margen, lo libera el usuario manualmente.

## 2. Estado real del proyecto (revisado antes de planificar)

| Pieza | Estado |
|---|---|
| `build.gradle.kts` raíz | AGP **8.5.2**, Kotlin **2.0.20**, Compose plugin 2.0.20 (`apply false`) |
| `app/build.gradle.kts` | namespace `com.undertaleai`, **compileSdk/targetSdk 36**, minSdk 26, Java 17, Compose BOM **2024.09.02**, core-ktx 1.13.1, lifecycle 2.8.6, activity-compose 1.9.2, junit 4.13.2 |
| `settings.gradle.kts` | Un solo módulo `:app`; repos google()/mavenCentral()/gradlePluginPortal() |
| `gradle.properties` | `-Xmx2048m`, AndroidX, R no transitivo |
| `AndroidManifest.xml` | Correcto para target 36: `FOREGROUND_SERVICE_MEDIA_PROJECTION` + servicio `mediaProjection`, `POST_NOTIFICATIONS`, MainActivity `exported=true` con LAUNCHER, AccessibilityService declarado con su config. Sin `android:icon` (warning menor de aapt, no bloquea) |
| Código Kotlin | 39 fuentes + 2 tests JUnit. Fases 1–4; 150/150 sintéticas PASS (re-ejecutadas en Fase 4) |
| `local.properties` | No existe (se creará apuntando a `$HOME/android-sdk`; va en `.gitignore`) |

## 3. Compatibilidad de versiones (el problema principal)

Documentación oficial de AGP consultada vía Context7 (developer.android.com):

- **AGP 8.8: API máxima 35.** AGP 8.5.2 (actual) ≤ 35 → **compileSdk 36 no soportado**.
- **AGP 8.11: API máxima 36** ✓.

Por tanto, antes de compilar hay que alinear versiones (cambio mínimo, solo
build):

| Pieza | Actual | Objetivo | Motivo |
|---|---|---|---|
| AGP | 8.5.2 | **8.11.1** | compileSdk 36 |
| Gradle | (sin wrapper; el que instale `android_sdk_install` se comprobará con `gradle --version`) | **8.11.1** (default de AGP 8.11), generado con `gradle wrapper` si el binario instalado es compatible; si el instalado fuera 9.x, se fija wrapper 8.11.1 y se usa vía `./gradlew`, o se valora subir AGP a 8.13.x | AGP 8.11 exige Gradle 8.11.1+; AGP 8.x es incompatible con Gradle 9 |
| JDK | — | **OpenJDK 21** (el de `android_sdk_install`) | AGP 8.11/Gradle 8.11 corren en JDK 21; `compileOptions` Java 17 se mantiene (bytecode 17) |
| Kotlin | 2.0.20 | 2.0.20 primero; **2.1.21 como fallback** si KGP/cmp se queja con AGP 8.11 | 2.0.20 es contemporáneo de AGP 8.5; con 8.11 puede dar warnings o fallar el compose plugin |
| Dependencias AndroidX | BOM 2024.09.02 etc. | Sin cambio inicial | Compiladas contra SDK 34/35: compilan contra 36 sin problema; targetSdk 36 solo afecta a comportamientos en tiempo de ejecución (sin `.so` propios → sin impacto de page-size 16 KB) |

Bibliotecas y licencias: AGP descargará platform android-36 y build-tools en
`$HOME/android-sdk` **solo tras aceptar la licencia del SDK** (decisión del
usuario; se preguntará antes, nunca aceptada en silencio). El `aapt2` de Google
es x86 y no ejecutaría en aarch64: se usará el `aapt2` aarch64 instalado con la
bandera/propiedad de override de AGP en cada comando de build (nunca commiteada).

## 4. Presupuesto de espacio (estimación conservadora; se verifica con `df` tras cada paso)

| Paso | Qué ocupa | Estimación |
|---|---|---:|
| 1 | OpenJDK 21 (prefijo del harness) | ~250 MB |
| 2 | D8 + aapt2 aarch64 + apksigner + `android.jar` API 36 + Gradle (binario del paquete) | ~300 MB |
| 3 | SDK que descarga AGP en `$HOME/android-sdk`: platform-36 + build-tools | ~450–650 MB |
| 4 | Caché de dependencias Gradle (Kotlin plugin, Compose, AndroidX) — primer build | ~500–1000 MB |
| 5 | Salida de build `app/build` + APKs | ~200–400 MB |
| — | Wrapper dist 8.11.1 **solo si** se genera wrapper y se usa `./gradlew` | +~480 MB (a evitar en primera pasada si el Gradle instalado sirve) |
| **Total sin wrapper** | | **~1,7–2,6 GB** |
| **Libre actual** | | **2,8 GB** |

Conclusión: cabe en el escenario esperado, pero **justo**. Por eso el plan es
incremental con puerta de espacio: tras cada paso se ejecuta `df` y se **aborta**
si quedan < 600 MB libres, informando al usuario (sin borrar nada personal;
la caché de Gradle y los outputs sí son borrables y regenerables).

**Alternativas si resulta insuficiente:**
1. Que el usuario libere espacio manualmente (recomendado ≥ 1 GB).
2. Compilar con el Gradle del paquete sin descargar la distribución del wrapper
   (ahorra ~480 MB).
3. Reducir caché: descargar dependencias una sola vez y limpiar
   `app/build` entre intentos fallidos.
4. Último recurso: ruta manual sin Gradle para un subconjunto — inviable para
   este proyecto (Kotlin + Compose exigen Gradle). Si llegara ese caso, se
   pararía y se presentaría como decisión al usuario.

En ningún caso se borran archivos personales ni el APK original de Undertale.

## 5. Plan de memoria para compilar con 3,3 GiB

- `org.gradle.jvmargs=-Xmx1024m` (desde 2048m), `org.gradle.parallel=false`,
  `org.gradle.workers.max=1`, `-Dorg.gradle.native=false`.
- Daemon de Kotlin con memoria limitada o `in-process` si hiciera falta.
- Build en segundo plano (`shell_background`) con la app en primer plano y
  pantalla activa; primer build = descargas + compilación (varios minutos).
- Si el proceso muere (137/OOM), se baja el heap y se reintenta; si ni así,
  se declara el bloqueo con evidencia, no se inventa éxito.

## 6. Secuencia de instalación y primera compilación (paso a paso, verificable)

0. **Congelación**: re-ejecutar las 5 baterías sintéticas (deben dar 150 PASS)
   y crear copia de seguridad del árbol del proyecto (sin tocar nada fuera).
1. `android_sdk_install(platform=36, gradle=true)` — instala OpenJDK 21, D8,
   aapt2 aarch64, apksigner, Gradle y `android.jar` API 36. Verificar con
   `java -version`, `gradle --version`, `aapt2 version`, `d8 --version`. `df`.
2. Ajuste mínimo de versiones: AGP 8.5.2 → 8.11.1 en build raíz (+Kotlin según
   necesidad); wrapper o binario según §3; `local.properties` →
   `$HOME/android-sdk`; heap reducido (§5). Anotar cada cambio.
3. **Preguntar al usuario** por la licencia del SDK de Google. Solo con sí:
   escribir `android-sdk-license` y dejar que AGP descargue platform/build-tools.
4. `./gradlew :app:assembleDebug` (o `gradle` directo) con override de aapt2
   aarch64. Corregir el **primer error real** y reintentar. Registrar todo.
5. Tests Kotlin: `gradle :app:testDebugUnitTest` (Crc16Test, UaiDecoderTest).
6. Verificar APK: `apksigner verify`, tamaño, `aapt2 dump badging`.
7. Instalación en la tablet e **integración progresiva** (sin autonomía larga
   hasta verificar cada etapa): abrir app → permiso MediaProjection → frames →
   corazón/arena → peligros → tracking → predicción → control táctil seguro →
   ciclo completo → métricas (FPS, latencia, RAM/CPU, temperatura, frames
   perdidos). Cada etapa con captura/logcat como evidencia o declarada no probada.

## 7. Seguridad e integridad (recordatorio operativo)

Sin root; no modificar el APK original de Undertale ni archivos fuera de
`UndertaleAI/` (salvo el toolchain en el prefijo del harness y `local.properties`);
no instalar servicios innecesarios; no exponer claves; ninguna compra.
Cambios de código solo para errores reales de compilación/integración,
registrados en `FASE5_INFORME.md`.

## 8. Mapa de documentación de la fase

- `docs/FASE5_PLAN.md` — este archivo.
- `docs/FASE5_INFORME.md` — resultado de instalación/compilación (al ejecutar).
- `docs/FASE5_TESTS.md` — pruebas en dispositivo con evidencia (al probar).
- Actualizar `docs/ESTADO.md`, `memory/CURRENT_STATE.md`,
  `memory/COMPLETED_WORK.md`, `memory/PENDING_TASKS.md`, y crear
  `memory/SESSION_LOG.md` + `memory/NEXT_SESSION.md` (no existen aún).
