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
            assert max(box[5] for box in m) == 12.55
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
