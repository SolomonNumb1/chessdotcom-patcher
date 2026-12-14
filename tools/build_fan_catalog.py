"""Rebuild the local FanCatalog class and compare it to both shipped profiles."""
import argparse
import base64
import copy
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "fan-catalog"
BOTS = ("chessgpt", "deadlost", "grandpa-gambit", "frankenisla")


def unique(pairs):
    result = dict(pairs)
    if len(result) != len(pairs):
        raise ValueError("Duplicate JSON key")
    return result


def read(name):
    return json.loads((SOURCE / name).read_text(encoding="utf-8"), object_pairs_hook=unique)


def varint(number):
    if number < 0:
        raise ValueError("Unsigned values required")
    out = bytearray()
    while number >= 128:
        out.append((number & 127) | 128)
        number >>= 7
    out.append(number)
    return bytes(out)


def field(tag, value):
    if type(value) is int:
        return varint(tag << 3) + varint(value)
    if isinstance(value, dict):
        value = message(value)
    if isinstance(value, str):
        value = value.encode("utf-8")
    if not isinstance(value, bytes):
        raise ValueError(f"Unknown field format: {tag}")
    return varint(tag << 3 | 2) + varint(len(value)) + value


def message(fields):
    # JSON keys are protobuf field numbers. Preserve the audited field order.
    return b"".join(field(int(tag), value) for tag, value in fields.items())


def group_values(cards):
    profiles = cards["profiles"]
    prefix = message(cards["group"]) + field(12, profiles["mittens"])
    for mask in range(16):
        yield prefix + b"".join(field(12, profiles[bot])
                                for bit, bot in enumerate(BOTS) if mask & (1 << bit))


def dialogue(doc):
    # Same codec as src/local/botpatcher/core/Bzp.java; base64 applied by render().
    raw = json.dumps(doc, ensure_ascii=False, separators=(",", ":"), allow_nan=False).encode("utf-8")
    key = b"cH3$sWh1$p3rER"
    return bytes(c ^ key[i % len(key)] for i, c in enumerate(raw))


def render():
    text = (SOURCE / "FanCatalog.smali.in").read_text(encoding="utf-8")
    english, russian = read("profiles.en.json"), read("profiles.ru.json")
    tables = {"groupEnglish": list(group_values(english)),
              "groupRussian": list(group_values(russian))}
    # Russian label and description, English Mittens lines when its RU pack is disabled.
    russian["profiles"]["mittens"]["32"] = english["profiles"]["mittens"]["32"]
    tables["groupRussianEnglishFallback"] = list(group_values(russian))
    tables["speechEnglish"], tables["speechRussian"] = [], []
    for bot in BOTS:
        en, ru = read(f"{bot}.en.json"), read(f"{bot}.ru.json")
        if en["speech_map"].keys() != ru["speech_map"].keys():
            raise ValueError(f"Different speech IDs in {bot}")
        tables["speechEnglish"].append(dialogue(en))
        tables["speechRussian"].append(dialogue(ru))
    for name, entries in tables.items():
        for i, data in enumerate(entries):
            token = f"@{name}:{i}@"
            if text.count(token) != 1:
                raise ValueError(f"Missing or duplicate placeholder: {token}")
            text = text.replace(token, base64.b64encode(data).decode("ascii"))
    return text


PROFILES = (("patch-payload.zip", "classes10.dex"), ("profile-280179.zip", "classes9.dex"))


def record(blob):
    return {"size": len(blob), "sha256": hashlib.sha256(blob).hexdigest()}


def checked_index(archive):
    """Validate the nested manifest before updating any slots."""
    names = archive.namelist()
    if not names or len(names) != len(set(names)):
        raise ValueError("Empty profile or repeated entries")
    if names[0] == "bundle-manifest.json":
        rows = json.loads(archive.read(names[0]), object_pairs_hook=unique)
        header = None
    elif names[0] == "profile.tsv":
        header, *lines = archive.read(names[0]).decode("ascii").splitlines()
        if not header.startswith("BETADEX1\t280179\t"):
            raise ValueError("Unexpected beta profile")
        rows = {}
        for line in lines:
            name, size, digest = line.split("\t")
            if name in rows:
                raise ValueError("Repeated beta slot")
            rows[name] = {"size": int(size), "sha256": digest}
        if list(rows) != names[1:]:
            raise ValueError("Beta entry order mismatch")
    else:
        raise ValueError("Unrecognized profile manifest")
    if set(rows) != set(names[1:]):
        raise ValueError("Profile inventory mismatch")
    for name in names[1:]:
        if record(archive.read(name)) != rows[name]:
            raise ValueError(f"Profile digest mismatch: {name}")
    return header, rows


def stage_archive(source, staged, slot, merged):
    stage_archives(source, staged, {slot: merged})


