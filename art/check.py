#!/usr/bin/env python3
"""Offline mesh QA. Run after build.py; no Minecraft dependencies."""
from pathlib import Path
import json, re
from build import generate
from upholstery import INDEX, ASSETS as SHARED, fabric_uv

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
    assert models==json.loads((SHARED/'models.json').read_text())
    uvs=(SHARED/'seats.txt').read_text().splitlines()
    assert len(uvs)==len(INDEX)==32
    for row in uvs:
        tag,k,*values=row.split()
        coords=fabric_uv([tag])
        assert int(k)==INDEX[tag][1]
        assert list(map(int,values))==[q for side in ('north','south','east','up') for q in coords[side]]
    for kind,cars in models.items():
        for name,m in cars.items():
            assert 0 < len(m) < 950
            tags=[INDEX[b[6]] for b in m if b[6] in INDEX]
            assert tags==[('ABCD'.index(kind)+(4 if name=='head' else 0),k)
                          for seat in range(36 if name=='head' else 80) for k in range(4)]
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

    kit=json.loads((SHARED/'fittings.json').read_text())['kit']
    for key in ('doorL','doorR'):
        # Test both inner and outer panel faces for overlapping surface colours.
        assert not [p for p in overlaps(kit[key]) if p[2] in (0,3)],key
    print("Seat layout, atlas tags and boarding panel faces PASS")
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
    names={s.split()[0] for s in (ASSETS/'letters.txt').read_text().splitlines()}
    glyphs={s.split()[0] for s in (ASSETS/'loop_letters.txt').read_text().splitlines()}
    for asset,t in [('terminal',Terminal()),('shucheng',Terminal(shucheng=True))]:
        assert (ASSETS/(asset+'.bin')).read_bytes()==t.encode()
        solids=[b[:6] for b in t.boxes if b[7]]
        assert len(t.boxes)<=16000 and len(t.signs)<=300
        assert all(.001<min(X-x,Y-y,Z-z) for x,y,z,X,Y,Z in solids)
        assert all(all('glyph'+c in glyphs for c in key[1:]) if key.startswith('@') else key in names
                   for key,*_ in t.signs)
    from walk05 import check
    check()
