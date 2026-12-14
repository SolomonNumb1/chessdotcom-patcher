"""Assemble the 280171 local Levy translation helper, never a game DEX."""
import hashlib
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
NAME = "levy-280171-helper.dex"
SIZE = 949600
SHA = "515ddd3b1a8dd89ada45a16ecc2b7adc52f3b2526a6a7d4776971b085befb65e"
JADX_SHA = "05b8f908d6f5cdde2e5fae25e87c2d74095ca2e0fc1ef6aa8aa9b9619ecc3cb3"


def build(java, jadx, directory):
    """Return a verified helper under the caller's private build directory."""
    with Path(jadx).open("rb") as jar:
        if hashlib.file_digest(jar, "sha256").hexdigest() != JADX_SHA:
            raise ValueError("Unexpected JADX version for Levy helper")
    directory = Path(directory)
    directory.mkdir(parents=True, exist_ok=True)
    output = Path(tempfile.mkdtemp(prefix="levy-", dir=directory))
    source = ROOT / "local-helpers"
    path = output / NAME
    subprocess.run([java, "-cp", jadx, source / "BuildLevy.java",
                    ROOT / "inputs" / "resource-pack.zip",
                    source / "levyru" / "Text.smali.in", output / "Text.smali", path], check=True)
    if path.stat().st_size != SIZE or hashlib.sha256(path.read_bytes()).hexdigest() != SHA:
        raise ValueError("Unexpected assembled Levy helper")
    return path

