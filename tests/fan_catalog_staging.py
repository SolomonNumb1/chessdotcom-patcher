"""Integration test: original source, exact repeat, then an isolated dialogue change."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from tools import beta_profile, build_fan_catalog as catalog


def test_staging():
    java = Path(os.environ["JAVA_HOME"]) / "bin/java" if os.getenv("JAVA_HOME") else "java"
    javac = Path(os.environ["JAVA_HOME"]) / "bin/javac" if os.getenv("JAVA_HOME") else "javac"
    sdk = Path(os.getenv("ANDROID_SDK_ROOT") or os.getenv("ANDROID_HOME") or ".")
    tools = Path(os.getenv("ANDROID_BUILD_TOOLS") or sdk / "build-tools/36.0.0")
    android = Path(os.getenv("ANDROID_JAR") or sdk / "platforms/android-36/android.jar")
    jadx = Path(os.environ["JADX_JAR"])
    with tempfile.TemporaryDirectory(prefix="test-catalog-") as tmp:
        base = Path(tmp)
        subprocess.run([sys.executable, ROOT / "prepare_dexlib.py", jadx, base / "verified.jar"], check=True)
        for name in ("local.json", "translations.json"):
            shutil.copyfile(ROOT / name, base / name)
        subprocess.run([sys.executable, ROOT / "embed_resources.py", ROOT / "inputs/resource-pack.zip", base],
                       check=True)

        def run(name):
            work = base / name
            assets = work / "assets"
            assets.mkdir(parents=True)
            for pack, _ in catalog.PROFILES:
                shutil.copyfile(base / pack, assets / pack)
            registry = catalog.compile_registry(java, javac, tools / "lib/d8.jar", android, work)
            catalog.build(java, jadx, work, assets, stage=True, registry=registry)
            result = {}
            for pack, slot in catalog.PROFILES:
                with zipfile.ZipFile(base / pack) as original, zipfile.ZipFile(assets / pack) as staged:
                    assert original.namelist() == staged.namelist()
                    for entry in original.namelist()[1:]:
                        if entry != slot:
                            assert original.read(entry) == staged.read(entry), entry
                    assert staged.read(slot) == (work / ("merged-" + slot)).read_bytes()
                    result[slot] = hashlib.sha256(staged.read(slot)).hexdigest()
                    result[pack] = hashlib.sha256((assets / pack).read_bytes()).hexdigest()
            assert (assets / "registry-280179.sha256").read_bytes() == result["classes9.dex"].encode("ascii")
            beta_profile.stage(work, assets)
            compact = (assets / beta_profile.PACK).read_bytes()
            receipt = (assets / beta_profile.RECEIPT).read_bytes()
            rows = beta_profile.verify_profile(compact, receipt)
            assert rows["classes9.dex"]["sha256"] == result["classes9.dex"]
            result["compact"] = hashlib.sha256(compact).hexdigest()
            return result

        baseline = run("first")
        # Run the same Registry.class passed to D8, with stand-ins first on the JVM classpath.
        compiled = base / "first/registry-classes"
        doubles = base / "test-fixtures"
        doubles.mkdir()
        subprocess.run([javac, "-encoding", "UTF-8", "-proc:none", "-cp", compiled, "-d", doubles,
                        *sorted((ROOT / "tests/registry-loader").glob("*.java"))], check=True)
        for scenario in ("valid", "invalid"):
            subprocess.run([java, "-cp", os.pathsep.join(map(str, (doubles, compiled))),
                            "RegistryLoadTest", scenario], check=True)
        assert baseline == run("repeat"), "Non-deterministic staged archives"
        source = catalog.SOURCE
        try:
            catalog.SOURCE = base / "variant"
            shutil.copytree(source, catalog.SOURCE)
            file = catalog.SOURCE / "chessgpt.ru.json"
            doc = json.loads(file.read_text(encoding="utf-8"))
            lines = doc["speech_map"]
            lines[next(iter(lines))] = "FanCatalog test line"
            file.write_text(json.dumps(doc, ensure_ascii=False), encoding="utf-8")
            variant = run("changed")
            assert all(variant[key] != value for key, value in baseline.items()), "Ignored source edits"
        finally:
            catalog.SOURCE = source
        print("PASS: deterministic profiles, source changes in both slots, unchanged sibling entries.")
        print(baseline)


if __name__ == "__main__":
    test_staging()
