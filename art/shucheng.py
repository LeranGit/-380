"""Shucheng East: two tea-ridge courts under an asymmetric folding roof.

The sculptures and planting are original game architecture, not a survey of
the real station. Transport coordinates are shared with the three main stops.
"""
from math import sin, pi
from terminal import F, U

INK='243c36'; JADE='3c6f60'; CEL='8eb3a3'; PALE='ebe3ce'
PEARL='d7c9ad'; GOLD='bb9856'; WOOD='77513c'; LAMP='ffeeae'
PINE='456a43'; CLAY='9c654f'; WATER='457f83'; GLASS='83ad9d'

def structure(t):
    b=t.b
    # Raised interior slab shared only at the existing road and platform seams.
    b(18,F-.80,-79.5,83.7,F,79.5,PEARL,True,255)
    # Two shaded service ends; only the central porch opens to the upper road.
    for a,z in [(-79.5,-15.4),(15.4,79.5)]:
        b(82.68,F,a,83.1,F+1.32,z,PALE,True,230)
        b(82.82,F+1.32,a,82.93,9.05,z,GLASS,True,230)
        for q in range(int(a)+2,int(z),4):
            b(82.59,F,q-.12,83.15,9.23,q+.12,INK,True,236)
    for v in (-1,1):
        z=79.36*v
        b(18,F,z-.23,83.1,10.07,z+.23,PALE,True,244)
        b(17.97,F,z-.30,83.28,F+.86,z+.30,JADE,True,244)
        for x in [21,31,59,72,80]:
            b(x,F+2.1,z+.24*v,x+1.7,9.71,z+.291*v,CEL,False,228)
    # Separated ground and gallery opening to both platforms.
    for a,z in [(-79.5,-4),(4,79.5)]:
        b(18.03,F,a,18.38,F+1.24,z,JADE,True,233)
        b(18.12,F+1.24,a,18.26,14.03,z,GLASS,True,247)
    b(18.03,4.62,-4,18.38,U-.04,4,PALE,True,247)
    b(18.03,13.73,-4,18.38,14.86,4,JADE,True,247)
    for z in range(-75,76,5):
        if -4 < z < 4:continue
        b(17.99,F,z-.19,18.42,14.08,z+.19,INK,True,218)
    # Other than the portal, a solid landside/paid boundary meets both end walls.
    # No side gap, alcove or upper gallery access can bypass the ground check.
    for a,z in [(-79.5,-1.57),(1.57,79.5)]:
        b(70.49,F,a,70.76,F+1.48,z,PEARL,True,217)
        b(70.51,F+1.48,a,70.71,7.89,z,GLASS,True,240)
        for q in range(int(a)+2,int(z),4):
            b(70.44,F,q-.10,70.81,7.91,q+.10,JADE,True,225)
    b(70.49,F+2.51,-1.58,70.76,7.89,1.58,JADE,True,179)
    # Main canopy: two leaf-like curves meet at an asymmetric lantern ridge.
    # Panels have real thickness; all foliage and seats live on actual floors.
    for j in range(64):
        z=-80+j*2.5; q=z+1.25
        u=(q+80)/160
        ridge=16.37+7.05*sin(pi*u)**1.34+1.14*sin(2*pi*u)
        hx=48+5.6*sin(pi*u*1.38)
        nose=83.69+4.6*sin(pi*u)**.72
        heel=16.65-1.60*sin(pi*u)
        mid=(hx-heel)/(nose-heel)
        edge=12.89+1.7*sin(pi*u)
        def elevation(m):
            rise=m/mid if m<mid else (1-m)/(1-mid)
            return edge+(ridge-edge)*(max(0,rise)**.82)
        for k in range(15):
            a=k/15; c=(k+1)/15; m=(a+c)*.5
            x=heel+(nose-heel)*a; X=heel+(nose-heel)*c
            y=elevation(m)
            if k:
                prev=elevation(m-1/15)
                # Seal each terraced rise except the one intentional skylight.
                # Turning the reveal into a standing seam avoids unintended
                # sky-wide stripes when the leaf is seen at oblique angles.
                b(x-.072,min(y,prev)+.025,z,x+.072,max(y,prev)+.31,z+2.501,
                  GOLD if k in (8,9) and 5<j<58 else INK,True,244)
            if k==8 and 5<j<58:
                b(x,y-.04,z,X,y+.32,z+2.501,GLASS,True,250)
                b(x,y-.33,z,X,y-.04,z+.15,INK,True,237)
                continue
            color=(JADE,'315a51','365e53','497468')[((j//5)+k//4)%4]
            b(x,y,z,X+.01,y+.43,z+2.501,color,True,252)
            if j%8==1:
                b(x-.03,y-.29,z-.09,X+.04,y+.03,z+.12,WOOD,True,214)
        if 3<j<60:
            b(nose-.47,12.77+1.67*sin(pi*u),z,nose+.075,13.12+1.67*sin(pi*u),z+2.502,GOLD,True,252)
    # Front lattice traces an open cloth awning; just four supports frame the porch.
    for z in (-15,-7.9,7.9,15):
        b(82.3,F,z-.25,83.05,12.71,z+.25,INK,True,230)
        b(82.26,F,z-.32,83.11,F+.63,z+.32,PEARL,True,216)
    b(82.28,7.91,-15.4,86.9,8.29,15.4,JADE,True,238)
    b(83.18,8.27,-8.03,83.59,10.36,8.03,INK,True,240)
    b(83.6,8.35,-7.97,83.75,8.48,7.97,GOLD,False,240)
    title(t,'舒城东站',83.77,9.32,0,14.8,1.83,230)
    title(t,'进站安检',83.43,7.60,0,9.2,.66,104)
    # Under-eave fans are open between their ribs, not filled with a flat wall.
    for z0 in [-55,-32,29,56]:
        for j in range(-8,9):
            v=j/8; z=z0+j*.66; x=83.15+2.15*(1-v*v)
            y=10.47+1.83*(1-v*v)
            b(x-.13,9.24+abs(v)*.58,z-.105,x+.13,y,z+.105,GOLD,True,215)
            if j%4==0:b(x-.17,y-.22,z-.19,x+.17,y+.05,z+.19,INK,False,216)
    # Screen inlays and a low vignette under the outer arcade reinforce the name
    # without blocking the actual lower plaza (+X) or the exit at z=20.
    for q in (-48,-12,12,48):
        b(108.1,-4.39,q-.43,111.4,-4.03,q+.43,PEARL,True,157)
        b(108.37,-4.03,q-.35,111.17,-3.64,q+.35,PINE,True,155)

def title(t,text,x,y,z,w,h,dist=92):
    # Atlas already supports individually rendered characters. The @ prefix
    # names text rather than a mask; it does not change other stations' labels.
    t.signs.append(('@'+text,x,y,z,w,h,LAMP,1,dist))

def bench(t,x,y,z,length,color,side=1):
    b=t.b; half=length*.5
    for d in (-1,1):b(x-.41,y,z+d*half-.06,x+.39,y+.45,z+d*half+.06,WOOD,True,92)
    b(x-.46,y+.38,z-half,x+.46,y+.50,z+half,color,True,95)
    b(x+side*.38-.07,y+.50,z-half,x+side*.38+.07,y+.95,z+half,INK,True,95)

def table(t,x,y,z,length=2.1):
    b=t.b; h=length*.5
    for d in (-1,1):
        b(x-.09,y,z+d*(h-.18)-.06,x+.09,y+.73,z+d*(h-.18)+.06,INK,True,88)
    b(x-.45,y+.71,z-h,x+.45,y+.82,z+h,PEARL,True,109)

def alcove(t,name,x,y,z,w,d,kind):
    b=t.b
    a=x-w*.5; X=x+w*.5; lo=z-d*.5; hi=z+d*.5
    # Decor is confined to perimeter and leaves a 3 m entrance from +X and a
    # lateral opening to the concourse on both sides of the feature.
    b(a,y+.008,lo,X,y+.021,hi,'b7a47e' if kind=='tea' else 'a4b1a0',False,124)
    b(a,y+.026,lo,X,y+.036,lo+.085,GOLD,False,114)
    b(a,y+.026,hi-.085,X,y+.036,hi,GOLD,False,114)
    for v in (-1,1):
        q=z+v*(d*.5-.55)
        b(a+.22,y,q-.11,a+.43,y+4.18,q+.11,INK,True,125)
        b(X-.31,y,q-.11,X-.09,y+4.18,q+.11,INK,True,125)
        b(a+.19,y+3.87,q-.16,X-.08,y+4.16,q+.16,JADE,True,129)
    b(a+.05,y+3.8,lo+.3,a+.4,y+4.24,hi-.3,JADE,True,135)
    title(t,name,a+.425,y+3.50,z,d-1.6,.67)
    for j in range(9):
        q=lo+.62+j*(d-1.24)/8
        x1=a+.48+(X-a-.97)*(.15+.82*(1-(2*j/8-1)**2))
        b(a+.46,y+4.06,q-.074,x1,y+4.19,q+.074,WOOD,True,104)
    if kind=='tea':
        for v in (-1,1):
            q=z+v*d*.29
            table(t,x-.24,y,q,2.65)
            for s in (-1,1):bench(t,x-.24+s*1.35,y,q,2.15,CLAY,-s)
            for j in range(3):
                r=q-.61+j*.59
                b(x-.39,y+.82,r-.09,x-.09,y+.96,r+.10,LAMP,True,54)
    elif kind=='look':
        for v in (-1,1):
            q=z+v*d*.28
            # Forward seats face the railway. The windows behind the floor edge
            # remain actual solid glazing, so leaning into the view is safe.
            for j in range(2):bench(t,x+j*1.9,y,q,2.5,CEL,1)
            b(a+.62,y,q-1.3,a+1.06,y+.96,q+1.3,PEARL,True,85)
    elif kind=='history':
        for v in (-1,1):
            q=z+v*d*.28
            b(a+.68,y,q-1.21,a+2.38,y+.72,q+1.21,WOOD,True,94)
            b(a+.74,y+.72,q-1.13,a+2.32,y+1.94,q+1.13,GLASS,True,94)
            for j in range(8):
                r=q-1.01+j*.29
                b(a+1.16,y+.75,r,a+1.45,y+1.43-j*.061,r+.22,CLAY if j%2 else GOLD,True,80)
    else:
        for v in (-1,1):
            q=z+v*d*.28
            bench(t,x,y,q,2.4,CEL,1)
            for j in range(3):
                r=q-1.5+j*1.43
                b(a+.54,y,r-.46,a+1.64,y+.62,r+.46,PEARL,True,99)
                for k in range(3):
                    y0=y+.61+.22*k;s=.49-.12*k
                    b(a+1.09-s,y0,r-s,a+1.09+s,y0+.29,r+s,PINE if j%2 else CEL,True,81)

def rooms(t):
    b=t.b
    # The landside pockets are usable without tickets. A continuous clear
    # centre aisle from the doors goes past both existing kiosk coordinates.
    alcove(t,'问路休息区',77.31,F,-23,6.2,13,'look')
    alcove(t,'舒城旧影',77.31,F,21,6.2,13.3,'history')
    # Paid lower halls and upper observation wing trade copy-pasted bench
    # banks for distinct activities. Lift approaches and both stair flights
    # retain a central route at each level.
    for item in [
        ('茶客长桌',37.8,F,-31.8,14,17,'tea'),
        ('茶山候车园',37.6,F,30.6,14,16,'garden'),
        ('县城旧图室',62.1,F,-42.5,13.2,15,'history'),
        ('旅客候车区',61.6,F,39.5,13,16,'look'),
        ('观车长廊',28.2,U,-56.1,15,21,'look'),
        ('高台阅览区',35.4,U,38.6,13,21,'history'),
        ('茶山小憩',65.2,U,41.15,14,13,'tea'),
        ('家乡风物',64.9,U,-41.65,14,13,'garden'),
    ]:alcove(t,*item)
    # Viewing edge is beyond the gate wall and not across a void. A low
    # broad step brings standing visitors up to the glazed railway edge.
    b(18.44,U-.03,-63.8,22.95,U+.18,-49.95,PEARL,True,123)
    b(22.89,U+.181,-63.78,22.98,U+.196,-49.97,GOLD,False,104)
    for q in (-61.23,-52.39):bench(t,22.18,U+.18,q,2.82,CEL,1)
    # Continuous route bands above the floor, not slabs to trip over.
    for z,col in [(-1.03,JADE),(1.03,GOLD)]:
        b(19,F+.01,z-.036,83.63,F+.024,z+.036,col,False,151)
    for q in (-1,1):
        for z in (13,21,31,49,60,70):
            b(29,U+.008,q*z-.017,46,U+.018,q*z+.017,CEL,False,114)
        # Overhead warm lines lead into the two unblocked waiting wings.
        for z in (13,25,41,61):
            b(25,7.71,q*z-.09,43.8,7.79,q*z+.09,LAMP,False,94)
            if z!=13:b(27,15.61,q*z-.10,42.8,15.74,q*z+.10,LAMP,False,110)
    # A central tea-ridge relief is entirely overhead. The footsteps under it
    # stay clear from both lifts and the left/right public stairs.
    for i in range(21):
        z=-13.0+i*1.3
        h=11.56+1.22*sin(pi*i/20)
        b(60.7,h,z,63.11,h+.13,z+1.2,GOLD,False,123)
        b(61.73,h-.82,z+.51,62.09,h+.02,z+.73,WOOD,False,117)
        b(61.51,h-.96,z+.39,62.31,h-.83,z+.85,LAMP,False,119)

    # Existing main-station ticket predicates include this second staffed
    # kiosk. Keep those physical stations installed instead of phantom hotspots.
    for z in (57,59,61):
        b(49.71,F,z-.55,50.66,F+2.25,z+.55,PEARL,True,109)
        b(50.66,F+.69,z-.4,50.725,F+1.84,z+.4,INK,True,99)
        b(50.726,F+1.12,z-.34,50.74,F+1.77,z+.34,JADE,False,96)
        b(50.721,F+.77,z-.35,50.74,F+.91,z+.35,GOLD,False,96)
    title(t,'自助售票',50.751,F+2.69,59,5.9,.61)
    b(43.01,F,57,43.53,F+1.1,71.9,JADE,True,101)
    b(43.34,F+1.09,56.91,44.24,F+1.18,72,PEARL,True,102)
    title(t,'票务服务',43.76,F+2.33,64.5,9.1,.82)

def furnish_hubs(t):
    """Pocket functions in former bench rows in the existing main hall."""
    for name,x,y,z,w,d,kind in [
        ('候车阅读区',32.7,F,-35.7,13,6.1,'history'),
        ('家庭候车区',32.7,F,35.5,13,6.0,'tea'),
        ('上层休息区',34.8,U,-36.3,13,6.5,'look'),
        ('旅客候车区',34.8,U,36.3,13,6.5,'garden'),
    ]:alcove(t,name,x,y,z,w,d,kind)
