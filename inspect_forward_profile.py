import hashlib
import pathlib
import re
import struct
import sys
import zipfile


def select_manifest(content):
    pos, pool = 8, None
    while pos < len(content):
        kind, header, size = struct.unpack_from("<HHI", content, pos)
        if not (8 <= header <= size <= len(content) - pos):
            raise ValueError("Malformed chunk size")
        if kind == 1:
            count, _, flags, start, _ = struct.unpack_from("<IIIII", content, pos + 8)
            if pool is not None or flags & 0x100:
                raise ValueError("Expected one UTF-16 string pool")
            pool = (count, pos, header, pos + start)
        if kind == 0x0180:
            res_ids = list(struct.unpack_from(f"<{(size-header)//4}I", content, pos+header))
        if kind == 0x0102:
            start, bsize, count = struct.unpack_from("<HHH", content, pos + header + 8)
            if bsize != 20:
                raise ValueError("Unexpected attribute size")
            version, label = None, None
            for i in range(count):
                attr = pos + header + start + bsize*i
                _, name, _, _, _, typ, val = struct.unpack_from("<IIIHBBI", content, attr)
                rid = res_ids[name] if name < len(res_ids) else 0
                if rid == 0x0101021b:
                    if typ != 0x10 or version is not None:
                        raise ValueError("Unexpected versionCode type")
                    version = attr+16, val
                elif rid == 0x0101021c:
                    if typ != 0x03 or label is not None:
                        raise ValueError("Unexpected versionName type")
                    limit, p, hdr, strings = pool
                    if val >= limit:
                        raise ValueError("Version string outside pool")
                    at = strings + struct.unpack_from("<I", content, p+hdr+4*val)[0]
                    length = struct.unpack_from("<H", content, at)[0]
                    if length > 100:
                        raise ValueError("Version string invalid")
                    label = (at+2, content[at+2:at+2+2*length].decode("utf-16le"))
            if version is None:
                raise ValueError("No version code")
            return version, label
        pos += size
    raise ValueError("No manifest root")


def main():
    for path in map(pathlib.Path, sys.argv[1:]):
        with zipfile.ZipFile(path) as a:
            m = a.read("AndroidManifest.xml")
            rows = set(a.namelist())
            if len(rows) != len(a.namelist()):
                raise ValueError("Duplicate members")
            inv, count = hashlib.sha256(), 0
            for name in sorted(rows):
                if name in ("AndroidManifest.xml", "stamp-cert-sha256") or re.fullmatch(
                    r"META-INF/(MANIFEST[.]MF|[^/]+[.](SF|RSA|DSA|EC))", name, re.I
                ):
                    continue
                i = a.getinfo(name)
                b = name.encode("utf-8")
                with a.open(i) as data:
                    member = hashlib.file_digest(data, "sha256").digest()
                inv.update(struct.pack(">I", len(b))+b+struct.pack(">IQ", i.compress_type,i.file_size)+member)
                count += 1
            print(path.name, select_manifest(m), len(m), a.getinfo("AndroidManifest.xml").compress_type,
                  hashlib.sha256(m).hexdigest(), count, inv.hexdigest())


if __name__ == "__main__":
    main()
