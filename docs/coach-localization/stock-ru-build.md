# Russian text for stock Play Coach profiles

The optional stock bundle is tied to the same audited Android game build 280171 as the custom-coach hook. This preserves all official profile IDs, triggers and rating rules, and only supplies text when the Chess.com app runs in Russian. It handles coach text requests in Russian or English (some official English-only trainers still request en-US in Russian mode). Explicit third languages, opponents (bots), Game Review and audio are outside the hook. If an asset is missing or fails a runtime shape check, the original repository handles the request.

Build private assets with:

```text
python tools/prepare_stock_coach_ru.py --source-dir <ChessCom-Play-Coach-Source> --translations <ChessCom-Play-Coach-RU-complete.zip> --engine-split <280171 arm64 engine split.apk> --verified-preview <280171 demo text.bzp> --out <new staging directory>
```

The Python builder requires pyelftools. It verifies the final ZIP hash, verifies the source catalog and all source hashes, preserves original official Russian decoded assets byte-for-byte, verifies that each translated pack has exactly the English baseline keys with unchanged placeholders and markup, and round-trips the native assets using the codec validated against the previously tested demo.

The output has 17 files in `stock-ru/`, a `stock-ru-manifest.json` with lengths and digests, and a 14-byte `coach-codec.bin` for local custom-text generation. Ship stock packs in the patched game's `assets/local-coach/v1/stock-ru/`; the runtime does not call external URLs. Nine stock cards use six existing official packs; the other eleven use the completed translations.