import hashlib
import sys
import zipfile
from pathlib import Path

JADX_SHA256 = "05b8f908d6f5cdde2e5fae25e87c2d74095ca2e0fc1ef6aa8aa9b9619ecc3cb3"
RUNTIME = (
    "com/android/tools/smali/dexlib2/", "com/android/tools/smali/util/",
    "com/google/common/", "com/google/errorprone/annotations/", "com/google/j2objc/annotations/",
    "javax/annotation/", "org/checkerframework/", "org/jspecify/",
)

source, destination = map(Path, sys.argv[1:])
with source.open("rb") as stream:
    if hashlib.file_digest(stream, "sha256").hexdigest() != JADX_SHA256:
        raise SystemExit("Use the pinned JADX 1.5.3 release jar.")
with zipfile.ZipFile(source) as jar, zipfile.ZipFile(destination, "w", zipfile.ZIP_DEFLATED) as out:
    if len(set(jar.namelist())) != len(jar.namelist()):
        raise SystemExit("Unexpected duplicate JADX entries.")
    for name in sorted(jar.namelist()):
        if name.startswith(RUNTIME) and name.endswith(".class"):
            out.writestr(name, jar.read(name))
