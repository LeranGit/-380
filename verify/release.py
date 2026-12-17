"""Verify the exact Harmony 380 release without launching Minecraft."""
from hashlib import sha256
from pathlib import Path, PurePosixPath
from zipfile import ZipFile
from io import BytesIO
import argparse
import json
import re
import sys
import download

ROOT = Path(__file__).resolve().parents[1]
SHAPES = {
    "anqing-railview", "anqing", "nose", "shucheng",
    "terminal-railview", "terminal", "track",
}
DOCUMENTS = (
    "README.md", "docs/guide-0.9.17.md", "docs/java-0.9.17.md", "verify/README.md",
)

def need(value, why):
    if not value:
        raise ValueError(why)

def digest(contents):
    return sha256(contents).hexdigest()

def verify(package_only=False):
    resources = ROOT / "src/main/resources"
    meta = json.loads((resources / "fabric.mod.json").read_bytes())
    need(meta["id"] == "harmony380" and meta["version"] == download.VERSION, "Wrong local mod version")
    sums = (ROOT / "downloads/SHA256SUMS").read_text(encoding="utf-8").splitlines()
    rows = [row.split(maxsplit=1) for row in sums if row.strip()]
    digests = {label: value for value, label in rows}
    need(len(rows) == len(digests), "Duplicate release checksum")
    package = ROOT / "downloads" / download.PACKAGE
    need(digest(package.read_bytes()) == digests[package.name], "Download assistant SHA-256 mismatch")
    payload = download.decode(package)
    mod_hash = digest(payload)
    need(digests[download.MOD] == mod_hash, "Mod SHA-256 mismatch")
    with ZipFile(package) as wrapper:
        need(wrapper.read(download.HTML) == download.render(payload), "Download page is not built from source")
    if not package_only:
        rebuilt = ROOT / "build/verified" / download.MOD
        need(rebuilt.read_bytes() == payload, "Build differs from release; verify JDK, zlib and line endings")

    files = set()
    with ZipFile(BytesIO(payload)) as jar:
        entries = jar.namelist()
        need(jar.testzip() is None and entries == sorted(set(entries)), "Bad or duplicated archive entries")
        need(json.loads(jar.read("fabric.mod.json")) == meta, "Bundled fabric.mod.json differs from source")
        for entry in entries:
            path = PurePosixPath(entry)
            need(not (path.is_absolute() or ".." in path.parts or "\\" in entry), "Invalid member path: " + entry)
            if path.suffix == ".class":
                need(entry.startswith("rail380/") and "test" not in path.parts, "Unexpected class: " + entry)
            if path.suffix == ".bin":
                need(path.parent.as_posix() == "assets/harmony380" and path.stem in SHAPES
                     and jar.read(entry) == (resources / entry).read_bytes(), "Unexpected or changed model: " + entry)
                files.add(path.stem)
                continue
            need(path.suffix.lower() not in {".onnx", ".wav", ".log", ".jar", ".zip", ".exe", ".ps1"},
                 "Unexpected bundled file: " + entry)
        need(files == SHAPES, "Missing model")
        need(sum(p.endswith(".ogg") for p in entries) == 82 + 807, "Wrong sound count")
        for atlas in ("station_ink.png", "station_plates.png"):
            entry = "assets/harmony380/textures/" + atlas
            need(jar.read(entry) == (resources / entry).read_bytes(), "Atlas differs from source")

    for name in DOCUMENTS:
        current = ROOT / name
        for link in re.findall(r"\]\(([^)\s]*)\)", current.read_text(encoding="utf-8")):
            if link.startswith(("https://", "#")):
                continue
            target = (current.parent / link.split("#", 1)[0]).resolve()
            need(target.is_relative_to(ROOT) and target.is_file(), f"{name}: missing {link}")
    need(f"/raw/refs/heads/main/downloads/{package.name}" in (ROOT / "README.md").read_text(encoding="utf-8"),
         "Homepage download link is stale")
    print(f"Release PASS: {download.MOD}, {len(payload)} bytes, {len(entries)} entries")
    print(f"SHA-256 {mod_hash}")

if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--package-only", action="store_true", help="Skip the comparison to a separately compiled JAR")
    try:
        verify(cli.parse_args().package_only)
    except (OSError, ValueError, KeyError) as error:
        sys.exit(str(error))
