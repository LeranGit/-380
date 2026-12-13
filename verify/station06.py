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
from terminal import Terminal, F, L
from egress import EXIT_Z, GATES_X
from station import panels
from walk05 import read_solids, platform_one, walk, Blocked

def check():
    assets = ROOT / 'src/main/resources/assets/harmony380'
    version = json.loads((ROOT/'src/main/resources/fabric.mod.json').read_text())['version']
    downloads = ROOT / "build/verified"
    bedrock = downloads / "Harmony380-Bedrock-0.8.8-legacy-synth.mcaddon"
    bed_version = json.loads((ROOT/"bedrock/BP/manifest.json").read_bytes())["header"]["version"]
    t = Terminal()
    # Keep the fixed, local axes in sync between the two surfaces. A passenger
    # looking at P2 reads numbers in the other direction. Its door grid is scenery.
    with ZipFile(downloads/f'harmony380-{version}.jar') as jar:
        assert jar.testzip() is None
        for name in ('letters.txt', 'fittings.json', 'terminal.bin', 'seats.txt', 'cabin.txt', 'textures/cabin.png', 'textures/seats.png'):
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
    assert len(paths)==6
    # Look into the station from the square (-X). Camera-left is +Z.
    assert signs['tcoutMain']==1 and signs['tcdown']==2
    _,x,y,z,w,h,_,side,_=next(v for v in t.signs if v[0]=='tcoutMain')
    assert x>=107 and side==1 and z==EXIT_Z and z-w/2>0
    assert L+1.8<y-h/2<y+h/2<F
    for start,path in zip((12.5,-21),paths[-2:]):
        assert path[0][1:4]==[start,F,0]
        assert all(p[2]==L for p in path[3:])
        assert path[-1][1]>107 and path[-1][3]==z
    for i in range(-2,3):
        lane=[(x,L,z+i*1.38) for x in (70,80)]
        for coords in (lane,lane[::-1]):
            _,step=walk(solids,coords)
            assert step<.00001
    for offset in (-3,0,3):
        try:
            walk(solids,[(109,L,-z+offset),(105,L,-z+offset)])
        except Blocked as exc:
            assert 'Collision' in str(exc)
        else:
            raise AssertionError('The former right-hand exit still opens')
    print('Left 1F portal, five level lanes in both directions and sealed old opening PASS')
    for path in paths:
        assert all(b[0]>a[0] for a,b in zip(path,path[1:]))
        n,rise=walk(solids,[tuple(v[1:4]) for v in path])
        count+=n
        assert rise<=.25001
    print(f'All {len(paths)} viewer paths, {count} samples PASS')
    with ZipFile(bedrock) as z:
        assert z.testzip() is None
        for fn in z.namelist():
            with ZipFile(BytesIO(z.read(fn))) as pack:
                assert pack.testzip() is None
                manifest=json.loads(pack.read('manifest.json'))
                assert manifest['header']['version']==bed_version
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
    from PIL import Image
    with ZipFile(bedrock) as z:
        with ZipFile(BytesIO(z.read('Harmony380-BP.mcpack'))) as bp:
            assert 'scripts/water.js' in bp.namelist()
        with ZipFile(BytesIO(z.read('Harmony380-RP.mcpack'))) as rp:
            fabric=Image.open(assets/'textures/seats.png').convert('RGB').tobytes()
            cabin=Image.open(assets/'textures/cabin.png').convert('RGB').crop((0,0,1024,496)).tobytes()
            for sheet in ('carriage','cab_a','cab_b','cab_c','cab_d'):
                atlas=Image.open(BytesIO(rp.read('textures/entity/'+sheet+'.png'))).convert('RGB')
                assert atlas.size==(1024,2048)
                assert atlas.crop((0,512,1024,1536)).tobytes()==fabric
                assert atlas.crop((0,1536,1024,2032)).tobytes()==cabin
    print('Bedrock pack content, manifests, matching textures and all bounds PASS')

if __name__=='__main__':check()
