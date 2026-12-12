import hashlib
import re
import sys
import zipfile
from pathlib import Path

BASE = "7748bea89f6fa9facfd7eef144d5d3636305ecebaa6da7eee0d4ca76cf153224"
NAME = re.compile(r"classes(?:[2-9]|1[0-8])?[.]dex")
MAX_TOTAL = 80_000_000


def fail(message):
    raise SystemExit(message)


def pack(output, inputs):
    if len(inputs) < 2 or len(inputs) > 18 or output.exists():
        fail("Wrong number of DEX replacements or existing output.")
    rows, data, total = [f"BETADEX1\t280179\t{BASE}"], {}, 0
    for p in sorted(inputs, key=lambda x: x.name):
        if not NAME.fullmatch(p.name) or p.name in data or not 112 <= p.stat().st_size <= 32_000_000:
            fail(f"Invalid DEX replacement: {p.name}")
        b = p.read_bytes()
        total += len(b)
        if not re.fullmatch(rb"dex\n03[5-9]\x00", b[:8]) or total > MAX_TOTAL:
            fail(f"Invalid DEX content: {p.name}")
        rows.append(f"{p.name}\t{len(b)}\t{hashlib.sha256(b).hexdigest()}")
        data[p.name] = b
    if not {"classes4.dex", "classes9.dex"} <= data.keys():
        fail("Exact 280179 DEX slots are missing.")
    with zipfile.ZipFile(output, "x", zipfile.ZIP_DEFLATED) as z:
        def add(name, content):
            entry = zipfile.ZipInfo(name, (2026, 12, 12, 0, 0, 0))
            entry.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(entry, content)
        add("profile.tsv", "\n".join(rows) + "\n")
        for name, blob in data.items():
            add(name, blob)
    print(hashlib.sha256(output.read_bytes()).hexdigest())


if __name__ == "__main__":
    pack(Path(sys.argv[1]), [Path(p) for p in sys.argv[2:]])
