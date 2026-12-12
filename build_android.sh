#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "$sdk" && ( -z "${ANDROID_BUILD_TOOLS:-}" || -z "${ANDROID_JAR:-}" ) ]]; then
    echo "Set ANDROID_SDK_ROOT or both ANDROID_BUILD_TOOLS and ANDROID_JAR." >&2
    exit 2
fi
tools="${ANDROID_BUILD_TOOLS:-$sdk/build-tools/35.0.0}"
android="${ANDROID_JAR:-$sdk/platforms/android-35/android.jar}"
[[ -r "$android" && -r "$tools/lib/apksigner.jar" && -x "$tools/aapt2" ]]
out="${1:-$root/out}"
mkdir -p "$out"
out="$(cd "$out" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/gen" "$work/classes" "$work/dex" "$work/assets"
cp "$root/"{local.json,translations.json} "$root/assets/local-id-map.json" "$work/assets/"
if [[ -n "${RESOURCE_PACK:-}" ]]; then
    python3 "$root/embed_resources.py" "$RESOURCE_PACK" "$work/assets"
elif [[ "${SELECTOR_TEST_ONLY:-}" != "1" ]]; then
    echo "Set RESOURCE_PACK to build a working release APK." >&2
    exit 2
fi
if [[ -n "${BETA_PROFILE:-}" ]]; then
    : "${BETA_PROFILE_SHA256:?Set the reviewed digest of the local beta profile.}"
    [[ -n "${RESOURCE_PACK:-}" && "$BETA_PROFILE_SHA256" =~ ^[a-f0-9]{64}$ ]]
    printf '%s  %s\n' "$BETA_PROFILE_SHA256" "$BETA_PROFILE" | sha256sum --check --status
    cp "$BETA_PROFILE" "$work/assets/profile-280179.zip"
fi
: "${JADX_JAR:?Set JADX_JAR to lib/jadx-1.5.3-all.jar from the pinned release.}"
python3 "$root/prepare_dexlib.py" "$JADX_JAR" "$work/speech-dexlib.jar"
mkdir -p "$work/assets/oss-licenses"
cp "$root/licenses/"*.txt "$work/assets/oss-licenses/"
python3 - "$tools/lib/apksigner.jar" "$work/apksig.jar" <<'PY'
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as sdk, zipfile.ZipFile(sys.argv[2], "w") as required:
    for name in sdk.namelist():
        if name.startswith("com/android/apksig/") and name.endswith(".class"):
            required.writestr(name, sdk.read(name))
PY

"$tools/aapt2" compile --dir "$root/res" -o "$work/res.zip"
"$tools/aapt2" link -I "$android" -A "$work/assets" --manifest "$root/AndroidManifest.xml" \
    --java "$work/gen" -o "$work/res.apk" "$work/res.zip"
mapfile -d '' -t java_sources < <(find "$root/src" "$work/gen" -name '*.java' -print0)
if [[ -n "${ECJ_JAR:-}" ]]; then
    java -jar "$ECJ_JAR" -1.8 -proc:none -encoding UTF-8 \
        -classpath "$android:$work/apksig.jar:$work/speech-dexlib.jar" -d "$work/classes" "${java_sources[@]}"
else
    if command -v javac >/dev/null 2>&1; then
        compiler=(javac)
    else
        compiler=(java -m jdk.compiler/com.sun.tools.javac.Main)
    fi
    "${compiler[@]}" -source 8 -target 8 -proc:none -encoding UTF-8 \
        -classpath "$android:$work/apksig.jar:$work/speech-dexlib.jar" -d "$work/classes" "${java_sources[@]}"
fi
mapfile -d '' -t compiled < <(find "$work/classes" -name '*.class' -print0)
"$tools/d8" --min-api 28 --lib "$android" --output "$work/dex" "${compiled[@]}" "$work/apksig.jar" "$work/speech-dexlib.jar"
cp "$work/res.apk" "$work/raw.apk"
(cd "$work/dex" && zip -q "$work/raw.apk" classes*.dex)
"$tools/zipalign" -f -P 16 4 "$work/raw.apk" "$work/aligned.apk"
if [[ -z "${SELECTOR_KEYSTORE:-}" ]]; then
    : "${SELECTOR_TEST_ONLY:?Set SELECTOR_TEST_ONLY=1 for a disposable signature, or supply your signing key.}"
    SELECTOR_KEYSTORE="$work/test.p12"
    SELECTOR_STOREPASS_FILE="$work/pass"
    python3 -c 'import secrets; print(secrets.token_hex(18))' > "$SELECTOR_STOREPASS_FILE"
    keytool -genkeypair -storetype PKCS12 -keystore "$SELECTOR_KEYSTORE" \
        -storepass:file "$SELECTOR_STOREPASS_FILE" -alias selector -keyalg RSA \
        -keysize 2048 -validity 365 -dname 'CN=Bot Patcher Test' -noprompt >/dev/null
fi
: "${SELECTOR_STOREPASS_FILE:?Specify a local password file.}"
apk="$out/ChessCom-Bot-Patcher.apk"
"$tools/apksigner" sign --v4-signing-enabled false --ks "$SELECTOR_KEYSTORE" \
    --ks-pass "file:$SELECTOR_STOREPASS_FILE" --out "$apk" "$work/aligned.apk"
"$tools/apksigner" verify --verbose "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"
python3 - "$apk" "$work/assets" "${RESOURCE_PACK:-}" <<'PY'
from pathlib import Path
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as apk:
    names = apk.namelist()
    staged = Path(sys.argv[2])
    assert ("assets/profile-280179.zip" in names) == (staged / "profile-280179.zip").is_file()
    assert ("assets/patch-payload.zip" in names) == bool(sys.argv[3])
    expected_portraits = {"assets/avatars/" + p.name for p in (staged / "avatars").glob("*.png")}
    assert {n for n in names if n.startswith("assets/avatars/") and n.endswith(".png")} == expected_portraits
PY
"$tools/aapt2" dump badging "$apk" | grep -E '^package:|^locales:'
