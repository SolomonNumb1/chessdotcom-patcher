"""Reconstruct the staged 280179 classes9.dex independently of all mixed DEX inputs."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT))
from tools.build_fan_catalog import build, compile_registry
from tools.build_local_helpers import render_mittens

BASE = "7748bea89f6fa9facfd7eef144d5d3636305ecebaa6da7eee0d4ca76cf153224"
STAGED = "eaf939eab7fddd59e410ac5e3ccbb7ceef235a49d3aa91804bf318cc74abb34b"
EDITS = HERE / "edits.txt"


def transform(directory):
    sources = {}
    local = ROOT / "local-helpers"
    for folder in [directory, *(local / f"classes{i}" for i in range(12, 16))]:
        for path in folder.rglob("*.smali"):
            if path.name == "Registry.smali":
                continue  # compiled separately from overlay-src
            lines = [s.strip() for s in path.read_text(encoding="utf-8").splitlines() if s.strip()]
            name = lines[0].split()[-1]
            if name in sources:
                raise ValueError(f"Duplicate source {name}")
            sources[name] = (path, lines)
    if len(sources) != 46:
        raise ValueError("Wrong number of source files")
    seen = set()
    for block in EDITS.read_text(encoding="utf-8").split("@ ")[1:]:
        header, *ops = block.splitlines()
        name, digest = header.split()
        path, lines = sources[name]
        if name in seen or hashlib.sha256("\n".join(lines).encode()).hexdigest() != digest:
            raise ValueError(f"Wrong baseline for {name}")
        seen.add(name)
        result = []
        cursor = 0
        for op in ops:
            if op.startswith("> "):
                start, count = map(int, op[2:].split())
                if not cursor <= start <= start + count <= len(lines):
                    raise ValueError(f"Bad offset in {name}")
                result.extend(lines[cursor:start])
                cursor = start + count
            elif op.startswith("+"):
                result.append(op[1:])
            else:
                raise ValueError(f"Bad edit in {name}")
        sources[name] = path, result + lines[cursor:]
    if len(seen) != 32:
        raise ValueError("Incomplete edits")
    for path, lines in sources.values():
        (directory / path.name).write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    render_mittens(directory / "mittens")


def rebuild(source, temp):
    java = Path(os.environ["JAVA_HOME"]) / "bin/java"
    sdk = Path(os.environ["ANDROID_SDK_ROOT"])
    jar = Path(os.environ["JADX_JAR"])
    if source.suffix.lower() == ".xapk":
        with zipfile.ZipFile(source) as archive:
            with archive.open("com.chess-280179.apk" if "com.chess-280179.apk" in archive.namelist() else "com.chess.apk") as stream:
                source = temp / "base.apk"
                source.write_bytes(stream.read(300_000_001))
    if hashlib.sha256(source.read_bytes()).hexdigest() != BASE:
        raise ValueError("Expected unmodified Chess.com 280179 base APK")
    subprocess.run([sys.executable, ROOT / "prepare_dexlib.py", jar, temp / "verified.jar"], check=True)
    smali = temp / "smali"
    smali.mkdir()
    cmd = [java, "-Xmx1g", "-cp", jar, HERE / "Slot9.java"]
    subprocess.run([*cmd, "extract", source, smali, EDITS], check=True)
    transform(smali)
    compile_registry(java, java.with_name("javac"), sdk / "build-tools/36.0.0/lib/d8.jar",
                     sdk / "platforms/android-36/android.jar", temp)
    build(java, jar, temp)
    subprocess.run([*cmd, "assemble", temp], check=True)
    result = (temp / "classes9.dex").read_bytes()
    actual = hashlib.sha256(result).hexdigest()
    if actual != STAGED:
        raise ValueError(f"Unexpected staged SHA-256 {actual}")
    print(f"PASS: 27 stock edits + 24 local classes, byte-identical staged classes9.dex {actual}")
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix="slot9-") as tmp:
        result = rebuild(args.source, Path(tmp))
        if args.out:
            with args.out.open("xb") as out:
                out.write(result)
