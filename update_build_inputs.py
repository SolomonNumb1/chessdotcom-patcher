import hashlib
import json
from pathlib import Path
from tempfile import NamedTemporaryFile

ROOT = Path(__file__).resolve().parent
INPUTS = (
    "resource-pack.zip",
    "coach-card-preview.zip",
    "coach-custom-bases.zip",
    "coach-speech-index.zip",
)


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def verify():
    pins = json.loads((ROOT / "build-inputs.json").read_text(encoding="utf-8"))
    for name in INPUTS:
        path = ROOT / "inputs" / name
        if not path.is_file() or digest(path) != pins.get(name):
            raise SystemExit(f"Missing or changed build input: inputs/{name}")


def main():
    pins = {name: digest(ROOT / "inputs" / name) for name in INPUTS}
    with NamedTemporaryFile(mode="w", encoding="utf-8", newline="\n", dir=ROOT, delete=False) as pending:
        json.dump(pins, pending, indent=2)
        pending.write("\n")
    Path(pending.name).replace(ROOT / "build-inputs.json")


if __name__ == "__main__":
    main()
