# Modular patcher engine

Working branch: `feat/modular-core`.

> **Status in 1.0.0:** This document is a migration plan, not a description of the shipped patching flow. The Android app still uses `OnDeviceBuilder` and build-specific profiles. `ModuleManifest`, `OperationEngine`, `DexEdit`, and `SlotTable` are not called by that flow. The module catalog and auto-update below are design proposals, not release features.

## What the current code uses

The post-1.0.0 worktree routes generated bot assets and masks, adaptive dialogue output, and coach patches and profiles through the local `OperationEngine` from `OnDeviceBuilder`. Each transform first stages its changes; only a validated operation set is published to the next step. A structural mismatch may omit that feature without leaking partial changes. A failed integrity check, malformed package, or I/O error is not treated as an optional mismatch. `BotPatchProfile` distinguishes the original pinned build, the verified forward profile, and the structurally checked speech-only fallback. These are execution paths, not a promise of full support on newly released game builds.

Product code still selects built-in profiles. External manifests, downloaded modules, and automatic module updates are not active. The original game's signature and existing profile checks still apply before any patching.

## Goal

The patcher core knows nothing about bots, the Russian language or beta. Every
game modification is a module. The patcher must keep working after a Chess.com
update without rebuilding the patcher APK each time.

Two mechanisms achieve this:

1. **Structural locators instead of version hashes.** Code is found by shape
   (package, superclass, method signature, calls, string constants) rather than
   by "version 280171". A version hash remains only as an optional pin for
   known builds.
2. **Module auto-update.** If the game structure changes, the module is updated
   from the GitHub catalog; the patcher downloads a new module version, not a
   new version of itself.

Heavy modules that change game logic (local history, offline analysis) cannot
physically be made fully structural. They use a hybrid: ready-made DEX blobs
per version plus module auto-update.

## Layers

```
core/                      # knows nothing about features
  TargetProfile            # package, splits, vendor certificate, limits
  StockManager             # stock lookup, signature check, backup, receipt
  ModuleLoader             # reads module.zip, checks manifest and hashes
  OperationEngine          # applies operations to a set of splits
  Repacker / Signer        # repack, v2/v3 signing, verify, alignment
  InstallFlow              # PackageInstaller session, remove/restore
  ModuleRegistry           # module selection, requires/conflicts, order
modules/                   # data, not code
  ru-dialogue/
  retired-bots/
  beta-local-play/
ui/                        # one module list plus per-module options
```

The core contains no Chess.com class names, bot UUIDs, asset paths or version
lists. All of that lives in `module.json` and the module payload.

## Module format

`module.zip`:

```
module.zip
├─ module.json
├─ payload/…          # files to inject, each with sha256
└─ hooks/…            # declarative DEX patches
```

### module.json

```json
{
  "schema": 1,
  "id": "ru-dialogue",
  "version": "1.0.0",
  "engine": ">=1",
  "name": { "en": "Russian dialogue", "ru": "Русский перевод" },
  "description": { "en": "…", "ru": "…" },
  "target": {
    "package": "com.chess",
    "minVersion": 280140,
    "splits": ["arm64_v8a", "xxhdpi"],
    "vendorCert": "aa8c9ff93efbdc4226a113e49fc9645b2c02092a314305da2d76be6cdf8abfc3"
  },
  "requires": [],
  "conflicts": [],
  "options": [
    { "key": "bots", "type": "multi", "source": "catalog:translations" }
  ],
  "operations": [],
  "files": {
    "payload/overlay.dex": "sha256:…",
    "hooks/speech.json": "sha256:…"
  }
}
```

Rules:

- `id` — `[a-z0-9][a-z0-9-]{0,63}`.
- `engine` — minimum engine version; if a module needs a newer one, the patcher
  offers an update instead of installing it.
- `target.minVersion` — the only version threshold. There is no upper bound.
- `target.splits` — names of the splits the module needs (the set is resolved
  dynamically from `PackageInfo`).
- `files` — a flat path → hash map; anything not listed is forbidden.
- Unknown fields in a manifest schema must not be ignored: the engine fails.

### Operations

All operations apply to a split "slot" (`base` or a config split name) and work
on ZIP entries.

| op | purpose |
| --- | --- |
| `asset.add` | add an entry if it is absent |
| `asset.replace` | replace an existing entry |
| `asset.remove` | remove an entry |
| `dex.replaceSlot` | replace a whole DEX slot (ready-made blob) |
| `dex.hook` | declarative DEX patch |
| `manifest.version` | override versionCode/versionName in the AXML |
| `arsc.setString` | (later) edit strings in `resources.arsc` |

