# DEX inputs and rebuild boundaries

The application and coach helper are compiled by `build_full.py`. The build also
assembles `local.mittens.FanCatalog` for both profiles and compiles
`local.retired.Registry` for 280179 from source, and assembles all 20 local
classes in 280171 slots 12 through 15 plus three additional Mittens helpers
in slots 10 and 11. **This is not a source rebuild
of all the code shipped in the patch profiles.** A successful build without a
user XAPK does not establish that the checkout contains only original code.

## FanCatalog

With JDK 21 and `JADX_JAR` set to the pinned JADX 1.5.3 all-in-one jar:

```sh
# Output must not exist. No inputs/ directory or game files needed.
python tools/build_fan_catalog.py --out work/FanCatalog.dex
# Strict migration check against the two original resource-pack classes.
python tools/build_fan_catalog.py --check
# Staging test also needs Android SDK 36 and build tools 36.0.0.
python tests/fan_catalog_staging.py
```

The smali template contains the local class logic. Each dialogue file is UTF-8
JSON. The profile files preserve protobuf field numbers and field order; tag 12
is the repeated bot list, and tag 32 contains the Mittens lines. Four bot bits
select the 16 subsets; the three language modes produce 48 group constants.
Eight dialogue packs cover English and Russian for ChessGPT, Deadlost, Grandpa
Gambit and FrankenIsla. The generator does not read code from the original DEX
to produce the standalone class.

The normal APK build assembles this class and inserts it into temporary copies
of the two corresponding DEX slots. It validates the original input hashes,
checks the complete class inventory and compares each class serialized in
isolation. For FanCatalog and the 280179 Registry the references are the
newly built classes. For all other classes the references are the original
input classes. It disassembles
the resulting FanCatalog and checks it against the generated source. It then
updates the nested manifests and verifies the profiles embedded in the signed
APK. Any mismatch fails the build. The checked-in ZIP inputs are not changed.

`--check` additionally requires equality to the legacy FanCatalog in each input.
This intentionally fails after editing the catalogue; use the normal build and
staging test to test a deliberate departure from the legacy content. The
staging test checks reproducibility in one toolchain, not reproducible APK
signatures or byte equality of the entire APK across operating systems.
The 280179 DEX table layout can change during serialization even when all
classes are equivalent. Do not equate static parity with gameplay testing.

## Registry for 280179

The original 280179 profile has a static roster. The full build checks that
`overlay-src/src/local/retired/Registry.java` matches `Registry.java.in` and
`assets/retired-slots.tsv`, compiles it with compile-time stubs, and passes
only the local Registry.class to D8. It checks the public method surface,
the custom slot loader and its header, and the 49 other unmodified classes
in the mixed 280179 slot. A separate `registry-280179.sha256` asset binds
the resulting DEX to the build. The 280171 registry is independently
reassembled from the legacy-equivalent smali, not the 280179 Java build.
`BOTSLOT1\t280171` is the format header written by CustomBots for both
profiles, not a check on the running game version.

`tests/fan_catalog_staging.py` compares repeated staged builds, changes one
dialogue in a temporary copy and exercises the compiled Registry on the JVM
with stand-in Android resources. That test covers loading and speech lookup,
not a real game's group rendering or gameplay.

## Local helper build for 280171

With JDK 21 and the same pinned JADX jar:

```sh
# No resource pack, SDK or game needed. Use a new directory.
python tools/build_local_helpers.py --out work/helpers-dex
# With the pinned build inputs: compare all classes and repeat assembly.
python tools/build_local_helpers.py --check
```

The files in `local-helpers/classes{12,13,14,15}/` are recovered smali,
**not the original Java**. They were disassembled once with the pinned
JADX jar's Baksmali (API 28, default debug information) from those four
DEX 039 entries of `patch-payload.zip` in the pinned resource pack.
They contain Overlay, AngryDuo and Registry, the local history/PGN helpers
(including compiler-generated lambda bridges), and Selection. No game
class definitions or compile-time stubs are assembled into these slots.
The 280171 Registry and the Java Registry used for 280179 have separate
implementations; changes to one do not update the other.

Three more local definitions were recovered with the same Baksmali settings
from 280171 slots 10 and 11. Only `local.mittens.Catalog`, `Language` and
`Speech` were selected; no vendor class definitions are included. Their
sources are in `local-helpers/mittens/`. The group and the English and
Russian dialogue constants are rendered from JSON, using the same ordered
protobuf-field and speech codecs as FanCatalog. These are legacy data,
not regenerated from new dialogue. The standalone command emits a separate
`Mittens.dex` in addition to slots 12–15. The full build does not package it
as an extra slot: it checks all three classes against the staged originals,
merges just Catalog and Language into slot 10 and Speech into slot 11, then
compares all 14 class definitions against the pre-merge stage, including the
already assembled FanCatalog. The ten non-local definitions in those slots are prebuilt only in the pinned
reference input; the Android patcher reconstructs them from the verified original.

The standalone assembler reads no reference code. The full APK build still
requires the resource pack for other code, data and the migration checks.
After staging FanCatalog, it verifies the nested manifest, assembles each
helper slot from source, verifies DEX version, namespace, class inventory
and exact per-class DexPool encoding against the frozen reference, then
replaces the four local-only and two mixed slots in a temporary archive and rechecks every digest.
A semantic change is a migration failure, not a reason to fall back to
precompiled code. This gate intentionally requires an explicit baseline
review before changing behavior. DEX table layout can differ; the adaptive
speech path accepts only the two pinned SHA-256 values for the original
and the verified rebuilt Overlay. No whole-APK reproducibility is implied.