def stage_archives(source, staged, replacements):
    """Replace one or more slots atomically within a checked staging copy."""
    with zipfile.ZipFile(source) as archive:
        header, rows = checked_index(archive)
        names = archive.namelist()
        for slot, merged in replacements.items():
            if slot not in rows or not 112 < len(merged) <= 17_000_000:
                raise ValueError(f"Unexpected slot or size: {slot}")
            rows[slot] = record(merged)
        if header is None:
            manifest = json.dumps(rows, separators=(",", ":")) + "\n"
        else:
            manifest = header + "\n" + "".join(
                f"{name}\t{row['size']}\t{row['sha256']}\n" for name, row in rows.items())
        updates = {names[0]: manifest.encode("utf-8"), **replacements}
        with zipfile.ZipFile(staged, "x") as out:
            for info in archive.infolist():
                name = info.filename
                out.writestr(copy.copy(info), updates[name] if name in updates else archive.read(name))
    with zipfile.ZipFile(staged) as result:
        if result.namelist() != names or checked_index(result) != (header, rows):
            raise ValueError("Staged profile mismatch")


def compile_registry(java, javac, d8, android, directory):
    """Compile our overlay with stubs, keeping the stubs out of the DEX."""
    source = ROOT / "overlay-src"
    classes, dex = directory / "registry-classes", directory / "registry-dex"
    classes.mkdir()
    dex.mkdir()
    subprocess.run([sys.executable, source / "generate.py", "--check"], check=True)
    subprocess.run([javac, "-source", "8", "-target", "8", "-proc:none", "-encoding", "UTF-8",
                    "-classpath", android, "-d", classes, source / "src/local/retired/Registry.java",
                    *sorted((source / "stubs").rglob("*.java"))], check=True)
    subprocess.run([java, "-cp", d8, "com.android.tools.r8.D8", "--min-api", "28", "--lib", android,
                    "--classpath", classes, "--output", dex, classes / "local/retired/Registry.class"],
                   check=True)
    return dex / "classes.dex"


def build(java, jadx, directory, assets=None, *, stage=False, registry=None):
    """Use only the pinned JADX jar checked by prepare_dexlib.py."""
    if stage and (assets is None or registry is None):
        raise ValueError("Missing staging assets or compiled Registry")
    smali = directory / "FanCatalog.smali"
    smali.write_text(render(), encoding="utf-8", newline="\n")
    slots = []
    if assets is not None:
        for pack, slot in PROFILES:
            target = directory / slot
            with zipfile.ZipFile(assets / pack) as archive:
                target.write_bytes(archive.read(slot))
            slots.append(target)
    subprocess.run([java, "-cp", jadx, SOURCE / "FanCatalogCheck.java", smali, registry or "-", *slots], check=True)
    expected = smali.read_text(encoding="utf-8")
    checks = [smali, *(directory / ("merged-" + p.name) for p in slots)]
    if not stage:
        # --check also compares the class against the legacy release, for migration audits.
        checks.extend(slots)
    for item in checks:
        actual = directory / (item.name + ".check") / "local/mittens/FanCatalog.smali"
        if actual.read_text(encoding="utf-8") != expected:
            raise ValueError(f"FanCatalog disassembly mismatch: {item.name}")
    if stage:
        # Only transient build assets, never the pinned pack. Validate both before aapt2.
        for pack, slot in PROFILES:
            merged = (directory / ("merged-" + slot)).read_bytes()
            stage_archive(assets / pack, directory / ("updated-" + pack), slot, merged)
        for pack, _ in PROFILES:
            (directory / ("updated-" + pack)).replace(assets / pack)
        # A legacy profile must never advertise a dynamic registry.
        marker = hashlib.sha256((directory / "merged-classes9.dex").read_bytes()).hexdigest()
        (assets / "registry-280179.sha256").write_bytes(marker.encode("ascii"))
    print(f"FanCatalog: source round-trip OK; {len(slots)} profiles {'staged' if stage else 'verified'}.")
    return directory / "FanCatalog.dex"


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__,
        epilog="Requires JDK 21 and JADX_JAR. Only FanCatalog is built from source; --check tests both mixed DEX slots in a temporary directory.")
    parser.add_argument("--out", type=Path, help="Write the standalone FanCatalog.dex here")
    parser.add_argument("--check", action="store_true", help="Require exact class parity in both shipped profiles")
    args = parser.parse_args()
    if not args.out and not args.check:
        parser.error("Choose --out FILE and/or --check.")
    if not os.getenv("JADX_JAR"):
        parser.error("Set JADX_JAR to the pinned jadx-1.5.3-all.jar.")
    import shutil
    jadx = Path(os.environ["JADX_JAR"])
    java = Path(os.environ["JAVA_HOME"]) / "bin/java" if os.getenv("JAVA_HOME") else "java"
    with tempfile.TemporaryDirectory(prefix="fan-catalog-") as tmp:
        work = Path(tmp)
        subprocess.run([sys.executable, ROOT / "prepare_dexlib.py", jadx, work / "verified.jar"], check=True)
        if args.check:
            for name in ("local.json", "translations.json"):
                shutil.copyfile(ROOT / name, work / name)
            subprocess.run([sys.executable, ROOT / "embed_resources.py", ROOT / "inputs/resource-pack.zip", work],
                           check=True)
        dex = build(java, jadx, work, work if args.check else None)
        if args.out:
            args.out.parent.mkdir(parents=True, exist_ok=True)
            with args.out.open("xb") as destination:
                destination.write(dex.read_bytes())
