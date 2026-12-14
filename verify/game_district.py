#!/usr/bin/env python3
"""Station districts: full isolated Fabric GameTest or no-world Mojang collision mode."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile

import build
from game_circuit import main, HERE


def voxel(work, artifact, processors, timeout):
    work.mkdir(parents=True,exist_ok=True)
    classes=work/"voxel-classes"
    classes.mkdir()
    jars=build.classpath(work)
    cp=os.pathsep.join(map(str,[classes,artifact,*jars]))
    print("Testing",artifact.name,hashlib.sha256(artifact.read_bytes()).hexdigest(),flush=True)
    subprocess.run([*build.JAVAC,"-encoding","UTF-8","-proc:none","-cp",cp,"-d",str(classes),
                    str(HERE/"VoxelWalk.java"),str(HERE/"district/DistrictVoxel.java")],check=True)
    subprocess.run(["java",f"-XX:ActiveProcessorCount={processors}","-Xmx750m","-cp",cp,"DistrictVoxel"],
                   check=True,timeout=timeout)


if __name__ == "__main__":
    if "--voxel-only" not in sys.argv:
        main("district")
    else:
        p=argparse.ArgumentParser(description=__doc__)
        p.add_argument("jar",type=Path)
        p.add_argument("--out",type=Path)
        p.add_argument("--voxel-only",action="store_true")
        p.add_argument("--processors",type=int,default=2,choices=(2,3,4))
        p.add_argument("--timeout",type=int,default=640)
        a=p.parse_args()
        if a.out:
            voxel(a.out.resolve(),a.jar.resolve(),a.processors,a.timeout)
        else:
            with tempfile.TemporaryDirectory(prefix="h380-district-voxel-") as tmp:
                voxel(Path(tmp),a.jar.resolve(),a.processors,a.timeout)
