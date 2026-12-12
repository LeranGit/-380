"""Verify the shared geometry, packaged door markings, guide paths and textures.
Run from the repository root after both packages have been built. Needs Node.
"""
from collections import Counter
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
import json
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'art'))
from terminal import Terminal, F
from station import panels
from walk05 import read_solids, platform_one, walk

def check():
    assets = ROOT / 'src/main/resources/assets/harmony380'
    version = json.loads((ROOT/'src/main/resources/fabric.mod.json').read_text())['version']
    downloads = ROOT / 'downloads'
    t = Terminal()
    # Keep the fixed, local axes in sync between the two surfaces. A passenger
    # looking at P2 reads numbers in the other direction. Its door grid is scenery.
    with ZipFile(downloads/f'harmony380-{version}.jar') as jar:
        assert jar.testzip() is None
        for name in ('letters.txt', 'fittings.json', 'terminal.bin'):
            assert jar.read('assets/harmony380/'+name)==(assets/name).read_bytes()
        assert jar.read('assets/harmony380/terminal.bin')==t.encode()
    for side in (2,-2):
        expected = [(f'tcMark{8-i if side==2 else i+1}',round((i-3.5)*25.5+d*11.18,3))
                    for i in range(8) for d in (-1,1) if 0<=i+d<8]
        actual = [(key,round(z,3)) for key,x,y,z,w,h,c,s,r in t.signs if key.startswith('tcMark') and s==side]
        assert len(actual)==len(expected)==14 and actual==expected
    signs=Counter(x[0] for x in t.signs)
    assert signs['tcBoard']==5 and signs['tcP1']==signs['tcP2']==4
    assert set(signs)<=set(panels(True))
    print('14 door centres, 14 opposite markers, 8 platform displays and 5 board-state cells PASS')
    source = (ROOT / 'art/scene.html').read_text('utf-8')
    code = source[source.index('const F=1.11'):source.index('const walk=')]
    paths = json.loads(subprocess.check_output(['node','-e',code+'\nconsole.log(JSON.stringify(paths))']))
    solids = read_solids(t.encode())+list(platform_one())
    count=0
    assert len(paths)==5
    for path in paths:
        assert all(b[0]>a[0] for a,b in zip(path,path[1:]))
        n,rise=walk(solids,[tuple(v[1:4]) for v in path])
        count+=n
        assert rise<=.25001
    print(f'All {len(paths)} viewer paths, {count} samples PASS')
    with ZipFile(downloads/f'Harmony380-Bedrock-{version}.mcaddon') as z:
        assert z.testzip() is None
        for fn in z.namelist():
            with ZipFile(BytesIO(z.read(fn))) as pack:
                assert pack.testzip() is None
                manifest=json.loads(pack.read('manifest.json'))
                assert manifest['header']['version']==[int(v) for v in version.split('-')[0].split('.')]
                for name in pack.namelist():
                    folder=fn.split('-')[-1].split('.')[0]
                    assert pack.read(name)==(ROOT/'bedrock'/folder/name).read_bytes(),name
                    if not name.endswith('.geo.json'):continue
                    geo=json.loads(pack.read(name))['minecraft:geometry'][0]
                    desc=geo['description']
                    for bone in geo['bones']:
                        for cube in bone.get('cubes',[]):
                            assert min(cube['size'])>0
                            for face in cube['uv'].values():
                                for i,dim in enumerate(('texture_width','texture_height')):
                                    v=face['uv'][i]
                                    w=face['uv_size'][i]
                                    assert 0<=v<=desc[dim] and 0<=v+w<=desc[dim],(name,dim,face)
    print('Bedrock pack content, manifests and all texture bounds PASS')

if __name__=='__main__':check()
