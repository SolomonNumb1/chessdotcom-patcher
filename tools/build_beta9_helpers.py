"""Build only the 24 source-owned classes in the 280179 auxiliary slot."""
import hashlib
from pathlib import Path
import subprocess

from .build_local_helpers import ROOT, SOURCE, render_mittens

# Share the audited 280179 local source edits with the independent full-slot host test.
EDITS = ROOT / "tests/beta-slot9/edits.txt"
PORTS = {"Llocal/retired/AngryDuo;", "Llocal/bothistory/History;", "Llocal/bothistory/HistoryRows;",
         "Llocal/bothistory/LocalArchive;", "Llocal/bothistory/Recorder;"}
PINS = SOURCE / "beta9.sha256"


def apply_port(name, lines, digest, ops):
    if hashlib.sha256("\n".join(lines).encode("utf-8")).hexdigest() != digest:
        raise ValueError(f"Wrong 280179 source baseline: {name}")
    result = []
    cursor = 0
    for op in ops:
        if op.startswith("> "):
            start, count = map(int, op[2:].split())
            if not cursor <= start <= start + count <= len(lines):
                raise ValueError(f"Invalid 280179 edit offset: {name}")
            result.extend(lines[cursor:start])
            cursor = start + count
        elif op.startswith("+"):
            result.append(op[1:])
        else:
            raise ValueError(f"Invalid 280179 port: {name}")
    return result + lines[cursor:]


def render(smali):
    smali.mkdir()
    sources = {}
    for i in range(12, 16):
        for path in sorted((SOURCE / f"classes{i}").rglob("*.smali")):
            if path.name == "Registry.smali":
                continue  # source-compiled Registry is supplied separately
            lines = [line.strip() for line in path.read_text(encoding="utf-8").splitlines() if line.strip()]
            name = lines[0].split()[-1]
            if not name.startswith("Llocal/") or name in sources:
                raise ValueError(f"Unexpected source: {name}")
            sources[name] = lines
    if len(sources) != 19:
        raise ValueError("Unexpected local source inventory")
    pending = PORTS.copy()
    for block in EDITS.read_text(encoding="utf-8").split("@ ")[1:]:
        header, *ops = block.splitlines()
        name, digest = header.split()
        if not name.startswith("Llocal/"):
            continue
        if name not in pending or name not in sources:
            raise ValueError(f"Unexpected local port: {name}")
        pending.remove(name)
        sources[name] = apply_port(name, sources[name], digest, ops)
    if pending:
        raise ValueError("Missing local source ports")
    for index, name in enumerate(sorted(sources)):
        (smali / f"helper-{index:02}.smali").write_text("\n".join(sources[name]) + "\n",
                                                       encoding="utf-8", newline="\n")
    render_mittens(smali / "mittens")


def build(java, jadx, directory, fan_path, registry_path):
    """Call after prepare_dexlib verified the pinned JADX jar; no stock files needed."""
    work = Path(directory) / "beta9-local"
    work.mkdir()
    render(work / "smali")
    output = Path(directory) / "beta9-helpers.dex"
    subprocess.run([java, "-cp", jadx, SOURCE / "BuildBeta9.java", work, fan_path, registry_path, PINS, output],
                   check=True)
    return output
