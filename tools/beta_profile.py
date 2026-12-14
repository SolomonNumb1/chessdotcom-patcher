"""Stage pinned 280179 output contracts without embedding any mixed DEX."""
import copy
from io import BytesIO
import re
import zipfile

from .build_fan_catalog import checked_index

PACK = "profile-280179.zip"
RECEIPT = "registry-280179.sha256"
BASE = "7748bea89f6fa9facfd7eef144d5d3636305ecebaa6da7eee0d4ca76cf153224"
RECIPES = {
    "classes3.dex": {"size": 12956544, "sha256": "18a7590a77038a6e642e6627960a88136d4632fd7c21e8c483f799c0edf8b918"},
    "classes4.dex": {"size": 12217292, "sha256": "4beca72d2c6fa212e1dea77bae2b7541b2236f23af16c9276d73071013c6dcb4"},
}
DYNAMIC = "classes9.dex"
SLOTS = (*RECIPES, DYNAMIC)
MANIFEST = "profile.tsv"


def manifest(version, rows):
    lines = [f"BETADEX{version}\t280179\t{BASE}"]
    for name in SLOTS:
        row = rows[name]
        lines.append(f"{name}\t{row['size']}\t{row['sha256']}")
    return ("\n".join(lines) + "\n").encode("ascii")


def verify_profile(data, receipt):
    with zipfile.ZipFile(BytesIO(data)) as archive:
        if archive.namelist() != [MANIFEST] or archive.getinfo(MANIFEST).file_size > 5000:
            raise ValueError("Invalid compact profile inventory")
        text = archive.read(MANIFEST)
        lines = text.decode("ascii").split("\n")
        if len(lines) != 5:
            raise ValueError("Invalid compact profile manifest")
        match = re.fullmatch(r"classes9[.]dex\t([1-9][0-9]{0,6})\t([a-f0-9]{64})", lines[3])
        if not match or not 112 <= int(match[1]) <= 3_000_000 or match[2].encode("ascii") != receipt:
            raise ValueError("Invalid slot9 recipe contract or receipt")
        rows = {**RECIPES, DYNAMIC: {"size": int(match[1]), "sha256": match[2]}}
        if text != manifest(4, rows):
            raise ValueError("Invalid compact profile manifest")
        return rows


def stage(directory, assets, source_slot9=None):
    """Retain the exact contracts, never the precompiled bodies."""
    source = assets / PACK
    staged = directory / ("compact-" + PACK)
    with zipfile.ZipFile(source) as archive:
        _, rows = checked_index(archive)
        if (archive.namelist() != [MANIFEST, *SLOTS]
                or any(rows.get(slot) != row for slot, row in RECIPES.items())
                or archive.read(MANIFEST) != manifest(1, rows)):
            raise ValueError("Unrecognized 280179 recipe input")
        if source_slot9 is not None and archive.read(DYNAMIC) != source_slot9:
            raise ValueError("Independently rebuilt classes9.dex differs from the verified profile")
        with zipfile.ZipFile(staged, "x") as out:
            out.writestr(copy.copy(archive.getinfo(MANIFEST)), manifest(4, rows))
    if verify_profile(staged.read_bytes(), (assets / RECEIPT).read_bytes()) != rows:
        raise ValueError("Compact profile changed an output digest")
    staged.replace(source)
    print("280179: verified all three recipe contracts; no game DEX stored.")
