"""Validación ejecutable de la lógica del protocolo UAI (espejo de UaiDecoder/UaiEncoder Kotlin).
No usa Pillow ni OpenCV: trabaja con arrays de píxeles. Sirve para demostrar que el
protocolo se codifica/decodifica correctamente en este entorno."""
CELL, COLS, HDR, MAXH, MAGIC, VER = 3, 213, 25, 32, 0xA5C3, 1

def s16(v):
    v = int(round(v)); v = max(-32768, min(32767, v)); return v & 0xFFFF

def un16(w): return w - 65536 if w >= 32768 else w

def crc16(words):
    crc = 0xFFFF
    for i, w in enumerate(words):
        if i == 24: continue
        for byte in ((w >> 8) & 255, w & 255):
            crc ^= byte << 8
            for _ in range(8):
                crc = ((crc << 1) ^ 0x1021) & 0xFFFF if crc & 0x8000 else (crc << 1) & 0xFFFF
    return crc

def build_words(st, hazards):
    hz = hazards[:MAXH]
    w = [0] * (HDR + 7 * len(hz))
    w[0] = MAGIC; w[1] = ((VER << 8) | len(hz)) & 0xFFFF; w[2] = st['frame'] & 0xFFFF
    w[3] = s16(st['room']); w[4] = s16(st['mnfight']); w[5] = s16(st['myfight'])
    w[6] = s16(st['bmenuno'] * 10); w[7] = s16(st['hp']); w[8] = s16(st['maxhp'])
    w[9] = s16(st['km']); w[10] = s16(st['invc']); w[11] = s16(st['x'] * 4)
    w[12] = s16(st['y'] * 4); w[13] = s16(st['hspeed'] * 64); w[14] = s16(st['vspeed'] * 64)
    w[15] = s16(st['movement']); w[16] = s16(st['jumpstage']); w[17] = st['keys'] & 0xFFFF
    w[18] = s16(st['sp'] * 16)
    for i in range(4): w[19 + i] = s16(st['border'][i])
    w[23] = s16(st['turntimer'])
    for k, h in enumerate(hz):
        b = HDR + 7 * k
        w[b] = ((h['cls'] & 0xFF) | ((h['type'] & 0xFF) << 8)) & 0xFFFF
        w[b+1] = s16(h['x'] * 4); w[b+2] = s16(h['y'] * 4)
        w[b+3] = s16(h['vx'] * 64); w[b+4] = s16(h['vy'] * 64)
        w[b+5] = s16(h['e1']); w[b+6] = s16(h['e2'])
    w[24] = crc16(w)
    return w

