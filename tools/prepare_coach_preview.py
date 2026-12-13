from __future__ import annotations

import argparse
import base64
import hashlib
import io
import json
import re
import shutil
import zipfile
import zlib
from pathlib import Path

from elftools.elf.elffile import ELFFile
from PIL import Image, ImageDraw

def main() -> None:
    ap = argparse.ArgumentParser(description="Generate the local 280171 coach demo assets.")
    for name in ("source", "overlay", "engine-split", "helper", "out"):
        ap.add_argument(f"--{name}", type=Path, required=True)
    arg = ap.parse_args()
    original = arg.source.read_bytes()
    base = json.loads(original)
    over = json.loads(arg.overlay.read_bytes())
    if (over["textId"], over["base_locale"], over["target_locale"]) != ("Levy_coach","en-US","ru-RU"):
        raise ValueError("unexpected coach translation asset")
    if over["base_asset_sha256"] != hashlib.sha256(original).hexdigest():
        raise ValueError("translation/source do not match")
    src, replacements = base["speech_map"], over["speech_overrides"]
    if not replacements or not dst_valid(src, replacements):
        raise ValueError("translation has unknown keys or changed placeholders")
    src.update(replacements)
    greetings = [
        "Привет! Я твой тренер. Давай сыграем и разберём одну идею, которую можно забрать в следующую партию.",
        "Начнём? Выбирай ход, а я подскажу, на что смотреть в позиции.",
        "Давай сыграем без спешки. Перед ходом проверь, что изменилось у соперника.",
        "Готов? Смотри не только на свой план, но и на ответ соперника.",
        "Привет! Хорошая партия начинается с простого вопроса: чего хочет соперник?",
        "Сегодня не гонимся за идеальной партией. Попробуем заметить хорошие идеи.",
    ]
    nstart = 0
    for i, key in enumerate(sorted(k for k in src if re.fullmatch(r"botchat-(computer|player)_starts-[0-9]+", k))):
        src[key] = greetings[i % len(greetings)]
        nstart += 1
    assert nstart == 12
    raw = json.dumps(base, ensure_ascii=False, separators=(",",":")).encode()
    with zipfile.ZipFile(arg.engine_split) as z:
        names = [name for name in z.namelist() if name.endswith("/libcee.so")]
        assert len(names) == 1
        elf_raw = z.read(names[0])
    offset = next(ELFFile(io.BytesIO(elf_raw)).address_offsets(0x7a3c5c, size=14))
    codec = elf_raw[offset:offset+14]
    inner = len(raw).to_bytes(8, "little") + zlib.compress(raw, 9)
    encoded = base64.b64encode(bytes(b ^ codec[i % 14] for i,b in enumerate(inner)))
    check = bytes(b ^ codec[i % 14] for i,b in enumerate(base64.b64decode(encoded, validate=True)))
    assert int.from_bytes(check[:8], "little") == len(raw) and zlib.decompress(check[8:]) == raw
    arg.out.mkdir(parents=True, exist_ok=True)
    (arg.out/"text.bzp").write_bytes(encoded)
    (arg.out/"profile.json").write_text(json.dumps({"schema":1,"name":"Мой тренер"},ensure_ascii=False)+"\n", encoding="utf-8")
    shutil.copyfile(arg.helper, arg.out/"helper.dex")
    im = Image.new("RGB",(256,256),"#133444")
    draw=ImageDraw.Draw(im)
    draw.ellipse((17,17,238,238),fill="#196563",outline="#62d4ba",width=4)
    draw.ellipse((34,34,221,221),outline="#4ba898",width=2)
    draw.rounded_rectangle((76,185,180,200),radius=6,fill="#f7e4c4")
    draw.rounded_rectangle((88,166,169,186),radius=6,fill="#f7e4c4")
    draw.polygon([(105,166),(108,142),(136,117),(125,111),(102,129),(83,123),
                  (80,111),(99,89),(106,69),(122,67),(133,77),(152,85),
                  (172,117),(165,166)],fill="#f7e4c4")
    draw.ellipse((109,91,117,99),fill="#133444")
    im.save(arg.out/"avatar.png", optimize=True)
    print(f"verified {len(src)} source entries, {len(replacements)} Russian overrides and {nstart} original local greetings")

def dst_valid(source, overrides):
    token = re.compile(r"%[^\s%]+%|</?[A-Za-z][^<>]*>")
    return all(k in source and isinstance(v,str) and v.strip() and
               sorted(token.findall(source[k])) == sorted(token.findall(v)) and
               source[k].count("*") == v.count("*") for k,v in overrides.items())

if __name__ == "__main__":
    main()
