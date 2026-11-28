"""Build the status-reporting variant of the existing DL3 AP module from its verified release ZIP."""
import argparse
import hashlib
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZipFile

BASELINE = "21b2f0cab80d9488a570e59872a7413f520d8ac7915ff8f3f30e9271ba6aabde"
SERVICE = "svc/hotspot.sh"
TOOLS = Path(__file__).resolve().parent


def digest(data):
    return hashlib.sha256(data).hexdigest()


def build(original, output):
    if digest(original.read_bytes()) != BASELINE:
        raise ValueError("Expected the original dl3.carplay.hotspot 1.5.12 module ZIP")
    with ZipFile(original) as src, tempfile.TemporaryDirectory() as temp:
        root = Path(temp)
        service = root / "k5-rc8/1.5/hotspot.sh"
        service.parent.mkdir(parents=True)
        service.write_bytes(src.read(SERVICE))
        service.chmod(0o755)
        subprocess.run(["git", "apply", str(TOOLS / "dl3-hotspot-1.5.12-telemetry.patch")], cwd=root, check=True)
        subprocess.run(["sh", "-n", str(service)], check=True)
        subprocess.run(["sh", str(TOOLS / "check-telemetry.sh"), str(service)], cwd=root, check=True)
        payload = service.read_bytes()
        manifest = src.read("NEMESIS.data").replace(b"package-version=1.5.12\n", b"package-version=1.5.12.1\n")
        hashes = src.read("SHA256SUMS").decode().splitlines()
        updated = []
        for line in hashes:
            checksum, name = line.split("  ", 1)
            if checksum != digest(src.read(name)):
                raise ValueError("Invalid original checksum: " + name)
            updated.append((digest(payload) if name == SERVICE else checksum) + "  " + name)
        changed = {SERVICE: payload, "NEMESIS.data": manifest, "SHA256SUMS": ("\n".join(updated) + "\n").encode()}
        with ZipFile(output, "x") as target:
            for entry in src.infolist():
                target.writestr(entry, changed.get(entry.filename, src.read(entry.filename)))
    with ZipFile(output) as built:
        if built.testzip() is not None:
            raise ValueError("Output ZIP verification failed")
        for line in built.read("SHA256SUMS").decode().splitlines():
            checksum, name = line.split("  ", 1)
            if digest(built.read(name)) != checksum:
                raise ValueError("Invalid output checksum: " + name)
    print(digest(output.read_bytes()), output)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("original", type=Path)
    cli.add_argument("output", type=Path)
    args = cli.parse_args()
    build(args.original, args.output)
