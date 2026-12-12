"""Tongcheng East west elevation. Measurements in metres in the track frame.

The 159 x 65.7 m footprint and 22.6 m eaves datum follow the published
envelope. Repeated bay proportions are estimates scaled from the 2020
completed elevation by Zhang Guanglei and the oblique plaza photograph.
The less visible end returns and rooftop are model adaptations.
"""
from math import sqrt
from terminal import F, WHITE, STONE, INK, AL, GL, BROWN, WOOD

# Warm red pillars, shaded on the two edges. The central box carries contact.
CHINA = ('6e3027','83362a','973c2b','ae4730','bf5436','c65a3b',
         'c65a3b','bf5436','ae4730','973c2b','83362a')
EBONY='353434'
SASH='324d5b'
ASH='7d969d'
PORCELAIN='f5f3ea'
HONEY='b9784b'
UMBRA='653324'

def round_post(t,x,z):
    b=t.b
    # A narrow internal solid occupies the whole footprint at player height.
    b(x-.566,F,z-.566,x+.566,17.08,z+.566,CHINA[2],True,255)
    for lo,hi,r,n,palette in [
        (F,1.82,.828,7,[EBONY]*7), (1.82,1.928,.864,7,[INK]*7),
        (1.928,17.12,.776,11,CHINA), (17.12,17.35,.863,7,[UMBRA]*7)]:
        for i,col in enumerate(palette):
            half=r*sqrt(1-((i+.5)*2/n-1)**2)
            b(x-half,lo,z+r*(2*i/n-1),x+half,hi,z+r*(2*(i+1)/n-1),col,False,255)

def bracket(t,x,z,main):
    # Interleaving short and long arms splay in two directions under the fascia.
    b=t.b
    for i in range(4):
        y=18.04+i*.835
        u=x+(.65 if main else .21)+i*(.715 if main else .67)
        a=(1.10 if main else .48)+i*(.53 if main else .33)
        b(x-1.38,y,z-.43,u,y+.37,z+.43,UMBRA,False,250)
        b(u-.58,y+.22,z-a,u+.08,y+.59,z+a,BROWN,False,250)
        b(u-.04,y+.26,z-a+.08,u+.129,y+.48,z+a-.08,WOOD,False,195)
        for d in (-1,1):
            v=z+d*(a-.29)
            b(u-.5,y+.58,v-.21,u+.25,y+.85,v+.21,HONEY,False,230)

