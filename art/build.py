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
    s(.50,1.109,9.945,1.53,3.351,10.009,'c3d0d7')
    s(.46,1.11,9.91,.506,3.203,10.05,STEEL)
    b(.52,3.084,9.92,3.355,10.03,ICE)
    b(.677,2.926,9.844,3.187,9.92,INK)
    s(1.655,2.81,9.33,1.699,3.023,10.16,INK)
    s(1.675,2.86,9.40,1.7,2.945,10.06,GOLD)


def saloon(m,head,windows):
    # Identical row pitch within a car. Offset the aisle to fit three seats on one side.
    rows=9 if head else 16
    limit=2.73 if head else 9.84
    pitch=(limit+9.86)/rows
    groups=[(-1.47,-.46,2),(.46,1.47,2)] if head else [(-1.48,-.576,2),(.183,1.48,3)]
    for i in range(rows):
        z=-9.86+i*pitch
        for left,right,n in groups:
            width=(right-left)/n
            m.box(left+.07,1.105,z+.21,right-.07,1.486,z+.61,MOTOR)
            m.box(left,1.463,z+.095,right,1.605,z+.704,'446e91' if not head else 'a43b47')

            for j in range(n):
                x=left+width*j
                m.box(x+.012,1.56,z+.128,x+width-.012,2.158,z+.264,'1c345c' if not head else '6e2536')
                m.box(x+.043,1.722,z+.102,x+width-.043,1.984,z+.129,'50718b' if not head else '9d5359')
                m.box(x+.174,1.924,z+.088,x+width-.174,1.963,z+.104,'b0c4ca')
                m.box(x+.059,1.616,z+.087,x+width-.059,1.674,z+.13,'243c50')
                m.box(x+.017,1.595,z+.244,x+width-.017,2.122,z+.321,'274578' if not head else '932d41')
                m.box(x+.046,2.047,z+.156,x+width-.046,2.242,z+.351,'e1edec')
            for j in range(n+1):
                x=left+width*j
                m.box(x-.021,1.55,z+.235,x+.021,1.776,z+.726,'637686')
    # Recessed overhead racks with a retaining strip, reading lights and a few suitcases.
    m.pair(.91,2.89,-9.90,1.555,2.96,limit,ICE)
    m.pair(.88,2.875,-9.89,.929,2.997,limit-.01,STEEL)
    m.pair(.956,2.859,-9.73,1.043,2.89,limit-.08,'fff3ca')
    m.pair(.655,3.406,-9.827,.857,3.475,limit,'fff5d4')
    m.pair(.791,3.334,-9.83,1.33,3.415,limit-.005,'dedfd8')
    m.pair(.891,3.274,-9.824,1.423,3.339,limit,'ced6d7')
    m.axle(.34,3.442,-9.82,3.475,limit,'b0bdc6')
    for i in range(1,rows,3):
        z=-9.88+i*pitch
        m.pair(.952,2.96,z,1.54,3.424,z+.036,ALLOY)
        x=1.03 if i%2 else -1.442
        m.box(x,2.96,z+.21,x+.397,3.209,z+.901,['417582','975237','3e5165'][i//3%3])
        m.box(x+.142,3.209,z+.45,x+.239,3.25,z+.648,CARBON)
    # Floor runner and inset vestibule ends.
    m.box(-.408 if head else -.56,1.11,-9.832,.408 if head else .171,1.118,limit,'4a6778')
    for i in range(1,rows):
        z=-9.8+pitch*i
        m.pair(1.484,1.944,z-.028,1.543,2.875,z+.028,'a3bccb')
    if head:
        m.axle(.54,2.832,2.809,3.068,2.875,INK)
        m.axle(.497,1.112,2.897,2.846,2.964,'687f90')
        m.axle(.341,1.931,2.891,2.591,2.897,RIM)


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
    for low,high,a,w,col in [(.89,1.2,1.52,1.64,ICE),(1.20,1.54,1.54,1.67,WHITE),
                            (1.54,1.71,1.54,1.675,waist),(1.71,1.82,1.54,1.67,WHITE)]:
        m.pair(a,low,-10.16,w,high,end if head else 10.16,col)
    m.pair(1.54,1.82,-10.24,1.69,1.962,windows,RIM)
    m.pair(1.54,2.864,-10.24,1.69,3.055,windows,RIM)
    m.pair(1.54,3.055,-10.16,1.66,3.316,end if head else 10.16,WHITE)
    m.pair(1.43,3.316,-12.55,1.57,3.505,end,WHITE)
    m.axle(1.43,3.475,-12.55,3.64,end,PEARL)
    m.axle(1.18,3.64,-12.49,3.711,end,ICE)
    n=9 if head else 16
    dz=(windows+10.24)/n
    for i in range(n+1):
        z=-10.24+i*dz
        m.pair(1.54,1.962,z-.102,1.69,2.864,z+.102,RIM)
    saloon(m,head,windows)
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
            m.pair(x+.045,y-.244,z-.015,R-.024,y,t+.018,'546876')
            if i in range(1,7):
                m.pair(x+.048,y-.212,z+.032,R-.039,y+.028,t+.031,'95a6af')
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
            m.axle(r,y-.266,z,y,t+.011,INK)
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
    # End loft. The rear deck is hollow up to the console.
    cuts=[3.,4.,5.,6.,7.,8.,9.,10.,10.65,11.25,11.73,12.1,12.35,12.54]
    cuts=sorted([z for z in cuts if all(abs(z-a)>.22 for a in (foot-1.3,foot,light0,light1))]+[foot-1.3,foot,light0,light1])
    # Finer steps on the curved nose, preserving all lamp and window landmarks.
    cuts=sorted(cuts+[(u+v)/2+.003 for u,v in zip(cuts,cuts[1:]) if v-u>.48 and u>=6.8])
    prior=1.675
    for u,v in zip(cuts,cuts[1:]):
        t=(u+v)/2
        w,h,b=beam(kind,t)
        if v<=foot-1.30+1e-5:
            m.axle(w-.115,.84,u-.03 if u==3 else u,1.11,v,ALLOY)
            m.pair(w-.147,1.11,u,w,h,v,WHITE)
        else:
            m.axle(w,b+.219 if u>=6.79 else .842,u,h-.166,v,'b7c7d0' if kind=='A' and u>10.8 else WHITE)
            m.axle(w-.148,h-.166,u,h,v,('aebecb' if kind=='A' else PEARL if kind=='B' else WHITE))
        if u>=6.79:
            m.axle(w-.105,b,u,b+.219,v,waist if kind in 'AC' else STEEL)
        finish={'A':9.25,'B':10.27,'C':9.10,'D':10.42}[kind]
        if t<finish:
            k=max(0,(t-5.)/(finish-5.))
            center=1.622-k*k*(.274 if kind in 'AC' else .193)
            half=.084-.052*k
            outside=min(1.699,w+(.014 if kind=="B" else .017))
            m.pair(w-.019,center-half,u-.002,outside,center+half,v+.002,waist)
            if prior>outside+.004:
                m.pair(outside-.018,center-half+.002,u-.012,prior-.001,center+half-.002,u+.016,waist)
            prior=outside
    eyes(m,kind)
    if kind in 'CD':
        m.axle(.338,1.061,12.54,1.115,12.55,STEEL)
    # Set-in marker lights and a small coupling panel.
    marker=beam(kind,12.12)[0]-.016
    m.pair(marker-.135,1.14,11.87,marker+.007,1.25,12.209,'ae3334')
    m.axle(.231,.893,12.519,1.039,12.55,SKY)
    m.axle(.114,1.05,12.53,1.079,12.549,INK)
    # Between passenger cabin and windscreen, a continuous dark teardrop narrowing towards the lamps.
    for i in range(10):
        u=2.89+(foot-2.89)*i/10
        v=2.89+(foot-2.89)*(i+1)/10
        w=beam(kind,(u+v)/2)[0]
        top=3.047-.72*((i+.25)/10)**1.32
        outer=min(1.699,w+.010)
        while any(a[6]!= '192e40' and a[3]==round(outer,3) and a[1]<top and a[4]>1.934 and a[2]<v and a[5]>u for a in m):
            outer-=.001
        m.pair(w-.045,1.934,u,outer,top,v-.001,'192e40')
        if i<8:m.pair(w-.036,top-.125,u+.008,min(1.70,w+.014),top-.075,v-.008,'364958')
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
