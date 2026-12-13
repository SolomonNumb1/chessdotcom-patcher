#!/usr/bin/env python3
"""Build assets/events.tsv from Chess.com dialogue packs (.bzp).

The catalog lists every dialogue trigger found in the app's own packs. It is
data, not code: the editor reads it, and the new-bot builder uses it to write
triggers_metadata with the same defaults the real bots ship with.

Usage:
    python3 tools/generate_events.py payload.zip assets/events.tsv

payload.zip is any zip containing .bzp packs (the patcher resource pack).
Columns (tab separated, header row):
    event      trigger id without the botchat-<side>_ prefix
    side       computer | player
    kind       event (named trigger) | position (FEN trigger)
    source     stock (seen in the app's own packs) | overlay (translation key
               for an active bot, same official id but not shipped in the APK)
    ply_limit  most common plyLimit for the trigger, empty when absent
    tier       most common tier for the trigger, empty when absent
    variants   highest plain variant number seen (-1 ... -N)
    unhinged   highest -unhinged-N variant seen
"""

import base64
import collections
import json
import re
import sys
import zipfile

KEY = b"cH3$sWh1$p3rER"
PREFIX = re.compile(r"^botchat-(computer|player)_")
VARIANT = re.compile(r"-(?:unhinged-)?\d+$")
PLAIN_VARIANT = re.compile(r"-(\d+)$")
UNHINGED_VARIANT = re.compile(r"-unhinged-(\d+)$")
HEADER = ("event", "side", "kind", "source", "ply_limit", "tier", "variants", "unhinged")


def decode(data):
    text = data.strip()
    raw = base64.b64decode(text + b"=" * (-len(text) % 4))
    return bytes(byte ^ KEY[index % len(KEY)] for index, byte in enumerate(raw))


def main():
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    pack_path, target = sys.argv[1], sys.argv[2]

    variants = collections.defaultdict(int)
    unhinged = collections.defaultdict(int)
    origin = collections.defaultdict(lambda: "overlay")
    ply_limit = collections.defaultdict(collections.Counter)
    tier = collections.defaultdict(collections.Counter)

    with zipfile.ZipFile(pack_path) as archive:
        for name in archive.namelist():
            if not name.endswith(".bzp"):
                continue
            stock = name.startswith("assets/retired-bots/")
            try:
                pack = json.loads(decode(archive.read(name)).decode("utf-8"))
            except Exception as exc:  # a broken pack must not poison the catalog
                print(f"skip {name}: {exc}", file=sys.stderr)
                continue
            for key in pack.get("speech_map") or {}:
                match = PREFIX.match(key)
                if not match:
                    print(f"skip unknown key {key}", file=sys.stderr)
                    continue
                side = match.group(1)
                event = VARIANT.sub("", key[match.end():]).strip()
                if not event or any(ord(ch) < 0x20 for ch in event):
                    print(f"skip malformed event {key!r}", file=sys.stderr)
                    continue
                ident = (event, side)
                if stock:
                    origin[ident] = "stock"
                plain = PLAIN_VARIANT.search(key)
                if plain:
                    variants[ident] = max(variants[ident], int(plain.group(1)))
                special = UNHINGED_VARIANT.search(key)
                if special:
                    unhinged[ident] = max(unhinged[ident], int(special.group(1)))
            for event, meta in (pack.get("triggers_metadata") or {}).items():
                if not isinstance(meta, dict):
                    continue
                if "plyLimit" in meta:
                    ply_limit[event][meta["plyLimit"]] += 1
                if "tier" in meta:
                    tier[event][meta["tier"]] += 1

    def common(counter):
        return counter.most_common(1)[0][0] if counter else ""

    rows = []
    for (event, side) in variants.keys() | unhinged.keys():
        rows.append((
            event,
            side,
            "position" if "/" in event else "event",
            origin[(event, side)],
            common(ply_limit[event]),
            common(tier[event]),
            variants[(event, side)] or "",
            unhinged[(event, side)] or "",
        ))
    rows.sort(key=lambda row: (row[2] != "event", row[1] != "computer", row[0].lower()))

    with open(target, "w", encoding="utf-8", newline="\n") as stream:
        stream.write("\t".join(HEADER) + "\n")
        for row in rows:
            line = "\t".join(str(cell) for cell in row)
            if not line:
                raise SystemExit(f"empty row: {row!r}")
            if "\n" in line:
                raise SystemExit(f"embedded newline: {row!r}")
            stream.write(line + "\n")
    print(f"{len(rows)} triggers -> {target}")


if __name__ == "__main__":
    main()
