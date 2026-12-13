"""Generate private Play Coach text assets for the audited Android 280171 build."""
from __future__ import annotations

import argparse
import base64
import hashlib
import io
import json
import re
import tempfile
import zipfile
import zlib
from pathlib import Path

from elftools.elf.elffile import ELFFile


STOCK_IDS = set("""Anand Anna Ben Botez Calvin Canty Danny Drwolf Generic Hikaru
Judit Levy Magnus Mittens Ruben Sloane Tania""".split())
STOCK_IDS = {name + "_coach" for name in STOCK_IDS}
ZIP_SHA = "3b57a978b2cde3c8785ac55b909a3971dce54694bc704412fb1e1cfc67029d58"
TOKEN = re.compile(r"%[^\s%]+%|</?[A-Za-z][^<>]*>")


def digest(blob: bytes) -> str:
    return hashlib.sha256(blob).hexdigest()


def require(value: bool, message: str) -> None:
    if not value:
        raise ValueError(message)


def xor(blob: bytes, codec: bytes) -> bytes:
    return bytes(value ^ codec[i % len(codec)] for i, value in enumerate(blob))


def decode(blob: bytes, codec: bytes) -> bytes:
    inner = xor(base64.b64decode(blob, validate=True), codec)
    result = zlib.decompress(inner[8:])
    require(int.from_bytes(inner[:8], "little") == len(result), "decoded length mismatch")
    return result


def pack(raw: bytes, codec: bytes) -> bytes:
    inner = len(raw).to_bytes(8, "little") + zlib.compress(raw, 9)
    encoded = base64.b64encode(xor(inner, codec))
    require(len(encoded) <= 8_000_000, "runtime asset size limit exceeded")
    require(decode(encoded, codec) == raw, "encoded round trip mismatch")
    return encoded


def read_codec(split: Path, preview: Path) -> bytes:
    with zipfile.ZipFile(split) as archive:
        libs = [name for name in archive.namelist() if name.endswith("/libcee.so")]
        require(len(libs) == 1, "engine split must contain one libcee.so")
        raw = archive.read(libs[0])
    offset = next(ELFFile(io.BytesIO(raw)).address_offsets(0x7A3C5C, size=14))
    codec = raw[offset:offset + 14]
    require(len(codec) == 14, "engine text codec not found")
    require("speech_map" in json.loads(decode(preview.read_bytes(), codec)),
            "engine does not match the previously verified 280171 coach demo")
    return codec


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("source-dir", "translations", "engine-split", "verified-preview", "out"):
        parser.add_argument(f"--{name}", type=Path, required=True)
    arg = parser.parse_args()
    require(digest(arg.translations.read_bytes()) == ZIP_SHA, "use the verified final translation ZIP")
    catalog = json.loads((arg.source_dir / "catalog.json").read_bytes())
    require(len(catalog["coaches"]) == 20
            and {row["textId"] for row in catalog["coaches"]} == STOCK_IDS,
            "unexpected audited coach roster")
    known = {(row["textId"], row["locale"]): row for row in catalog["assets"]
             if row["status"] == "verified"}
    require(all((name, "en-US") in known for name in STOCK_IDS), "English baseline missing")
    official = {name for name in STOCK_IDS if (name, "ru-RU") in known}
    require(len(official) == 6, "unexpected count of official Russian packs")
    codec = read_codec(arg.engine_split, arg.verified_preview)
    arg.out.parent.mkdir(parents=True, exist_ok=True)
    require(not arg.out.exists(), "choose a fresh staging directory")
    with tempfile.TemporaryDirectory(dir=arg.out.parent) as tmp, zipfile.ZipFile(arg.translations) as z:
        staging = Path(tmp) / arg.out.name
        assets = staging / "stock-ru"
        assets.mkdir(parents=True)
        expected = {f"{name}.ru-RU.overlay.json" for name in STOCK_IDS - official}
        actual = [name for name in z.namelist() if name.endswith(".overlay.json")]
        require(len(actual) == len(expected) and set(actual) == expected, "missing or extra translations")
        manifest = {}
        custom_keys = 0
        for name in sorted(STOCK_IDS):
            translated = name not in official
            locale = "en-US" if translated else "ru-RU"
            raw = (arg.source_dir / f"{name}.{locale}.json").read_bytes()
            sha = digest(raw)
            row = known[name, locale]
            require(sha == row["sha256"], f"{name}: source hash mismatch")
            source = json.loads(raw)
            speech = source["speech_map"]
            require(len(speech) == row["keys"], f"{name}: source key count mismatch")
            if translated:
                overlay = json.loads(z.read(f"{name}.ru-RU.overlay.json"))
                require((overlay["schema"], overlay["textId"], overlay["base_locale"],
                         overlay["target_locale"], overlay["base_asset_sha256"])
                        == (1, name, locale, "ru-RU", sha), f"{name}: invalid translation metadata")
                dest = overlay["speech_overrides"]
                require(set(speech) == set(dest), f"{name}: translated key coverage mismatch")
                for key, value in dest.items():
                    require(isinstance(value, str) and bool(value.strip()), f"{name}: empty {key}")
                    require(sorted(TOKEN.findall(value)) == sorted(TOKEN.findall(speech[key]))
                            and value.count("*") == speech[key].count("*"),
                            f"{name}: placeholder mismatch in {key}")
                custom_keys += len(dest)
                source["speech_map"] = dest
                raw = json.dumps(source, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
            blob = pack(raw, codec)
            (assets / f"{name}.bzp").write_bytes(blob)
            manifest[name] = dict(size=len(blob), sha256=digest(blob), keys=len(speech), official=not translated)
        require(custom_keys == 421_290, "final overlay key count mismatch")
        (staging / "coach-codec.bin").write_bytes(codec)
        (staging / "stock-ru-manifest.json").write_text(json.dumps({
            "schema": 1, "target": 280171, "locale": "ru-RU", "files": manifest,
        }, indent=2) + "\n", encoding="utf-8")
        staging.rename(arg.out)
    print(f"Verified {len(STOCK_IDS)} packs across 20 coaches; {custom_keys} translated keys, "
          f"{sum(x['size'] for x in manifest.values()):,} bytes in native text assets.")


if __name__ == "__main__":
    main()