Every operation may carry `onlyIf` (a structural condition) and `onMissing`
(`fail` by default, `skip` for optional entries).

`OperationEngine` applies the list to a copy of the entry set. If any operation
fails, the result is discarded entirely: a partially patched set can never be
installed.

### dex.hook

The smallest set that is still enough for current features: find a method,
verify its shape, inject calls, add a helper class.

```json
{
  "op": "dex.hook",
  "slot": "auto",
  "locate": {
    "class": { "package": "Lcom/chess/features/versusbots/game/", "hasMethod": "…" },
    "method": {
      "name": "invokeSuspend",
      "params": ["Ljava/lang/Object;", "Ljava/lang/Object;"],
      "returns": "Ljava/lang/Object;"
    }
  },
  "verify": {
    "requires": [{ "opcode": "INSTANCE_OF", "type": "L…/Bot$CoachBot;" }],
    "fingerprint": null
  },
  "inject": [
    {
      "before": { "opcode": "CHECK_CAST", "type": "Ljava/lang/String;" },
      "registers": { "self": "self", "arg": "last" },
      "code": [
        { "opcode": "invoke-static", "method": "Llocal/botru/Overlay;->choose(…)", "args": ["self", "arg"], "result": "arg" }
      ]
    }
  ],
  "addClass": { "dex": "payload/overlay.dex", "type": "Llocal/botru/Overlay;" }
}
```

Register identifiers: `self`, `last` (the final parameter), `n0`, `n1`, … The
concrete register layout and shape checks are the engine's job, not the
module's.

## Content packs and custom bots

A bot is fully data-driven in the current scheme, as the payload shows:

```
assets/retired-bots/v1/<slug>/
  en.pb    # protobuf bot profile
  en.bzp   # dialogue (English)
  ru.bzp   # dialogue (Russian)
assets/bots_avatars/local-retired-<slug>.png
```

`en.pb` (verified on samples) carries the UUID, a `local-retired-…-01` style
username, the `local-recreation` classification, display name, rating, style
(`balanced`), description and the avatar path. The overlay (`classes13.dex` in
the payload) assembles the bot from these files itself, so **adding a new bot
requires no game code changes** — only data.

### `.bzp` format (confirmed)

`.bzp` is ASCII base64 of XOR-encrypted JSON. The key is the 14 bytes
`cH3$sWh1$p3rER`, applied cyclically to the decoded bytes. The JSON contains:

- `speech_map` — `{"botchat-<side>_<event>[-variant]": "text"}`;
  `side` = `computer` (bot action) or `player` (player action);
- `bot_actions` — speech mode switches (`set_speech_mode`);
- `triggers_metadata` — trigger parameters (`plyLimit`, `tier`).

The game packs yield 265 shared triggers (139 `computer_*`, 126 `player_*`),
593 including position (FEN) triggers, and 1603 phrase variants including
`-unhinged-*`. This is **chat text only**: bots have no voices or TTS; coaches
provide voice-over. Real event examples: `castles`, `castles_opposite_side`,
`lost_castling_bad`, `moves_king`, `captures_queen`, `gives_check`,
`win_by_checkmate`, `promotes`, `en_passant_ok` / `en_passant_bad`, `draws`,
`opponent_resignation`, `timeout`, `first_move`, `idle_banter`.

### Event catalog

`assets/events.tsv` is a snapshot of the trigger dictionary built from the game
packs; `source` shows whether a key is confirmed by packs from the APK or came
from the active bot's translation. Columns:

| column | meaning |
| --- | --- |
| `event` | trigger id without `botchat-<side>_` |
| `side` | `computer` (bot action) or `player` (player action) |
| `kind` | `event` — named event; `position` — FEN trigger |
| `source` | `stock` — the key exists in APK packs; `overlay` — key from the active bot's translation, still the same official id |
| `ply_limit` / `tier` | most common `triggers_metadata` value across official bots |
| `variants` / `unhinged` | highest plain and `-unhinged-` variant number |

593 triggers in total: 265 named (139 `computer_*`, 126 `player_*`) and 328
positional. Generation:

```
python3 tools/generate_events.py <payload.zip> assets/events.tsv
```

The script is deterministic: it sorts rows, collapses variants of one event and
does not fail on a broken pack. `EventCatalog` reads the file on device, the
editor groups events by category, and `bot.add` takes `plyLimit`/`tier` from
there unless the user overrides them.

### Line conditions

