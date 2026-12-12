#!/usr/bin/env python3
"""Tongcheng East offline collision regression, for cardinal (straight) routes.

Usage: python3 art/walk05.py [path/to/terminal.bin | path/to/mod.jar]
Uses packed float geometry and a standing 0.6 x 1.8 player. Only checks
the model, not terrain, server state, actual physics or Bedrock gameplay.
"""
from pathlib import Path
from math import ceil, hypot
from struct import Struct, unpack_from
import sys
from zipfile import ZipFile
from zlib import decompress

from terminal import Terminal, F, U, L

RADIUS, HEIGHT, STEP, EPS = .30, 1.8, .25, .00001


def platform_one(open_doors=False):
    """Mirror Platform.Bay (end 0) and Stations.gate at the initial stop."""
    for index in range(8):
        z0 = (index-3.5)*25.5
        def add(x,y,z,X,Y,Z):
            return x,y,z+z0,X,Y,Z+z0
        yield add(1.68,.34,-12.77,7.95,1.11,12.77)
        yield add(7.78,1.11,-8.75 if index==4 else -12.77,7.95,2.30,8.75 if index==3 else 12.77)
        yield add(1.83,5.31,-12.77,8.24,5.61,12.77)
        yield add(1.91,1.11,-10.45,2.04,3.34,10.45)
        for d in [-1,1]:
            a=d*11.18
            yield add(5.82,1.11,d*6.375-.27,6.36,5.3,d*6.375+.27)
            yield add(6.28,1.11,d*3.512-1,6.91,2.13,d*3.512+1)
            yield add(6.29,1.11,d*8.41-.43,6.89,2.04,d*8.41+.43)
            if (d<0 and index==0) or (d>0 and index==7):
                yield add(1.91,1.11,d*10.40,2.04,3.34,d*12.76)
                yield add(1.98,1.11,d*12.62,7.9,2.33,d*12.75)
            else:
                yield add(1.91,1.11,d*11.90,2.04,3.34,d*12.76)
                if not open_doors:
                    yield add(1.84,1.11,a-.753,1.97,3.34,a+.753)
                yield add(1.37,1.11,a-.81,1.48,3.34,a+.81)


def read_solids(payload):
    """Read back Terminal.Part records, enforcing Java Terminal resource limits."""
    raw=decompress(payload)
    n,m=unpack_from('>II',raw)
    if not (1<=n<=16000 and 1<=m<=300):
        raise ValueError(f'Terminal.java asset bounds exceeded: {n} parts, {m} signs')
    part=Struct('>6fiBB')
    solids=[b[:6] for b in part.iter_unpack(raw[8:8+n*part.size]) if b[7]]
    if any(min(X-x,Y-y,Z-z)<=.001 for x,y,z,X,Y,Z in solids):
        raise ValueError('Degenerate solid')
    print(f'Terminal: {n} parts, {len(solids)} solids, {m} signs. P1 adds {len(list(platform_one()))} closed-door solids.')
    return solids


def samples(a,b,solids):
    """Check all footprint entry/exit events and one point inside each interval.

    The intersected set is constant within each interval. Also add a regular
    10 cm grid to keep diagnostics near any contact.
    """
    x,y,z=a
    X,Y,Z=b
    dx,dz=X-x,Z-z
    count=max(1,ceil(hypot(dx,dz)*10))
    radi=RADIUS-EPS
    near=[s for s in solids if s[0]<max(x,X)+radi and s[3]>min(x,X)-radi
                             and s[2]<max(z,Z)+radi and s[5]>min(z,Z)-radi]
    events={0.,1.}
    for s in near:
        for offset,start,delta in [(0,x,dx),(2,z,dz)]:
            if delta:
                for edge in [s[offset]-RADIUS,s[offset+3]+RADIUS]:
                    t=(edge-start)/delta
                    if 0<t<1:
                        events.add(t)
    edges=sorted(events)
    events.update((p+q)*.5 for p,q in zip(edges,edges[1:]))
    events.update(i/count for i in range(count))
    for t in sorted(events):
        u=x+t*dx
        v=z+t*dz
        yield u,v,[s for s in near if s[0]<u+radi and s[3]>u-radi and s[2]<v+radi and s[5]>v-radi]


class Blocked(AssertionError):
    pass


def walk(solids,points):
    floor=points[0][1]
    previous=[]
    n=0
    biggest=0.
    for a,b in zip(points,points[1:]):
        for x,z,boxes in samples(a,b,solids):
            n+=1
            support=max((s[4] for s in boxes if abs(s[4]-floor)<=STEP+EPS),default=None)
            if support is None:
                raise Blocked(f'No floor within {STEP} m at ({x:.3f},{floor:.3f},{z:.3f})')
            # Rising: clear old ceiling before advancing. Descending: clear new
            # ceiling before dropping. Test against the higher head position.
            head=max(floor,support)+HEIGHT
            for group,base in ((boxes,support),(previous,floor)):
                for s in group:
                    if s[1]<head-EPS and s[4]>base+EPS:
                        raise Blocked(f'Collision at ({x:.3f},{support:.3f},{z:.3f}) with {tuple(round(v,3) for v in s)}')
            biggest=max(biggest,abs(support-floor))
            floor=support
            previous=boxes
        if abs(floor-b[1])>EPS:
            raise Blocked(f'Expected {b}, reached y={floor:.3f}')
    return n,biggest


