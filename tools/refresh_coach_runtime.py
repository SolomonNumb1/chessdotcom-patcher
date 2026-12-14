"""Refresh the coach runtime; ship checksums, not the four reproducible game DEX files."""

import hashlib
import json
from pathlib import Path
import sys
import zipfile

REBUILT = {f"classes{i}.dex" for i in (2, 4, 5, 6)}


def digest(blob):
    return hashlib.sha256(blob).hexdigest()


def main():
    source, runtime, output = map(Path, sys.argv[1:])
    helper = runtime.read_bytes()
    if not helper.startswith(b"dex\n") or not 112 < len(helper) < 128000:
        raise SystemExit("Invalid coach runtime DEX.")
    with zipfile.ZipFile(source) as bundle:
        idx = json.loads(bundle.read("manifest.json"))
        rows = idx["files"]
        if idx.get("schema") != 2 or idx.get("target") != 280171 or "classes16.dex" not in rows:
            raise SystemExit("Invalid pinned coach bundle format.")
        expected = {"manifest.json", *rows}
        if set(bundle.namelist()) != expected or len(bundle.namelist()) != len(expected):
            raise SystemExit("Unexpected coach bundle entries.")
        contents = {name: bundle.read(name) for name in rows}
        if any(len(blob) != rows[name]["size"] or digest(blob) != rows[name]["sha256"]
               for name, blob in contents.items()):
            raise SystemExit("Pinned coach bundle integrity check failed.")
    for name in REBUILT:
        row = rows.get(name, {})
        original = row.get("originalSha256", "")
        if len(original) != 64 or any(c not in "0123456789abcdef" for c in original):
            raise SystemExit(f"Missing original coach DEX pin: {name}")
        del contents[name]
    idx["schema"] = 3  # Retain exact input/output checksums for the on-device reconstruction.
    contents["classes16.dex"] = helper
    rows["classes16.dex"].update(size=len(helper), sha256=digest(helper))
    with zipfile.ZipFile(output, "x", zipfile.ZIP_DEFLATED, compresslevel=5) as staged:
        staged.writestr("manifest.json", json.dumps(idx, separators=(",", ":")))
        for name, data in contents.items():
            staged.writestr(name, data)


if __name__ == "__main__":
    main()
