# Local custom coaches for Play Coach

## Verified source and current scope

The Android roster checked on 2026-12-12 has 20 selectable coaches and 17 distinct text IDs. Decoded source files and their SHA-256 digests are indexed by `catalog.json` in the user's `Downloads\ChessCom-Play-Coach-Source`. The catalog contains 17 English and six Russian bundles; nine coaches can use a Russian bundle, including four sharing Generic_coach and Mittens, which the app currently selects in English despite a published Russian text bundle.

A coach text asset holds `speech_map`, `rating_ranges`, and `coach_bot_asset.triggers_metadata`. The last item is engine metadata, not a list of editable chat entries. Group chat variants by the event portion of `botchat-<event>-<variant>`, keeping the exact full IDs. Separately expose contextual comments and chess hints as an advanced category. A local in-memory round-trip verified one changed greeting with all other 37,434 entries and metadata preserved. No APK or on-device integration has been verified.

## Local profile design

Use a separate versioned `.chesscoach` archive. Store a local UUID, display name, avatar, base text ID/locale, source version/hash and a sparse map of overrides for each language. Select it from the patcher, not from Chess.com's synchronized coach roster. For an empty language or missing override, use the base text unchanged. Name/avatar are presentation-only. A missing or invalid package must leave the official coach usable.

The Play Coach path is `CoachGameSetupViewModel.fetchSpeechAssets` -> `SpeechAssetsRepositoryImpl` -> `StatelessBinaryEngine.loadCoachSpeechAssets`. Resolve the selected local profile for the matching base and merge its validated text before the engine receives the asset. Do not edit the remote catalog, synchronized coach ID, account settings, stock bot speech patches or Move Review UI labels. Verify Play Coach first; Game Review and exercises have separate call sites and need separate integration tests. Keep original audio only when it matches the shown text; do not assume replacement Russian text has Russian audio.

## Import and UX

Safe defaults: make a copy from an existing coach, name it, select a language and start at the greeting preview. Advanced controls let users choose a trigger, edit individual variants, keep an original-text preview and restore one override. Use file-picker import/export, show the base and accepted/rejected key counts, never overwrite a local profile on collision, reject unsupported schema, absent base, unknown keys, empty values, malformed markup and changes to placeholders (including %color% and %opposingColor%). Bound ZIP contents and image sizes; do not allow paths outside the archive. Keep official game logic and rating ranges unchanged.

On-device acceptance: profile survives restart, greeting changes in a new local game, ordinary move feedback still works, Russian and English switch independently, disabling profile restores the official coach, export/import round-trips the same keys, and no server selection changes.

## Android separate card preview (version 280171)

Patcher 0.4.4 loads an optional `coach-card-preview.zip`. Its manifest pins every touched DEX to the input digest. Do not apply it to a newer game build without re-verifying the selectors, local selection, and speech repository. On Android the new profile is a separate card in both coach pickers; account sync keeps the official coach ID. This is a fixed single-profile proof, not a finished trainer editor or archive importer. Generate private resources with `tools/prepare_coach_preview.py`; keep the generated binary archive out of source control. For a shell build, point `LOCAL_COACH_PREVIEW` at the validated bundle.