Official events are the base. Filters evaluated by a small runtime hook sit on
top: they do not change game logic, they only decide which line is allowed to
fire.

```json
{
  "schema": 1,
  "rules": [
    {
      "id": "my-bot:computer:captures",
      "side": "computer",
      "event": "captures",
      "when": {
        "minPly": 12,
        "maxPly": 60,
        "minMaterial": 2,
        "phase": "middlegame",
        "once": true,
        "cooldown": 8
      },
      "lines": ["Took it? Nice.", "Another piece for the collection."]
    }
  ]
}
```

- `minPly` / `maxPly` — half-moves, inclusive;
- `minMaterial` / `maxMaterial` — bot material minus opponent material in pawns
  (may be negative);
- `phase` — `opening`, `middlegame`, `endgame`;
- `once` — at most once per game;
- `cooldown` — minimum half-moves between firings;
- a missing condition never blocks a line.

When no rule matches, the regular `.bzp` line plays. Selection is random:
first the rule, then the variant. Brand-new events (not in the catalog) are not
added here — they need a separate `dex.hook`.

For this the engine gains a high-level operation (or module subtype):

```json
{ "op": "bot.add", "slug": "my-bot", "profile": "payload/my-bot/profile.json",
  "avatar": "payload/my-bot/avatar.png", "lines": { "en": "payload/my-bot/en.txt", "ru": "payload/my-bot/ru.txt" } }
```

`profile.json` is human-readable: name, rating, style, description, languages
and lines. The engine then:

1. validates `slug`, UUID, PNG and uniqueness;
2. encodes `<locale>.pb` (`BotPersonality` tags 1–43) and `<locale>.bzp`;
3. stores the PNG as `assets/bots_avatars/local-custom-<slug>.png`;
4. returns a `path → bytes` map that the core applies as `asset.add`.

Resulting files:

```
assets/retired-bots/v1/<slug>/<locale>.pb
assets/retired-bots/v1/<slug>/<locale>.bzp
assets/bots_avatars/local-custom-<slug>.png
```

`sort_order` = highest existing + 1, `username` = `local-custom-<slug>-01`,
`classification` = `local-recreation`, `image_url` and
`avatar_without_background` point at the PNG. Rating maps to
`komodo_skill_level` via the official local-bot table; style is `personality`
(enum) plus `book`.

Registering the bot in the local bot list is the overlay's concern. Today
`local/retired/Registry` holds a static `IDS` array; one module update switches
it to reading the manifest `assets/patcher-selection/v1/custom.tsv`, after
which new bots can be added with no code changes at all. That update belongs to
the patcher, not the game, and happens once, not per bot.

A content pack declares `requires: ["retired-bots"]` and touches no code. Such
a pack can be shared as a zip: photo + lines + profile + rules.

Limits: a custom bot is local (no server statistics, no online play and no Game
Review), the avatar is a PNG within size limits, and lines are distributed
across dialogue events (greeting, reaction to a move, game result).

## Bot editor (UI)

### "My bots"

A list of cards: avatar, name, rating, languages, status (enabled / conflict /
missing lines). Actions: create, import pack, export, duplicate, delete.
Everything is stored locally and only reaches the patch at build time.

### Bot card — tabs

1. **Main.** Name, avatar (square crop, PNG), rating (slider or exact number),
   style (`Personality`: aggressive / balanced / …), description. Fields map
   to the `.pb` profile.
2. **Behaviour** (optional). Opening preferences, level, character. The
   advanced level is a behaviour module (DEX); presets are enough for a regular
   user.
3. **Languages.** The bot's language list; add/remove. Each language has its
   own set of lines. The game UI language selects which set plays; missing
   strings fall back to English.
4. **Lines.** Events grouped by category, with search. Each event has several
   variants (random pick) and a weight. Empty required events are highlighted.
5. **Review.** Profile preview, validation, a diff of what will land in the
   APK, and (when possible) a test game.

### Event model

The event list is not invented; it comes from the game's dialogue schema. Each
event has:

- `id` and category (greeting, move, castling, capture, check, mate, result…);
- a human-readable description and hint;
- optional placeholders (opponent name, move, piece);
- required/optional flag.

The user only sees readable names; the engine encodes the internal `.bzp`
format.

### Validation

- Unique UUID, PNG within limits, line length and encoding.
- Control characters and bidi overrides are forbidden (same as catalogs).
- Warnings do not block saving; errors block the build.
- Pack conflicts (two bots with the same UUID) are caught in `ModuleRegistry`.

## Trust and checks

