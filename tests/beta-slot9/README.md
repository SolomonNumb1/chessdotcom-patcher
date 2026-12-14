# Rebuilding the staged 280179 classes9.dex on a host

From the repository root with Python 3.11+, JDK 21 (JAVA_HOME), Android SDK 36
(ANDROID_SDK_ROOT, build-tools 36.0.0), and JADX_JAR set to the pinned 1.5.3 all jar:

    python tests/beta-slot9/rebuild.py path/to/com.chess_280179.xapk

An extracted unmodified base APK works too. Optional --out FILE writes a verified
DEX to a new file only. Keep this output private: it contains stock code. The
default test writes intermediates under a temporary directory, reads no profile
DEX or resource pack and requires no network, signing key or device.

The expected digest is the **staged** classes9.dex after the normal build's
FanCatalog/Registry changes (also recorded in assets/registry-280179.sha256),
not the older mixed slot in the pack. A mismatch fails; do not refresh the pin
without independent comparison to the approved staged profile.

## Edit format and scope

Each @ header gives a class descriptor and SHA-256 of its baseline (strip line
edges, omit empty lines, join with LF, no trailing LF, UTF-8). Each > operation
uses a zero-based baseline line index and a delete count. Following + lines are
literal smali to insert. Original labels are reused; new labels use a new_
prefix. The input APK hash, individual source hashes and final DEX hash all
have to match. Offsets are **only** for that pinned version and disassembler.

- 5 standalone analysis classes come from classes3; 22 settings, bot,
  archive, game, group and finished-game classes come from classes4. Edits
  connect local history, game recording, selection, menu, speech and catalog
  handlers. The original methods are not stored here.
- Of 24 local classes, 19 come from local-helpers/classes12..15 (excluding
  Registry); five of those need small 280179 adaptations: AngryDuo, History,
  HistoryRows, LocalArchive and Recorder. The remaining five are rendered
  Mittens helpers (3), FanCatalog and the Java overlay Registry (1 each).

## Android reconstruction

BetaSlot9Recipe uses dexlib2 only. The Android implementation applies
BetaSlot9Edits to 35 stock methods, preserving untouched instructions and
relocating branches, debug lines and exception handlers. It includes the
24 separately built helpers, then normalizes annotation order with one extra
DEX read/write before checking the expected size and SHA-256. The slot cannot
be installed alone: classes3 and classes4 must omit the relocated definitions.

Verify the generated edits from the extracted unmodified stock base:

    python tests/beta-slot9/generate.py path/to/base.apk

Use --write only to regenerate BetaSlot9Edits.java. The generator compares
temporary instruction inventories, not raw binaries. It runs the whole host
digest gate before writing. It targets this exact baseline, not arbitrary
DEX revisions. The default helper set is pinned for reproducible testing;
the Android recipe instead checks the supplied profile digest.

Test the actual Android recipe on a JVM (PowerShell example with JDK on PATH):

    javac -proc:none -cp "$env:JADX_JAR" -d work/check9 src/local/botpatcher/PinnedDexRecipe.java src/local/botpatcher/BetaSlot9*.java tests/beta-slot9/RuntimeSlot9Test.java
    java -Xmx96m -cp "$env:JADX_JAR;work/check9" local.botpatcher.RuntimeSlot9Test path/to/base.apk path/to/beta9-helpers.dex

This also verifies rejection of a mixed vendor/helper input, wrong digest,
wrong size, and oversized manifest bounds. Byte equality is not a gameplay test.
