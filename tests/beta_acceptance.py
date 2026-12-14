"""Private 280179 acceptance: python tests/beta_acceptance.py PATCHER.apk ORIGINAL.xapk.

Requires JDK 21, ANDROID_SDK_ROOT (API 36, tools 36.0.0), JADX_JAR and ~2 GB
temporary disk. No network, release keys, persistent fixtures or phone required.
"""
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import wave
import zipfile

ROOT = Path(__file__).resolve().parents[1]
TESTS = ("BetaProfileTest", "BetaRepackTest", "CoachForwardAcceptance", "CoachEditorPackageTest")
ASSETS = ("profile-280179.zip", "beta9-helpers.dex", "registry-280179.sha256",
          "coach-card-preview.zip", "coach-custom-bases.zip", "patch-payload.zip")


def run(*cmd):
    subprocess.run(list(map(str, cmd)), check=True, cwd=ROOT)


def jdk(name):
    if not os.getenv("JAVA_HOME"):
        return name
    return Path(os.environ["JAVA_HOME"]) / "bin" / (name + (".exe" if os.name == "nt" else ""))


def main(patcher, original, tmp):
    sdk = Path(os.getenv("ANDROID_SDK_ROOT") or os.environ["ANDROID_HOME"])
    tools = sdk / "build-tools/36.0.0"
    android = sdk / "platforms/android-36/android.jar"
    signer = tools / "lib/apksigner.jar"
    aapt = tools / ("aapt2.exe" if os.name == "nt" else "aapt2")
    dexlib = tmp / "dexlib.jar"
    run(sys.executable, ROOT / "prepare_dexlib.py", os.environ["JADX_JAR"], dexlib)
    run(jdk("java"), "-jar", signer, "verify", patcher)
    with zipfile.ZipFile(patcher) as apk:
        for name in ASSETS:
            (tmp / name).write_bytes(apk.read("assets/" + name))
    profile, _, _, coach, bases, shared = (tmp / name for name in ASSETS)
    with zipfile.ZipFile(profile) as z:
        if z.namelist() != ["profile.tsv"] or not z.read("profile.tsv").startswith(b"BETADEX4\t"):
            raise ValueError("expected a manifest-only BETADEX4 profile")
    gen, classes, forward, editor, repack = (tmp / d for d in ("gen", "classes", "forward", "editor", "repack"))
    for d in (gen, classes, forward, editor, repack):
        d.mkdir()
    run(aapt, "compile", "--dir", ROOT / "res", "-o", tmp / "res.zip")
    run(aapt, "link", "-I", android, "--manifest", ROOT / "AndroidManifest.xml",
        "--custom-package", "local.botpatcher.preview", "--java", gen,
        "-o", tmp / "raw.apk", tmp / "res.zip")
    cp = os.pathsep.join(map(str, (classes, dexlib, signer, android)))
    sources = sorted((ROOT / "src").rglob("*.java")) + sorted(gen.rglob("*.java"))
    sources += [ROOT / "tests" / (t + ".java") for t in (*TESTS, "BetaFixture", "XapkInputTest", "InstallOutcomeTest")]
    sources.append(ROOT / "tests/mixed-dex/BetaSlot9BundleProof.java")
    listing = tmp / "sources.txt"
    listing.write_text("\n".join('"' + f.as_posix() + '"' for f in sources), encoding="utf-8")
    run(jdk("javac"), "-proc:none", "-encoding", "UTF-8", "-cp", cp, "-d", classes, "@" + str(listing))
    key = tmp / "test.p12"
    password = tmp / "test-only.txt"
    password.write_text("temporary-test-only", encoding="ascii")
    run(jdk("keytool"), "-genkeypair", "-alias", "test", "-keystore", key, "-storetype", "PKCS12",
        "-keyalg", "RSA", "-keysize", "2048", "-validity", "1", "-dname", "CN=Local Fixture",
        "-storepass:file", password)
    with wave.open(str(editor / "regression.wav"), "wb") as wav:
        wav.setparams((1, 2, 16000, 0, "NONE", "NONE"))
        wav.writeframes(bytes(3200))

    def test(name, *args):
        run(jdk("java"), "-Xmx768m", "-cp", cp, "local.botpatcher." + name, *args)

    test("InstallOutcomeTest")
    test("XapkInputTest", original, "verify")
    test("CoachForwardAcceptance", forward, original, profile, coach, key)
    test("BetaSlot9BundleProof", forward / "com.chess.apk", patcher)
    test("BetaProfileTest", forward, profile)
    for name in ("com.chess", "config.arm64_v8a", "config.xxhdpi"):
        (forward / (name + ".apk")).rename(forward / (name + "-280179.apk"))
    test("BetaRepackTest", forward, profile, shared, key, password, repack)
    test("CoachEditorPackageTest", editor, original, profile, coach, bases, key)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    with tempfile.TemporaryDirectory(prefix="beta-acceptance-") as directory:
        main(Path(sys.argv[1]).resolve(strict=True), Path(sys.argv[2]).resolve(strict=True), Path(directory))
