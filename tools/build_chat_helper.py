"""Assemble the 280171 local Chat translation helper, never a game DEX."""
import hashlib
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
NAME = "gotham-280171-helper.dex"
SIZE = 63836
SHA = "2c8092b13ea7d5e3fd166354653209833d3cc40f22bc1ce753e1bf26d87eff03"
JADX_SHA = "05b8f908d6f5cdde2e5fae25e87c2d74095ca2e0fc1ef6aa8aa9b9619ecc3cb3"


def build(java, jadx, directory):
    """Return a verified helper under the caller's private build directory."""
    with Path(jadx).open("rb") as jar:
        if hashlib.file_digest(jar, "sha256").hexdigest() != JADX_SHA:
            raise ValueError("Unexpected JADX version for Chat helper")
    directory = Path(directory)
    directory.mkdir(parents=True, exist_ok=True)
    output = Path(tempfile.mkdtemp(prefix="gotham-", dir=directory))
    source = ROOT / "local-helpers"
    path = output / NAME
    subprocess.run([java, "-cp", jadx, source / "BuildChat.java",
                    ROOT / "inputs" / "resource-pack.zip",
                    source / "gothamru" / "Chat.smali.in", output / "Chat.smali", path], check=True)
    if path.stat().st_size != SIZE or hashlib.sha256(path.read_bytes()).hexdigest() != SHA:
        raise ValueError("Unexpected assembled Chat helper")
    return path

