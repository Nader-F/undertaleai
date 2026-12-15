"""Auditoría (solo lectura) del APK original de Undertale y de game.droid.

No modifica el APK ni game.droid. Localiza los archivos en Descargas subiendo
desde la ubicación de este script. Imprime:
- SHA-256 y tamaño del APK y de game.droid (descargado y el del interior del APK)
- Entradas .so del ZIP con cabecera ELF (clase 32/64, máquina, alineación PT_LOAD)
- Método de compresión y alineación de datos de cada .so en el ZIP
- Badging (aapt2), manifiesto compilado (uses-sdk/features/actividad) y firma (apksigner)
"""
import hashlib
import struct
import subprocess
import sys
import zipfile
from pathlib import Path


def find_download_file():
    here = Path(__file__).resolve()
    for parent in here.parents:
        cand = parent / "Download"
        if cand.is_dir():
            apks = sorted(cand.glob("*Undertale*.apk"))
            gd = cand / "game.droid"
            if apks:
                return apks[0], (gd if gd.exists() else None)
    return None, None


def sha256_of(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def sha256_bytes(data):
    return hashlib.sha256(data).hexdigest()


def parse_elf(data):
    info = {}
    if len(data) < 52 or data[:4] != b"\x7fELF":
        return {"error": "no es ELF"}
    ei_class = data[4]
    info["class_bits"] = 32 if ei_class == 1 else 64 if ei_class == 2 else ei_class
    info["data_encoding"] = "LE" if data[5] == 1 else "BE"
    e_type, e_machine = struct.unpack_from("<HH", data, 16)
    info["type"] = e_type
    info["machine"] = e_machine  # 40=ARM, 183=AArch64, 3=x86, 62=x86-64
    # Alineación máxima de segmentos PT_LOAD
    try:
        if ei_class == 1:
            e_phoff = struct.unpack_from("<I", data, 28)[0]
            e_phentsize, e_phnum = struct.unpack_from("<HH", data, 42)
            align_off = 28  # Elf32_Phdr: p_align tras p_flags(24)
        else:
            e_phoff = struct.unpack_from("<Q", data, 32)[0]
            e_phentsize, e_phnum = struct.unpack_from("<HH", data, 54)
            align_off = 48
        max_align = 0
        for i in range(e_phnum):
            off = e_phoff + i * e_phentsize
            p_type = struct.unpack_from("<I", data, off)[0]
            if p_type == 1:  # PT_LOAD
                p_align = struct.unpack_from("<Q" if ei_class == 2 else "<I", data, off + align_off)[0]
                max_align = max(max_align, p_align)
        info["pt_load_max_align"] = max_align
    except Exception as ex:
        info["pt_load_max_align"] = f"error: {ex}"
    return info


def run(cmd):
    try:
        p = subprocess.run(cmd, capture_output=True, text=True, timeout=120)
        return (p.stdout or "") + (p.stderr or "")
    except Exception as ex:
        return f"ERROR ejecutando {cmd[0]}: {ex}"


def main():
    apk, gdroid = find_download_file()
    print("=== LOCALIZACIÓN ===")
    print("APK:", apk)
    print("game.droid suelto:", gdroid)
    if apk is None:
        print("NO ENCONTRADO el APK en Descargas")
        return 1

    print("\n=== HASHES / TAMAÑOS ===")
    print(f"APK tamaño: {apk.stat().st_size} bytes")
    print(f"APK SHA-256: {sha256_of(apk)}")
    if gdroid:
        print(f"game.droid (suelto) tamaño: {gdroid.stat().st_size} bytes")
        print(f"game.droid (suelto) SHA-256: {sha256_of(gdroid)}")
        with open(gdroid, "rb") as f:
            magic = f.read(8)
        print(f"game.droid magic[0:8]: {magic!r}")

    print("\n=== CONTENIDO DEL APK (libs / firma / assets clave) ===")
    zf = zipfile.ZipFile(apk)
    names = zf.namelist()
    libs = [n for n in names if n.startswith("lib/") and n.endswith(".so")]
    print(f"Total entradas ZIP: {len(names)}")
    print(f"Entradas .so ({len(libs)}):")
    for n in libs:
        print("  ", n)
    sig = [n for n in names if n.startswith("META-INF/") and (n.endswith(".SF") or n.endswith(".RSA") or n.endswith(".DSA") or n.endswith(".EC"))]
    print("Archivos de firma META-INF:", sig)
    gd_inner = [n for n in names if n.endswith("game.droid")]
    print("game.droid dentro del APK:", gd_inner)
    if gd_inner:
        data = zf.read(gd_inner[0])
        print(f"  tamaño interior: {len(data)} bytes  SHA-256: {sha256_bytes(data)}  magic: {data[:8]!r}")

    print("\n=== LIBRERÍAS NATIVAS: ELF + alineación en el ZIP ===")
    raw = apk.read_bytes() if apk.stat().st_size < 300_000_000 else None
    for n in libs:
        zi = zf.getinfo(n)
        data = zf.read(n)
        elf = parse_elf(data)
        method = "STORED" if zi.compress_type == zipfile.ZIP_STORED else "DEFLATED"
        align = None
        if raw is not None and zi.compress_type == zipfile.ZIP_STORED:
            off = zi.header_offset
            if raw[off:off + 4] == b"PK\x03\x04":
                nlen, elen = struct.unpack_from("<HH", raw, off + 26)
                data_off = off + 30 + nlen + elen
                align = data_off % 4096
        print(f"{n}: otro_método={method} tamaño={len(data)} ELF={elf} alineación_datos_ZIP_mod4096={align}")
    zf.close()

    print("\n=== BADGING (aapt2) ===")
    badging = run(["aapt2", "dump", "badging", str(apk)])
    for line in badging.splitlines():
        if line.startswith(("package:", "sdkVersion", "targetSdkVersion", "uses-permission",
                            "uses-feature", "native-code", "application-label:", "launchable-activity")):
            print(line[:250])

    print("\n=== MANIFIESTO COMPILADO (aapt2 xmltree, filtrado) ===")
    xml = run(["aapt2", "dump", "xmltree", str(apk), "--file", "AndroidManifest.xml"])
    keep = ("uses-sdk", "minSdkVersion", "targetSdkVersion", "uses-feature", "glEsVersion",
            "android:name", "exported", "uses-library", "required")
    shown = 0
    for line in xml.splitlines():
        if any(k in line for k in keep):
            print(line.strip()[:250])
            shown += 1
            if shown > 60:
                print("... (truncado)")
                break

    print("\n=== FIRMA (apksigner) ===")
    sigout = run(["apksigner", "verify", "--verbose", "--print-certs", str(apk)])
    for line in sigout.splitlines()[:20]:
        print(line[:250])

    return 0


if __name__ == "__main__":
    sys.exit(main())
