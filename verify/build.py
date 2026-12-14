#!/usr/bin/env python3
"""Compile with actual, production-namespace 1.21.1 dependencies. No game launch."""
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
from tempfile import TemporaryDirectory, NamedTemporaryFile
from time import sleep
from urllib.request import Request, urlopen
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
MC = "1.21.1"
API = "0.116.4+1.21.1"
# Locked 1.21.1 entry from Mojang’s version_manifest_v2.json, plus Maven SHA-256 checksums.
VERSION_HASH = "c3450e3aea95635510c29b470bb2b720023876e5"
VERSION_URL = f"https://piston-meta.mojang.com/v1/packages/{VERSION_HASH}/{MC}.json"
FABRIC_HASHES = {
    "sponge-mixin-0.15.5+mixin.0.8.7.jar": "01dd2b778ed5283bce6b6b07d9690d86d956b17a7103efafad47073db1599584",
    "fabric-loader-0.16.14.jar": "9ed7b7f4197153ad97d71b4b9cd9148989e8f0c600934b035ce45f3ef003efc0",
    "fabric-api-0.116.4+1.21.1.jar": "263d884fe30cd53be977b83b0968cb5dd51ec77cc4c50ef78f52fe5930ee2afc",
    "tiny-remapper-0.10.4-fat.jar": "aff82c3e052d031be8cba33f97a5e4d1b0098f6a9e942f4457706f751b4032b2",
    "intermediary-1.21.1-v2.jar": "e8bd6a4c39e235ee2dc73063558610775c72a2572fa0c6b32915b149074012a6",
}
FABRIC = "https://maven.fabricmc.net/net/fabricmc"
GAME_HASH = "30c73b1c5da787909b2f73340419fdf13b9def88"
CACHE = Path.home() / ".cache" / "harmony380" / MC
MODULES = (".", "geometry", "sim", "client", "wire")
JAVAC = ["java", "-m", "jdk.compiler/com.sun.tools.javac.Main"]


def get(url):
    if not url.startswith("https://"):
        raise ValueError("Expected HTTPS download")
    for attempt in range(3):
        try:
            req = Request(url, headers={"User-Agent": "Harmony380-build/1.0"})
            with urlopen(req, timeout=35) as response:
                return response.read()
        except OSError as exc:
            if attempt == 2:
                raise RuntimeError(f"Could not fetch {url}: {exc}") from exc
            sleep(attempt + 1)


def artifact(url, digest, ext=".jar"):
    # Files are keyed by verified content, not names taken from the network.
    digest = digest.strip().lower()
    if not re.fullmatch("[0-9a-f]{40}|[0-9a-f]{64}", digest):
        raise ValueError(f"Bad upstream checksum for {url}")
    algorithm = "sha256" if len(digest) == 64 else "sha1"
    out = CACHE / (digest + ext)
    if out.is_file() and hashlib.new(algorithm, out.read_bytes()).hexdigest() == digest:
        return out
    data = get(url)
    if hashlib.new(algorithm, data).hexdigest() != digest:
        raise ValueError(f"Checksum mismatch for {url}")
    CACHE.mkdir(parents=True, exist_ok=True)
    with NamedTemporaryFile(dir=CACHE, delete=False) as tmp:
        tmp.write(data)
    Path(tmp.name).replace(out)
    return out


def maven(name, version, classifier=""):
    filename = name.split("/")[-1] + "-" + version + classifier + ".jar"
    url = f"{FABRIC}/{name}/{version}/{filename}"
    return artifact(url, FABRIC_HASHES[filename])


