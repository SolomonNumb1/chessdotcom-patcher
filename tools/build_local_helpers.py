"""Assemble the four local-only DEX slots and three Mittens helpers from source."""
import argparse
import base64
import json
from io import BytesIO
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

if __package__:
    from .build_fan_catalog import ROOT, checked_index, dialogue, message, record, stage_archives, unique
else:
    from build_fan_catalog import ROOT, checked_index, dialogue, message, record, stage_archives, unique

SOURCE = ROOT / "local-helpers"
PACK = "patch-payload.zip"
MIXED = ("classes10.dex", "classes11.dex")
SLOTS = tuple(f"classes{i}.dex" for i in range(12, 16))
# Also pinned by SpeechTransform, because the adaptive path loads this helper directly.
OVERLAY = "56c44aa776ede68c7ac38e5373a536195c5a74e19e18a85e37ee4f5c587981cb"


def render_mittens(directory):
    source = SOURCE / "mittens"
    directory.mkdir()
    for name, keys in (("Language", ()), ("Catalog", ("group",)), ("Speech", ("speech.en", "speech.ru"))):
        path = source / (name + (".smali.in" if keys else ".smali"))
        text = path.read_text(encoding="utf-8")
        for key in keys:
            token = f"@{key}@"
            if text.count(token) != 1:
                raise ValueError(f"Missing or duplicate placeholder: {token}")
            data = json.loads((source / (key + ".json")).read_text(encoding="utf-8"), object_pairs_hook=unique)
            raw = message(data) if key == "group" else dialogue(data)
            text = text.replace(token, base64.b64encode(raw).decode("ascii"))
        (directory / (name + ".smali")).write_text(text, encoding="utf-8", newline="\n")


def assemble(java, jadx, output, reference=None):
    """The caller must validate the pinned JADX jar with prepare_dexlib first."""
    output.mkdir(parents=True)
    command = [java, "-cp", jadx, SOURCE / "BuildHelpers.java", SOURCE, output]
    if reference is not None:
        command.append(reference)
    subprocess.run(command, check=True)
    render_mittens(output / "mittens")
    command = [java, "-cp", jadx, SOURCE / "BuildMittens.java", output]
    if reference is not None:
        command.append(reference)
    subprocess.run(command, check=True)
    result = {name: (output / name).read_bytes() for name in SLOTS + ("Mittens.dex",)}
    if record(result["classes12.dex"])["sha256"] != OVERLAY:
        raise ValueError("Unexpected adaptive speech helper digest")
    return result


def compare(java, jadx, directory, archive):
    checked_index(archive)
    refs = directory / "helper-reference"
    refs.mkdir()
    for name in SLOTS + MIXED:
        (refs / name).write_bytes(archive.read(name))
    return assemble(java, jadx, directory / "helper-dex", refs)


def stage(java, jadx, directory, assets):
    source = assets / PACK
    with zipfile.ZipFile(source) as archive:
        updates = compare(java, jadx, directory, archive)
    # Only the verified merged slots enter the profile, never an additional standalone DEX.
    del updates["Mittens.dex"]
    for name in MIXED:
        updates[name] = (directory / "helper-dex" / name).read_bytes()
    staged = directory / ("helpers-" + PACK)
    stage_archives(source, staged, updates)
    staged.replace(source)
    print("Local helpers: 23 classes verified and staged.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--out", type=Path, help="new directory for assembled DEX files")
    mode.add_argument("--check", action="store_true", help="compare against the pinned archive and repeat assembly")
    args = parser.parse_args()
    if not os.getenv("JADX_JAR"):
        parser.error("Set JADX_JAR to the pinned jadx-1.5.3-all.jar.")
    java = Path(os.environ["JAVA_HOME"]) / "bin" / ("java.exe" if os.name == "nt" else "java") if os.getenv("JAVA_HOME") else "java"
    jadx = Path(os.environ["JADX_JAR"])
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        subprocess.run([sys.executable, ROOT / "prepare_dexlib.py", jadx, work / "verified.jar"], check=True)
        if args.out:
            assemble(java, jadx, args.out)
            return
        sys.path.insert(0, str(ROOT))
        from update_build_inputs import verify
        verify()
        with zipfile.ZipFile(ROOT / "inputs/resource-pack.zip") as pack:
            with zipfile.ZipFile(BytesIO(pack.read(PACK))) as archive:
                result = compare(java, jadx, work, archive)
        if result != assemble(java, jadx, work / "repeat"):
            raise ValueError("Helper assembly was not deterministic")
        print("Local helpers: all 23 classes match, repeat assembly byte-identical.")


if __name__ == "__main__":
    main()
