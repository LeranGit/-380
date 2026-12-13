#!/usr/bin/env python3
"""Build original Harmony 380 voxel meshes. Units are blocks (one metre)."""
import json
from pathlib import Path

# Curved end fairings are baked separately from the interior.
from nose import CAB, TABLE
from upholstery import seat_colors
STRIPE = dict(A='1e5aa6',B='214f9a',C='224e99',D='184e86')
WHITE, ICE, PEARL, SKY = 'e9eff1','d3dee4','fbfdfd','bccdd6'
RIM, INK, CARBON, STEEL = '283e51','102432','354450','6a8393'
MOTOR, RUBBER, ALLOY = '25303b','171e26','91a5b3'
GOLD, BEAM, BLUE = 'eaaa36','fff6b8','7fa9cf'


class Mesh(list):
    def box(self,x,y,z,X,Y,Z,c):
        v=[round(p,3) for p in (x,y,z,X,Y,Z)]
        assert all(v[i] < v[3+i] for i in range(3)) and len(c)==6, (v,c)
        self.append([*v, c])

    def axle(self,w,y,z,Y,Z,c):
        self.box(-w,y,z,w,Y,Z,c)

    def pair(self,x,y,z,X,Y,Z,c):
        self.box(x,y,z,X,Y,Z,c)
        self.box(-X,y,z,-x,Y,Z,c)


def bogie(m,z):
    """Stylised 2.5 m wheelbase with rail contact at x = ±0.735."""
    m.axle(1.1,.51,z-1.76,.83,z+1.76,MOTOR)
    m.pair(.97,.33,z-1.38,1.26,.65,z+1.38,STEEL)
    m.pair(1.14,.42,z-.48,1.32,.77,z+.48,RIM)
    for a in (z-1.25,z+1.25):
        m.pair(.61,0,a-.29,.91,.86,a+.29,RUBBER)
        m.axle(.92,.15,a-.43,.71,a+.43,RUBBER)
        m.axle(1.33,.24,a-.20,.62,a+.20,CARBON)
        m.axle(1.36,.32,a-.12,.54,a+.12,ALLOY)


def vestibule(m,sign,waist):
    """An end gangway, boarding step, framed door and line display on both sides."""
    def s(x,y,z,X,Y,Z,c):
        u,v = sorted((sign*z,sign*Z))
        m.pair(x,y,u,X,Y,v,c)
    def b(w,y,z,Y,Z,c):
        u,v = sorted((sign*z,sign*Z))
        m.axle(w,y,u,Y,v,c)
    # Open centre aisle at the end, with a full-height portal and a flush sill.
    s(.49,1.10,12.24,1.55,3.39,12.47,ICE)
    b(.5,3.13,12.24,3.39,12.47,ICE)
    s(.47,.96,12.47,1.33,3.31,12.55,RUBBER)
    b(.5,3.11,12.47,3.31,12.55,RUBBER)
    b(.52,.51,12.28,.84,12.55,CARBON)
    # Aperture [10.55,11.81]. Animated door leaves are separate from the shell.
    for left,right in [(10.16,10.55),(11.81,12.55)]:
        s(1.515,1.109,left,1.67,3.33,right,WHITE)
        s(1.67,1.54,left,1.675,1.71,right,waist)
    s(1.49,.89,10.22,1.635,1.066,12.48,SKY)
    s(1.51,3.255,10.54,1.665,3.332,11.82,ICE)
    s(1.54,1.063,10.50,1.695,1.11,11.86,ALLOY)
    s(1.44,1.14,10.40,1.496,2.67,10.46,GOLD)
    for h in (1.26,2.51):
        s(1.496,h,10.39,1.54,h+.052,10.47,STEEL)
    # Passenger information display, end partition, lintel and door handles.
    s(.50,1.109,8.345,1.53,3.351,8.409,'c3d0d7')
    s(.46,1.11,8.31,.506,3.203,8.45,STEEL)
    b(.52,3.084,8.32,3.355,8.43,ICE)
    b(.677,2.926,8.244,3.187,8.32,INK)
    s(1.655,2.81,9.33,1.699,3.023,10.149,INK)
    s(1.675,2.86,9.40,1.7,2.945,10.06,GOLD)


