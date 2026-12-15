"""Prepara la copia de trabajo del APK de Undertale (Fase C, solo lectura del original).

- Localiza el APK original en Descargas (subiendo desde este script, sin modificarlo).
- Copia byte a byte a artifacts/undertale-original-copy.apk y verifica SHA-256.
- Descarga apktool (jar) a artifacts/apktool.jar si no existe.
No instala nada en el dispositivo ni ejecuta el juego.
"""
import hashlib
import shutil
import ssl
import sys
import urllib.request
from pathlib import Path


def sha256_of(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def find_apk():
    here = Path(__file__).resolve()
    for parent in here.parents:
        cand = parent / "Download"
        if cand.is_dir():
            apks = sorted(cand.glob("*Undertale*.apk"))
            if apks:
                return apks[0]
    return None


def main():
    root = Path(__file__).resolve().parent.parent
    artifacts = root / "artifacts"
    artifacts.mkdir(exist_ok=True)

    src = find_apk()
    if src is None:
        print("ERROR: no se encontró el APK de Undertale en Descargas")
        return 1
    dst = artifacts / "undertale-original-copy.apk"
    print(f"Origen : {src}")
    print(f"Copia  : {dst}")
    shutil.copyfile(src, dst)
    hs, hd = sha256_of(src), sha256_of(dst)
    print(f"SHA-256 origen: {hs}")
    print(f"SHA-256 copia : {hd}")
    print(f"Tamaño origen={src.stat().st_size} copia={dst.stat().st_size} match={hs == hd}")
    if hs != hd:
        print("ERROR: la copia no coincide con el original")
        return 1

    jar = artifacts / "apktool.jar"
    if not jar.exists() or jar.stat().st_size < 1_000_000:
        url = "https://github.com/iBotPeaches/Apktool/releases/download/v2.11.0/apktool_2.11.0.jar"
        print(f"Descargando apktool desde {url} ...")
        ctx = ssl.create_default_context()
        with urllib.request.urlopen(url, context=ctx, timeout=300) as r, open(jar, "wb") as f:
            shutil.copyfileobj(r, f, length=1 << 20)
    print(f"apktool.jar: {jar.stat().st_size} bytes  SHA-256: {sha256_of(jar)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
