import hashlib
import json
from pathlib import Path
from tempfile import NamedTemporaryFile


def main():
    root = Path(__file__).resolve().parent
    pack = root / "inputs" / "resource-pack.zip"
    with pack.open("rb") as stream:
        pins = {pack.name: hashlib.file_digest(stream, "sha256").hexdigest()}

    with NamedTemporaryFile(mode="w", encoding="utf-8", newline="\n", dir=root, delete=False) as pending:
        json.dump(pins, pending, indent=2)
        pending.write("\n")
    Path(pending.name).replace(root / "build-inputs.json")


if __name__ == "__main__":
    main()
