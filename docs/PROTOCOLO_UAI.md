# Protocolo de telemetría UAI (Undertale AI)

Paquete "in-band": el juego dibuja el estado en la esquina superior izquierda de la vista
(`uai_draw.gml`). La app lo captura por pantalla y lo decodifica. No usa sockets ni red.

## Render

- Celda = 3×3 píxeles.
- 213 columnas por fila (`COLS = 213`).
- Cada palabra de 16 bits ocupa 8 celdas; cada celda codifica 2 bits (0..3).
- Nivel de gris = `lv * 85` → 0, 85, 170, 255.
- Fondo negro. El paquete empieza en `(view_xview[0], view_yview[0])`.

## Palabras (16 bits, little-endian en el códec de referencia)

Total: `HDR + 7 * hazardCount` palabras, con `HDR = 25` y `hazardCount ≤ 32`.

### Cabecera (índices 0..24)

| Índice | Campo | Escala |
|---|---|---|
| 0 | magic `0xA5C3` | — |
| 1 | `(version << 8) | hazardCount` | version=1 |
| 2 | frame | — |
| 3 | room | s16 |
| 4 | mnFight | s16 |
| 5 | myFight | s16 |
| 6 | bmEnUno | s16 (×10) |
| 7 | hp | s16 |
| 8 | maxHp | s16 |
| 9 | km | s16 |
| 10 | invc | s16 |
| 11 | x | s16 (÷4) |
| 12 | y | s16 (÷4) |
| 13 | hspeed | s16 (÷64) |
| 14 | vspeed | s16 (÷64) |
| 15 | movement | s16 |
| 16 | jumpStage | s16 |
| 17 | keys | u16 |
| 18 | sp | s16 (÷16) |
| 19..22 | border[0..3] | s16 |
| 23 | turnTimer | s16 |
| 24 | CRC16 | — |

### Peligro k (índices `25 + 7k` .. `31 + 7k`)

| Offset | Campo | Escala |
|---|---|---|
| +0 | `cls | (type << 8)` | — |
| +1 | x | s16 (÷4) |
| +2 | y | s16 (÷4) |
| +3 | vx | s16 (÷64) |
| +4 | vy | s16 (÷64) |
| +5 | e1 | s16 |
| +6 | e2 | s16 |

## CRC16-CCITT

- Polinomio `0x1021`, init `0xFFFF`.
- Se procesan todas las palabras salvo el índice 24 (el propio CRC).
- Cada palabra se procesa como dos bytes: alto y luego bajo.
- Equivale a `uai_codec.py` y `uai_draw.gml`.

## Validación (decodificador)

1. `words.length ≥ 25`.
2. `words[0] == 0xA5C3`.
3. `version == 1`.
4. `hazardCount ≤ 32`.
5. `words.length ≥ 25 + 7*hazardCount`.
6. CRC válido.
7. Las palabras extra de la última fila (celdas vacías) se truncan al número esperado.

## Archivos

- `core/telemetry/Crc16.kt` — CRC16.
- `core/telemetry/UaiDecoder.kt` — decodificador (Bitmap o array ARGB).
- `core/telemetry/UaiEncoder.kt` — codificador de referencia (tests).
- `core/telemetry/UaiHeader.kt`, `UaiHazard.kt`, `UaiPacket.kt` — modelo.
- `tools/validate_uai_protocol.py` — validación ejecutable (30/30 PASS).