def render(words, width=640, height=480, ox=0, oy=0):
    px = [0] * (width * height)
    for i, v in enumerate(words):
        for j in range(8):
            lv = (v >> (14 - 2 * j)) & 3
            if lv == 0: continue
            c = i * 8 + j
            x = ox + (c % COLS) * CELL; y = oy + (c // COLS) * CELL
            g = lv * 85; color = (0xFF << 24) | (g << 16) | (g << 8) | g
            for dy in range(CELL):
                base = (y + dy) * width + x
                for dx in range(CELL):
                    if 0 <= base + dx < len(px): px[base + dx] = color
    return px

def cell_level(px, width, x, y):
    s = 0
    for dy in range(CELL):
        base = (y + dy) * width + x
        for dx in range(CELL):
            c = px[base + dx]
            s += ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) // 3
    avg = s // 9
    return max(0, min(3, (avg + 42) // 85))

def detect_origin(px, width, height):
    for y in range(height):
        for x in range(width):
            c = px[y * width + x]
            if (c >> 16 & 255) + (c >> 8 & 255) + (c & 255) > 60:
                return x, y
    return None

def read_cells(px, width, height, ox, oy):
    cells = []; last = -1; row = 0
    while True:
        py = oy + row * CELL
        if py + CELL > height: break
        has = False
        for col in range(COLS):
            x = ox + col * CELL
            if x + CELL > width: break
            lv = cell_level(px, width, x, py)
            cells.append(lv)
            if lv != 0: has = True
        if has: last = row
        row += 1
    keep = (last + 1) * COLS
    return cells[:keep] if 1 <= keep < len(cells) else cells

def parse(words):
    if len(words) < HDR: return None
    if (words[0] & 0xFFFF) != MAGIC: return None
    version = (words[1] >> 8) & 0xFF; hcount = words[1] & 0xFF
    if version != VER or hcount > MAXH: return None
    if len(words) < HDR + 7 * hcount: return None
    if words[24] != crc16(words): return None
    hdr = dict(magic=words[0] & 0xFFFF, version=version, hazardCount=hcount, frame=words[2] & 0xFFFF,
               room=un16(words[3]), x=un16(words[11]) / 4, y=un16(words[12]) / 4,
               hspeed=un16(words[13]) / 64, vspeed=un16(words[14]) / 64,
               movement=un16(words[15]), jumpStage=un16(words[16]), keys=words[17] & 0xFFFF,
               sp=un16(words[18]) / 16, turnTimer=un16(words[23]))
    hz = []
    for k in range(hcount):
        b = HDR + 7 * k; w0 = words[b] & 0xFFFF
        hz.append(dict(cls=w0 & 0xFF, type=(w0 >> 8) & 0xFF, x=un16(words[b+1]) / 4,
                       y=un16(words[b+2]) / 4, vx=un16(words[b+3]) / 64, vy=un16(words[b+4]) / 64,
                       e1=un16(words[b+5]), e2=un16(words[b+6])))
    return hdr, hz

def decode(px, width, height, ox=None, oy=None):
    if ox is None:
        o = detect_origin(px, width, height)
        if o is None: return None
        ox, oy = o
    cells = read_cells(px, width, height, ox, oy)
    if len(cells) < HDR * 8: return None
    words = []
    for i in range(len(cells) // 8):
        v = 0
        for j in range(8): v = (v << 2) | cells[i * 8 + j]
        words.append(v)
    # truncar palabras extra de la última fila (celdas vacías)
    if len(words) > HDR and (words[0] & 0xFFFF) == MAGIC:
        hcount = words[1] & 0xFF
        needed = HDR + 7 * hcount
        if HDR <= needed <= len(words):
            return parse(words[:needed])
    return parse(words)

# ---- PRUEBAS ----
def sample(n):
    return [dict(cls=100+k, type=k % 4, x=50+k*10, y=100-k*5, vx=1.5-k*0.1, vy=-2+k*0.2, e1=k, e2=k*2) for k in range(n)]

def base_state():
    return dict(frame=12345, room=7, mnfight=10, myfight=20, bmenuno=3, hp=92, maxhp=92, km=40,
                invc=30, x=123.25, y=200.5, hspeed=4, vspeed=0, movement=2, jumpstage=1,
                keys=0b1010, sp=1, border=[100, 200, 300, 400], turntimer=150)

ok = 0; fail = 0
def check(name, cond):
    global ok, fail
    if cond: ok += 1; print(f"  PASS  {name}")
    else: fail += 1; print(f"  FAIL  {name}")

for n, ox, oy in [(0,0,0),(1,0,0),(32,0,0),(5,33,21)]:
    W = 1024 if ox > 0 else 640
    words = build_words(base_state(), sample(n))
    px = render(words, W, 480, ox, oy)
    res = decode(px, W, 480, ox, oy)
    check(f"ida/vuelta n={n} offset=({ox},{oy})", res is not None)
    if res:
        hdr, hz = res
        check(f"  frame={hdr['frame']}", hdr['frame'] == 12345)
        check(f"  x={hdr['x']}", abs(hdr['x'] - 123.25) < 0.01)
        check(f"  hspeed={hdr['hspeed']}", abs(hdr['hspeed'] - 4) < 0.01)
        check(f"  hazards={len(hz)} == {n}", len(hz) == n)
        if n:
            check(f"  hazard0 x={hz[0]['x']}", abs(hz[0]['x'] - 50) < 0.01)
            check(f"  hazard0 vx={hz[0]['vx']}", abs(hz[0]['vx'] - 1.5) < 0.01)

# rechazos
w = build_words(base_state(), [])
w[0] = 0; check("rechaza magic malo", parse(w) is None)
w = build_words(base_state(), []); w[24] ^= 0xFFFF; check("rechaza CRC malo", parse(w) is None)
w = [0]*HDR; w[0] = MAGIC; w[1] = (VER << 8) | 33; w[24] = crc16(w); check("rechaza >32 hazards", parse(w) is None)
# detección de origen automática
words = build_words(base_state(), sample(2)); px = render(words, 1024, 480, 33, 21)
res = decode(px, 1024, 480); check("detección automática de origen", res is not None and res[0]['frame'] == 12345)

print(f"\nRESULTADO: {ok} PASS, {fail} FAIL")
exit(0 if fail == 0 else 1)
