#!/usr/bin/env python3
"""Rebuild only the visual rail-side facade patch.

Source of truth for collision, construction and reachability remains the
unaltered terminal.bin/shucheng.bin/anqing.bin. The sidecar names which
original display boxes to replace, plus the replacement visual boxes.
"""
from pathlib import Path
from dataclasses import dataclass
from hashlib import sha256
import struct,zlib

OUT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380'
RECORD=struct.Struct('>6fi?B')
@dataclass(frozen=True)
class Box:
    x:float;y:float;z:float;X:float;Y:float;Z:float
    rgb:int;solid:bool;range:int
    def bytes(self):
        return RECORD.pack(self.x,self.y,self.z,self.X,self.Y,self.Z,self.rgb,self.solid,self.range)
def samples(a,b,d=.002):
    return abs(a-b)<d
def box_terms(stem):
    raw=zlib.decompress((OUT/(stem+'.bin')).read_bytes())
    n,_=struct.unpack_from('>ii',raw)
    return raw,[Box(*q) for q in RECORD.iter_unpack(raw[8:8+RECORD.size*n])]
def patch(source):
    # same facade is authored once for these two main stations. Shucheng
    # already has an actual framed green glass wall; don't template it.
    raw,base=box_terms(source)
    omit=[];add=[]
    glass=0x3000000|0xb4d0d9
    matte=0xe5ebec
    frame=0x37505f
    sill=0x7a939e
    def shape(x,y,z,X,Y,Z,c,r=255):
        assert X>x and Y>y and Z>z
        add.append(Box(x,y,z,X,Y,Z,c,False,r))
    for j,p in enumerate(base):
        shell=p.rgb==matte and samples(p.x,18.03) and samples(p.X,18.35) and samples(p.y,1.11) and samples(p.Y,17) and samples(p.Z-p.z,75.5)
        filler=(p.rgb==0x47758b and samples(p.x,17.91) and samples(p.X,18.06)
                or p.rgb==0x90b2c2 and samples(p.x,18.34) and samples(p.X,18.51))
        if shell or filler and (samples(p.y,3.53) or samples(p.y,9.49)) and samples(p.Y-p.y,4.27) and samples(p.Z-p.z,7.26):
            omit.append(j)
    assert len(omit)==58,(source,len(omit)) # 2 walls + 2 fake paint faces x 28 openings
    for side in (-1,1):
        zs=sorted(side*10.28*i for i in range(1,8))
        l,r=(-79.5,-4) if side<0 else (4,79.5)
        # solid jambs separate each bay. Vertical intermediate layers
        # retain the original cornice and gallery floor alignment.
        for y,Y in [(1.11,2.17),(7.80,9.49),(13.76,17)]:
            shape(18.03,y,l,18.35,Y,r,matte)
        for lower,y,Y in [(True,2.17,7.80),(False,9.49,13.76)]:
            edge=l
            for z in zs:
                a,b=z-3.63,z+3.63
                shape(18.03,y,edge,18.35,Y,a,matte)
                edge=b
                for u,V in [(a,a+.085),(b-.085,b)]:
                    shape(17.945,y+.042,u,18.437,Y-.042,V,frame)
                # The reveal is part of the facade, not a second tinted pane.
                shape(17.94,y,a,18.45,y+.066,b,sill)
                shape(17.94,Y-.066,a,18.45,Y,b,sill)
                # Preserve the historic window bars above eye level. Extend
                # the lower pane beneath them as a clear viewing band.
                if lower:
                    shape(17.93,3.513,a+.085,18.45,3.570,b-.085,frame)
                    for lath in (-2.4,-1.2,0,1.2,2.4):
                        shape(17.97,y+.066,z+lath-.03,18.40,3.513,z+lath+.03,frame)
                shape(18.16,y+.053,a+.068,18.22,Y-.053,b-.068,glass)
            shape(18.03,y,edge,18.35,Y,r,matte)
    magic=b'H3V1'
    p=magic+sha256(raw).digest()+struct.pack('>ii',len(omit),len(add))
    p+=struct.pack('>'+'i'*len(omit),*omit)+b''.join(q.bytes() for q in add)
    target=OUT/(source+'-railview.bin')
    target.write_bytes(zlib.compress(p,9))
    print(source,len(omit),len(add),sum(bool(q.rgb&0x1000000) for q in add),sha256(raw).hexdigest())
if __name__=='__main__':
    for site in ('terminal','anqing'):patch(site)

