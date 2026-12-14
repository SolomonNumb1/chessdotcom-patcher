"""Offline gate for the standalone 280179 helper DEX. No APK, resource-pack or signing key."""
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from tools import build_beta9_helpers as helpers
from tools.build_fan_catalog import build as build_fan, compile_registry


def test_helpers():
    java = Path(os.environ["JAVA_HOME"]) / "bin/java"
    sdk = Path(os.environ["ANDROID_SDK_ROOT"])
    jadx = Path(os.environ["JADX_JAR"])
    with tempfile.TemporaryDirectory(prefix="beta9-local-") as tmp:
        base = Path(tmp)
        subprocess.run([sys.executable, ROOT / "prepare_dexlib.py", jadx, base / "verified.jar"], check=True)
        fan = build_fan(java, jadx, base)
        registry = compile_registry(java, java.with_name("javac"), sdk / "build-tools/36.0.0/lib/d8.jar",
                                    sdk / "platforms/android-36/android.jar", base)

        def run(name):
            work = base / name
            work.mkdir()
            return helpers.build(java, jadx, work, fan, registry).read_bytes()

        result = run("first")
        if result != run("second"):
            raise AssertionError("Non-deterministic helper assembly")
        print("PASS: byte-identical standalone 24-class DEX", len(result), hashlib.sha256(result).hexdigest())

        original = helpers.EDITS
        try:
            helpers.EDITS = base / "bad-edits.txt"
            text = original.read_text(encoding="utf-8")
            key = "@ Llocal/bothistory/History; "
            head, tail = text.split(key)
            helpers.EDITS.write_text(head + key + "0" * 64 + tail[64:], encoding="utf-8")
            try:
                helpers.render(base / "mismatched")
            except ValueError as exc:
                if "Wrong 280179 source baseline" not in str(exc):
                    raise
            else:
                raise AssertionError("Accepted a wrong local source digest")
            print("PASS: mismatched port source digest rejected")
        finally:
            helpers.EDITS = original


if __name__ == "__main__":
    test_helpers()