def minecraft():
    version = json.loads(artifact(VERSION_URL, VERSION_HASH, ".json").read_bytes())
    client = version["downloads"]["client"]
    if version["id"] != MC or client["sha1"] != GAME_HASH:
        raise ValueError("Unexpected Minecraft client metadata")
    game = artifact(client["url"], GAME_HASH)
    jars = [lib["downloads"]["artifact"] for lib in version["libraries"]
            if "artifact" in lib["downloads"] and ":natives-" not in lib["name"]]
    with ThreadPoolExecutor(max_workers=5) as pool:
        deps = list(pool.map(lambda item: artifact(item["url"], item["sha1"]), jars))
    return game, deps


def embedded(api, temp):
    jars = []
    with ZipFile(api) as bundle:
        for entry in bundle.namelist():
            if entry.startswith("META-INF/jars/") and entry.endswith(".jar"):
                out = temp / f"module-{len(jars)}.jar"
                out.write_bytes(bundle.read(entry))
                jars.append(out)
    if not jars:
        raise ValueError("Missing Fabric API embedded modules")
    return jars


def classpath(temp):
    print("Verifying Mojang and Fabric dependencies", flush=True)
    game, deps = minecraft()
    loader = maven("fabric-loader", "0.16.14")
    api = maven("fabric-api/fabric-api", API)
    remapper = maven("tiny-remapper", "0.10.4", "-fat")
    mappings = temp / "mappings.tiny"
    with ZipFile(maven("intermediary", MC, "-v2")) as mapping:
        mappings.write_bytes(mapping.read("mappings/mappings.tiny"))
    mapped = temp / "minecraft-intermediary.jar"
    print("Mapping official -> intermediary", flush=True)
    subprocess.run(["java", "-Xmx2g", "-cp", remapper, "net.fabricmc.tinyremapper.Main",
                    game, mapped, mappings, "official", "intermediary"], check=True)
    with ZipFile(mapped) as jar:
        for clazz in ("net/minecraft/class_310", "net/minecraft/class_3222",
                      "net/minecraft/server/MinecraftServer"):
            jar.getinfo(clazz + ".class")
    return [mapped, loader, maven("sponge-mixin","0.15.5+mixin.0.8.7"), api, *embedded(api, temp), *deps]


def compile_mod(root, temp, jars):
    sources = []
    for module in MODULES:
        found = sorted((root / module / "src/main/java").rglob("*.java"))
        if not found:
            raise ValueError(f"Missing production sources for {module}")
        sources.extend(found)
    out, empty = temp / "classes", temp / "empty"
    out.mkdir()
    empty.mkdir()
    print(f"Compiling {len(sources)} files against {len(jars)} dependencies", flush=True)
    subprocess.run([*JAVAC, "-encoding", "UTF-8", "-source", "21", "-target", "21",
                    "-proc:none", "-implicit:none", "-sourcepath", empty, "-classpath",
                    os.pathsep.join(map(str, jars)), "-d", out, *sources], check=True)
    return out


def pa_resources(root, events):
    """Keep generated files out of the source tree; validate before expanding."""
    meta = json.loads((root / "art/pa-manifest.json").read_bytes())
    names = meta["stations"]
    table = (root / "src/main/resources/assets/harmony380/pa.tsv").read_text(encoding="utf-8")
    if len(names) != 403 or table.splitlines() != [s["zh"]+"\t"+s["en"] for s in names]:
        raise ValueError("PA station index mismatch")
    known = {f"{prefix}_{i:03d}" for prefix in ("next","near") for i in range(403)} | {"safety"}
    if (meta["rate"] != 16000 or set(meta["assets"]) != known or
            any("pa."+k in events for k in known)):
        raise ValueError("PA event catalogue mismatch")
    output = {}
    combined = events.copy()
    with ZipFile(root / "art/pa-next.zip") as nxt, ZipFile(root / "art/pa-near.zip") as near:
        for bank, arrival in ((nxt, False), (near, True)):
            expected = {k+".ogg" for k in known if k.startswith("near_") == arrival}
            if len(bank.infolist()) != len(expected) or set(bank.namelist()) != expected:
                raise ValueError("Unexpected PA archive contents")
        for name in sorted(known):
            bank = near if name.startswith("near_") else nxt
            info = bank.getinfo(name+".ogg")
            row = meta["assets"][name]
            if not (4096 <= info.file_size <= 48000 and 32000 <= row["samples"] < 119200):
                raise ValueError("PA out of bounds: "+name)
            data = bank.read(info)
            if data[:4] != b"OggS" or hashlib.sha256(data).hexdigest() != row["sha256"]:
                raise ValueError("Unverified PA: "+name)
            combined["pa."+name] = {"sounds": [{"name": "harmony380:announcement/"+name, "stream": True}]}
            output["assets/harmony380/sounds/announcement/"+name+".ogg"] = data
    output["assets/harmony380/sounds.json"] = (json.dumps(combined, sort_keys=True,
        ensure_ascii=False, separators=(",",":"))+"\n").encode("utf-8")
    return output