def saloon(m,head,windows,kind):
    pad,lower,shoulder,crown=seat_colors(kind,head)
    # Identical row pitch within a car. Offset the aisle to fit three seats on one side.
    rows=9 if head else 16
    limit=2.73 if head else 8.24
    pitch=(limit+8.26)/rows
    groups=[(-1.47,-.46,2),(.46,1.47,2)] if head else [(-1.48,-.576,2),(.183,1.48,3)]
    for i in range(rows):
        z=-8.26+i*pitch
        for left,right,n in groups:
            width=(right-left)/n
            # Each seat is an individual cushion. A recessed underframe runs under a pair or triple.
            m.box(left+.124,1.105,z+.218,right-.124,1.478,z+.515,'565759')
            for j in range(n):
                x=left+width*j
                m.box(x+.005,1.453,z+.119,x+width-.005,1.606,z+.729,pad)
                m.box(x+.014,1.554,z+.114,x+width-.014,2.076,z+.298,lower)
                m.box(x+.019,2.074,z+.080,x+width-.019,2.294,z+.255,shoulder)
                m.box(x+.043,2.291,z+.098,x+width-.043,2.323,z+.24,crown)
            for j in range(n+1):
                x=left+width*j
                m.box(x-.017,1.521,z+.202,x+.017,1.77,z+.319,'686a70')
                m.box(x-.022,1.713,z+.275,x+.022,1.773,z+.708,'a5a6a3')
            # Short grab handle on the aisle side of the backrest.
            edge=right-.070 if left<0 else left+.070
            m.box(edge-.017,2.295,z+.128,edge+.017,2.354,z+.176,'494943')
            m.box(edge-.023,2.343,z+.119,edge+.023,2.369,z+.202,'93918a')
    # Recessed overhead racks with a retaining strip, reading lights and a few suitcases.
    m.pair(.91,2.89,-8.3,1.555,2.96,limit,ICE)
    m.pair(.88,2.875,-8.29,.929,2.997,limit-.01,STEEL)
    m.pair(.956,2.859,-8.13,1.043,2.89,limit-.08,'fff3ca')
    m.pair(.655,3.406,-8.227,.857,3.475,limit,'fff5d4')
    m.pair(.791,3.334,-8.23,1.33,3.415,limit-.005,'dedfd8')
    m.pair(.891,3.274,-8.224,1.423,3.339,limit,'ced6d7')
    m.axle(.34,3.442,-8.22,3.475,limit,'b0bdc6')
    for i in range(1,rows,3):
        z=-8.28+i*pitch
        m.pair(.952,2.96,z,1.54,3.424,z+.036,ALLOY)
        x=1.03 if i%2 else -1.442
        m.box(x,2.96,z+.21,x+.397,3.209,z+.901,['417582','975237','3e5165'][i//3%3])
        m.box(x+.142,3.209,z+.45,x+.239,3.25,z+.648,CARBON)
    # Floor runner and inset vestibule ends.
    m.box(-.408 if head else -.56,1.11,-8.232,.408 if head else .171,1.118,limit,'777879')
    for i in range(1,rows):
        z=-8.45+(windows+8.45)*i/rows
        m.pair(1.484,1.944,z-.028,1.543,2.875,z+.028,'a3bccb')
    if head:
        m.axle(.54,2.832,2.809,3.068,2.875,INK)
        m.axle(.497,1.112,2.897,2.846,2.964,'687f90')
        m.axle(.341,1.931,2.891,2.591,2.897,RIM)


def coach(m,kind,head,panto):
    waist=STRIPE[kind]
    end=3 if head else 12.55
    windows=2.80 if head else 8.45
    m.axle(1.57,.84,-12.54,1.07,end-.01,ALLOY)
    m.axle(1.54,1.07,-12.33,1.11,end-.03,'748697')
    m.axle(1.49,.37,-6.20,.84,5.76 if not head else 3.,'687d8b')
    m.pair(1.48,.43,-6.09,1.56,.81,2.95 if head else 6.09,SKY)
    for z in ((-5.55,-5.22,-4.89) if head else (-5.55,-5.22,-4.89,1.71,2.04,2.37)):
        m.pair(1.56,.51,z,1.575,.73,z+.15,STEEL)
    bogie(m,-8.75)
    bogie(m,5.06 if head else 8.75)
    # Leave real apertures in the mesh instead of painting opaque glass over the cabin.
    for low,high,a,w,col in [(.89,1.2,1.52,1.64,ICE),(1.20,1.54,1.54,1.67,WHITE),
                            (1.54,1.71,1.54,1.675,waist),(1.71,1.82,1.54,1.67,WHITE)]:
        m.pair(a,low,-10.16,w,high,end if head else 10.16,col)
    m.pair(1.54,1.82,-8.45,1.69,1.962,windows,RIM)
    m.pair(1.54,2.864,-8.45,1.69,3.055,windows,RIM)
    m.pair(1.54,3.055,-10.16,1.66,3.316,end if head else 10.16,WHITE)
    m.pair(1.43,3.316,-12.55,1.57,3.505,end,WHITE)
    m.axle(1.43,3.475,-12.55,3.64,end,PEARL)
    m.axle(1.18,3.64,-12.49,3.711,end,ICE)
    # Closed exterior panels behind the new service compartments.
    for z,Z in ([(-10.16,-8.45)] if head else [(-10.16,-8.45),(8.45,10.16)]):
        m.pair(1.535,1.817,z,1.663,3.058,Z,WHITE)
    n=9 if head else 16
    dz=(windows+8.45)/n
    for i in range(n+1):
        z=-8.45+i*dz
        m.pair(1.54,1.962,z-.102,1.69,2.864,z+.102,RIM)
    saloon(m,head,windows,kind)
    vestibule(m,-1,waist)
    if not head:
        vestibule(m,1,waist)
    # Shallow HVAC module and grilles
    for z in ([-7.8] if head or panto else [-7.8,7.8]):
        m.axle(1.04,3.711,z-1.8,3.822,z+1.8,ALLOY)
        m.axle(.88,3.822,z-1.66,3.855,z+1.66,SKY)
        for a in (-1.27,-.72,.38,.93):
            m.axle(.73,3.855,z+a,3.872,z+a+.32,STEEL)


def cab(m,kind):
    visor,foot=CAB[kind]
    m.pair(1.53,1.81,2.80,1.64,3.07,3.0,WHITE)
    m.pair(.49,1.12,2.87,1.54,3.34,2.99,'506273')
    m.axle(.46,1.11,3.31,2.15,3.57,RIM)
    m.axle(.40,1.36,3.57,1.57,4.04,CARBON)
    m.axle(1.29,.86,2.98,1.11,foot-.29,ALLOY)
    # Console (driver eye at y=2.57, x=0, z=4.4).
    m.axle(.95,1.11,foot-1.39,2.19,foot-.28,CARBON)
    # Console, three recessed LCDs, throttle, brake and annunciator bank.
    m.axle(.892,2.172,foot-1.378,2.234,foot-.535,'283d4c')
    for x in (-.45,0,.45):
        m.box(x-.197,2.22,foot-1.275,x+.197,2.374,foot-.981,'142737')
        m.box(x-.174,2.244,foot-1.284,x+.174,2.36,foot-1.274,'10354b')
        m.box(x-.174,2.374,foot-1.243,x+.174,2.381,foot-1.012,'1a4f69')
        for j in range(4):
            w=.126-j*.019
            m.box(x-w,2.381,foot-1.221+j*.048,x+w,2.385,foot-1.210+j*.048,'98d2cc')
        if x:
            for j in range(4):
                m.box(x-.14,2.258+j*.024,foot-1.289,x+.125-j*.035,2.268+j*.024,foot-1.284,'8ce5e3' if j!=1 else GOLD)
    for j in range(12):
        x=-.39+j*.069
        m.box(x,2.232,foot-1.368,x+.044,2.25,foot-1.308,['6eb8aa','cc5942','d9c187','9bb2b9'][j%4])
    m.pair(.688,2.271,foot-1.266,.721,2.369,foot-1.23,RUBBER)
    m.pair(.65,2.36,foot-1.294,.76,2.402,foot-1.203,INK)
    m.pair(.62,2.17,foot-1.34,.72,2.28,foot-1.115,ALLOY)
    # Angled side instrument wings with amber backlights.
    for j in range(3):
        u=.77+j*.104;z=foot-1.43-j*.125
        m.pair(u,1.816,z,u+.119,2.21,foot-.85,INK)
        m.pair(u+.016,2.201,z+.067,u+.099,2.232,z+.26,'5eacb2' if j<2 else GOLD)
    for i in range(3):
        u=-5.75+i*.24
        m.pair(1.651,3.158,u,1.677,3.24,u+.119,'304353')


def collector(m):
    m.axle(1.09,3.711,4.39,3.817,8.04,ALLOY)
    m.pair(.58,3.817,4.62,.75,4.026,4.81,'a35c40')
    m.pair(.58,3.817,7.36,.75,4.026,7.55,'a35c40')
    m.axle(.79,4.026,4.60,4.108,7.60,CARBON)
    for i in range(9):
        m.axle(.087,4.108+i*.076,4.81+i*.265,4.24+i*.076,5.11+i*.265,'a24837')
        m.pair(.28,4.786+i*.080,6.94-i*.211,.357,4.90+i*.080,7.21-i*.211,CARBON)
    m.axle(.379,4.747,6.928,4.876,7.228,MOTOR)
    m.axle(.946,5.464,5.145,5.536,5.528,STEEL)
    m.axle(.746,5.536,5.206,5.582,5.466,MOTOR)


def generate():
    models={}
    for k in TABLE:
        cars={}
        for car in ('head','coach','pantograph'):
            m=Mesh()
            coach(m,k,car=='head',car=='pantograph')
            if car=='head': cab(m,k)
            if car=='pantograph': collector(m)
            cars[car]=m
        models[k]=cars
    return models


if __name__=='__main__':
    meshes=generate()
    for k,cars in meshes.items():
        print(k, {key:len(m) for key,m in cars.items()})
    Path(__file__).with_name('models.json').write_text(json.dumps(meshes, separators=(',',':'))+'\n')
