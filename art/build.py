#!/usr/bin/env python3
"""Build original Harmony 380 voxel meshes. Units are blocks (one metre)."""
import json
from pathlib import Path

# The end section is lofted from (forward z, half beam, upper deck, chin height).
# Shape and paint are deliberately stylised for the 25.5 m pitch of the game.
LINES = {
    'A': [(3,1.69,2.10,.32),(5,1.63,2.19,.33),(6.5,1.54,2.20,.34),
          (8,1.39,2.04,.36),(9.5,1.23,1.81,.40),(11,1.06,1.62,.46),
          (11.9,.89,1.51,.53),(12.35,.63,1.39,.64),(12.55,.39,1.24,.78)],
    'B': [(3,1.69,2.15,.33),(5,1.68,2.20,.33),(7,1.66,2.27,.35),
          (8.3,1.61,2.25,.38),(9.5,1.53,2.20,.40),(11,1.41,1.93,.43),
          (11.9,1.22,1.76,.53),(12.3,1.07,1.61,.66),(12.55,.73,1.41,.82)],
    'C': [(3,1.69,2.10,.32),(5,1.64,2.15,.32),(7,1.57,2.15,.35),
          (8,1.50,2.00,.35),(9.5,1.33,1.78,.36),(10.5,1.18,1.56,.40),
          (11.9,.85,1.38,.48),(12.3,.63,1.28,.62),(12.55,.43,1.19,.72)],
    'D': [(3,1.69,2.16,.34),(5.5,1.69,2.18,.34),(7.5,1.67,2.21,.35),
          (8.5,1.62,2.22,.38),(10,1.53,2.12,.43),(11,1.44,1.96,.47),
          (11.9,1.22,1.76,.55),(12.3,.99,1.58,.68),(12.55,.69,1.40,.79)]
}
# roof end, windscreen top / foot, light panel start and finish, waist stripe
CAB = {
    'A': (3.35, 4.45, 6.70, 6.81, 9.91,'1e5aa6'),
    'B': (4.87, 6.22, 8.50, 9.26,10.54,'214f9a'),
    'C': (3.78, 4.74, 6.99, 7.38, 9.85,'224e99'),
    'D': (5.22, 6.59, 8.82, 9.76,11.00,'184e86')
}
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
    b(1.55,.86,12.24,3.39,12.47,ICE)
    b(1.33,.96,12.47,3.31,12.55,RUBBER)
    b(.52,.51,12.28,.84,12.55,CARBON)
    s(1.51,1.73,10.20,1.67,3.11,12.55,WHITE)
    s(1.48,.75,10.28,1.637,1.10,12.44,SKY)
    s(1.66,.98,10.55,1.676,3.34,11.81,STEEL)
    s(1.676,1.04,10.59,1.689,3.31,11.77,ICE)
    s(1.681,1.92,10.83,1.694,2.94,11.53,RIM)
    s(1.692,1.978,10.875,1.699,2.85,11.485,'456780')
    s(1.689,1.54,10.589,1.695,1.71,11.771,waist)
    s(1.53,.86,10.50,1.695,1.01,11.86,ALLOY)
    s(1.68,2.79,9.26,1.692,3.01,10.13,INK)
    s(1.692,2.86,9.34,1.697,2.94,9.86,GOLD)
    s(1.692,2.86,9.945,1.697,2.94,10.055,'83cccf')


def coach(m,kind,head,panto):
    waist=CAB[kind][-1]
    end=3 if head else 12.55
    windows=2.80 if head else 10.24
    m.axle(1.57,.84,-12.54,1.07,end-.01,ALLOY)
    m.axle(1.54,1.07,-12.33,1.11,end-.03,'748697')
    m.axle(1.49,.37,-6.20,.84,5.76 if not head else 3.,'687d8b')
    m.pair(1.48,.43,-6.09,1.56,.81,2.95 if head else 6.09,SKY)
    for z in ((-5.55,-5.22,-4.89) if head else (-5.55,-5.22,-4.89,1.71,2.04,2.37)):
        m.pair(1.56,.51,z,1.575,.73,z+.15,STEEL)
    bogie(m,-8.75)
    bogie(m,5.06 if head else 8.75)
    # Leave real apertures in the mesh instead of painting opaque glass over the cabin.
    m.pair(1.52,.89,-12.55,1.64,1.20,end,ICE)
    m.pair(1.54,1.20,-12.55,1.67,1.54,end,WHITE)
    m.pair(1.54,1.54,-12.55,1.675,1.71,end,waist)
    m.pair(1.54,1.71,-12.55,1.67,1.82,end,WHITE)
    m.pair(1.54,1.82,-10.24,1.69,1.962,windows,RIM)
    m.pair(1.54,2.864,-10.24,1.69,3.055,windows,RIM)
    m.pair(1.54,3.055,-12.55,1.66,3.316,end,WHITE)
    m.pair(1.43,3.316,-12.55,1.57,3.505,end,WHITE)
    m.axle(1.43,3.475,-12.55,3.64,end,PEARL)
    m.axle(1.18,3.64,-12.49,3.711,end,ICE)
    m.axle(.135,3.40,-11.61,3.475,end-.33,'fff2cd')
    # 12 pairs of seats for the middle coaches; clear central aisle.
    n=7 if head else 12
    dz=(windows+10.24)/n
    for i in range(n+1):
        z=-10.24+i*dz
        m.pair(1.54,1.962,z-.129,1.69,2.864,z+.129,RIM)
        if i==n: break
        m.pair(.54,1.11,z+.16,1.48,2.12,z+.36,'355675')
        m.pair(.54,1.48,z+.36,1.48,1.62,z+.85,'456e8f')
        if not head:
            m.pair(.60,2.02,z+.171,1.43,2.205,z+.38,'c6d2d8')
    vestibule(m,-1,waist)
    if not head:
        vestibule(m,1,waist)
    # Shallow HVAC module and grilles
    for z in ([-7.8] if head or panto else [-7.8,7.8]):
        m.axle(1.04,3.711,z-1.8,3.822,z+1.8,ALLOY)
        m.axle(.88,3.822,z-1.66,3.855,z+1.66,SKY)
        for a in (-1.27,-.72,.38,.93):
            m.axle(.73,3.855,z+a,3.872,z+a+.32,STEEL)


