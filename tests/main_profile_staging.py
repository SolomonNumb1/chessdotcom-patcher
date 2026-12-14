"""Regression checks for the compact 280171 bot bundle; no game XAPK needed."""

from io import BytesIO
from pathlib import Path
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from tools import main_profile


def rejected(data, receipt):
    try:
        main_profile.verify_profile(data, receipt)
    except ValueError:
        return
    raise AssertionError("Invalid compact profile accepted")


def mutate(data, replace=None, add=None):
    target = BytesIO()
    with zipfile.ZipFile(BytesIO(data)) as original, zipfile.ZipFile(target, "w") as out:
        for name in original.namelist():
            row = original.read(name)
            if replace is not None and name == replace[0]:
                row = replace[1]
            out.writestr(name, row)
        if add is not None:
            out.writestr(*add)
    return target.getvalue()


def main():
    with zipfile.ZipFile(ROOT / "inputs/resource-pack.zip") as original:
        legacy = original.read(main_profile.PACK)
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        assets = work / "assets"
        assets.mkdir()
        (assets / main_profile.PACK).write_bytes(legacy)
        main_profile.stage(work, assets)
        compact = (assets / main_profile.PACK).read_bytes()
        receipt = (assets / main_profile.RECEIPT).read_bytes()
        (assets / main_profile.PACK).write_bytes(legacy)
        main_profile.stage(work, assets)
        assert compact == (assets / main_profile.PACK).read_bytes()
        assert len(compact) < len(legacy)
        with zipfile.ZipFile(BytesIO(legacy)) as a, zipfile.ZipFile(BytesIO(compact)) as b:
            assert b.namelist() == [n for n in a.namelist() if n not in main_profile.DERIVED]
            for name in b.namelist():
                assert a.read(name) == b.read(name), name
            manifest = b.read(main_profile.MANIFEST)
        rejected(compact, b"0" * 64)
        rejected(mutate(compact, add=("classes2.dex", b"unexpected")), receipt)
        rejected(mutate(compact, add=("classes4.dex", b"unexpected")), receipt)
        rejected(mutate(compact, add=("classes10.dex", b"unexpected")), receipt)
        rejected(mutate(compact, add=("classes11.dex", b"unexpected")), receipt)
        rejected(mutate(compact, add=("classes5.dex", b"unexpected")), receipt)
        rejected(mutate(compact, replace=("classes15.dex", b"changed")), receipt)
        changed = manifest.replace(main_profile.RECIPES["classes4.dex"]["sha256"].encode("ascii"), b"f" * 64)
        assert changed != manifest
        rejected(mutate(compact, replace=(main_profile.MANIFEST, changed)), receipt)
        print(f"Compact 280171: deterministic, {len(legacy) - len(compact)} bytes removed; eight negatives rejected.")


if __name__ == "__main__":
    main()
