"""Exercise the real mod through /h380 classic a (/h380 demo a in 0.8.9) in an isolated 1.21.1 GameTest.
Default: assert the corrected behavior. --observe old.jar: print the diagnostic
scenario for a locally supplied 0.8.9-alpha.18 baseline without fix assertions.
A disposable headless Fabric GameTest is used; no client profile or world is read.
"""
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

PROBE = Path(__file__).resolve().parent / 'clearance'
GT = '2.0.5+6fc22b9919'
HASH = '8d7efad10a5ed4c5eec43f134f9e441f0d09ca6c442ee67f16ee18b054a5f6b4'


def run(work, jar, observe):
    print("Testing", jar.name, hashlib.sha256(jar.read_bytes()).hexdigest(), flush=True)
    meta = json.loads(build.artifact(build.VERSION_URL, build.VERSION_HASH, '.json').read_bytes())
    server = meta['downloads']['server']
    server_cp = [*server_smoke.dependencies(), build.artifact(server['url'], server['sha1'])]
    test_api = build.artifact(f"{build.FABRIC}/fabric-api/fabric-gametest-api-v1/{GT}/fabric-gametest-api-v1-{GT}.jar", HASH)
    mods, classes = work/'mods', work/'probe'
    mods.mkdir()
    classes.mkdir()
    shutil.copyfile(build.maven('fabric-api/fabric-api', build.API), mods/'fabric-api.jar')
    shutil.copyfile(jar, mods/'harmony380.jar')
    shutil.copyfile(test_api, mods/'fabric-gametest-api.jar')
    java = work/'Probe.java'
    shutil.copyfile(PROBE/('Observation.java.template' if observe else 'Probe.java'), java)
    cp = os.pathsep.join(map(str, [jar, test_api, *build.classpath(work)]))
    subprocess.run([*build.JAVAC, '-encoding', 'UTF-8', '-proc:none', '-cp', cp,
                    '-d', classes, java], check=True)
    with ZipFile(mods/'h380check.jar', 'w') as out:
        out.write(PROBE/'fabric.mod.json', 'fabric.mod.json')
        for file in classes.rglob('*.class'):
            out.write(file, file.relative_to(classes))
    eula = work/'eula.txt'
    eula.write_text('eula=false\n',encoding='ascii')
    (work/'server.properties').write_text(
        'server-ip=127.0.0.1\nview-distance=6\nsimulation-distance=4\n', encoding='ascii')
    report = work/'results.xml'
    proc = subprocess.run(['java', '-XX:ActiveProcessorCount=4', '-Xmx2100m',
        '-Djava.awt.headless=true', '-Dfabric-api.gametest',
        f'-Dfabric-api.gametest.report-file={report}', '-cp',
        os.pathsep.join(map(str,server_cp)), 'net.fabricmc.loader.impl.launch.knot.KnotServer',
        'nogui'], cwd=work, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        encoding='utf-8', errors='replace', timeout=300)
    for line in proc.stdout.splitlines():
        if 'H380CHECK ' in line:
            print(line.split('H380CHECK ', 1)[-1])
    marker = ' DONE' if observe else ' PASS: AIR + STONE'
    if proc.returncode or marker not in proc.stdout or not report.is_file():
        print('\n'.join(proc.stdout.splitlines()[-60:]))
        raise RuntimeError('GameTest did not complete')
    result = ET.parse(report)
    if (len(result.findall(".//testcase[@name='probe.probe']")) != 1 or
            any(result.findall(f'.//{name}') for name in ('failure','error','skipped')) or
            eula.read_text(encoding='ascii').strip() != 'eula=false'):
        raise RuntimeError(report.read_text())
    print('OBSERVATION FINISHED' if observe else 'GAME CLEARANCE PASS')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--observe', type=Path, help='Original 0.8.9 JAR (observation only)')
    args = parser.parse_args()
    version = json.loads((build.ROOT/'src/main/resources/fabric.mod.json').read_bytes())['version']
    jar = args.observe or build.ROOT/f'build/verified/harmony380-{version}.jar'
    if not jar.is_file():
        raise SystemExit('Run python3 verify/build.py first')
    with tempfile.TemporaryDirectory(prefix='h380-clearance-') as temp:
        run(Path(temp), jar.resolve(), args.observe is not None)
