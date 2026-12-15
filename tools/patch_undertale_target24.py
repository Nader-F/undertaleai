"""Parche quirúrgico (Fase C) sobre la COPIA del APK de Undertale.

Cambia únicamente el entero targetSdkVersion (23 -> 24) dentro del
AndroidManifest.xml binario compilado. No toca el APK original, ni dex,
ni recursos, ni assets, ni librerías. Después reescribe el ZIP conservando
tipo de compresión y metadatos por entrada, y verifica que solo cambia
AndroidManifest.xml comparando el SHA-256 de cada entrada.

Uso: python3 tools/patch_undertale_target24.py
Entrada : artifacts/undertale-original-copy.apk
Salida  : artifacts/undertale-target24-unsigned.apk (sin firmar)
"""
import hashlib
import struct
import sys
import zipfile
from pathlib import Path

SRC = Path("artifacts/undertale-original-copy.apk")
DST = Path("artifacts/undertale-target24-unsigned.apk")


def parse_string_pool(data, off):
    """Devuelve (strings, chunk_size) del ResStringPool en off."""
    # Cabecera: type(2) headerSize(2) size(4) stringCount(4) styleCount(4) flags(4) stringsStart(4) stylesStart(4)
    size, scount, _sc, flags, strings_start = struct.unpack_from("<IIIII", data, off + 4)
    utf8 = bool(flags & 0x100)
    offsets = [struct.unpack_from("<I", data, off + 28 + 4 * i)[0] for i in range(scount)]
    strings = []
    for o in offsets:
        p = off + strings_start + o
        if utf8:
            # u8 char-len (codificado), u8 byte-len (codificado), bytes
            def read_len8(pos):
                first = data[pos]
                if first & 0x80:
                    return ((first & 0x7F) << 8) | data[pos + 1], pos + 2
                return first, pos + 1
            _clen, p = read_len8(p)
            blen, p = read_len8(p)
            s = data[p:p + blen].decode("utf-8", "replace")
        else:
            first = struct.unpack_from("<H", data, p)[0]
            if first & 0x8000:
                second = struct.unpack_from("<H", data, p + 2)[0]
                length = ((first & 0x7FFF) << 16) | second
                p += 4
            else:
                length = first
                p += 2
            s = data[p:p + length * 2].decode("utf-16-le", "replace")
        strings.append(s)
    return strings, size


def find_target_sdk_attr(data):
    """Busca el atributo targetSdkVersion del elemento uses-sdk. Devuelve (offset_del_int, valor)."""
    # Primer chunk tras la cabecera ResXMLTree (8 bytes): string pool en offset 8
    strings, _ = parse_string_pool(data, 8)
    try:
        usesdk_idx = strings.index("uses-sdk")
        target_idx = strings.index("targetSdkVersion")
        min_idx = strings.index("minSdkVersion")
    except ValueError as ex:
        raise SystemExit(f"ERROR: cadena no encontrada en el pool: {ex}")
    print(f"Pool: {len(strings)} strings; uses-sdk=#{usesdk_idx} targetSdkVersion=#{target_idx} minSdkVersion=#{min_idx}")

    found = []
    off = 8
    total = len(data)
    while off + 8 <= total:
        ctype, _hsize, csize = struct.unpack_from("<HHI", data, off)
        if csize <= 0:
            break
        if ctype == 0x0102:  # START_ELEMENT
            # ns(16) name(20) attributeStart(24) attributeSize(26) attributeCount(28)
            name_idx = struct.unpack_from("<I", data, off + 20)[0]
            if name_idx == usesdk_idx:
                attr_start, attr_size, attr_count = struct.unpack_from("<HHH", data, off + 24)
                base = off + 16 + attr_start
                for i in range(attr_count):
                    a = base + i * attr_size
                    aname = struct.unpack_from("<I", data, a + 4)[0]
                    dtype = data[a + 15]
                    dval = struct.unpack_from("<I", data, a + 16)[0]
                    label = "targetSdkVersion" if aname == target_idx else ("minSdkVersion" if aname == min_idx else f"attr#{aname}")
                    print(f"  uses-sdk @{label}: dataType=0x{dtype:02x} valor={dval} (offset int en manifest: {a+16})")
                    if aname == target_idx:
                        found.append((a + 16, dval, dtype))
        off += csize
    return found


def main():
    if not SRC.exists():
        print(f"ERROR: no existe la copia {SRC}; ejecuta antes prepare_undertale_copy.py")
        return 1
    zin = zipfile.ZipFile(SRC)
    manifest = bytearray(zin.read("AndroidManifest.xml"))
    found = find_target_sdk_attr(bytes(manifest))
    if len(found) != 1:
        print(f"ERROR: se esperaban exactamente 1 targetSdkVersion en uses-sdk y hay {len(found)}")
        return 1
    int_off, old_val, dtype = found[0]
    if old_val != 23:
        print(f"ERROR: targetSdkVersion actual = {old_val}, se esperaba 23; abortando sin tocar nada")
        return 1
    if dtype != 0x10:
        print(f"ERROR: dataType=0x{dtype:02x}, no es INT_DEC (0x10); abortando")
        return 1
    struct.pack_into("<I", manifest, int_off, 24)
    # Verificación interna: re-leer
    found2 = find_target_sdk_attr(bytes(manifest))
    assert found2[0][1] == 24, "la verificación interna falló"
    print(f"Parche aplicado: targetSdkVersion 23 -> 24 en offset {int_off} del manifest compilado")

    with zipfile.ZipFile(DST, "w") as zout:
        for item in zin.infolist():
            data = bytes(manifest) if item.filename == "AndroidManifest.xml" else zin.read(item.filename)
            zi = zipfile.ZipInfo(item.filename, date_time=item.date_time)
            zi.compress_type = item.compress_type
            zi.external_attr = item.external_attr
            zi.internal_attr = item.internal_attr
            zi.create_system = item.create_system
            zout.writestr(zi, data)
    zin.close()

    # Verificación: solo debe diferir AndroidManifest.xml
    def hashes(p):
        z = zipfile.ZipFile(p)
        out = {n: hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist()}
        z.close()
        return out

    h_old, h_new = hashes(SRC), hashes(DST)
    diffs = [n for n in h_old if h_old[n] != h_new.get(n)]
    print(f"Entradas que difieren: {diffs}")
    print(f"Origen : {SRC} ({SRC.stat().st_size} bytes, sha256 {hashlib.sha256(SRC.read_bytes()).hexdigest()})")
    print(f"Parcheado (sin firmar): {DST} ({DST.stat().st_size} bytes, sha256 {hashlib.sha256(DST.read_bytes()).hexdigest()})")
    if diffs != ["AndroidManifest.xml"]:
        print("ERROR: el diff no es exactamente solo el manifiesto")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
