"""Check the public handoff, not a development world. Run after verify/build.py."""
from hashlib import sha256
from pathlib import Path, PurePosixPath
from zipfile import ZipFile
import download
import json
import re
import sys

ROOT = Path(__file__).resolve().parents[1]


def need(value, msg):
    if not value:
        raise ValueError(msg)


def check():
    version = json.loads((ROOT / "src/main/resources/fabric.mod.json").read_bytes())["version"]
    release = f"harmony380-{version}.jar"
    downloads = ROOT / "downloads"
    sums = (downloads / "SHA256SUMS").read_text(encoding="utf-8").splitlines()
    rows = [row.split(maxsplit=1) for row in sums]
    digests = {filename: digest for digest, filename in rows}
    need(len(digests) == len(rows), "Duplicate release in SHA256SUMS")
    package = downloads / download.PACKAGE
    need(sha256(package.read_bytes()).hexdigest() == digests[package.name], "Bad assistant hash")
    payload = download.decode(package)
    with ZipFile(package) as archive:
        need(archive.read(download.HTML) == download.render(payload), "Download page differs from its source")
    jar = ROOT / "build/verified" / release
    digest = sha256(payload).hexdigest()
    need(digests[release] == digest, "Wrong published digest")
    need(payload == jar.read_bytes(),
         "Local build is not byte-identical to the published JAR (check JDK, zlib and checkout line endings)")
    documents = ("README.md", "docs/stations.md", "docs/guide.md", "docs/voice.md",
                 "art/SOUND.md", "verify/README.md")
    media = set()
    for name in documents:
        path = ROOT / name
        md = path.read_text(encoding="utf-8")
        for link in re.findall(r"\]\(([^)\s]*)\)", md):
            if link.startswith(("https://", "http://", "#")):
                continue
            target = (path.parent / link.split("#", 1)[0]).resolve()
            need(target.is_relative_to(ROOT) and target.is_file(), f"{name}: missing {link}")
            if target.parent == ROOT / "docs/line091":
                media.add(target.name)
    indexed = (ROOT / "README.md").read_text(encoding="utf-8")
    need(f"/raw/refs/heads/main/downloads/{package.name}" in indexed, "Main download is stale")
    need(media == {p.name for p in (ROOT / "docs/line091").iterdir()}, "Orphaned preview")
    need({f"s{i:02d}.png" for i in range(2, 23) if i != 12} <= media, "Missing station image")
    with ZipFile(jar) as z:
        need(z.testzip() is None, "Bad JAR member CRC")
        need(z.namelist() == sorted(set(z.namelist())), "Unsorted or duplicated JAR entries")
        for p in z.namelist():
            path = PurePosixPath(p)
            need(not (path.is_absolute() or ".." in path.parts or "\\" in p), "Unexpected member path")
            if p.endswith(".class"):
                need(p.startswith("rail380/") and "test" not in path.parts, "Unexpected class: " + p)
            if p in {f"assets/harmony380/{asset}.bin" for asset in ("nose", "terminal", "track")}:
                need(z.read(p) == (ROOT / "src/main/resources" / p).read_bytes(), "Mismatched model: " + p)
                continue
            need(path.suffix.lower() not in {".bin",".onnx",".wav",".log",".jar",".zip",".ps1",".exe"},
                 "Unexpected payload: " + p)
        meta = json.loads(z.read("fabric.mod.json"))
        need(meta["version"] == version and meta["id"] == "harmony380", "Wrong mod metadata")
        ogg = [p for p in z.namelist() if p.endswith(".ogg")]
        need(len(ogg) == 82+807, "Unexpected sound count")
        for p in media:
            if p.endswith(".ogg"):
                need((ROOT / "docs/line091" / p).read_bytes() ==
                     z.read("assets/harmony380/sounds/announcement/" + p), "Preview differs from JAR: " + p)
        print(f"Release PASS: {release}, {len(media)} previews, {len(ogg)} sounds, {len(z.namelist())} entries")
        print(f"SHA-256 {digest}")


if __name__ == "__main__":
    try:
        check()
    except (KeyError, OSError, ValueError) as error:
        sys.exit(str(error))
