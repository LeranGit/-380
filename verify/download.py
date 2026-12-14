"""Build or verify the static, no-install Harmony 380 download assistant.

A JAR can reuse the *compressed* Ogg payloads in the two source banks. Keep
its member headers, unrelated members, central directory and final digest
verbatim. No deflater, credentials, remote scripts or order guesses required.
"""
import argparse
import base64
from hashlib import sha256
from io import BytesIO
import json
from pathlib import Path
import re
import struct
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
DOWNLOADS = ROOT / "downloads"
VERSION = json.loads((ROOT/"src/main/resources/fabric.mod.json").read_bytes())["version"]
MOD = f"harmony380-{VERSION}.jar"
PACKAGE = f"Harmony380-{VERSION}-Download.zip"
HTML = "Harmony380.html"
BANK_REF = "b03fd195f23a1d9b5f6e67c44e7e2e9a6535ee66"
BANKS = ["pa-next.zip", "pa-near.zip"]
PREFIX = "assets/harmony380/sounds/announcement/"


def require(condition, reason):
    if not condition:
        raise ValueError(reason)


def digest(data):
    return sha256(data).hexdigest()


def offset(data, item):
    start = item.header_offset
    require(data[start:start+4] == b"PK\x03\x04", "Bad local header")
    return start + 30 + sum(struct.unpack_from("<HH", data, start + 26))


def render(data):
    banks = [(ROOT / "art" / bank).read_bytes() for bank in BANKS]
    inventory = {}
    for k, body in enumerate(banks):
        with ZipFile(BytesIO(body)) as archive:
            for entry in archive.infolist():
                require(entry.filename not in inventory, "Duplicate announcement")
                inventory[entry.filename] = k, offset(body, entry), entry.compress_size
    recipe, core = [], bytearray()
    cursor = 0
    with ZipFile(BytesIO(data)) as jar:
        for entry in sorted(jar.infolist(), key=lambda e: e.header_offset):
            if entry.filename.startswith(PREFIX):
                k, src, length = inventory.pop(entry.filename[len(PREFIX):])
                dest = offset(data, entry)
                require(cursor <= dest and length == entry.compress_size and
                        data[dest:dest+length] == banks[k][src:src+length],
                        "Different compressed bytes: "+entry.filename)
                recipe.append([dest, k, src, length])
                core.extend(data[cursor:dest])
                cursor = dest + length
    core.extend(data[cursor:])
    require(len(recipe) == 807 and not inventory, "Missing or unused announcement")
    metadata = {
        "name": MOD, "size": len(data), "sha256": digest(data), "ref": BANK_REF,
        "audio": [{"name": key, "size": len(body), "sha256": digest(body)}
                  for key, body in zip(BANKS,banks)],
        "map": recipe,
    }
    template = (ROOT / "verify/download.html").read_text(encoding="utf-8")
    for key, value in {
        "@@META@@": json.dumps(metadata, separators=(",",":")),
        "@@PAYLOAD@@": base64.b64encode(core).decode("ascii"),
        "@@VERSION@@": VERSION,
        "@@JAR_BYTES@@": f"{len(data):,}",
        "@@AUDIO_BYTES@@": f"{sum(map(len, banks)):,}",
        "@@DIGEST@@": digest(data),
        "@@REF@@": BANK_REF,
    }.items():
        require(key in template, "Template mismatch: "+key)
        template = template.replace(key, value)
    return template.encode("utf-8")


def decode(package):
    with ZipFile(package) as archive:
        require(archive.namelist() == [HTML], "Unknown download file")
        require(archive.getinfo(HTML).file_size < 12_000_000, "Oversized helper")
        text = archive.read(HTML).decode("utf-8")

    def field(name):
        value = re.search('<script type="application/json" id="'+name+'">([^<]+)</script>', text)
        require(value is not None, "Missing "+name)
        return json.loads(value[1])

    meta = field("manifest")
    core = base64.b64decode(field("payload"), validate=True)
    require(meta["name"] == MOD and meta["ref"] == BANK_REF, "Wrong build")
    require(len(meta["audio"]) == 2 and len(meta["map"]) == 807, "Wrong bank count")
    banks = []
    for name, source in zip(BANKS,meta["audio"]):
        data = (ROOT/"art"/name).read_bytes()
        require(source["name"] == name and len(data) == source["size"] and
                digest(data) == source["sha256"], "Bank check failed: "+name)
        banks.append(data)
    rebuilt = bytearray()
    cursor = 0
    for out, source, start, length in meta["map"]:
        gap = out-len(rebuilt)
        require(0 <= gap <= len(core)-cursor and 0 <= source < 2 and
                0 < length <= 48000 and 0 <= start <= len(banks[source])-length, "Invalid map")
        rebuilt.extend(core[cursor:cursor+gap])
        cursor += gap
        rebuilt.extend(banks[source][start:start+length])
    rebuilt.extend(core[cursor:])
    hashes = {x.split()[1]:x.split()[0] for x in (DOWNLOADS/"SHA256SUMS").read_text().splitlines()}
    require(len(rebuilt) == meta["size"] and digest(rebuilt) == meta["sha256"] == hashes[MOD],
            "Unexpected release hash")
    return bytes(rebuilt)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--freeze", action="store_true", help="Maintainer: regenerate the browser helper")
    args = p.parse_args()
    package = DOWNLOADS/PACKAGE
    if args.freeze:
        verified = (ROOT/"build/verified"/MOD).read_bytes()
        buf = BytesIO()
        with ZipFile(buf,"w") as z:
            z.writestr(ZipInfo(HTML),render(verified),compress_type=ZIP_DEFLATED)
        require(decode(BytesIO(buf.getvalue())) == verified, "Round-trip mismatch")
        package.write_bytes(buf.getvalue())
        print(digest(package.read_bytes()), package)
    else:
        data = decode(package)
        target = ROOT/"build/exported"/MOD
        target.parent.mkdir(parents=True, exist_ok=True)
        if target.exists():
            require(target.read_bytes() == data,"Existing unrelated file: "+str(target))
        else:
            with target.open("xb") as f:
                f.write(data)
        print(digest(data), target)


if __name__ == "__main__":
    main()