- **Root trust anchor** — the vendor certificate (`target.vendorCert`) and the
  package name. Version and stock hashes are optional pins.
- The stock is accepted when the v2/v3 signature is valid and the certificate
  matches the vendor. Hashes of known builds serve the fast path and backups.
- Every module file is checked against `files.sha256`.
- After the build come hard gates: the DEX parses, the class inventory matches,
  the signature verifies, alignment holds, and the entry set matches the
  expected one (`ApkRepacker.compare`).
- Any mismatch = refusal; installation never starts.

## Version independence

- Locators are structural: package, superclass, signature, calls, strings.
- The method hash (`fingerprint`) is optional, for "known" builds.
- If a locator misses, the module is marked "update required", the engine tries
  to download a newer module version, and only then reports the error.
- There is no maximum version. When 4.10.40 ships, we try patching right away.

## Distribution

Module catalog root (GitHub raw):

```json
{
  "schema": 1,
  "engine": 1,
  "modules": [
    {
      "id": "ru-dialogue",
      "version": "1.2.0",
      "minEngine": 1,
      "url": "modules/ru-dialogue-1.2.0.zip",
      "sha256": "…",
      "signature": null
    }
  ]
}
```

- The patcher caches the index and modules and verifies `sha256`.
- Base modules are built into the APK and work offline.
- Optionally, modules are signed with a separate key (Ed25519), verified in the
  engine.
- Patcher self-update comes from GitHub Releases with the same on-device key.

## Limits (honest)

- Deep logic changes (game history, offline analysis) stay as ready-made DEX
  blobs per version and update as data.
- A new operation type requires an engine update (but not a rebuild per game
  version).
- A full obfuscation change can break the locators — that calls for a new
  module; the engine shows a clear error and installs nothing.

## Migration map

| Now | Becomes |
| --- | --- |
| `OnDeviceBuilder.SPLITS/STOCK/VERSION` | `TargetProfile` from the module + dynamic splits |
| `OnDeviceBuilder.assets()` | `OperationEngine` + module operations |
| `SpeechTransform` | the `dex.hook` engine + `payload/overlay.dex` |
| `ForwardProfile`, `BetaProfile` | module profiles with structural checks |
| `Compatibility` | engine status (the game version is no longer a ceiling) |
| `ApkRepacker`, `InstallFlow` | unchanged, stay in the core |

## Checks

The foundation (`Bzp`, `BotProfile`, `Dialogue`, `EventCatalog`, `RuleSet`,
`BotSpec`, `AddBot`, `OperationEngine`) is plain Java 8 without Android or
`org.json`. That is why it is verified on a regular JVM:

```
bash tools/test_core.sh
```

The tests pin the known `.bzp` vector, `.pb` tags, the 593 catalog events,
filter behaviour and the complete file set of a new bot. The catalog is
regenerated separately:

```
python3 tools/generate_events.py <payload.zip> assets/events.tsv
```

## Stages

- **0.** Branch, WIP commit, this specification.
- **1.** Core skeleton + module format + three built-in modules. Behaviour as
  today (parity), but without a hard-coded 280171 in the code.
- **2.** Structural `dex.hook`; remove version pins from the logic.
- **3.** Module auto-update from the GitHub catalog.
- **4.** Patcher self-update + a single module UI.
- **5.** Tests and documentation.


### Custom opening books

In the custom bot editor, open **Playing style and strength** and choose **Add a custom book**. Paste PGN, pick a UTF-8 PGN file, or import a Polyglot .bin. PGN conversion supports ordinary SAN, variations, FEN starting positions, a color filter, a depth limit in half-moves, and optional equal weights. Books are local to the patcher and reusable across bots. A selected custom asset is packaged under a content-derived name and does not replace any standard book. Book choices are saved immediately. For PGN books the source and build settings are retained for editing, and any selected custom book can be exported as a .bin file. Run the normal patch flow to apply the change.

### Portable bot files

Use **Save and export bot** in the editor and **Import bot** from the main screen. The
.chessbot archive contains one profile, its avatar and, when selected, the custom
opening book with its editable PGN source and settings. Built-in opening books are
referenced by name. An imported bot gets a new identity and stays disabled until selected.


### Coach review localization (prototype)

CoachReviewText formats structured review classifications in Russian and preserves played SAN, recommended SAN, source scores, and the original explanation. It is not wired to the Chess.com review screen. The Android base APK separates the local explanation-engine coach text assets from the CoachSpeech service and playback. Prove which structured result reaches the Android Game Review screen before integrating, and keep voice, server requests, and engine results unchanged.
