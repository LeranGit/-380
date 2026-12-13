#!/usr/bin/env python3
"""Validate the packaged mod against Minecraft collision primitives.

Run after verify/build.py. The --mc option selects the 1.21 or 1.21.1
dependency set. No game, graphical context, world or account required.
"""
import argparse
import json
import os
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory

import build
import compat


def paths(root):
    sys.path.insert(0, str(root / 'art'))
    if (root / 'art/walk06.py').exists():
        from walk06 import routes, F, U
    else:
        from walk05 import routes, F, U

    for name, points in routes():
        yield 'walk', name, points
    for y in (F, U):
        for i in range(-3, 4):
            z = 1.56*i
            yield 'walk', f'gate_{y}_{i}', [(26,y,0), (26,y,z), (20.3,y,z), (20.3,y,0), (17,y,0)]
    for i in range(8):
        for side in (-1, 1):
            if i == 0 and side < 0 or i == 7 and side > 0:
                continue
            z = (i-3.5)*25.5 + side*11.18
            leg = [(4.5,F,0), (4.5,F,z), (1.84,F,z)]
            yield 'open', f'open_{i}_{side}', leg
            yield 'block', f'shut_{i}_{side}', leg[-2:]


def verify(root, temp, dependencies):
    metadata = json.loads((root / 'src/main/resources/fabric.mod.json').read_bytes())
    jar = root / 'build/verified' / f"harmony380-{metadata['version']}.jar"
    if not jar.exists():
        raise SystemExit('Run python3 verify/build.py first')
    routes = temp / 'paths.tsv'
    with routes.open('w', encoding='utf-8') as f:
        for kind, name, points in paths(root):
            values = [','.join(map(str, point)) for point in points]
            print(kind, name, *values, file=f, sep='\t')
    cp = os.pathsep.join(map(str, [temp, jar, *dependencies]))
    test = Path(__file__).with_name('VoxelWalk.java')
    train = test.with_name('TrainContact.java')
    subprocess.run([*build.JAVAC, '-proc:none', '-encoding', 'UTF-8', '-d', temp, '-cp', cp, test, train, test.with_name("Quality.java"), test.with_name("Contact.java")], check=True)
    subprocess.run(['java', '-Xmx400m', '-cp', cp, 'VoxelWalk', routes], check=True)
    for name in ['TrainContact', 'Quality', 'Contact']:
        subprocess.run(['java', '-Xmx560m', '-cp', cp, 'rail380.server.'+name], check=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mc', default='1.21.1', choices=['1.21', '1.21.1'])
    if parser.parse_args().mc == '1.21':
        compat.configure()
    with TemporaryDirectory(prefix='h380-walk-') as d:
        temp = Path(d)
        verify(build.ROOT, temp, build.classpath(temp))