def beam(kind,z):
    for a,b in zip(LINES[kind],LINES[kind][1:]):
        if z <= b[0]:
            f=(z-a[0])/(b[0]-a[0])
            return tuple(a[k]+(b[k]-a[k])*f for k in (1,2,3))
    return LINES[kind][-1][1:]


def eyes(m,k):
    """Different swept light housings and nose masks, on top of the loft."""
    _,_,foot,a,b,_=CAB[k]
    slate='303f4b'
    gold='ffdc83'
    light='fffadc'
    glass='87aebe'
    if k=='A':
        # A long, curved, tapering pair of black peacock eyes. The high end
        # wraps around the side, the low end turns towards the centre line.
        for i in range(8):
            p=(i+.5)/8
            z=a+(b-a)*i/8
            t=a+(b-a)*(i+1)/8
            w,h,_=beam(k,(z+t)*.5)
            x=w-.380-.507*p
            R=w+.049-.433*p**2
            y=h+.139-.043*p
            m.pair(x,y-.357,z-.015,R,y,t+.018,INK)
            if i in range(1,7):
                m.pair(x+.048,y-.212,z+.032,R-.039,y+.028,t+.031,slate)
                m.pair(x+.094,y-.098,z+.043,R-.106,y+.043,t+.039,light if i in [2,3,4,5] else glass)
            if i in (1,2,3):
                m.pair(w-.098,h-.076,z+.011,w+.058,h+.021,t+.029,BEAM)
        m.pair(.424,1.771,9.819,.664,1.859,9.994,gold)
    elif k=='B':
        # Two compact headlight pods, each with two separated lenses.
        for i in range(3):
            z=a+(b-a)*i/3
            t=a+(b-a)*(i+1)/3
            w,h,_=beam(k,(z+t)/2)
            x=w-.56+.06*abs(i-1)
            R=w+.03-.065*i
            y=h+.046
            m.pair(x,y-.34,z-.017,R,y,t+.01,INK)
            m.pair(x+.035,y-.167,z+.041,R-.027,y+.024,t+.023,slate)
            if i!=2:
                m.pair(x+.093,y-.101,z+.063,R-.051,y+.04,t+.056,light)
            else:
                m.pair(x+.051,y-.185,t+.01,x+.209,y-.025,t+.067,BEAM)
                m.pair(x+.262,y-.185,t+.01,x+.391,y-.025,t+.067,PEARL)
        m.pair(1.44,1.815,9.427,1.55,1.918,9.771,BEAM)
    elif k=='C':
        # A dark downward sweep with three isolated highlights.
        for i in range(6):
            z=a+(b-a)*i/6
            t=a+(b-a)*(i+1)/6
            w,h,_=beam(k,(z+t)*.5)
            x=w-.371-.096*min(i,5-i)
            y=h+.152-.023*i
            R=w+.021
            m.pair(x,y-.33,z-.013,R,y,t+.015,INK)
            if i in (1,3,5):
                m.pair(x+.066,y-.201,z+.039,R+.016,y+.019,t-.063,BEAM)
            m.pair(R-.049,y-.352,z+.007,R+.005,y-.289,t+.062,STEEL)
        m.axle(.114,1.718,8.806,1.866,9.463,ICE)
    else:
        # D-series continuous dark visor flows down along the nose into
        # the headlamp housings, surrounding a small silver chin.
        for i in range(6):
            z=foot-.155+.364*i
            t=z+.364
            w,h,_=beam(k,(z+t)/2)
            y=h+.112-.006*i
            r=min(w-.024,1.14+.096*i)
            m.axle(r,y-.263,z,y,t+.011,INK)
            if i<4: m.axle(r-.226,y-.12,z+.021,y+.018,t+.021,RIM)
        for i in range(4):
            z=a+(b-a)*i/4
            t=a+(b-a)*(i+1)/4
            w,h,_=beam(k,(z+t)/2)
            R=w+.037-.026*i
            y=h+.138-.018*i
            x=R-.486
            m.pair(x,y-.421,z-.021,R,y,t+.024,INK)
            m.pair(x+.113,y-.297,z+.035,R+.018,y-.083,t+.043,BEAM if i<3 else glass)
            m.pair(x+.036,y-.107,z+.05,R-.025,y+.029,t+.019,PEARL)
        m.axle(.904,1.84,10.731,2.037,11.085,INK)