def curtain(t):
    b=t.b
    # Seven glazed bays between the inner eight pillars. Colour changes at
    # the transoms represent the reflection of light stone, sky and overhang.
    t.wall(82.85,-33.6,33.6,4.67,17.36,'6895a4',.14)
    for s in (-1,1):
        t.wall(82.85,s*14.4,s*33.6,F,4.67,SASH,.14)
    for j in range(-3,4):
        z=9.6*j
        for i,c in enumerate(('304651','375864','456677','587687','648698','5a7989','527185','4a6474','3c535f')):
            if i<2 and abs(j)<2:continue
            y=F+i*1.8
            b(82.922,y,z-4.796,82.979,y+1.798,z+4.796,c,False,255)
        # Recessed frame motif inside the glass, as on a grid of writing paper.
        for d in (-1,1):
            for off in (1.6,3.2,4.74):
                v=z+d*off
                lo=4.67 if abs(j)<2 else F
                b(82.715,lo,v-.041,83.069,17.39,v+.041,SASH,False,235)
            v=z+d*4.08
            b(83.067,5.18,v-.055,83.16,16.41,v+.055,ASH,False,238)
            for k in (5.18,16.31):
                b(83.064,k,v,83.159,k+.114,v-d*1.88,ASH,False,235)
                b(83.057,k+(1.46 if k<6 else -1.46),v-d*1.89,83.157,k+.105,v-d*1.78,ASH,False,190)
        b(82.72,4.67 if abs(j)<2 else F,z-.054,83.08,17.36,z+.054,SASH,False,255)
    for i in range(1,10):
        y=F+1.8*i
        if i==1:
            for s in (-1,1):b(82.697,y-.05,s*14.4,83.08,y+.05,s*33.6,SASH,False,207)
        else:
            b(82.696,y-.05,-33.6,83.08,y+.05,33.6,SASH,False,207)
    for y in (5.24,10.17,15.08):
        b(82.712,y,-33.6,82.796,y+.156,33.6,AL,False,136)

    # Three entrance bays under a thin white canopy. Leave the straight and
    # side routes through both sets of glass vestibule doors open.
    for s in (-1,1):
        for v in (2.24,4.15,8.12,10.2,13.73):
            z=v*s
            b(82.71,F,z-.074,83.21,4.7,z+.074,SASH,True,167)
        for u,v in ((2.26,4.12),(8.14,10.17),(13.75,14.4)):
            b(82.88,F,s*u,82.996,4.63,s*v,'4a6474',True,151)
            b(82.81,2.23,s*u,83.03,2.34,s*v,AL,False,95)
        for u,v in ((0,2.25),(4.12,8.16),(10.15,13.76)):
            b(82.78,3.94,s*u,83.06,4.65,s*v,INK,False,151)
        b(82.72,F,s*14.31,87.42,4.923,s*14.45,SASH,True,164)
        b(82.83,4.89,s*14.31,91.15,5.2,s*14.49,WHITE,False,190)
    b(82.71,4.72,-14.68,91.11,5.10,14.68,WHITE,True,243)
    b(83.23,5.11,-14.5,91,5.21,14.5,AL,False,209)
    for i in range(-7,8):
        z=i*1.92
        b(83.18,4.64,z-.04,90.95,4.73,z+.04,AL,False,117)
        b(88.65,4.58,z-.36,88.89,4.705,z+.36,'fff9dd',False,86)
    b(91,4.28,-14.69,91.24,5.23,14.69,PORCELAIN,False,245)
    b(91.22,4.302,-5.08,91.32,5.194,5.08,INK,False,244)
    t.label('entry',91.345,4.744,0,8.31,1.43,'ffffff',1,170)

def wings(t):
    b=t.b
    for s in (-1,1):
        # The outer bay of each colonnade is solid, with stacked square lights.
        t.wall(82.92,s*33.59,s*43.33,F,17.36,WHITE,.39)
        for i in range(5):
            z=s*(34.86+i*1.79)
            for y,h in [(1.25,3.1),(5.39,2.78),(9.19,2.72),(12.93,2.76)]:
                b(83.114,y,z-.617,83.211,y+h,z+.617,'456677',False,241)
                b(83.207,y+h*.59,z-.62,83.274,y+h*.59+.08,z+.62,SASH,False,162)
        # Long, lower ribbons on the two side wings, interrupted at the door.
        t.wall(82.92,s*43.33,s*79.5,4.65,16.5,WHITE,.49)
        for u,v in [(43.33,59.5),(65.5,79.5)]:
            t.wall(82.92,s*u,s*v,F,4.65,'456677',.49)
            for i in range(1,9):
                z=s*(u+i*(v-u)/9)
                b(82.63,F,z-.045,83.27,4.68,z+.045,SASH,False,178)
        for y,h in [(5.83,2.93),(10.06,2.42),(14.2,1.79)]:
            b(83.167,y,s*43.36,83.202,y+h,s*79.42,'3c535f',False,244)
            for i in range(21):
                z=s*(43.4+1.797*i)
                b(83.19,y,z-.062,83.32,y+h,z+.062,ASH if i%5 else WHITE,False,184)
            b(83.19,y+.68,s*43.35,83.27,y+.747,s*79.4,SASH,False,190)
        for y in (4.57,8.76,12.48,16.03):
            b(83.09,y,s*43.24,83.55,y+.48,s*79.5,WHITE,False,251)
            b(83.21,y-.15,s*43.24,83.559,y,s*79.48,INK,False,224)
        b(82.58,4.56,s*58.65,85.28,5.49,s*66.35,INK,True,203)
        b(82.55,5.48,s*58.43,85.4,5.68,s*66.57,WHITE,False,200)
        t.label('ticket' if s>0 else 'service',85.306,5.025,s*62.5,6.5,1.58,'ffffff',1,152)
        # End elevations are extrapolated from the front and platform returns.
        b(18,F,s*79.15,83.7,16.56,s*79.5,WHITE,True,255)
        for y,h in ((2.22,4.16),(9.46,3.52)):
            for i in range(7):
                x=21.74+8.8*i
                b(x,y,s*79.49,x+6.1,y+h,s*79.59,'456677',False,239)
                for u in (1.52,3.04,4.56):
                    b(x+u,y,s*79.578,x+u+.098,y+h,s*79.68,SASH,False,185)
                b(x,y+h*.66,s*79.576,x+6.1,y+h*.66+.091,s*79.65,AL,False,184)
        for y in (8.76,12.98,16.03):
            b(18,y,s*79.46,83.56,y+.49,s*79.71,WHITE,False,225)
            b(18,y-.155,s*79.454,83.55,y,s*79.712,INK,False,217)

