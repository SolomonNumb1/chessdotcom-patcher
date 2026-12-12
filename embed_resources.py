import hashlib
import io
import json
import re
import sys
import zipfile
from pathlib import Path

MANIFEST = Path(__file__).with_name("build-inputs.json")
MAX_PACK_SIZE = 64 * 1024 * 1024
MAX_PAYLOAD_SIZE = 32 * 1024 * 1024
BETA_PROFILE = "profile-280179.zip"
VALID_ID = re.compile(r"[A-Za-z0-9][A-Za-z0-9._-]{0,80}")


def require(ok, why):
    if not ok:
        raise SystemExit(why)


def main():
    source, assets = map(Path, sys.argv[1:])
    expected = json.loads(MANIFEST.read_text(encoding="utf-8"))["resource-pack.zip"].lower()
    with source.open("rb") as stream:
        data = stream.read(MAX_PACK_SIZE + 1)
    require(0 < len(data) <= MAX_PACK_SIZE, "Invalid resource pack size.")
    require(hashlib.sha256(data).hexdigest() == expected, "Resource pack SHA-256 does not match build-inputs.json.")
    icons = set()
    for catalog in ("local", "translations"):
        for entry in json.loads((assets / f"{catalog}.json").read_text(encoding="utf-8"))["items"]:
            require(VALID_ID.fullmatch(entry["id"]), "Invalid bot ID.")
            icons.add(f"avatars/{entry['id']}.png")
    with zipfile.ZipFile(io.BytesIO(data)) as pack:
        entries = set(pack.namelist())
        expected_entries = icons | {"patch-payload.zip", BETA_PROFILE}
        require(len(pack.namelist()) == len(entries) and entries == expected_entries,
                "Resource pack entries must match the bot catalogs and supported profiles.")
        (assets / "avatars").mkdir()
        for name in sorted(icons):
            info = pack.getinfo(name)
            require(8 <= info.file_size < 262_144, "Oversize portrait.")
            image = pack.read(name)
            require(image.startswith(b"\x89PNG\r\n\x1a\n"), "Invalid portrait.")
            (assets / name).write_bytes(image)
        for name in ("patch-payload.zip", BETA_PROFILE):
            require(0 < pack.getinfo(name).file_size <= MAX_PAYLOAD_SIZE, f"Invalid size for {name}.")
            (assets / name).write_bytes(pack.read(name))
    print(f"Embedded approved patch payload and {len(icons)} portraits.")


if __name__ == "__main__":
    main()
