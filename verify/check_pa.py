"""Check the packaged PA bank with the real Minecraft 1.21.1 JOrbis decoder."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
from zipfile import ZipFile
import build

def decode(jar, pairs):
    game, deps = build.minecraft()
    with TemporaryDirectory(prefix="h380-pa-") as directory:
        root = Path(directory)
        index = root/"samples.tsv"
        index.write_text("".join(k+"\t"+str(v)+"\n" for k,v in pairs.items()), encoding="utf-8")
        cp = os.pathsep.join(map(str,[root,game,*deps]))
        subprocess.run([*build.JAVAC,"-d",directory,"-encoding","UTF-8",
                        build.ROOT/"verify/AcousticProbe.java"],check=True,cwd=root)
        subprocess.run(["java","-Xmx640m","-cp",cp,"audio.AcousticProbe",
                        str(Path(jar).resolve()),index],check=True,cwd=root)

def main(jar):
    root=build.ROOT
    events=json.loads((root/"src/main/resources/assets/harmony380/sounds.json").read_bytes())
    resources=build.pa_resources(root,events)
    meta=json.loads((root/"art/pa-manifest.json").read_bytes())
    pairs={"assets/harmony380/sounds/announcement/"+k+".ogg":v["samples"] for k,v in meta["assets"].items()}
    with ZipFile(jar) as zip:
        if len(zip.namelist())!=len(set(zip.namelist())):
            raise ValueError("duplicate JAR entries")
        actual={p for p in zip.namelist() if p.endswith(".ogg")}
        if actual!=set(pairs)|{"assets/harmony380/sounds/"+k+".ogg" for k in events}:
            raise ValueError("unexpected sound data in JAR")
        for path,data in resources.items():
            if zip.read(path)!=data:
                raise ValueError("mismatched asset: "+path)
        base=json.loads((root/"art/synthetic-audio.json").read_bytes())["assets"]
        for k in events:
            if hashlib.sha256(zip.read("assets/harmony380/sounds/"+k+".ogg")).hexdigest()!=base[k]["sha256"]:
                raise ValueError("base asset mismatch: "+k)
        print("Verified 82 + 807 sounds; SHA-256 "+hashlib.sha256(jar.read_bytes()).hexdigest(),flush=True)
    decode(jar,pairs)

if __name__=="__main__":
    main(Path(sys.argv[1]))
