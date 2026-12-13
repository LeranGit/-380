"""Exercise the packaged server exchange with Minecraft potion registries and real inventory stacks.

Run after verify/build.py. Use --mc 1.21 for the earlier production ABI.
"""
import argparse
import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory

import build
import compat


def verify(root, temp, dependencies):
    metadata = json.loads((root / 'src/main/resources/fabric.mod.json').read_bytes())
    jar = root / 'build/verified' / f"harmony380-{metadata['version']}.jar"
    if not jar.exists():
        raise SystemExit('Run python3 verify/build.py first')
    cp = os.pathsep.join(map(str, [temp, jar, *dependencies]))
    test = Path(__file__).with_name('TapInventory.java')
    subprocess.run([*build.JAVAC, '-proc:none', '-encoding', 'UTF-8', '-d', temp, '-cp', cp, test], check=True)
    subprocess.run(['java', '-Xmx384m', '-XX:ActiveProcessorCount=2', '-cp', cp, 'rail380.server.TapInventory'],
                   cwd=temp, check=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mc', default='1.21.1', choices=['1.21', '1.21.1'])
    if parser.parse_args().mc == '1.21':
        compat.configure()
    with TemporaryDirectory(prefix='h380-taps-') as d:
        temp = Path(d)
        verify(build.ROOT, temp, build.classpath(temp))
