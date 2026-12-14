"""Exercise the publication gate without any signing credentials or stock APK."""
import sys
from unittest.mock import patch
import xml.etree.ElementTree as ET
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from tools.verify_release import PACKAGE, RELEASE_CERT, verify_identity, preflight, previous_code


def reject(cert, metadata, tag="v1.0.1", floor=34):
    try:
        verify_identity(cert, metadata, tag, floor)
    except ValueError:
        return
    raise AssertionError("Invalid publication was accepted")


known = f"Signer #1 certificate SHA-256 digest: {RELEASE_CERT}\n"
other = "0" * 64
good = f"package: name='{PACKAGE}' versionCode='35' versionName='1.0.1'\n"
assert verify_identity(known, good, "v1.0.1", 34) == 35
reject(f"Signer #1 certificate SHA-256 digest: {other}\n", good)
reject(known + f"Signer #2 certificate SHA-256 digest: {other}\n", good)
reject("", good)
reject(known, good + good)
reject(known, good.replace(PACKAGE, "com.chess"))
reject(known, good, "v1.0.2")
reject(known, good, floor=35)
reject(known, good.replace("'35'", "'33'"))
print("Release gate accepts the expected signer and rejects wrong signers, tags and version codes.")

# No git writes: simulate an older two-part tag newer than every three-part tag.
def manifest(version, code):
    return (f'<manifest xmlns:android="http://schemas.android.com/apk/res/android" '
            f'android:versionName="{version}" android:versionCode="{code}"/>')


def history(*args, cwd=None):
    records = {
        ("git", "rev-parse", "--is-shallow-repository"): "false",
        ("git", "tag", "--list", "v*"): "v1.0.0\nv1.1\nv1.1.1",
        ("git", "show", "refs/tags/v1.0.0:AndroidManifest.xml"): manifest("1.0.0", 34),
        ("git", "show", "refs/tags/v1.1:AndroidManifest.xml"): manifest("1.1", 36),
    }
    return records[args]


def reject_preflight(tag, version, code):
    with patch("tools.verify_release.ET.parse", return_value=ET.ElementTree(ET.fromstring(manifest(version, code)))):
        try:
            preflight(tag)
        except ValueError:
            return
        raise AssertionError(f"Unexpected preflight acceptance: {tag} ({code})")


with patch("tools.verify_release.run", side_effect=history):
    assert previous_code("v1.1.1") == 36
    reject_preflight("v1.1.1", "1.1.1", 36)
    reject_preflight("v1.1.1", "1.1.2", 37)
    reject(known, good.replace("1.0.1", "1.1.1").replace("'35'", "'36'"), "v1.1.1", previous_code("v1.1.1"))
    for version in ("1.1", "1.1.1.", "01.1.1", "1.1.1-beta..2", "1.1.1+"):
        reject_preflight("v" + version, version, 37)
        reject(known, good.replace("1.0.1", version), "v" + version)
    with patch("tools.verify_release.ET.parse", return_value=ET.ElementTree(ET.fromstring(manifest("1.1.1", 37)))):
        assert preflight("v1.1.1") == 37
with patch("tools.verify_release.run", return_value="true"):
    reject_preflight("v1.1.1", "1.1.1", 37)
assert verify_identity(known, good.replace("1.0.1", "1.0.1-rc.2+ci.3"), "v1.0.1-rc.2+ci.3", 34) == 35
print("Preflight rejects invalid tags, shallow history and code reuse across old tag formats.")
