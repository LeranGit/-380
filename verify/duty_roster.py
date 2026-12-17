#!/usr/bin/env python3
"""Audit staff positions using production Minecraft collision, not a game session."""
import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import build
root=build.ROOT
version=json.loads((root/'src/main/resources/fabric.mod.json').read_bytes())['version']
jar=root/f'build/verified/harmony380-{version}.jar'
if not jar.is_file():
    raise SystemExit('Run python3 -B verify/build.py first')
with TemporaryDirectory(prefix='h380-duty-') as d:
    tmp=Path(d)
    cp=os.pathsep.join(map(str,[tmp,jar,*build.classpath(tmp)]))
    subprocess.run([*build.JAVAC,'-proc:none','-encoding','UTF-8','-cp',cp,'-d',tmp,Path(__file__).with_name('DutyRosterFit.java')],check=True)
    subprocess.run(['java','-Xmx390m','-cp',cp,'DutyRosterFit'],check=True)

