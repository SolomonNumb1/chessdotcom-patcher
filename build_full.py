import json
import os
from pathlib import Path
import secrets
import shutil
import subprocess
import sys
import tempfile
import zipfile

from update_build_inputs import INPUTS, ROOT, verify


def run(*args, capture=False):
    return subprocess.run([str(x) for x in args], check=True, text=True,
                          stdout=subprocess.PIPE if capture else None).stdout


def required(path):
    if not path.is_file():
        raise SystemExit(f"Required file not found: {path}")
    return path


def main():
    if len(sys.argv) > 2:
        raise SystemExit("Usage: python build_full.py [output directory]")
    verify()
    sdk = os.getenv("ANDROID_SDK_ROOT") or os.getenv("ANDROID_HOME")
    if not sdk and not (os.getenv("ANDROID_BUILD_TOOLS") and os.getenv("ANDROID_JAR")):
        raise SystemExit("Set ANDROID_SDK_ROOT (or ANDROID_BUILD_TOOLS and ANDROID_JAR).")
    sdk = Path(sdk or ".")
    tools = Path(os.getenv("ANDROID_BUILD_TOOLS") or sdk / "build-tools/36.0.0")
    android = required(Path(os.getenv("ANDROID_JAR") or sdk / "platforms/android-36/android.jar"))
    exe = ".exe" if os.name == "nt" else ""
    aapt = required(tools / ("aapt2" + exe))
    align = required(tools / ("zipalign" + exe))
    signer = required(tools / "lib/apksigner.jar")
    d8 = required(tools / "lib/d8.jar")
    java_home = os.getenv("JAVA_HOME")

    def jdk(tool):
        return required(Path(java_home) / "bin" / (tool + exe)) if java_home else tool

    jadx = os.getenv("JADX_JAR")
    if not jadx:
        raise SystemExit("Set JADX_JAR to lib/jadx-1.5.3-all.jar from JADX 1.5.3.")
    keystore = os.getenv("SELECTOR_KEYSTORE")
    password = os.getenv("SELECTOR_STOREPASS_FILE")
    if keystore and not password:
        raise SystemExit("Set SELECTOR_STOREPASS_FILE to your local password file.")
    if not keystore and os.getenv("SELECTOR_TEST_ONLY") != "1":
        raise SystemExit("Set SELECTOR_TEST_ONLY=1 for a test build, or provide a signing key.")

    out = Path(sys.argv[1]).resolve() if len(sys.argv) == 2 else ROOT / "out-full"
    out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="chesspatcher-") as directory:
        work = Path(directory)
        outputs = ("gen", "classes", "dex", "assets", "assets/oss-licenses", "coach-classes", "coach-dex")
        for name in outputs:
            (work / name).mkdir()
        assets = work / "assets"
        for file in ("local.json", "translations.json", "assets/local-id-map.json", "assets/events.tsv"):
            shutil.copyfile(ROOT / file, assets / Path(file).name)
        run(sys.executable, ROOT / "embed_resources.py", ROOT / "inputs" / INPUTS[0], assets)
        for name in INPUTS[2:]:
            shutil.copyfile(ROOT / "inputs" / name, assets / name)
        for file in (ROOT / "licenses").glob("*.txt"):
            shutil.copyfile(file, assets / "oss-licenses" / file.name)
        dexlib, apksig = work / "speech-dexlib.jar", work / "apksig.jar"
        run(sys.executable, ROOT / "prepare_dexlib.py", required(Path(jadx)), dexlib)
        with zipfile.ZipFile(signer) as sdk_jar, zipfile.ZipFile(apksig, "w") as subset:
            for name in sdk_jar.namelist():
                if name.startswith("com/android/apksig/") and name.endswith(".class"):
                    subset.writestr(name, sdk_jar.read(name))

        # Stubs are compile-time only. Only our runtime classes enter the helper DEX.
        coach = ROOT / "coach-overlay"
        coach_classes = work / "coach-classes"
        compile_flags = ("-source", "8", "-target", "8", "-proc:none", "-encoding", "UTF-8")
        run(jdk("javac"), *compile_flags, "-classpath", android, "-d", coach_classes,
            *sorted((coach / "src").rglob("*.java")), *sorted((coach / "stubs").rglob("*.java")))
        coach_jar = work / "coach-runtime.jar"
        run(jdk("jar"), "cf", coach_jar, "-C", coach_classes, "local")
        run(jdk("java"), "-cp", d8, "com.android.tools.r8.D8", "--min-api", "28", "--lib", android,
            "--classpath", coach_classes, "--output", work / "coach-dex", coach_jar)
        bundle = INPUTS[1]
        run(sys.executable, ROOT / "tools/refresh_coach_runtime.py", ROOT / "inputs" / bundle,
            work / "coach-dex/classes.dex", assets / bundle)

        run(aapt, "compile", "--dir", ROOT / "res", "-o", work / "res.zip")
        package = "io.github.solomonnumb1.chesspatcher"
        run(aapt, "link", "-I", android, "-A", assets, "--manifest", ROOT / "AndroidManifest.xml",
            "--rename-manifest-package", package, "--rename-resources-package", package,
            "--custom-package", "local.botpatcher.preview", "--java", work / "gen",
            "-o", work / "raw.apk", work / "res.zip")

        sources = sorted((ROOT / "src").rglob("*.java")) + sorted((work / "gen").rglob("*.java"))
        # javac argument file keeps Windows builds below the command-line length limit.
        source_list = work / "javac-sources.txt"
        source_list.write_text("\n".join('"' + path.as_posix() + '"' for path in sources), encoding="utf-8")
        run(jdk("javac"), *compile_flags, "-classpath", os.pathsep.join(map(str, (android, apksig, dexlib))),
            "-d", work / "classes", "@" + str(source_list))
        app_jar = work / "app-classes.jar"
        run(jdk("jar"), "cf", app_jar, "-C", work / "classes", ".")
        run(jdk("java"), "-cp", d8, "com.android.tools.r8.D8", "--min-api", "28", "--lib", android,
            "--output", work / "dex", app_jar, apksig, dexlib)
        with zipfile.ZipFile(work / "raw.apk", "a", zipfile.ZIP_DEFLATED) as apk:
            for dex in sorted((work / "dex").glob("classes*.dex")):
                apk.write(dex, dex.name)
        aligned = work / "aligned.apk"
        run(align, "-f", "-P", "16", "4", work / "raw.apk", aligned)
        if not keystore:
            keystore, password = work / "test.p12", work / "test-pass"
            password.write_text(secrets.token_hex(18) + "\n", encoding="ascii")
            run(jdk("keytool"), "-genkeypair", "-storetype", "PKCS12", "-keystore", keystore,
                "-storepass:file", password, "-alias", "selector", "-keyalg", "RSA", "-keysize", "2048",
                "-validity", "365", "-dname", "CN=Bot Patcher Test", "-noprompt")
        apk = work / "ChessCom-Bot-Patcher.apk"
        run(jdk("java"), "-jar", signer, "sign", "--v4-signing-enabled", "false", "--ks", keystore,
            "--ks-pass", "file:" + str(password), "--out", apk, aligned)
        run(jdk("java"), "-jar", signer, "verify", "--verbose", apk)
        run(align, "-c", "-P", "16", "4", apk)
        with zipfile.ZipFile(apk) as archive:
            names = set(archive.namelist())
            expected = {"assets/" + n for n in (*INPUTS[1:], "patch-payload.zip", "profile-280179.zip")}
            portraits = {"assets/avatars/" + p.name for p in (assets / "avatars").glob("*.png")}
            if not expected <= names or {n for n in names if n.startswith("assets/avatars/") and n.endswith(".png")} != portraits:
                raise RuntimeError("APK is missing build inputs")
        info = run(aapt, "dump", "badging", apk, capture=True)
        for line in info.splitlines():
            if line.startswith(("package:", "locales:")):
                print(line)
        if f"package: name='{package}'" not in info:
            raise RuntimeError("Unexpected Android package")
        shutil.copyfile(apk, out / apk.name)
        print(out / apk.name)


if __name__ == "__main__":
    main()
