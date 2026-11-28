#!/usr/bin/env python3
"""Make releases/<new>/ (NEMESIS ZIP, standalone USB ZIP, SHA256SUMS) from a signed APK (Claude, 2026-11-28).

The previous release is the template: same files, order, dates and compression; only the APK and the
version strings change. Edit NEMESIS.data/README text by hand afterwards if the release notes change.

    python3 tools/package_release.py 1.0.2 1.0.3 android-launcher/out/DriveHome-debug.apk
"""
import hashlib, io, sys, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def rebuild(data, change):
    out = io.BytesIO()
    with zipfile.ZipFile(io.BytesIO(data)) as z, zipfile.ZipFile(out, "w") as o:
        for i in z.infolist():
            n = zipfile.ZipInfo(i.filename, i.date_time)
            n.compress_type, n.external_attr, n.create_system = i.compress_type, i.external_attr, i.create_system
            o.writestr(n, change(i.filename, z.read(i)))
    return out.getvalue()


def main():
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    old, new, apk = sys.argv[1], sys.argv[2], Path(sys.argv[3]).read_bytes()
    src, dst = ROOT / "releases" / old, ROOT / "releases" / new
    dst.mkdir(parents=True, exist_ok=False)
    swap = lambda b: b.replace(old.encode(), new.encode())
    nem = rebuild((src / f"DL3-DriveHome-{old}-NEMESIS.zip").read_bytes(),
                  lambda n, b: apk if n == "app/DriveHome.apk" else swap(b) if n == "NEMESIS.data" else b)
    usb = rebuild((src / f"DL3-DriveHome-{old}-USB.zip").read_bytes(),
                  lambda n, b: nem if n == "packages/kr.drive.home.zip" else swap(b))
    files = {f"DL3-DriveHome-{new}-NEMESIS.zip": nem, f"DL3-DriveHome-{new}-USB.zip": usb}
    for name, b in files.items():
        (dst / name).write_bytes(b)
    (dst / "SHA256SUMS").write_text("".join(f"{hashlib.sha256(b).hexdigest()}  {n}\n" for n, b in files.items()))
    print((dst / "SHA256SUMS").read_text(), end="")


if __name__ == "__main__":
    main()