def package_mod(root, classes):
    resources = root / "src/main/resources"
    metadata = json.loads((resources / "fabric.mod.json").read_bytes())
    version = metadata["version"]
    if not re.fullmatch("[a-zA-Z0-9.+_-]+", version) or metadata["id"] != "harmony380":
        raise ValueError("Unexpected mod metadata")
    files = {f.relative_to(classes).as_posix(): f for f in classes.rglob("*.class")}
    if not files or any(not path.startswith("rail380/") for path in files):
        raise ValueError("Classes outside the mod namespace")
    for side in ("main", "client"):
        for entry in metadata["entrypoints"][side]:
            if entry.replace(".", "/") + ".class" not in files:
                raise ValueError(f"Missing {side} entry point {entry}")
    audio = resources / "assets/harmony380"
    events = json.loads((audio / "sounds.json").read_text(encoding="utf-8"))
    manifest = json.loads((root / "art/synthetic-audio.json").read_bytes())["assets"]
    allowed = {audio / "sounds" / (name+".ogg") for name in events}
    actual = {p for p in resources.rglob("*") if p.is_file() and p.suffix.lower() in (".ogg",".wav",".mp3",".opus")}
    if set(events)!=set(manifest) or actual!=allowed:
        raise ValueError("Unexpected sound resources: regenerate the public rail sound set")
    for f in actual:
        if hashlib.sha256(f.read_bytes()).hexdigest() != manifest[f.stem]["sha256"]:
            raise ValueError("Unverified audio: "+f.name)
    for f in resources.rglob("*"):
        if f.is_file():
            if f.suffix in (".jar", ".class"):
                raise ValueError(f"Unexpected executable resource {f.name}")
            files[f.relative_to(resources).as_posix()] = f
    files.update(pa_resources(root, events))
    files["assets/harmony380/models.json"] = root / "art/models.json"
    destination = root / "build/verified"
    destination.mkdir(parents=True, exist_ok=True)
    target = destination / f"harmony380-{version}.jar"
    with NamedTemporaryFile(dir=destination, delete=False) as tmp:
        with ZipFile(tmp, "w") as jar:
            for name, path in sorted(files.items()):
                jar.writestr(ZipInfo(name), path if isinstance(path, bytes) else path.read_bytes(), compress_type=ZIP_DEFLATED)
    Path(tmp.name).replace(target)
    print(f"{hashlib.sha256(target.read_bytes()).hexdigest()}  {target}")
    return target


def main():
    version = subprocess.check_output([*JAVAC, "-version"], text=True)
    if not version.startswith("javac 21"):
        raise RuntimeError("Use JDK 21")
    with TemporaryDirectory(prefix="harmony380-") as d:
        temp = Path(d)
        classes = compile_mod(ROOT, temp, classpath(temp))
        package_mod(ROOT, classes)


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as exc:
        sys.exit(f"BUILD FAILED: Java exited with code {exc.returncode}")
    except (OSError, RuntimeError, ValueError) as exc:
        sys.exit(f"BUILD FAILED: {exc}")
