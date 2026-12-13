import argparse
import base64
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
import zlib


MAX_ENVELOPE = 3_000_000
KEY_COUNT = 37_435


def sha(value: bytes) -> str:
    return hashlib.sha256(value).hexdigest()


def xor(value: bytes, key: bytes) -> bytes:
    return bytes(c ^ key[i % 14] for i, c in enumerate(value))


def decode(value: bytes, key: bytes) -> bytes:
    inner = xor(base64.b64decode(value, validate=True), key)
    data = zlib.decompress(inner[8:])
    if len(data) != int.from_bytes(inner[:8], "little"):
        raise ValueError("Invalid native coach envelope")
    return data


def pack(value: bytes, key: bytes) -> bytes:
    inner = len(value).to_bytes(8, "little") + zlib.compress(value, 9)
    result = base64.b64encode(xor(inner, key))
    if len(result) > MAX_ENVELOPE or decode(result, key) != value:
        raise ValueError("Native coach round-trip failed")
    return result


def require(condition: bool, message: str) -> None:
    if not condition:
        raise ValueError(message)


def main() -> None:
    cli = argparse.ArgumentParser(description="Build private custom coach bases and editor index.")
    for name in ("source-dir", "stock-ru", "out"):
        cli.add_argument(f"--{name}", type=Path, required=True)
    arg = cli.parse_args()
    require(not arg.out.exists(), "Use a fresh output directory")
    source = arg.source_dir
    catalog = json.loads((source / "catalog.json").read_bytes())
    known = next(row for row in catalog["assets"] if row["textId"] == "Levy_coach"
                 and row["locale"] == "en-US" and row["status"] == "verified")
    eng_raw = (source / "Levy_coach.en-US.json").read_bytes()
    require(known["sha256"] == sha(eng_raw) and known["keys"] == KEY_COUNT,
            "English Levy source does not match the reviewed inventory")
    key = (arg.stock_ru / "coach-codec.bin").read_bytes()
    require(len(key) == 14, "Invalid native codec")
    reviewed = json.loads((arg.stock_ru / "stock-ru-manifest.json").read_bytes())["files"]["Levy_coach"]
    russian_bzp = (arg.stock_ru / "stock-ru" / "Levy_coach.bzp").read_bytes()
    require(reviewed["sha256"] == sha(russian_bzp) and reviewed["size"] == len(russian_bzp)
            and reviewed["keys"] == KEY_COUNT and len(russian_bzp) <= MAX_ENVELOPE,
            "Russian Levy asset does not match the reviewed inventory")
    eng, rus = json.loads(eng_raw), json.loads(decode(russian_bzp, key))
    a, b = eng.pop("speech_map"), rus.pop("speech_map")
    require(a.keys() == b.keys() and len(a) == KEY_COUNT and eng == rus, "Levy locales differ in structure")
    require(all(isinstance(x, str) and x.strip() for x in a.values())
            and all(isinstance(x, str) and x.strip() for x in b.values()), "Non-text or empty speech")
    encoded = pack(eng_raw, key)
    index = json.dumps({k: [a[k], b[k]] for k in sorted(a)}, ensure_ascii=False,
                       separators=(",", ":")).encode("utf-8")
    require(len(index) <= 16_000_000, "Editor index exceeds the input cap")
    arg.out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=arg.out.parent) as tmp:
        stage = Path(tmp) / arg.out.name
        assets = stage / "custom-base"
        assets.mkdir(parents=True)
        (assets / "en.bzp").write_bytes(encoded)
        (assets / "ru.bzp").write_bytes(russian_bzp)
        with zipfile.ZipFile(stage / "coach-speech-index.zip", "w", zipfile.ZIP_DEFLATED,
                             compresslevel=9) as archive:
            archive.writestr("index.json", index)
        manifest = {"schema": 1, "speech_keys": KEY_COUNT, "engine_asset": "cee_asset_v2",
                    "assets": {"en.bzp": {"size": len(encoded), "sha256": sha(encoded)},
                               "ru.bzp": {"size": len(russian_bzp), "sha256": sha(russian_bzp)}},
                    "index": {"size_uncompressed": len(index), "sha256_uncompressed": sha(index)}}
        (stage / "custom-base-manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        stage.rename(arg.out)
    print(f"Verified {KEY_COUNT:,} editable speech IDs and identical engine metadata; "
          f"editor index {len(index):,} bytes uncompressed")


if __name__ == "__main__":
    main()
