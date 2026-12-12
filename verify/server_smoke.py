#!/usr/bin/env python3
"""Load the mod with Fabric's dedicated server entrypoint, stopping at the EULA gate."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory

import build

# https://meta.fabricmc.net/v2/versions/loader/1.21.1/0.16.14/server/json
LIBRARIES = {
    "org.ow2.asm:asm:9.8": "876eab6a83daecad5ca67eb9fcabb063c97b5aeb8cf1fca7a989ecde17522051",
    "org.ow2.asm:asm-analysis:9.8": "e640732fbcd3c6271925a504f125e38384688f4dfbbf92c8622dfcee0d09edb9",
    "org.ow2.asm:asm-commons:9.8": "3301a1c1cb4c59fcc5292648dac1d7c5aed4c0f067dfbe88873b8cdfe77404f4",
    "org.ow2.asm:asm-tree:9.8": "14b7880cb7c85eed101e2710432fc3ffb83275532a6a894dc4c4095d49ad59f1",
    "org.ow2.asm:asm-util:9.8": "8ba0460ecb28fd0e2980e5f3ef3433a513a457bc077f81a53bdc75b587a08d15",
    "net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7": "01dd2b778ed5283bce6b6b07d9690d86d956b17a7103efafad47073db1599584",
    "net.fabricmc:intermediary:1.21.1": "6059157dfb4a536ec151697004f74f6004b7d346b289c2f89849e0e585aa36fa",
    "net.fabricmc:fabric-loader:0.16.14": build.FABRIC_HASHES["fabric-loader-0.16.14.jar"],
}


def dependencies():
    for identifier, digest in LIBRARIES.items():
        group, name, version = identifier.split(":")
        path = f"{group.replace('.', '/')}/{name}/{version}/{name}-{version}.jar"
        yield build.artifact("https://maven.fabricmc.net/" + path, digest)


def run(work, jar, version):
    meta = json.loads(build.artifact(build.VERSION_URL, build.VERSION_HASH, ".json").read_bytes())
    server = meta["downloads"]["server"]
    jars = [*dependencies(), build.artifact(server["url"], server["sha1"])]
    mods = work / "mods"
    mods.mkdir()
    shutil.copyfile(build.maven("fabric-api/fabric-api", build.API), mods / "fabric-api.jar")
    shutil.copyfile(jar, mods / "harmony380.jar")
    print("Testing SHA-256", hashlib.sha256((mods / "harmony380.jar").read_bytes()).hexdigest(), flush=True)
    eula = work / "eula.txt"
    eula.write_text("eula=false\n", encoding="ascii")
    (work / "server.properties").write_text("server-ip=127.0.0.1\n", encoding="ascii")
    result = subprocess.run([
        "java", "-Xmx2g", "-Djava.awt.headless=true", "-Xlog:class+load=info:file=classes.log",
        "-cp", os.pathsep.join(map(str, jars)), "net.fabricmc.loader.impl.launch.knot.KnotServer",
        "nogui"], cwd=work, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        encoding="utf-8", errors="replace", timeout=180)
    logs = result.stdout
    if (result.returncode or "/ERROR]" in logs or f"harmony380 {version}" not in logs
            or "agree to the EULA" not in logs):
        print(logs, end="")
        raise RuntimeError("Unexpected result: mod listing or normal EULA stop missing")
    for line in logs.splitlines():
        if any(s in line for s in ("Loading Minecraft", "- fabric-api ", "- harmony380 ", "agree to the EULA", "/WARN]")):
            print(line.strip())
    if (work / "world").exists() or eula.read_text(encoding="ascii").strip() != "eula=false":
        raise RuntimeError("Unexpected server state")
    classes = (work / "classes.log").read_text(encoding="utf-8", errors="replace")
    for name in ("rail380.server.Harmony", "rail380.wire.Link"):
        if f"] {name} source:" not in classes:
            raise RuntimeError(f"Class not observed before EULA stop: {name}")
        print("Observed", name)
    print("PASS: Loader reached the expected EULA stop. No world was started.")


if __name__ == "__main__":
    version = json.loads((build.ROOT / "src/main/resources/fabric.mod.json").read_bytes())["version"]
    jar = build.ROOT / f"build/verified/harmony380-{version}.jar"
    if not jar.is_file():
        sys.exit("Run python3 verify/build.py first")
    with TemporaryDirectory(prefix="harmony380-server-") as tmp:
        run(Path(tmp), jar, version)
