# Chess.com Bot Patcher

Unofficial Android utility for local Chess.com bot dialogue, custom bots and coaches, opening books, and Russian coach text. Custom profiles can be moved between installs as `.chessbot` and `.chesscoach` archives. This project is not affiliated with Chess.com.

| XAPK | What was verified for this release |
| --- | --- |
| 4.10.36 (280171), ARM64 / XXHDPI | In-place install on a phone, saved position, coach gallery text, animation and voice toggle |
| 4.10.37 (280179), ARM64 / XXHDPI | Test install and launch on Android 15 emulator; a new coach game was not verified in guest mode |

## Use

1. Install the patcher APK from Releases. Keep your original, supported Chess.com XAPK handy; it is not included in this repository.
2. Select the bot or coach options. In **Apply patch**, pick the original XAPK and choose **Install** or **Save patched XAPK**.
3. Review any compatibility warning before continuing. If signatures differ and you need to keep existing app data, do not uninstall the existing app to force an update.

## Build from a clean clone

Install JDK 21, Python 3.11+, Android SDK Platform 36 and Build Tools 36.0.0. Extract the pinned [JADX 1.5.3 release](https://github.com/skylot/jadx/releases/tag/v1.5.3) so you can point at `lib/jadx-1.5.3-all.jar`. Set `ANDROID_SDK_ROOT` (or `ANDROID_HOME`); set `JAVA_HOME` if JDK 21 is not on your PATH.

Linux/macOS:

```bash
JADX_JAR=/path/to/jadx/lib/jadx-1.5.3-all.jar SELECTOR_TEST_ONLY=1 bash build_full.sh
bash tools/test_core.sh
```

Windows (PowerShell):

```powershell
$env:JADX_JAR = 'C:\path\to\jadx\lib\jadx-1.5.3-all.jar'
$env:SELECTOR_TEST_ONLY = '1'
python build_full.py
```

The build produces `out-full/ChessCom-Bot-Patcher.apk`. All four required ZIP inputs are in `inputs/` and verified against `build-inputs.json`. The build compiles both the app and the custom coach runtime from source. It does not need `work/`, a developer's local files, a device, or a Chess.com XAPK. The game XAPK is supplied at runtime only. If you intentionally change the input packs, run `python update_build_inputs.py` and review the new checksums.

Test builds are signed with a disposable key. To update an existing release installation, build with the same release key: set `SELECTOR_KEYSTORE` and `SELECTOR_STOREPASS_FILE` instead. Keep both files out of the repository. GitHub Actions uses test signing for branch builds, and release signing for a version tag matching `AndroidManifest.xml` when its release secrets are configured.
