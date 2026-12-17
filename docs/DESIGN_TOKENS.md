# UndertaleAI — Design Tokens

**Estado: IMPLEMENTADO**

---

## Paleta de Colores

### Tema Oscuro (Por Defecto)

| Token | Hex | Uso |
|-------|-----|-----|
| `undertale_bg` | `#1a1a2e` | Fondo principal de la app |
| `undertale_surface` | `#16213e` | Tarjetas, superficies elevadas |
| `undertale_surface_variant` | `#0f3460` | Superficies variantes, hover |
| `undertale_primary` | `#e94560` | Rojo corazón, acento principal |
| `undertale_primary_variant` | `#ff6b6b` | Rojo claro, estados activos |
| `undertale_secondary` | `#00d9ff` | Cian determinación, secundario |
| `undertale_accent` | `#ffbe0b` | Amarillo estrella, bordes, highlight |
| `undertale_text` | `#ffffff` | Texto principal |
| `undertale_text_secondary` | `#a0a0b0` | Texto secundario, descripciones |
| `undertale_border` | `#2d2d44` | Bordes de tarjetas, divisores |
| `undertale_success` | `#00ff88` | Estados positivos, éxito |
| `undertale_warning` | `#ffbe0b` | Estados de advertencia |
| `undertale_error` | `#ff3366` | Estados de error |

### Tema Claro (Accesibilidad)

| Token | Hex | Uso |
|-------|-----|-----|
| `undertale_bg_light` | `#f0f0f5` | Fondo principal |
| `undertale_surface_light` | `#ffffff` | Tarjetas |
| `undertale_surface_variant_light` | `#e0e0eb` | Superficies variantes |
| `undertale_primary_light` | `#c0392b` | Rojo oscuro |
| `undertale_secondary_light` | `#0099cc` | Cian oscuro |
| `undertale_accent_light` | `#cc9900` | Amarillo oscuro |
| `undertale_text_light` | `#1a1a2e` | Texto principal |
| `undertale_text_secondary_light` | `#505060` | Texto secundario |
| `undertale_border_light` | `#c0c0d0` | Bordes |
| `undertale_success_light` | `#00aa55` | Éxito |
| `undertale_warning_light` | `#cc9900` | Advertencia |
| `undertale_error_light` | `#cc0033` | Error |

## Tipografía

| Token | Familia | Peso | Tamaño | Uso |
|-------|---------|------|--------|-----|
| `displayLarge` | System Default | Bold | 32.sp | Títulos principales |
| `headlineMedium` | System Default | SemiBold | 24.sp | Secciones |
| `bodyMedium` | System Default | Regular | 14.sp | Cuerpo de texto |
| `labelSmall` | Monospace | Regular | 12.sp | Logs, diagnóstico, código |

**Nota:** No se incluyen fuentes personalizadas en el APK. Se usa el fallback del sistema (sans-serif/monospace).

## Espaciado

| Token | Valor | Uso |
|-------|-------|-----|
| `padding.screen` | 16.dp | Relleno de pantallas |
| `padding.section` | 16.dp | Relleno de secciones internas |
| `spacing.small` | 8.dp | Espaciado entre elementos pequeños |
| `spacing.medium` | 16.dp | Espaciado entre secciones |
| `spacing.large` | 24.dp | Espaciado entre tarjetas principales |
| `radius.card` | 8.dp | Radio de borde de tarjetas |
| `radius.circle` | 50% | Forma circular para indicadores |
| `radius.small` | 4.dp | Radio de borde pequeño |

## Animaciones

| Token | Valor | Uso |
|-------|-------|-----|
| `duration.fast` | 200ms | Transiciones rápidas (tabs, botones) |
| `duration.normal` | 300ms | Transiciones normales (pantallas) |
| `damping.mediumBouncy` | Spring | Animaciones elásticas (indicador captura) |
| `pulse.heart` | 1000ms | Corazón late (scale 1.0↔1.1) |
| `fade.duration` | 300ms | Fade in/out de overlays |

## Iconografía

| Token | Origen | Uso |
|-------|--------|-----|
| `ic_launcher` | Vectorial original | Icono de la app |
| `ic_launcher_round` | Vectorial original | Icono redondo de la app |
| `Icons.Default.*` | Material3 Icons | Iconos de interfaz (Settings, Play, School, etc.) |

## Icono de Launcher

Diseño vectorial original inspirado en Undertale:
- **Forma:** Corazón pixelado estilo 16x16 (determinación)
- **Colores:** Rojo corazón (#e94560), brillo blanco (#FFFFFF33), borde dorado (#ffbe0b)
- **Fondo:** Círculo azul oscuro (#1a1a2e)
- **Escalado:** Vectorial SVG, compatible con todas las densidades Android

---

**Nota:** Los tokens están definidos en `res/values/colors.xml` y `res/values/themes.xml`. La tipografía se configura en `ui/Type.kt`.
