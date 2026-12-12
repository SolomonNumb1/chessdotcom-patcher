# Chess.com Bot Patcher

An Android patcher that adds Russian bot dialogue, restores local opponents, and adds offline tools for playing against them

| Profile | Chess.com version | Split configuration |
| --- | --- | --- |
| Stable | 4.10.36 (280171) | ARM64 / XXHDPI |
| Beta | 4.10.37 beta (280179) | ARM64 / XXHDPI |

The full APK bundles English and Russian dialogue along with the original portraits for 30 restored opponents, plus Russian translations for 73 active ones. Everything required for the restored bots is built into the app. Tapping **GitHub** downloads updated catalog lists, while Chess.com continues to handle standard dialogue and assets for active bots

## Beta profile

The beta profile unlocks local opponents with dialogue, offline play, and in-app history for newly finished games. Tapping a history entry opens the moves on the archive board. On Android 10 and later, completed games also export to **Downloads / Chess.com Local Games** (existing PGN files need separate handling)

**Self Analysis** opens the built-in offline engine with an anonymized copy of the game. Server-side **Game Review** and **Opening Explorer** do not work for local matches, and unfinished games cannot be resumed. The beta profile has been verified at the APK rebuild level, though on-device gameplay still needs testing

## Installation

1. Install the release APK as a standalone patcher app while keeping Chesscom installed
2. Pick the translations or local opponents you want, then tap **Patch Chess.com**. **Local opponents** enables the original English lines; selecting a restored opponent under **Russian dialogue** turns that bot on locally as well. Russian lines play whenever Chess.com's language is set to Russian, and clearing a translation leaves the bot active in English
3. Follow the Android confirmation prompts. If Android asks to uninstall Chess com and you want to keep your local data, cancel the prompt. An in-place update signed with the same on-device key preserves local history

The release APK contains all necessary resources. This project is not affiliated with Chesscom

## Builds and releases

The **Build full Android APK** workflow runs on pushes, pull requests, and manual dispatch. You can grab `chesscom-bot-patcher-full` from the run's **Artifacts** section to get the APK and its SHA-256 checksum. Branch builds are signed with a disposable test key and are meant for clean installs - use consistently signed APKs from **Releases** if you want to update in place

`build_full.sh` reads from a single archive, `inputs/resource-pack.zip`, which holds the portraits, `patch-payload.zip` (dialogue and the stable profile), and `profile-280179.zip` (the beta profile)

To update resources, replace `inputs/resource-pack.zip` and run `python update_build_inputs.py` (`python3 update_build_inputs.py` on Linux). Commit the ZIP together with the updated `build-inputs.json`. If the bot roster changes, update `local.json` and `translations.json` in the repository root. The build embeds these catalogs and verifies that the ZIP includes matching portraits for each entry. Bump the patcher version separately in `AndroidManifest.xml`

### Local build

On Linux, you need JDK 21, Python 3.11 or later, Android SDK Platform 35, Build Tools 35.0.0, and `zip`. Set `ANDROID_SDK_ROOT` or `ANDROID_HOME` and point to `lib/jadx-1.5.3-all.jar` from the [JADX 1.5.3 release](https://github.com/skylot/jadx/releases/tag/v1.5.3).

```bash
JADX_JAR=/path/to/jadx-1.5.3-all.jar SELECTOR_TEST_ONLY=1 bash build_full.sh