"""A/B test one variable. Compile the fixed-lookahead control in a throwaway directory."""
import json
import os
import re
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[1]
VERSION = json.loads((ROOT/'src/main/resources/fabric.mod.json').read_bytes())['version']
JAR = ROOT/f'build/verified/harmony380-{VERSION}.jar'

def main():
    src = (ROOT/'src/main/java/rail380/app/Corridor.java').read_text(encoding='utf8')
    target = 'Math.max(1.35,observedTicks*.0575)'
    if src.count(target) != 1:
        raise RuntimeError("Update the control variant after changing the lookahead policy")
    with TemporaryDirectory() as tmp:
        folder = Path(tmp)
        control = folder / 'Corridor.java'
        control.write_text(src.replace(target, '1.35'), encoding='utf8')
        # Both variants use the same Trial, Service, Pilot, geometry and simulated chunk loader.
        trial = ROOT/'tests/rail380/test/Trial.java'
        subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8',
                        '-cp',JAR,'-d',tmp,trial,control], check=True)
        results = {}
        for label, paths in [('fixed',[tmp,str(JAR)]), ('adaptive',[str(JAR),tmp])]:
            cmd = ['java','-cp',os.pathsep.join(paths),'rail380.test.Trial']
            output = subprocess.check_output(cmd,encoding='utf-8')
            for line in output.splitlines():
                if not line.startswith('chunks '):
                    continue
                print(label, line)
                m = re.search(r'curve=(\w+) load=(\d+)t .* hold=(\d+)t',line)
                curve,lag,wait = m.groups()
                results[label,curve,int(lag)] = int(wait)
        for shape in ['false','true']:
            assert results['adaptive',shape,60] < results['fixed',shape,60]
        assert len(results)==12

if __name__ == '__main__':
    main()