## 280179 compact profile and source-backed build

BETADEX4 carries only the output manifest. On Android, the patcher uses the
verified original base APK to build slots 3, 4 and 9 and requires their pinned
sizes and SHA-256 digests. Slot 3 omits five relocated definitions; slot 4 omits
22 relocated definitions and reproduces the local AngryDuo call. The slot 4
recipe includes the annotation index order, not original code or DEX bytes.

Slot 9 combines 27 original game definitions with verified instruction edits
and 24 locally built helpers. The APK contains a local-only
`beta9-helpers.dex`, not the completed mixed slot. `BetaSlot9Recipe` uses the
already bundled Dexlib on Android; it does not add a smali compiler. The
previous BETADEX layouts remain readable. A failed recipe does not fall back
to a bundled mixed DEX.

For an independent PC check, set `BETA_STOCK_XAPK` to the verified original
280179 XAPK with the usual JDK/SDK environment before running `build_full.py`.
That route compares the output of the host source assembler byte for byte
with the staging manifest, but does not embed it. See [the slot 9
tests](../tests/beta-slot9/). Normal app builds still need the checked
resource-pack inputs; they do not need the game XAPK.

## 280171: rebuild from the verified original

The normal APK omits all five mixed bot DEX slots (2, 4, 5, 10 and 11).
Its manifest retains each required output digest. At patch time the original
base supplies the game definitions, and the recipes apply only guarded
local edits and combine them with our assembled helpers. The game APK is
verified before these recipes run. The same assets verify recipe sizes,
helper structure or digest, and the complete generated DEX hash.

The coach bundle emitted by the APK build is schema 3: it keeps the original
per-slot contracts but does not embed coach DEX slots 2, 4, 5 or 6. The existing
`CoachCardTransform` rebuilds all four from the verified original and planned
bot changes; the verified 280171 compact path checks every prior and resulting
slot before publishing the transform. A host test using the clean 280171 base
found the output byte-for-byte identical to the preceding bundled path across
32 entries, including the 17 Russian coach text packs. Legacy inputs remain
pinned and unchanged.

## Inventory of the pinned inputs

Counts below are DEX **class definitions**, not referenced classes, in the
input files pinned in `build-inputs.json` (resource pack `a30598cd91fa...`,
coach preview `b682ee0c74f6...`). The local count uses the `Llocal/` descriptor
prefix. Namespaces are an inventory aid, not proof of authorship, licensing,
or equivalence to a stock APK. A slot with no local definitions can still
contain modified game code. Non-local definitions include game or dependency
code; a separate comparison against the appropriate original build is needed
to identify the exact upstream changes.

| Archive inside resource-pack.zip | Slot | Total | Local | What remains prebuilt |
| --- | --- | ---: | ---: | --- |
| patch-payload.zip | classes2.dex | 10336 | 0 | Input only; rebuilt from the user APK |
| patch-payload.zip | classes4.dex | 9655 | 1 | Input only; rebuilt from the user APK and assembled translator |
| patch-payload.zip | classes5.dex | 16359 | 1 | Input only; rebuilt from the user APK and assembled local helpers |
| patch-payload.zip | classes10.dex | 6 | 3 | Input only; rebuilt from the user APK and assembled local helpers |
| patch-payload.zip | classes11.dex | 8 | 1 | Input only; rebuilt from the user APK and assembled local helpers |
| patch-payload.zip | classes12.dex | 1 | 1 | None; botru assembled from smali |
| patch-payload.zip | classes13.dex | 2 | 2 | None; retired assembled from smali |
| patch-payload.zip | classes14.dex | 16 | 16 | None; bothistory assembled from smali |
| patch-payload.zip | classes15.dex | 1 | 1 | None; botpatch assembled from smali |
| profile-280179.zip | classes3.dex | 12043 | 0 | Input only; rebuilt from user APK by BETADEX4 |
| profile-280179.zip | classes4.dex | 16209 | 0 | Input only; rebuilt from user APK by BETADEX4 |
| profile-280179.zip | classes9.dex | 51 | 24 | Input only; built from original game and 24 local helpers |

| Separate input | Slot | Total | Local | What remains prebuilt |
| --- | --- | ---: | ---: | --- |
| coach-card-preview.zip | classes2.dex | 10336 | 0 | Input only; rebuilt by the coach transform |
| coach-card-preview.zip | classes4.dex | 9655 | 1 | Input only; rebuilt by the coach transform |
| coach-card-preview.zip | classes5.dex | 16359 | 1 | Input only; rebuilt by the coach transform |
| coach-card-preview.zip | classes6.dex | 11917 | 0 | Input only; rebuilt by the coach transform |
| coach-card-preview.zip | classes16.dex | 13 | 13 | Input helper replaced by compiled coach code |

`coach-custom-bases.zip` and `coach-speech-index.zip` contain data, not DEX.
The original profiles still contain the old FanCatalog, mixed game
code, and other precompiled helpers. Do not delete the pack. To retire those
inputs, separate local helpers from game-dependent operations, obtain the
latter's base data from the user-selected original package, and verify
per-feature compatibility and regression tests on each supported build before
removing the legacy path.

The 280171 slot 5 reconstruction handles 16 changed stock definitions, seven
definitions relocated to slot 11, and the separately assembled local Chat
class. The source definitions come from the verified original APK, not from
the prebuilt mixed slot. No claim is made about supporting unverified game
versions.
