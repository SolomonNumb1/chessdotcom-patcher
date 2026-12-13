"""Extend the pinned coach preview bundle without altering any original DEX hooks."""
from pathlib import Path
import argparse
import hashlib
import json
import zipfile

STOCK = set("Anand Anna Ben Botez Calvin Canty Danny Drwolf Generic Hikaru Judit Levy Magnus Mittens Ruben Sloane Tania".split())
PREFIX = "assets/local-coach/v1/"

def sha(blob):
    return hashlib.sha256(blob).hexdigest()

def main():
    cli = argparse.ArgumentParser(description=__doc__)
    for name in ("preview", "helper", "stock", "output"):
        cli.add_argument(name, type=Path)
    opt = cli.parse_args()
    with zipfile.ZipFile(opt.preview) as source:
        idx = json.loads(source.read("manifest.json"))
        if idx.get("schema") != 1 or idx.get("target") != 280171:
            raise ValueError("expected original 280171 coach bundle")
        rows = idx["files"]
        if set(source.namelist()) != {"manifest.json", *rows} or len(source.namelist()) != len(rows)+1:
            raise ValueError("unexpected legacy bundle files")
        data = {n: source.read(n) for n in rows}
        if any(len(blob)!=rows[n]["size"] or sha(blob)!=rows[n]["sha256"] for n,blob in data.items()):
            raise ValueError("legacy bundle integrity check")
    helper = opt.helper.read_bytes()
    if not helper.startswith(b"dex\n") or not 112 < len(helper) < 128000:
        raise ValueError("invalid runtime DEX")
    data["classes16.dex"] = helper
    codec = (opt.stock/"coach-codec.bin").read_bytes()
    if len(codec)!=14:
        raise ValueError("invalid coach text codec")
    data[PREFIX+"coach-codec.bin"] = codec
    inputs = {p.name:p for p in (opt.stock/"stock-ru").glob("*.bzp")}
    if set(inputs) != {f"{name}_coach.bzp" for name in STOCK}:
        raise ValueError("incomplete stock Russian roster")
    for n,p in sorted(inputs.items()):
        blob=p.read_bytes()
        if not 0 < len(blob) <= 8_000_000:
            raise ValueError(f"{n}: invalid size")
        data[PREFIX+"stock-ru/"+n]=blob
    for n,blob in data.items():
        rows.setdefault(n,{}).update(size=len(blob),sha256=sha(blob))
    idx["schema"]=2
    with zipfile.ZipFile(opt.output,"x",compression=zipfile.ZIP_DEFLATED,compresslevel=5) as z:
        z.writestr("manifest.json",json.dumps(idx,separators=(",",":")))
        for n,b in data.items(): z.writestr(n,b)
    with zipfile.ZipFile(opt.output) as z:
        if z.testzip() is not None:
            raise ValueError("invalid output zip")
    print(f"Verified schema 2 coach bundle: {len(inputs)} Russian assets")

if __name__ == "__main__":
    main()
