"""Regression checks for the shared cross section, UV ranges and terminal seams."""
from pathlib import Path
import math,json,struct
from track import TEX,OUT,AXIS,HALF,SLAB,module,encode

assert encode()==(OUT/'track.bin').read_bytes()
assert struct.unpack('>II',TEX.read_bytes()[16:24])==(1024,1024)
assert 12*HALF==32 and 76.5*HALF==204
assert abs(2*AXIS-.073-1.435)<1e-12
for k in range(5):
    for half,short in ((0,False),(1,False),(0,True)):
        q=module(k,half,short)
        vertices=[v for face in q for v in face]
        length=HALF/2 if short else HALF
        assert min(v[2] for v in vertices)==0 and max(v[2] for v in vertices)==length
        for x,y,z,u,v,c in vertices:
            assert all(math.isfinite(n) for n in (x,y,z,u,v)) and 0<=u<=1 and 0<=v<=1
            assert abs(x)<=1.54 and -.71<=y<=0 and 0<=c<2**24
        for edge in [0,length]:
            xs=[x for x,y,z,*_ in vertices if y==0 and z==edge]
            for s in (-1,1):
                assert any(abs(x-s*AXIS)<.03 for x in xs) or abs(min(abs(x-s*AXIS) for x in xs)-.0365)<1e-6
        if k<=2:
            # Count paired supports independently of the detail on top of them.
            assert sum(1 for a,b,c,d in q if a[1]==b[1]==SLAB and a[0]==b[0] and c[1]>SLAB)==(8 if short else 16)
from terminal import Terminal
station=Terminal()
for x,y,z,X,Y,Z,*_ in station.boxes:
    if -.32<Y and y<0 and -101<Z and z<101:
        assert not any(x<a-1 and X>a+1 for a in (-15,-10,-5)), (x,y,z,X,Y,Z)
rp=OUT.parents[4]/'bedrock/RP/models/entity'
for name in ['deck','pillar','tc_track']:
    g=json.loads((rp/(name+'.geo.json')).read_bytes())['minecraft:geometry'][0]
    assert g['description']['texture_height']==1024
    cubes=g['bones'][0]['cubes']
    for b in cubes:
        for tex in b['uv'].values():
            assert all(0<=p<=1024 and 0<=p+d<=1024 for p,d in zip(tex['uv'],tex['uv_size']))
    assert sum(1 for b in cubes if abs(b['size'][0]-16*.073)<.0001 and b['origin'][1]==-.752)==(6 if name=='tc_track' else 2)
print('Track PASS: 5 detail levels, 15 modules, 1435 mm gauge, 204 m terminal, 3 Bedrock meshes')
