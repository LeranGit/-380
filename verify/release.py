"""Check the public handoff, not a development world. Run after verify/build.py."""
from hashlib import sha256
from pathlib import Path, PurePosixPath
from zipfile import ZipFile
import download
import argparse
import subprocess
import tempfile
import json
import re
import sys

ROOT = Path(__file__).resolve().parents[1]


def need(value, msg):
    if not value:
        raise ValueError(msg)


def compare_art(jar, media):
    """Render from the exact shipped classes; no original image is read by the drawing tools."""
    with tempfile.TemporaryDirectory(prefix="h380-gallery-") as temp:
        work = Path(temp)
        plots = work / "gallery"
        atlas = Path("src/main/resources/assets/harmony380/textures")
        (work / atlas).mkdir(parents=True)

        def java(*args):
            subprocess.run(["java", "-Djava.awt.headless=true", "-Xmx768m", *args],
                           cwd=work, check=True, stdout=subprocess.DEVNULL)

        tools = ROOT / "client/tools"
        java("-m", "jdk.compiler/com.sun.tools.javac.Main", "-encoding", "UTF-8", "-d", work,
             "-cp", jar, tools / "PreviewFilm.java", tools / "RingPreview.java")
        import os
        for mode in ("book", "showcase"):
            java("-cp", os.pathsep.join([str(work), str(jar)]), "rail380.client.RingPreview", plots, mode)
        shown = [p for p in media if p.suffix in {".jpg", ".png"}]
        for path in shown:
            need((plots / path.name).read_bytes() == path.read_bytes(), "Preview mismatch: " + path.name)
        for source, name in (("StationArt", "station_ink"), ("StationAlbum", "station_plates")):
            java(ROOT / "art" / (source + ".java"))
            image = atlas / (name + ".png")
            need((work / image).read_bytes() == (ROOT / image).read_bytes(), "Art mismatch: " + name)
        print(f"Render PASS: {len(shown)} published images, 2 station atlases")


def check(render=False):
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
                 "art/SOUND.md", "verify/README.md", "art/README.md")
    media = set()
    for name in documents:
        path = ROOT / name
        md = path.read_text(encoding="utf-8")
        for link in re.findall(r"\]\(([^)\s]*)\)", md):
            if link.startswith(("https://", "http://", "#")):
                continue
            target = (path.parent / link.split("#", 1)[0]).resolve()
            need(target.is_relative_to(ROOT) and target.is_file(), f"{name}: missing {link}")
            if target.parent in {ROOT / "docs/line091", ROOT / "docs/line092"}:
                media.add(target)
    indexed = (ROOT / "README.md").read_text(encoding="utf-8")
    need(f"/raw/refs/heads/main/downloads/{package.name}" in indexed, "Main download is stale")
    current = ROOT / "docs/line092"
    reused = ROOT / "docs/line091"
    plates = {f"s{i:02d}.jpg" for i in range(2, 23) if i != 12}
    plates |= {"water.jpg", "sunken.jpg", "theatre.jpg", "bridge.jpg",
               "entry.png", "hall.png", "platform.png", "coach.png"}
    inherited = {"next.png", "pinyin.png", "english.png", "smoke.png", "near.png", "speed.png",
                 "next_191.ogg", "safety.ogg", "near_191.ogg"}
    need({p for p in current.iterdir() if p.is_file()} == {current / p for p in plates},
         "Missing or orphaned current artwork")
    need(media == {current / p for p in plates} | {reused / p for p in inherited},
         "Missing or stale preview references")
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
            if p.suffix == ".ogg":
                need(p.read_bytes() == z.read("assets/harmony380/sounds/announcement/" + p.name),
                     "Preview differs from JAR: " + p.name)
        for name in ("station_ink.png", "station_plates.png"):
            atlas = "assets/harmony380/textures/" + name
            need(z.read(atlas) == (ROOT / "src/main/resources" / atlas).read_bytes(),
                 "Atlas differs from JAR: " + name)
        print(f"Release PASS: {release}, {len(media)} previews, {len(ogg)} sounds, {len(z.namelist())} entries")
        print(f"SHA-256 {digest}")
    if render:
        compare_art(jar, media)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--render", action="store_true", help="Also regenerate the published images")
    try:
        check(parser.parse_args().render)
    except (KeyError, OSError, ValueError) as error:
        sys.exit(str(error))
