# NEXT_SESSION.md — Punto de continuidad de UndertaleAI

## Dónde estamos

- Fases 1–4 completadas en código sin compilar. **150/150 sintéticas PASS**
  (30 UAI + 25 Visión + 21 Predicción + 33 Fase 3 + 41 Fase 4), re-verificadas
  en la auditoría de Fase 5 externa.
- **Fase 5 reorientada por orden del usuario: compilación 100 % externa.**
  La tablet NO se modifica en nada (sin JDK/SDK/Gradle/Termux/paquetes).
  Objetivo externo: AGP 8.11.1 + Gradle 8.11.1 + JDK 21 + Kotlin 2.0.20 + SDK 36.
- Auditoría externa hecha: **no hay entorno externo alcanzable todavía** —
  sin workspace SSH/PC; el proyecto no es repo git y el token de GitHub da
  401. **Nada instalado en ningún sitio.** Bloqueo y vías en `docs/FASE5_PLAN.md` §9.
- Siguiente acción: el usuario elige vía externa — A) GitHub Actions
  (re-autenticar GitHub + aprobar repo/push), B) PC conectado por SSH, o
  C) PC propio ejecutando el script de compilación que se le entregue.
  Solo entonces: Paso 0 (auditar espacio/recursos allí) → instalar allí →
  wrapper → tests → `assembleDebug` → verificar APK. La prueba real del APK
  en la tablet necesitará otra autorización independiente.

## Datos clave verificados (no re-auditar sin motivo)

- Tablet SM-X210, Android 16 / SDK 36, aarch64, **RAM 3,3 GiB** (variante 4 GB).
- **Espacio libre: 2,8 GB** en total (mismo volumen para /data y compartido).
- Proyecto: AGP 8.5.2 (máx. API 35) → hay que subir a **AGP 8.11.1** para
  compileSdk 36; Gradle objetivo 8.11.1; JDK 21 del `android_sdk_install`.
- El supuesto bug `ReinforcementPreparation.kt:236` es **falso positivo**
  (el sanitizador del harness oculta `patternDescription`). No tocar esa línea.
- Presupuesto estimado sin wrapper: 1,7–2,6 GB. Abortar si quedan < 600 MB.
  No borrar archivos personales ni el APK original; no usar root.

## Al retomar

1. Leer `docs/FASE5_PLAN.md` completo (auditoría, compatibilidad, presupuesto).
2. Confirmar licencia del SDK con el usuario antes de que AGP descargue piezas.
3. Ejecutar Paso 0 (sintéticas + backup), Paso 1 (`android_sdk_install`
   platform=36, gradle=true), verificando con `df` tras cada paso.
4. Registrar errores reales en `docs/FASE5_INFORME.md`; pruebas en dispositivo
   en `docs/FASE5_TESTS.md`. No afirmar funcionamiento en Android sin probarlo.

## Reglas que siguen vigentes

No modificar originales; no compilar/instalar fuera de lo autorizado en Fase 5;
no entrenar modelos hasta verificar captura y control reales; no afirmar
funcionamiento real no probado.
