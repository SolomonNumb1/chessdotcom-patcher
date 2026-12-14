"""Use exact 280171 recipes instead of embedding their output DEX files."""

import copy
from io import BytesIO
import json
import re
import zipfile

from .build_fan_catalog import checked_index, record, unique

PACK = "patch-payload.zip"
RECEIPT = "main-280171-derived.tsv"
MANIFEST = "bundle-manifest.json"
RECIPES = {
    "classes2.dex": {"size": 10212664, "sha256": "b630cb4d45df77a054835fef4630b9a7412aca9d2a2b4a31d613e53c4faa3add"},
    "classes4.dex": {"size": 12391896, "sha256": "fc6e1fa2becb541a4e05f92df4c4bd2dd22cd22ea375035b18bc34481f26e6cd"},
    "classes5.dex": {"size": 12259336, "sha256": "00f971a3571f30e35fa725fed20829f1c1c60b8e57113ca6382a774644e3b62b"},
    "classes11.dex": {"size": 88392, "sha256": "fa6ce0620e1935bc6a49249063304728233150de14d750363a4cfa2ab2055683"},
}
MENU = "classes10.dex"
DERIVED = (*RECIPES, MENU)
MAX_MENU = 3_000_000


def expected_receipt(rows):
    if any(rows.get(slot) != row for slot, row in RECIPES.items()):
        raise ValueError("Invalid 280171 fixed recipe contract")
    menu = rows.get(MENU, {})
    if not isinstance(menu, dict):
        raise ValueError("Invalid 280171 menu contract")
    size, digest = menu.get("size"), menu.get("sha256")
    if type(size) is not int or not 112 <= size <= MAX_MENU or not isinstance(digest, str) or not re.fullmatch(r"[a-f0-9]{64}", digest):
        raise ValueError("Invalid 280171 menu contract")
    return "".join(
        f"{slot}\t{rows[slot]['size']}\t{rows[slot]['sha256']}\n" for slot in DERIVED
    ).encode("ascii")


def verify_profile(data, receipt):
    with zipfile.ZipFile(BytesIO(data)) as archive:
        names = archive.namelist()
        if not names or names[0] != MANIFEST or len(names) != len(set(names)) or set(DERIVED).intersection(names):
            raise ValueError("Invalid compact 280171 inventory")
        rows = json.loads(archive.read(MANIFEST), object_pairs_hook=unique)
        if receipt != expected_receipt(rows) or set(rows) != set(names[1:]) | set(DERIVED):
            raise ValueError("Invalid compact 280171 manifest")
        for name in names[1:]:
            if record(archive.read(name)) != rows[name]:
                raise ValueError(f"Compact 280171 member mismatch: {name}")
        return rows


def stage(directory, assets):
    source = assets / PACK
    staged = directory / ("compact-main-" + PACK)
    with zipfile.ZipFile(source) as archive:
        header, rows = checked_index(archive)
        receipt = expected_receipt(rows)
        if header is not None:
            raise ValueError("Unrecognized 280171 recipe input")
        with zipfile.ZipFile(staged, "x") as out:
            for info in archive.infolist():
                if info.filename not in DERIVED:
                    out.writestr(copy.copy(info), archive.read(info))
    if verify_profile(staged.read_bytes(), receipt) != rows:
        raise ValueError("Compact 280171 profile changes an output digest")
    staged.replace(source)
    (assets / RECEIPT).write_bytes(receipt)
    print("280171: verified classes2/classes4/classes5/classes10/classes11 recipes; prebuilt bodies removed.")
