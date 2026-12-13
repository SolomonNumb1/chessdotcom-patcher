#!/usr/bin/env python3
"""Generate overlay-src/src/local/retired/Registry.java from assets/retired-slots.tsv."""
import csv
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SLOTS = ROOT / "assets" / "retired-slots.tsv"
TEMPLATE = ROOT / "overlay-src" / "Registry.java.in"
OUTPUT = ROOT / "overlay-src" / "src" / "local" / "retired" / "Registry.java"


def main():
    with SLOTS.open("r", encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream, delimiter="\t"))
    if len(rows) != 25:
        raise SystemExit(f"expected 25 slots, found {len(rows)}")
    quote = lambda value: '"' + value + '"'
    arrays = []
    for row in rows:
        fields = [
            row["username"],
            row["slug"],
            row["uuid"],
            row["folder"],
            row["en_pb"],
            row["ru_pb"],
            row["en_bzp"],
            row["ru_bzp"],
        ]
        arrays.append("new String[]{" + ", ".join(quote(value) for value in fields) + "}")
    body = ", ".join(arrays)
    template = TEMPLATE.read_text(encoding="utf-8")
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(template.replace("%IDS%", body), encoding="utf-8")
    print(f"wrote {OUTPUT} ({len(rows)} slots)")


if __name__ == "__main__":
    main()
