"""Tongcheng East forecourt, built against the common terminal datum.

Survey anchors are the station facade, raised drop-off lane, open arcade,
covered lateral escalators, round forecourt and four planting beds. Lane widths,
approach slopes and circulation gaps are approximate within the map footprint.
"""
from math import sqrt, cos, sin, pi
from terminal import F, L, WHITE, INK, AL, STONE

# The two framed voids sit against the station, inboard of the drop-off road.
# Only the above-deck profile is photo constrained. The entrance arcade and
# the returning pedestrian route underneath the viaduct are approximations.
MID=89.4
START=29.5
END=40.5

def upper_apron(t):
    floor=lambda a,z,c,Z:t.b(a,F-.76,z,c,F,Z,'c5cace',True,255)
    floor(83.7,-79.5,MID-1.72,79.5)
    floor(MID+1.72,-79.5,107,79.5)
    for lo,hi in ((-79.5,-END),(-26,26),(END,79.5)):
        floor(MID-1.72,lo,MID+1.72,hi)

def sheltered_flight(t,s):
    """One outward-rising bank, reached by turning after the lower entrance."""
    b=t.b
    # Support shell wraps the undercroft. Leave a side opening at the toe.
    x=MID
    for a,c,p in [(26,END,x-1.74),(29.46,END,x+1.74)]:
        b(p-.06,L,s*a,p+.06,F-.012,s*c,'9dadb2',True,164)
    b(x-1.68,L,s*25.83,x+1.68,F-.76,s*26,'b5c6ce',True,145)
    b(x-1.74,L,s*END,x+1.74,F-.76,s*(END+.15),AL,True,164)
    # Static, walkable, with a yellow tread edge, steel skirts, glass and
    # continuous rubber handrails at the same height on the mirrored flight.
    for i in range(22):
        a=START+.5*i
        y=L+.25*(i+1)
        z,Z=s*a,s*(a+.5)
        b(x-1.68,max(L,y-.56),z,x+1.68,y,Z,'506171',True,197)
        b(x-.75,y,z,x+.75,y+.014,s*(a+.045),'edb04d',False,82)
        b(x-.75,y-.21,s*(a-.006),x+.75,y-.03,z,'64747b',False,47)
        for d in (-1,1):
            p=x+.84*d
            b(p-.065,y+.106,z,p+.065,y+.93,Z,'7795a4',True,128)
            b(p-.094,y+.93,z,p+.094,y+1.019,Z,INK,False,124)
            b(p-.076,y+.69,s*(a-.024),p+.076,y+.938,s*(a+.024),INK,False,86)
            b(x+d*.755,y,z,x+d*1.68,y+.106,Z,AL,False,112)
    for a,c,y in ((START-1,START,L),(END,END+1,F)):
        b(x-.764,y,s*a,x+.764,y+.014,s*c,'9dadb2',False,108)
        for j in range(9):
            p=x+.157*(j-4)
            b(p-.012,y+.014,s*a,p+.012,y+.026,s*c,'64747b',False,41)
        for d in (-1,1):
            p=x+d*.84
            b(p-.07,y,s*a,p+.07,y+.93,s*c,'7795a4',True,110)
            b(p-.096,y+.93,s*a,p+.096,y+1.019,s*c,INK,False,111)
            q=a if y==L else c
            b(p-.096,y+.14,s*(q-.075),p+.096,y+1,s*(q+.075),INK,True,107)
            b(p-.071,y+.59,s*(q-.088),p+.071,y+.723,s*(q+.088),'4dee91',False,74)
    # Raked white frame and blue-grey panes terminate in a flat upper bay.
    # Glass faces must be vertical for both the pack and glTF exporters.
    b(x-1.673,F,s*25.92,x+1.673,F+1.26,s*26.06,'78a1ae',True,216)
    for d in (-1,1):
        p=x+d*1.81
        b(p-.093,F,s*26,p+.093,F+.21,s*45,WHITE,True,212)
        b(p-.055,F+.21,s*26,p+.055,F+1.04,s*45,'78a1ae',True,211)
    for j in range(15):
        a=26+1.125*j if j<12 else 39.5+(j-12)*5.5/3
        c=26+1.125*(j+1) if j<12 else 39.5+(j-11)*5.5/3
        h=F+1.55+.25*min(j,12)
        z,Z=s*a,s*c
        b(x-1.683,h-.17,z,x+1.683,h,Z,'456477',False,235)
        b(x-1.91,h-.37,s*(a-.032),x+1.91,h+.025,s*(a+.077),AL,False,225)
        if j%3==1:b(x-.78,h-.23,s*(a+.49),x+.78,h-.17,s*(a+.67),'fff9dd',False,105)
        for d in (-1,1):
            p=x+d*1.81
            b(p-.127,h-.45,z,p+.127,h+.022,Z,WHITE,False,236)
            b(p-.05,F+1.04,z,p+.05,h-.45,Z,'78a1ae',True,224)
            if j%2==0 or j>=12:
                b(p-.137,F,s*(a-.069),p+.137,h+.05,s*(a+.069),WHITE,True,246)
    b(x-1.94,F+4.08,s*44.9,x+1.94,F+4.59,s*45.07,WHITE,False,226)
    for d in (-1,1):
        p=x+d*1.81
        b(p-.14,F,s*44.89,p+.14,F+4.56,s*45.12,WHITE,True,226)

