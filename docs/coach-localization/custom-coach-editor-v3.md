# Play Coach: local profiles v3

The patcher writes a bounded UTF-8 envelope to assets/local-coach/v1/profiles.json. Schema 3 preserves the old local UUID and name; optional keys are greeting, lang (auto or a supported BCP 47 tag), lines (language -> exact speech ID -> text), voice (language -> exact speech ID -> local content-hash filename), and avatar (boolean). A custom avatar is assets/local-coach/v1/custom/<uuid>/avatar.png; without a packaged avatar, the existing default stays in use. Existing v1 and v2 patched installations remain readable.

The packaged en.bzp and ru.bzp under custom-base are complete, verified local copies of the native Levy text asset. The selected language defaults to Android's game-context locale in auto mode. The English base is used for non-Russian languages; a matching language root and an exact locale override identical IDs in that order. Changing language never changes or uploads the stock character roster or user's account settings.

Text edits use the original engine IDs and preserve metadata and the complete 37,435-entry inventory. The runtime rejects unknown IDs, invalid/empty text, and changed parameter or markup tokens. The inherited greeting applies to valid start variants, and an individual override wins.

The native voice dispatch provides rendered text, not the original speech ID. Local clip playback is therefore registered only for unique plain rendered text, or for repeated rendered text for which every matching final ID owns the exact same file. Placeholders and markup are not matched for voice. User-imported clips remain local under voice/<sha256>.<ext>. This intentionally prefers silence over playing the wrong private clip.

tools/prepare_custom_coach_editor.py builds and verifies the native defaults and the private patcher-side editor index (coach-speech-index.zip: one index.json with each final ID mapped to [English, Russian]). The raw index is 8,275,019 bytes for the reviewed source. The coach text regression verifies both actual bases, fallback, exact merge precedence, duplicate audio routing, and preserved engine metadata. This test does not replace Android gameplay validation.
