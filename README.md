# Chess.com Bot Patcher

Unofficial Android utility for local Chess.com bot dialogue, custom bots and coaches, opening books, and Russian coach text. Custom profiles can be moved between installs as `.chessbot` and `.chesscoach` archives. This project is not affiliated with Chess.com.

| XAPK | Previously verified gameplay or device behavior |
| --- | --- |
| 4.10.36 (280171), ARM64 / XXHDPI | Phone: in-place install, saved position, coach gallery text, animation and voice toggle on the previous build. A fresh coach game on the current candidate is not yet verified. |
| 4.10.37 (280179), ARM64 / XXHDPI | On Android 15 emulator: patched XAPK export, install, and a guest game against a newly created custom opponent; the bot replied to the first move. A new coach game was not verified in guest mode. |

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

The build produces `out-full/ChessCom-Bot-Patcher.apk`. All four required ZIP inputs are in `inputs/` and verified against `build-inputs.json`. The build compiles the app and the custom coach runtime from source. The checked-in resource archives contain assets and legacy prebuilt DEX used for migration and comparison. The build stages new profiles; it does not copy any complete modified game DEX into the finished patcher. The checked-in archives are still required. Their checksums identify the inputs, not how the legacy files were produced.

One component can also be rebuilt independently: `fan-catalog/` contains the local FanCatalog code template, profiles, and English/Russian dialogue. Run `python tools/build_fan_catalog.py --out work/FanCatalog.dex` with the same JDK and `JADX_JAR` to build this class without the resource pack. Add `--check` to compare it against both legacy profile inputs. In a full build, the compiler-generated FanCatalog replaces that class in both profile bundles. The build compares every other class before and after the replacement and embeds only the verified results. The same build compiles the local opponent Registry and includes it in 280179; this is what lets that profile read custom bot files. The build also assembles the four local-only DEX slots (12вЂ“15) from readable Smali, independently of the bundled bytecode. The full APK build checks class equivalence against the pinned archive before installing those generated slots into the output bundle. The compact 280179 bundle is manifest-only: at patch time, the patcher rebuilds `classes3.dex`, `classes4.dex`, and `classes9.dex` from the verified original XAPK and local helpers and checks the exact output hashes. For 280171, all five mixed bot DEX and four coach DEX slots are likewise rebuilt by the patcher from the original and the local helpers rather than bundled. An optional PC check with `BETA_STOCK_XAPK` pointing to the verified original 280179 XAPK independently reconstructs its `classes9.dex` and verifies the exact match, without embedding that mixed file. The checked input archives are still required. See [the DEX inventory](docs/DEX-INVENTORY.md).

Building the patcher does not need `work/`, a developer's local files, a device, or a Chess.com XAPK. The game XAPK is supplied at runtime only. If you intentionally change the input packs, run `python update_build_inputs.py` and review the new checksums.

Test builds are signed with a disposable key. To update an existing release installation, build with the same release key: set `SELECTOR_KEYSTORE` and `SELECTOR_STOREPASS_FILE` instead. Keep both files out of the repository. GitHub Actions uses test signing for branch builds, and release signing for a version tag matching `AndroidManifest.xml` when its release secrets are configured.

Before a tagged build can be published, Actions verifies the finished APK's signer against the public v1.0.0 certificate, checks the package and tag, and requires a versionCode higher than every previous version tag. The original game XAPK is not used by public CI.

To verify an existing build against a privately supplied original 280179 XAPK, run `python tests/beta_acceptance.py out-full/ChessCom-Bot-Patcher.apk /path/to/original.xapk`. This validates the exported runtime, signature gates and coach assets without uploading or installing the original. It does not substitute for playing a new game with a coach on a phone.