def exterior(self):
    b=self.b
    b(18,F-.8,-79.5,83.7,F,79.5,'d1d5d5',True,255)
    b(18,16.5,-79.5,83.7,17.15,79.5,'c2cbd1',True,255)
    b(18,17.15,-43.2,83.35,21.56,43.2,UMBRA,True,255)
    # Narrow bamboo-slip louvres along the clerestory. Leave the back
    # transom windows at 17.67 m clear of this timber screen.
    for j in range(-53,54):
        z=j*.806
        b(83.33,17.29,z-.186,83.81,21.57,z+.186,WOOD if j%3 else BROWN,False,234)
        b(17.795,17.29,z-.174,18.03,21.57,z+.174,BROWN,False,190)
    for z in (-43.2,43.2):
        for x in range(19,84):
            b(x,17.2,z-.17,x+.44,21.56,z+.17,BROWN,False,194)
    # Nine spans. The first and last flank seven tall glazed openings.
    for i in range(10):
        z=9.6*(i-4.5)
        round_post(self,85.8,z)
        bracket(self,85.8,z,True)
        if i<9:bracket(self,85.8,z+4.8,False)
    for y,h,x,w,c in [(17.35,.51,86.68,44.13,BROWN),(17.84,.21,86.82,44.31,WOOD),
                       (18.45,.125,85.96,44.5,HONEY),(19.61,.34,86.66,45.14,UMBRA),
                       (21.13,.43,87.72,46.65,BROWN)]:
        b(83.23,y,-w,x,y+h,w,c,False,255)
    # Horizontal fascia bands with deep reveals under the high cornice.
    for x,X,w,y,Y,c in [(15.1,88.95,48.1,21.56,21.79,INK),
                         (14.64,89.37,48.66,21.79,22.01,PORCELAIN),
                         (14.59,89.42,48.76,22.01,22.18,AL),
                         (14.31,89.71,49.04,22.18,23.29,WHITE),
                         (14.25,89.76,49.1,23.29,23.40,PORCELAIN),
                         (14.03,89.98,49.4,23.40,23.71,'546372')]:
        b(x,y,-w,X,Y,w,c,y==22.18,255)
    for j in range(7):
        h=23.71+j*.111
        b(14.15+j*4,h,-49.15+j*4,89.85-j*4,h+.111,49.15-j*4,'697c88',False,246)
    for i in range(-12,13):
        z=i*3.846
        for s in (-1,1):
            x=52+s*33.91
            b(x-3.884,23.71,z-.061,x+3.886,23.852,z+.061,ASH,False,193)
    for x,side in [(88.01,1),(16,-1)]:
        for z in (-10.1,-7.23,-4.32,-1.45,1.45,4.32,7.23,10.1):
            b(x-.055,23.72,z-.054,x+.055,27.58,z+.054,'546372',False,240)
        for y in (24.55,27.21):
            b(x-.063,y,-10.33,x+.062,y+.081,10.33,'546372',False,241)
        self.label('roof',x+side*.098,26.28,0,24.5,5.46,'e32736',side,255)
    curtain(self)
    wings(self)
