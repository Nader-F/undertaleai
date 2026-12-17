# FASE 6 — Informe: Integración en Dispositivo Real

**Estado: PENDIENTE — Requiere instalación manual en Galaxy Tab A9+**

---

## Resumen

La Fase 6 requiere que el usuario instale manualmente ambos APKs en la Galaxy Tab A9+ (SM-X210, Android 16) y conceda los permisos necesarios. Esta fase no puede ejecutarse sin autorización explícita del usuario.

## APKs Listos

| APK | Ruta | SHA-256 | Descripción |
|-----|------|---------|-------------|
| UndertaleAI | `artifacts/app-debug.apk` | `afe21fd26bf2c5f2f702770ef6d1bad005072f5c89f9de38050112a62221a496` | App de IA (9.1 MB, v2 signed, targetSdk 36) |
| Undertale parcheado | `artifacts/Undertale-target24.apk` | `c45a1019a3e97d300cab4384c205e68ad278e91099eef063e7d7c4a21d86cc90` | Undertale targetSdk 24, v1+v2 |

## Pasos Requeridos (Usuario)

1. **Instalar APKs** desde el explorador de AndroidHarness (`workspace/UndertaleAI/artifacts/`)
2. **Conceder MediaProjection** — diálogo "¿Permitir que Undertale AI capture la pantalla?"
3. **Conceder AccessibilityService** — Ajustes → Accesibilidad → Undertale AI → ON
4. **Abrir Undertale** (target24) y verificar arranque
5. **Validar pipeline** en modo JUGAR (captura → visión → tracking → predicción → decisión → control)

## Criterios de Éxito

- [ ] App instala y abre sin errores
- [ ] MediaProjection concede captura de pantalla
- [ ] AccessibilityService está activo
- [ ] Se detectan frames reales de Undertale
- [ ] Corazón (♥) detectado con confianza > 0.5
- [ ] Peligros (huesos/blasters) detectados y rastreados
- [ ] Control del juego responde a gestos del agente
- [ ] FPS estable > 15 en perfil equilibrado

## Documentación Relacionada

- `docs/FASE6_TESTS.md` — Métricas detalladas y resultados
- `docs/ESTADO.md` — Estado general del proyecto
- `docs/UNDERTALE_APK_AUDITORIA.md` — Auditoría del APK parcheado

---

**Nota:** No se afirma funcionamiento real sin pruebas en dispositivo. Esta fase requiere instalación manual autorizada.
