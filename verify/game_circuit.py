#!/usr/bin/env python3
"""Compile or run the real Harmony380 ring GameTest in a disposable local world."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from xml.etree import ElementTree as ET
from zipfile import ZipFile

import build
import server_smoke

HERE = Path(__file__).resolve().parent
GT = "2.0.5+6fc22b9919"
HASH = "8d7efad10a5ed4c5eec43f134f9e441f0d09ca6c442ee67f16ee18b054a5f6b4"


def sha(path, expected):
    found = hashlib.sha256(path.read_bytes()).hexdigest()
    if found != expected:
        raise RuntimeError(f"Unexpected {path.name} digest: {found}")
    return path


def cache_dependencies(root):
    p = root / "cp"
    if not p.is_file() or not (root/"cps").is_file():
        return None
    comp = p.read_text().strip().split(os.pathsep)
    server = (root/"cps").read_text().strip().split(os.pathsep)
    if not all(Path(f).is_file() for f in comp+server):
        return None
    api_hash = build.FABRIC_HASHES[f"fabric-api-{build.API}.jar"]
    module = sha(root/"deps/tests.jar", HASH)
    api = sha(root/f".cache/harmony380/{build.MC}/{api_hash}.jar", api_hash)
    return comp, server, api, module


def run(work, artifact, deps, compile_only, processors, timeout, scenario, ride):
    # Fast GameTests generate & save 66 km of terrain in a few minutes.
    # Don't let the south-end pass inherit the north-end JVM's write backlog.
    if ride=="turns":
        for direction in ("north","south"):
            dest=work/direction
            dest.mkdir()
            run(dest,artifact,deps,compile_only,processors,timeout,scenario,direction)
        return
    tag="H380"+scenario.upper()+" "
    verdict="PASS ALL TICKETS:" if scenario=="ticket" else "PASS ALL:"
    print("Testing", artifact.name, hashlib.sha256(artifact.read_bytes()).hexdigest(), flush=True)
    mods, classes = work/"mods", work/"probe"
    mods.mkdir()
    classes.mkdir()
    cached = cache_dependencies(deps) if deps else None
    if cached is None:
        meta = json.loads(build.artifact(build.VERSION_URL, build.VERSION_HASH, ".json").read_bytes())
        server = meta["downloads"]["server"]
        launch = [*server_smoke.dependencies(), build.artifact(server["url"], server["sha1"])]
        api = build.maven("fabric-api/fabric-api",build.API)
        module = build.artifact(f"{build.FABRIC}/fabric-api/fabric-gametest-api-v1/{GT}/fabric-gametest-api-v1-{GT}.jar",HASH)
        compile_cp = build.classpath(work)
    else:
        compile_cp,launch,api,module=cached
    shutil.copyfile(api,mods/"fabric-api.jar")
    shutil.copyfile(artifact,mods/"harmony380.jar")
    shutil.copyfile(module,mods/"fabric-gametest-api.jar")
    cp = os.pathsep.join(map(str,[artifact,module,*compile_cp]))
    subprocess.run([*build.JAVAC,"-encoding","UTF-8","-proc:none","-cp",cp,"-d",str(classes),
                    str(HERE/scenario/"Probe.java")],check=True)
    with ZipFile(mods/f"h380{scenario}check.jar","w") as z:
        z.writestr("fabric.mod.json",json.dumps({
          "schemaVersion":1,"id":f"h380{scenario}check","version":"1.0","name":f"Harmony380 {scenario} GameTest",
          "environment":"server","entrypoints":{"fabric-gametest":[f"{scenario}check.Probe"]},
          "depends":{"harmony380":"*","fabric-gametest-api-v1":"*"}}))
        for path in classes.rglob("*.class"):
            z.write(path,path.relative_to(classes))
    if compile_only:
        print(f"{scenario.upper()} PROBE COMPILED; SERVER NOT STARTED");return
    eula=work/"eula.txt"
    eula.write_text("eula=false\n",encoding="ascii")
    (work/"server.properties").write_text(
        "server-ip=127.0.0.1\nserver-port=0\nview-distance=5\nsimulation-distance=4\n",
        encoding="ascii")
    report=work/"results.xml"
    log=work/"run.log"
    with log.open("w",encoding="utf-8") as result:
        proc=subprocess.run(["java",f"-XX:ActiveProcessorCount={processors}","-Xmx3000m" if ride in ("north","south") else "-Xmx2100m","-Djava.awt.headless=true",
          "-Dfabric-api.gametest",f"-Dh380.test.ride={ride}",f"-Dfabric-api.gametest.report-file={report}",
          "-cp",os.pathsep.join(map(str,launch)),"net.fabricmc.loader.impl.launch.knot.KnotServer","nogui"],
          cwd=work,stdout=result,stderr=subprocess.STDOUT,timeout=timeout)
    text=log.read_text(encoding="utf-8",errors="replace")
    for line in text.splitlines():
        if tag in line:
            print(line.split(tag,1)[1])
    if proc.returncode or verdict not in text or not report.is_file():
        print("\n".join(text.splitlines()[-85:]))
        if report.is_file():print(report.read_text(errors="replace")[:3500])
        raise RuntimeError(f"{scenario} GameTest did not finish: {proc.returncode}")
    xml=ET.parse(report)
    if len(xml.findall(".//testcase"))!=1 or any(xml.findall(f".//{key}") for key in ("error","failure","skipped")):
        raise RuntimeError(report.read_text())
    if eula.read_text(encoding="ascii").strip()!="eula=false":
        raise RuntimeError("Unexpected EULA state")
    print(f"FABRIC {scenario.upper()} GAMETEST PASS")


def main(scenario="circuit"):
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("jar",type=Path,help="The built circuit release jar, not an ordinary legacy build.")
    p.add_argument("--deps-root",type=Path,help="Trusted local offline build cache with cp, cps and deps/tests.jar (optional).")
    p.add_argument("--out",type=Path,help="An empty/new directory for isolated logs and world (otherwise ephemeral).")
    p.add_argument("--compile-only",action="store_true")
    p.add_argument("--processors",type=int,choices=(2,3,4),default=2)
    p.add_argument("--timeout",type=int,default=330)
    if scenario=="ticket":
        p.add_argument("--turns",action="store_true",help="Ride each entire return curve at the two end stations, no timetable jumps during either ride.")
        p.add_argument("--ride",action="store_true",help="Ride the whole first leg in real server ticks; allow extra world generation time.")
        p.add_argument("--starve",action="store_true",help="Stress: park the game thread for every tick rather than serving normal idle tasks.")
        p.add_argument("--realtime",action="store_true",help="As --ride, with the riding leg paced to at most 20 ticks per second.")
    args=p.parse_args()
    ride = "turns" if getattr(args,"turns",False) else "paced" if getattr(args,"realtime",False) else "starve" if getattr(args,"starve",False) else "fast" if getattr(args,"ride",False) else "short"
    if not args.jar.is_file():p.error("built jar does not exist")
    if args.out:
        args.out.mkdir(parents=True,exist_ok=True)
        if any(args.out.iterdir()):p.error("output directory must be empty")
        run(args.out.resolve(),args.jar.resolve(),args.deps_root.resolve() if args.deps_root else None,args.compile_only,args.processors,args.timeout,scenario,ride)
    else:
        with tempfile.TemporaryDirectory(prefix=f"h380-{scenario}-") as d:
            run(Path(d),args.jar.resolve(),args.deps_root.resolve() if args.deps_root else None,args.compile_only,args.processors,args.timeout,scenario,ride)


if __name__=="__main__":
    main()
