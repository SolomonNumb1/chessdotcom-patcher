"""Fail closed before publishing an APK that cannot update a prior release."""
import argparse
import os
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

PACKAGE = "io.github.solomonnumb1.chesspatcher"
# Public certificate from the published v1.0.0 APK. This is not a signing secret.
RELEASE_CERT = "20f73e7dfa6b2745eda6ec4498bbf6a786243d07782914c6563d361664adb5fb"
BASELINE_CODE = 34
ROOT = Path(__file__).resolve().parents[1]
ANDROID = "{http://schemas.android.com/apk/res/android}"


def run(*args, cwd=None):
    return subprocess.check_output([str(arg) for arg in args], cwd=cwd, text=True)


def require_release_tag(tag):
    # Apply one policy to the source preflight and to the final, signed APK.
    number = r"(?:0|[1-9][0-9]*)"
    part = r"[0-9A-Za-z-]+(?:[.][0-9A-Za-z-]+)*"
    if not re.fullmatch(rf"v{number}[.]{number}[.]{number}(?:-{part})?(?:[+]{part})?", tag):
        raise ValueError("Expected vMAJOR.MINOR.PATCH with optional -prerelease and +build.")


def previous_code(tag, root=ROOT):
    require_release_tag(tag)

    def git(*args):
        return run("git", *args, cwd=root).strip()

    if git("rev-parse", "--is-shallow-repository") != "false":
        raise ValueError("Fetch the full tag history (checkout fetch-depth: 0).")
    highest = BASELINE_CODE
    for prior in git("tag", "--list", "v*").splitlines():
        # Old workflows allowed any v* tag, e.g. v1.1. Do not lose its
        # versionCode just because future tags have a stricter format.
        if prior == tag:
            continue
        manifest = ET.fromstring(git("show", f"refs/tags/{prior}:AndroidManifest.xml"))
        highest = max(highest, int(manifest.attrib[ANDROID + "versionCode"]))
    return highest


def preflight(tag, root=ROOT):
    require_release_tag(tag)
    attrs = ET.parse(root / "AndroidManifest.xml").getroot().attrib
    if "v" + attrs[ANDROID + "versionName"] != tag:
        raise ValueError("Release tag does not match AndroidManifest.xml.")
    code = int(attrs[ANDROID + "versionCode"])
    floor = previous_code(tag, root)
    if code <= floor:
        raise ValueError(f"Manifest versionCode {code} must exceed previous release {floor}.")
    return code


def verify_identity(cert_info, badging, tag, floor):
    require_release_tag(tag)
    certificates = re.findall(
        r"^Signer #[0-9]+ certificate SHA-256 digest: ([0-9a-fA-F]{64})\s*$",
        cert_info, re.MULTILINE,
    )
    if [s.lower() for s in certificates] != [RELEASE_CERT]:
        raise ValueError("APK must have exactly the published release signer.")
    rows = [row for row in badging.splitlines() if row.startswith("package: ")]
    if len(rows) != 1:
        raise ValueError("Could not read the APK package and version.")
    attrs = dict(re.findall(r"\b(\w+)='([^']*)'", rows[0]))
    version = attrs.get("versionName", "")
    if attrs.get("name") != PACKAGE or not version or f"v{version}" != tag:
        raise ValueError("APK package or versionName does not match the release tag.")
    code = int(attrs.get("versionCode", "0"))
    if code <= floor:
        raise ValueError(f"APK versionCode {code} must exceed previous release {floor}.")
    return code


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--preflight", action="store_true", help="Check the source tree before signing")
    parser.add_argument("apk", nargs="?", type=Path)
    parser.add_argument("tag")
    args = parser.parse_args()
    if args.preflight:
        if args.apk is not None:
            parser.error("--preflight takes a tag only")
        try:
            code = preflight(args.tag)
        except (OSError, ValueError, KeyError, ET.ParseError, subprocess.CalledProcessError) as error:
            sys.exit(f"Release preflight rejected: {error}")
        print(f"Release tag and manifest versionCode {code} verified.")
        return
    if args.apk is None:
        parser.error("Provide the signed APK and tag, or --preflight TAG.")
    sdk = os.getenv("ANDROID_SDK_ROOT") or os.getenv("ANDROID_HOME")
    override = os.getenv("ANDROID_BUILD_TOOLS")
    if not (sdk or override):
        parser.error("Set ANDROID_SDK_ROOT (or ANDROID_BUILD_TOOLS).")
    tools = Path(override) if override else Path(sdk) / "build-tools/36.0.0"
    exe = ".exe" if os.name == "nt" else ""
    home = os.getenv("JAVA_HOME")
    java = Path(home) / "bin" / ("java" + exe) if home else "java"
    try:
        cert = run(java, "-Duser.language=en", "-Duser.country=US", "-jar",
                   tools / "lib/apksigner.jar", "verify", "--print-certs", args.apk)
        badging = run(tools / ("aapt2" + exe), "dump", "badging", args.apk)
        code = verify_identity(cert, badging, args.tag, previous_code(args.tag))
    except (OSError, ValueError, KeyError, ET.ParseError, subprocess.CalledProcessError) as error:
        sys.exit(f"Release APK rejected: {error}")
    print(f"Release signer and versionCode {code} verified.")


if __name__ == "__main__":
    main()
