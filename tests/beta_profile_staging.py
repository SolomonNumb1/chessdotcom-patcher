"""Compact beta profile packaging checks; no game XAPK needed."""

from io import BytesIO
from pathlib import Path
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from tools import beta_profile
from tools.build_fan_catalog import record


def rejected(payload, receipt):
    try:
        beta_profile.verify_profile(payload, receipt)
    except ValueError:
        return
    raise AssertionError("Invalid compact beta profile accepted")


def rewrite(data, name, value):
    out = BytesIO()
    with zipfile.ZipFile(BytesIO(data)) as original, zipfile.ZipFile(out, "w") as archive:
        for member in original.namelist():
            archive.writestr(member, value if member == name else original.read(member))
        if name not in original.namelist():
            archive.writestr(name, value)
    return out.getvalue()


def main():
    with zipfile.ZipFile(ROOT / "inputs/resource-pack.zip") as outer:
        original = outer.read(beta_profile.PACK)
    with zipfile.ZipFile(BytesIO(original)) as legacy:
        receipt = record(legacy.read("classes9.dex"))["sha256"].encode("ascii")
        manifest = legacy.read(beta_profile.MANIFEST)
    with tempfile.TemporaryDirectory() as tmp:
        folder = Path(tmp)
        assets = folder / "assets"
        assets.mkdir()
        (assets / beta_profile.RECEIPT).write_bytes(receipt)
        (assets / beta_profile.PACK).write_bytes(original)
        beta_profile.stage(folder, assets)
        result = (assets / beta_profile.PACK).read_bytes()
        (assets / beta_profile.PACK).write_bytes(original)
        beta_profile.stage(folder, assets)
        assert result == (assets / beta_profile.PACK).read_bytes()
        with zipfile.ZipFile(BytesIO(result)) as compact:
            assert compact.namelist() == [beta_profile.MANIFEST]
            assert compact.read(beta_profile.MANIFEST) == manifest.replace(b"BETADEX1", b"BETADEX4", 1)
        rejected(result, b"0" * 64)
        rejected(rewrite(result, "classes4.dex", b"unapproved body"), receipt)
        rejected(rewrite(result, "classes3.dex", b"unapproved body"), receipt)
        rejected(rewrite(result, "classes9.dex", b"unexpected body"), receipt)
        bad = manifest.replace(b"BETADEX1", b"BETADEX4", 1).replace(
            beta_profile.RECIPES["classes4.dex"]["sha256"].encode("ascii"), b"f" * 64
        )
        rejected(rewrite(result, beta_profile.MANIFEST, bad), receipt)
        print(f"Compact 280179: deterministic, {len(original) - len(result)} bytes removed; five negatives rejected.")


if __name__ == "__main__":
    main()
