"""Verificación (solo lectura) del APK parcheado frente al original.

- Re-hashea el APK original en Descargas (prueba de que no se tocó).
- Compara el contenido de cada entrada ZIP entre la copia del original y el
  APK parcheado firmado, excluyendo META-INF (firma nueva por diseño).
- Imprime hashes de libyoyo.so, libopenal.so y assets/game.droid en ambos.
"""
import hashlib
import sys
import zipfile
from pathlib import Path


def sha256_of(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def entry_hashes(apk):
    z = zipfile.ZipFile(apk)
    out = {n: hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist()}
    z.close()
    return out


def find_original():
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
    orig_copy = root / "artifacts" / "undertale-original-copy.apk"
    patched = root / "artifacts" / "Undertale-target24.apk"

    orig = find_original()
    print(f"Original en Descargas: {orig}")
    print(f"  tamaño={orig.stat().st_size} SHA-256={sha256_of(orig)}")
    print(f"Copia de trabajo     : SHA-256={sha256_of(orig_copy)}")
    print(f"Parcheado firmado    : tamaño={patched.stat().st_size} SHA-256={sha256_of(patched)}")

    h_old = entry_hashes(orig_copy)
    h_new = entry_hashes(patched)
    only_old = sorted(set(h_old) - set(h_new))
    only_new = sorted(set(h_new) - set(h_old))
    changed = sorted(n for n in h_old if n in h_new and h_old[n] != h_new[n] and not n.startswith("META-INF/"))
    changed_meta = sorted(n for n in h_old if n in h_new and h_old[n] != h_new[n] and n.startswith("META-INF/"))
    print(f"\nEntradas solo en original : {only_old}")
    print(f"Entradas solo en parcheado: {only_new}")
    print(f"Entradas cambiadas (fuera de META-INF): {changed}")
    print(f"Entradas META-INF cambiadas (esperado, nueva firma): {changed_meta}")
    for name in ("lib/armeabi/libyoyo.so", "lib/armeabi/libopenal.so", "assets/game.droid"):
        print(f"  {name}: igual={h_old.get(name) == h_new.get(name)} sha256={h_new.get(name, '')[:16]}...")
    ok = changed == ["AndroidManifest.xml"]
    print(f"\nRESULTADO: {'OK - solo difiere AndroidManifest.xml fuera de META-INF' if ok else 'REVISAR diff'}")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