def cab(m,kind):
    roof,visor,foot,light0,light1,waist=CAB[kind]
    # Advance from the shoulder of the saloon into the driving cab.
    m.pair(1.53,1.81,2.80,1.64,3.07,3.0,WHITE)
    m.pair(.49,1.12,2.87,1.54,3.34,2.99,'506273')
    m.axle(.46,1.11,3.31,2.15,3.57,RIM)
    m.axle(.40,1.36,3.57,1.57,4.04,CARBON)
    m.axle(1.42,3.42,3,3.64,roof,WHITE)
    m.axle(1.16,3.64,3,3.71,roof,ICE)
    m.pair(1.47,2.98,3,1.61,3.43,roof,WHITE)
    m.pair(1.45,2.06,3.025,1.629,2.98,3.31,INK)
    m.pair(1.46,2.97,3.013,1.62,3.20,roof+.01,INK)
    m.pair(1.43,2.135,3.015,1.608,2.275,visor-.32,INK)
    m.pair(1.40,2.16,visor-.39,1.542,3.10,visor-.09,RIM)
    m.pair(1.39,2.20,visor-.09,1.45,2.96,visor+.11,INK)
    # A sloping, dark windscreen rim with an unobstructed driver sightline.
    for i in range(4):
        u,v=roof+(visor-roof)*i/4,roof+(visor-roof)*(i+1)/4
        w=1.55-i*.08
        h=3.66-.105*i
        m.axle(w-.18,h-.24,u,h,v,WHITE if kind!='D' else RIM)
        m.pair(w-.18,h-.43,u,w,h-.12,v,INK)
    m.axle(1.14,3.014,visor-.15,3.213,visor+.16,INK)
    m.axle(.33,3.219,visor-.21,3.308,visor+.045,STEEL)
    m.axle(.254,3.224,visor+.045,3.30,visor+.07,BEAM)
    for i in range(6):
        u,v=visor+(foot-visor)*i/6,visor+(foot-visor)*(i+1)/6
        w=1.31-i*.061
        h=3.14-i*.148
        m.pair(w-.259,h-.235,u-.009,w+.018,h+.085,v+.015,INK)
        if i<5:
            m.pair(w+.018,2.112,u,w+.135,h-.021,v,WHITE if kind in 'AB' else RIM)
    m.axle(1.053,2.169,foot-.27,2.349,foot+.065,INK)
    m.axle(.90,2.128,foot+.065,2.294,foot+.26,RIM)
    # Console (driver eye at y=2.57, x=0, z=4.4).
    m.axle(.95,1.11,foot-1.39,2.19,foot-.28,CARBON)
    m.axle(.49,2.175,foot-1.22,2.231,foot-.90,'5391a2')
    m.pair(.62,2.17,foot-1.34,.72,2.28,foot-1.115,ALLOY)
    # End loft. The rear deck is hollow up to the console.
    cuts=[3.,4.,5.,6.,7.,8.,9.,10.,10.65,11.25,11.73,12.1,12.35,12.54]
    cuts=sorted([z for z in cuts if all(abs(z-a)>.22 for a in (foot-1.3,foot,light0,light1))]+[foot-1.3,foot,light0,light1])
    for u,v in zip(cuts,cuts[1:]):
        t=(u+v)/2
        w,h,b=beam(kind,t)
        if v<=foot-1.30+1e-5:
            m.axle(w-.115,.84,u-.03 if u==3 else u,1.11,v,ALLOY)
            m.pair(w-.147,1.11,u,w,h,v,WHITE)
        else:
            m.axle(w,b+.219 if u>=6.79 else .842,u,h-.166,v,WHITE)
            m.axle(w-.148,h-.166,u,h,v,PEARL if kind in 'AB' else WHITE)
        if u>=6.79:
            m.axle(w-.105,b,u,b+.219,v,waist if kind in 'AC' else STEEL)
        if t < light0:
            m.pair(w,1.538,u,min(1.699,w+.012),1.708,v,waist)
    eyes(m,kind)
    if kind in 'CD':
        m.axle(.338,1.061,12.54,1.115,12.55,STEEL)
    # Set-in marker lights and a small coupling panel.
    marker=beam(kind,12.12)[0]-.016
    m.pair(marker-.135,1.14,11.87,marker+.007,1.25,12.209,'ae3334')
    m.axle(.231,.893,12.519,1.039,12.55,SKY)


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
    for k in LINES:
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
