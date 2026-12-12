#!/usr/bin/env python3
"""Offline mesh QA. Run after build.py; no Minecraft dependencies."""
from pathlib import Path
import json, re
from build import generate

def components(mesh):
    parts=[{i} for i in range(len(mesh))]
    for i,a in enumerate(mesh):
        for j,b in enumerate(mesh[:i]):
            dims=[min(a[k+3],b[k+3])-max(a[k],b[k]) for k in range(3)]
            if min(dims)<0 or sum(d>0 for d in dims)<2: continue
            if parts[i] is not parts[j]:
                p=parts[i]|parts[j]
                for n in p: parts[n]=p
    return {tuple(sorted(i)) for i in parts}

def overlaps(mesh):
    for i,a in enumerate(mesh):
        for j,b in enumerate(mesh[:i]):
            if a[6]==b[6]:continue
            for d in range(6):
                if a[d]!=b[d]:continue
                if all(min(a[k+3],b[k+3])-max(a[k],b[k])>0 for k in range(3) if k!=d%3):
                    yield a,b,d

if __name__=='__main__':
    base=Path(__file__).parent
    models=json.loads((base/'models.json').read_text())
    assert models==generate()
    for kind,cars in models.items():
        for name,m in cars.items():
            assert 0 < len(m) < 950
            assert len(components(m))==1, (kind,name, 'disconnected components')
            assert not list(overlaps(m)), (kind,name,'coplanar faces of different colours')
            assert max(box[5] for box in m) == 12.55 if name!="head" else 6 < max(box[5] for box in m)<9
            assert min(box[2] for box in m) == -12.55
            assert max(box[4] for box in m) == (5.582 if name=='pantograph' else 3.872)
            assert min(box[1] for box in m)==0
            for x,y,z,X,Y,Z,color in m:
                assert -1.70 <= x < X <= 1.70 and y<Y and z<Z
                assert re.fullmatch('[a-f0-9]{6}', color)
                # Check for seats/walls intersecting the passenger in the aisle.
                l,r=(-.35,.35) if name=='head' else (-.54,.15)
                assert x>=r or X<=l or z>=.35 or Z<=-.35 or Y<=1.12 or y>=3.08
                for d in ([-11.18] if name=='head' else [-11.18,11.18]):
                    assert X<=1.35 and x>=-1.35 or Z<=d-.60 or z>=d+.60 or Y<=1.112 or y>=3.25
                # A clear 0.94 m wide band, starting at eye level in the cab.
                if name=='head':
                    assert x>=.47 or X<=-.47 or Z<=4.4 or Y<=2.41 or y>=3.00
            print(f'{kind} {name:11s} {len(m):3d} boxes    PASS')

    from terminal import Terminal
    from nose import Skin,ASSETS,encode
    from contextlib import redirect_stdout
    import io
    with redirect_stdout(io.StringIO()):
        assert (ASSETS/'nose.bin').read_bytes()==encode()
    for family in 'ABCD':
        for detailed in (True,False):
            faces=Skin(family,detailed).faces
            assert len(faces)<(4700 if detailed else 800)
            pts=[p for q,c,t in faces for p in q]
            assert max(abs(x) for x,y,z in pts)<=1.702 and 12.55<=max(z for x,y,z in pts)<=12.56
            assert min(y for x,y,z in pts)>0 and max(y for x,y,z in pts)<3.75
            assert {t for q,c,t in faces}=={0,1,2,3}
    print("Curved shell: 4 families, near and far data, nose envelope, lamp and glass channels PASS")
    t=Terminal()
    assert (ASSETS/'terminal.bin').read_bytes()==t.encode()
    solids=[b[:6] for b in t.boxes if b[7]]
    assert len(t.boxes)<6800 and len(solids)<1350
    assert all(.001<min(X-x,Y-y,Z-z) for x,y,z,X,Y,Z in solids)
    names={s.split()[0] for s in (ASSETS/'letters.txt').read_text().splitlines()}
    assert all(sign[0] in names for sign in t.signs)
    # Sweep a standing player's width and head clearance over the stairs and landings.
    def walk(points):
        floor=points[0][1]
        steps=0
        for a,b in zip(points,points[1:]):
            count=max(1,round(10*max(abs(a[0]-b[0]),abs(a[2]-b[2]))))
            for i in range(count+1):
                x,z=[a[j]+(b[j]-a[j])*i/count for j in (0,2)]
                blocks=[(lo,hi) for u,lo,v,U,hi,V in solids if u<x+.299 and U>x-.299 and v<z+.299 and V>z-.299]
                candidates=[hi for lo,hi in blocks if floor-.55<=hi<=floor+.55]
                assert candidates,(x,floor,z,'no support')
                floor=max(candidates)
                assert not any(lo<floor+1.8 and hi>floor+.001 for lo,hi in blocks),(x,floor,z,'obstruction')
                steps+=1
            assert abs(floor-b[1])<.3,(b,floor)
        return steps
    def path(seq):return [(x,h,z) for x,z,h in seq]
    f,u,l=1.11,8.61,-4.39
    n=walk(path([(167,6,l),(166,30,l),(119,30,l),(94,30,f),(93,0,f),(64,0,f),(64,22,f),
        (46,22,u),(46,1,u),(26,1,u),(17,.845,u),(12.5,.845,u),(12.5,21,f),(8.96,21,f),
        (8.96,0,f),(12.5,0,f),(12.5,-20,l),(111,-20,l)]))
    n+=walk(path([(12.5,0,u),(-21,0,u),(-21,21,f),(-25,21,f),(-25,0,f),(-21,0,f),(-21,-20,l),(107,-20,l)]))
    print('Terminal:',len(t.boxes),'pieces,',len(solids),'solids,',n,'walking samples PASS')
