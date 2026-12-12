"""Tongcheng East forecourt, built against the common terminal datum.

Survey anchors are the station facade, raised drop-off lane, central flights,
covered escalators, round forecourt and four planting beds. Lane widths,
approach slopes and circulation gaps are approximate within the map footprint.
"""
from math import sqrt, cos, sin, pi
from terminal import F, L, WHITE, INK, AL, STONE

def plaza(self):
    b=self.b
    # Lower square. Keep the protected exit floor at z=-20 free of duplicate
    # faces. The upper apron abuts the entrance without a step at x=83.7.
    b(107,L-.69,-112,177,L,112,'cdd4d3',True,255)
    for a,c in [(-112,-24),(-16,112)]:
        b(83.7,L-.69,a,107,L,c,'b5c6ce',True,255)
    b(83.7,F-.76,-79.5,107,F,79.5,'c5cace',True,255)
    b(94,F,-79.5,105,F+.024,79.5,'485465',False,245)
    for x in (94.2,104.73):
        b(x,F+.024,-79.5,x+.11,F+.034,79.5,'f1ebe1')
    for z in range(-78,78,6):
        if abs(z+1.5)>6:b(99.43,F+.024,z,99.57,F+.038,z+2.95,'f1ebe1')
    for i in range(-6,7):
        b(94.45,F+.024,i*.86-.22,104.6,F+.04,i*.86+.22,WHITE)
    for s in (-1,1):
        # Paired directional marks on the high road and removable bollards.
        for t in (13,43,66):
            for x in (96.75,102.25):
                b(x-.095,F+.028,s*(t-1.1),x+.095,F+.042,s*(t+.5),WHITE,False,104)
                for k in range(3):
                    w=.48-.16*k
                    b(x-w,F+.028,s*(t+.5+.25*k),x+w,F+.042,s*(t+.75+.25*k),WHITE,False,104)
        for j in range(9):
            z=s*(6.82+2.4*j)
            b(92.32,F,z-.11,92.55,F+.82,z+.11,'64747b',True,102)
            b(92.3,F+.61,z-.129,92.57,F+.73,z+.129,WHITE,False,88)
        for z in (19,42,66):
            z*=s
            b(105.65,F,z-.117,105.88,F+6.57,z+.117,AL,True,214)
            b(102.45,F+6.44,z-.114,105.94,F+6.63,z+.114,WHITE)
            b(102.42,F+6.28,z-.28,103.87,F+6.45,z+.28,'fffee7')
        # Two approach ramps. The rise stays within the player's step height.
        for j in range(22):
            z=s*(79.5+j*32.5/22)
            Z=s*(79.5+(j+1)*32.5/22)
            y=F-(j+1)*.25
            if j<21:b(92,L-.07,z,106.6,y,Z,'9dadb2',True,236)
            b(94,y,z,105,y+.025,Z,'485465',False,217)
            for x in (92.22,106.15):
                b(x-.14,y,z,x+.14,y+.79,Z,'e1e9eb',True,205)
            if not j%3:b(99.42,y+.025,z,99.58,y+.039,Z,WHITE,False,130)
        # The retaining facade stops before the lower exit. White horizontal
        # louvers frame the gaps in front of the shaded lower carriageway.
        for a,c in ((15.65,25.55),(32.8,79.42)):
            self.rail(106.84,F,s*a,106.84,s*c)
        for t in (16,24,34,44,54,64,74):
            z=s*t
            b(105.86,L,z-.29,106.63,.35,z+.29,'aeb2b2',True,197)
            b(105.71,-.83,z-.44,106.85,-.46,z+.44,STONE)
        # Sheltered side escalators. Two standing lanes, a clear sightline
        # through the portal and a stepped metal roof with transverse ribs.
        z=29.2*s
        for j in range(22):
            x=118-.5*j
            y=L+.25*(j+1)
            b(x-.5,L-.031,z-3.47,x,y,z+3.47,'506171',True)
            b(x-.052,y,z-3.41,x,y+.018,z+3.41,'edb04d',False,84)
            for d in (-3.48,0,3.48):
                q=z+d
                b(x-.5,y-.19,q-.071,x,y+.986,q+.071,'7795a4',True,120)
                b(x-.5,y+.986,q-.092,x,y+1.066,q+.092,INK,False,112)
        for j in range(12):
            x=118.5-j
            y=L+4.35+.5*j
            b(x-1,y-.12,z-3.93,x,y+.151,z+3.93,'456477',False,210)
            b(x-.056,y-.43,z-4.03,x+.033,y+.19,z+4.03,'b0b9bf')
            for d in (-3.85,3.85):
                b(x-1,y-.41,z+d-.115,x,y+.19,z+d+.115,'d6dddc')
        for x in (107.58,112.58,117.58):
            for d in (-3.6,3.6):
                b(x-.098,L,z+d-.098,x+.098,L+4.28+(118.5-x)*.5,z+d+.098,WHITE,True,169)
        b(105.1,F+3.22,z-3.93,106.5,F+3.46,z+3.93,'456477')
    for a,c in ((-79.45,-32.82),(-25.54,-24.1),(-15.95,25.54),(32.82,79.45)):
        b(106.46,-.58,a,106.98,.36,c,'687b88',False,214)
        for j in range(4):
            b(106.98,-.48+.218*j,a,107.07,-.389+.218*j,c,'e3e9eb',False,188)
    # Broad central staircase with two level rest landings and continuous
    # handrails. Leave the axial lane and the +6 m teleport line open.
    sections=[]
    x=120.4
    for j in range(22):
        if j in (7,15):
            sections.append((x-1.2,x,L+.25*j,True))
            x-=1.2
        sections.append((x-.5,x,L+.25*(j+1),False))
        x-=.5
    for j,(a,c,y,rest) in enumerate(sections):
        b(a,L-.03,-15.48,c,y,15.48,'e1e7e9' if not rest else 'b5c6ce',True,241)
        b(c-.046,y,-15.47,c,y+.009,15.47,'a5b5bb',False,122)
        for z in (-15.42,-10.25,-4.16,4.16,10.25,15.42):
            edge=abs(z)>15
            if edge:
                b(a,y-.39,z-.156,c,y+.92,z+.156,'c5cfce',True,183)
            elif j%3==0 or j==23:
                b(a+.085,y,z-.049,a+.186,y+.948,z+.049,'65798a',False,122)
            b(a,y+.902,z-.082,c,y+1.012,z+.082,'65798a',not edge,143)
            if j<23 and not sections[j+1][3]:
                b(a-.041,y+1.01,z-.071,a+.041,y+1.235,z+.071,'65798a',False,123)
    # Stone inscription and rounded planting plinth. The viewer sees the
    # four characters from +X, reading right to left. Keep z=6 passable.
    for k,(half,width,color) in enumerate([(4.99,1.91,'788f99'),(4.58,2.39,'798487'),(3.74,2.78,'888e89')]):
        b(161-width,L-.02,-half,161+width,L+.32+k*.028,half,color,True)
        b(161-width+.13,L+.32+k*.028,-half+.1,161+width-.13,L+.485+k*.028,half-.1,'637f48')
    for j in range(-9,10):
        z=j*.452
        top=L+3.11-.003*j*j+(j%4)*.033
        b(160.26+.026*(j%5),L+.4,z-.227,161.92-.002*j*j,top,z+.227,
          ['c68537','c7863f','d69144','c7863f'][j%4],True,227)
    self.label('wall',161.953,L+1.826,0,7.54,2.17,'bc2a20',1,158)
    # Four arcs framing the central paving medallion. The gaps are aligned
    # with the lower station exit and the path around the inscription.
    cx=141.1
    for sx in (-1,1):
        for sz in (-1,1):
            for i in range(22):
                x=4+i*.55
                a=max(7.65,sqrt(max(0,15.25**2-(x+.27)**2)))
                c=sqrt(18.4**2-(x+.27)**2)
                if c<a+.2:continue
                q=cx+sx*x
                r=q+sx*.55
                b(q,L,sz*a,r,L+.28,sz*c,'888e89',True,199)
                b(q,L+.28,sz*(a+.16),r,L+.515+(.028*(i%3)),sz*(c-.13),'548054' if i%8<6 else '729e55',False,202)
            for i in range(18):
                # Two thin inset bands, made as short overlapping pavers.
                a=i*pi/36
                c=(i+1)*pi/36
                for radius,col in ((9.8,'94a5aa'),(10.68,'a5b5bb')):
                    x=radius*sin(a)
                    X=radius*sin(c)
                    u=radius*cos(a)
                    v=radius*cos(c)
                    b(cx+sx*x,L,sz*max(0,v-.11),cx+sx*X,L+.019,sz*(u+.11),col,False,127)
    for z in (-34,-26,-20,20,26,34):
        b(107.1,L,z-.19,176.9,L+.013,z+.19,'9caaae',False,134)
    for x in range(122,176,5):
        b(x,L,-39,x+.042,L+.007,39,'a5b5bb',False,106)
    for s in (-1,1):
        # Pairs of square lanterns frame the foot of the stairs.
        for x,t in ((122,14),(122,23),(132,23),(142,23),(152,23),(162,23),(172,23)):
            z=s*t
            for low,high,w,col in ((0,.61,.29,INK),(.61,3.97,.14,'8c8177'),(3.97,4.27,.29,INK),
                                   (4.27,4.92,.32,'fff4cd'),(4.92,5.12,.39,INK)):
                b(x-w,L+low,z-w,x+w,L+high,z+w,col,low==.61,168)
        # Off-axis tree belts, bus bays and flat-roofed carports.
        # Parking space counts are compressed to stay inside the game bounds.
        for z in (37,65,94):
            b(112,L,s*(z-1.54),173,L+.31,s*(z+1.54),'888e89',True,212)
            b(112.17,L+.31,s*(z-1.37),172.83,L+.45,s*(z+1.37),'6d9348')
            for j in range(8):
                x=115+j*7.8
                h=L+4.02+.25*(j%4)
                p=s*z
                b(x-.162,L+.45,p-.162,x+.162,h,p+.162,'725340',True,169)
                b(x-1.75,h-1.53,p-1.56,x+1.75,h+.56,p+1.56,'548054')
                b(x-1.23,h+.56,p-1.15,x+1.23,h+1.48,p+1.15,'729e55')
        for z,depth in ((40,22),(68,23),(97,13)):
            b(111,L,s*z,174,L+.023,s*(z+depth),'677786',False,221)
            for x in range(114,174,4):
                b(x,L+.023,s*(z+1),x+.099,L+.039,s*(z+6.78),WHITE,False,118)
            for x in (114,136,158):
                p=s*(z+4.25)
                for t in (1,13):
                    b(x+t,L,p-.121,x+t+.242,L+3.58,p+.121,'9cabb4',True,138)
                    b(x+t-.14,L+3.48,p-3.65,x+t+.33,L+3.68,p+3.65,WHITE)
                b(x,L+3.68,p-3.72,x+14.28,L+3.87,p+3.72,'304d62',False,225)
                for t in range(8):
                    b(x+t*2,L+3.87,p-3.71,x+t*2+.064,L+3.903,p+3.71,'6d8393',False,177)
                b(x,L+3.87,p-.036,x+14.28,L+3.91,p+.036,'6d8393',False,177)