def arcade(t):
    """The middle bay is open at ground level. Turn left or right inside."""
    b=t.b
    # Under the road the central approach splits towards both stair toes.
    # Keep station exits and supports clear and provide a continuous guide.
    b(102.32,L,-27.54,102.68,L+.016,27.54,'edb04d',False,99)
    b(102.68,L,-.18,121.4,L+.016,.18,'edb04d',False,99)
    for x in (102.5,107.5):
        b(x-.42,L+.016,-.42,x+.42,L+.023,.42,'e2a539',False,92)
    b(106.78,-.84,-7.3,107.21,.18,7.3,INK,False,169)
    t.label('entry',107.235,-.34,0,7.6,1.55,'ffffff',1,145)
    b(99.91,-1.22,-4.4,100.11,-.19,4.4,INK,False,125)
    t.label('entry',100.13,-.72,0,5.54,1.27,'ffffff',1,87)
    for s in (-1,1):
        for j in range(4):
            a=3.26+.16*j
            w=.393-.088*j
            b(100.115,-.72-w,s*a,100.145,-.72+w,s*(a+.165),WHITE,False,76)
        for k in (7.8,13.45):
            p=s*k
            b(105.7,L,p-.32,106.65,.35,p+.32,'9dadb2',True,210)
            b(106.65,L,p-.27,106.73,.32,p+.27,'884731',False,189)
            b(105.34,-.46,p-.63,106.91,.25,p+.63,WHITE,False,168)
        # Ceiling strips trace each turn. The exit to the square at +20
        # crosses this path and retains its own green sign and clear headroom.
        for k in (3,9,15,24,27):
            b(101.33,.09,s*(k-.15),103.81,.22,s*(k+.15),'fff9dd',False,92)
        for p in (92.3,96.4,100.4):
            b(p-.13,.09,s*26.3,p+.13,.22,s*28.5,'fff9dd',False,90)
        b(89.23,L,s*27.22,102.32,L+.016,s*27.58,'edb04d',False,97)
        b(89.22,L,s*27.57,89.58,L+.016,s*28.41,'edb04d',False,96)
        for p in (89.4,102.5):
            b(p-.42,L+.016,s*26.98,p+.42,L+.023,s*27.82,'e2a539',False,93)
        b(91.13,-1.21,s*25.94,91.3,-.38,s*29.38,INK,False,117)
        t.label('entry',91.322,-.797,s*27.66,3.22,.84,'ffffff',1,86)
        # Vertical fins flank the open bays, as on the forecourt elevation.
        for k in (9,10.2,11.4,31.25,32.37,35.6,36.72,37.84,38.96,40.08,41.2):
            b(106.28,L,s*(k-.12),106.72,.33,s*(k+.12),WHITE,True,196)
        sheltered_flight(t,s)

def plaza(self, site="tongcheng"):
    b=self.b
    # From the arcade to the plaza there is no intermediate stair or kerb.
    if site=="tongcheng":
        b(107,L-.69,-112,177,L,112,'cdd4d3',True,255)
    b(83.7,L-.69,-112,107,L,112,'b5c6ce',True,255)
    upper_apron(self)
    arcade(self)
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
        for t in (16,24,34,44,54,64,74):
            z=s*t
            b(105.86,L,z-.29,106.63,.35,z+.29,'aeb2b2',True,197)
            b(105.71,-.83,z-.44,106.85,-.46,z+.44,STONE)
    self.rail(106.84,F,-79.42,106.84,79.42)
    for a,c in ((-79.45,15.95),(24.1,79.45)):
        b(106.46,-.58,a,106.98,.36,c,'687b88',False,214)
        for j in range(4):
            b(106.98,-.48+.218*j,a,107.07,-.389+.218*j,c,'e3e9eb',False,188)
    if site!="tongcheng":
        from squares import build
        build(self,site)
        return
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
    self.label('wall',161.953,L+1.826,0,7.54,2.17,'392827',1,158)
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
        # Pairs of square lanterns frame the approach to the open portico.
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