def routes():
    """Coordinates are (x, height, z) in the local terminal frame."""
    hall=(76,F,0)
    for side in (-1,1):
        points=[(167,L,6),(111,L,6),(111,L,0),(102.5,L,0),(102.5,L,side*27.4),
                (89.4,L,side*27.4),(89.4,F,side*42),(89.4,F,side*46),
                (93,F,side*46),(93,F,0),(84,F,0),hall]
        yield f'Plaza to main hall, side {side}',points
        yield f'Forecourt return, side {side}',points[::-1]
    yield 'Lower exit to spawn',[(111,L,20),(167,L,20),(167,L,6)]
    yield 'Level gate 1 to P1',[hall,(24,F,0),(18,F,0),(12.5,F,0),(4.5,F,0)]
    for sign in (-1,1):
        a=47*sign
        b=64*sign
        z=23*sign
        yield f'Main hall to side room z={b}',[hall,(64.7,F,0),(64.7,F,a),(53,F,a),(53,F,b),(45,F,b)]
        yield f'Gallery to side room z={46.8*sign}',[(47,U,z),(47,U,46.8*sign),(40,U,46.8*sign)]
        for x in [51,54.3]:
            pts=[hall,(60,F,0),(60,F,14*sign),(x,F,14*sign),(x,U,35*sign),
                 (47,U,35*sign),(47,U,0),(22,U,0),(17,U,0)]
            yield f'Hall to gate 2 via x={x} side={sign}',pts
            yield f'Gallery return via x={x} side={sign}',pts[::-1]
    for i,(x,bypass) in enumerate([(12.5,8.96),(-21,-25)],1):
        yield f'Bridge to P{i}',[(17,U,0),(x,U,0),(x,F,21),(bypass,F,21),(bypass,F,0),(x,F,0)]
        yield f'P{i} to plaza',[(x,F,0),(x,L,-20),(50,L,-20),(50,L,20),(107,L,20),(117,L,20)]


def check(t=None,payload=None):
    if t is None:
        t=Terminal()
    if payload is None:
        payload=t.encode()
    if decompress(payload)!=decompress(t.encode()):
        raise ValueError('Packaged station differs from source')
    solids=read_solids(payload)
    closed=solids+list(platform_one())
    opened=solids+list(platform_one(True))
    failed=[]
    total=0
    for name,points in routes():
        try:
            n,rise=walk(closed,points)
            if all(y==points[0][1] for _,y,_ in points) and rise>EPS:
                raise Blocked(f'Level route changed elevation by up to {rise:.3f} m')
            print(f'PASS {name}: {n} samples, largest step {rise:.3f} m')
            total+=n
        except Blocked as e:
            print(f'FAIL {name}: {e}')
            failed.append(name)
    # All 7 lanes in both banks, including the outer lanes which turn
    # towards the central doorway after the readers.
    for level in [F,U]:
        for i in range(-3,4):
            z=1.56*i
            n,rise=walk(closed,[(26,level,0),(26,level,z),(20.3,level,z),(20.3,level,0),(17,level,0)])
            if rise>EPS:
                raise Blocked(f'Non-level gate at y={level}, z={z}')
            total+=n
    print('PASS 7 level lanes through each of 2 gate banks')
    doors=0
    for index in range(8):
        for d in (-1,1):
            if (d<0 and index==0) or (d>0 and index==7):
                continue
            z=(index-3.5)*25.5+d*11.18
            leg=[(4.5,F,0),(4.5,F,z),(1.84,F,z)]
            # Trigger range in Platform.entrance is 1.70 < x < 1.938.
            n,_=walk(opened,leg)
            total+=n
            try:
                walk(closed,leg[-2:])
            except Blocked:
                doors+=1
            else:
                raise AssertionError(f'Closed door passable at z={z}')
    if doors!=14:
        raise AssertionError(f'Wrong number of gates: {doors}')
    print(f'PASS {doors} door approaches with open doors and {doors} closed-door rejection checks')
    if failed:
        raise AssertionError(f'{len(failed)} routes failed: {failed}')
    print(f'PASS offline station walk: {total} walk samples (excluding negative tests)')
    return total


if __name__=='__main__':
    data=None
    if len(sys.argv)>1:
        path=Path(sys.argv[1])
        if path.suffix=='.jar':
            with ZipFile(path) as jar:
                data=jar.read('assets/harmony380/terminal.bin')
        else:
            data=path.read_bytes()
    check(payload=data)
