"""Two replacement station forecourts, viewed from +X. The lower hall and
street are at L, rail platform/upper dropoff at F. Coordinates are local metres.
Only x > 107 is redesigned; the civil interface, checks and doors are unaltered.
Vehicles are represented by marked lanes and bays, not simulated entities.
"""
import math
from terminal import L

# Thirty-centimetre whole-player clearance along published routes is tested
# by walk05.walk, using the exact solids emitted into the two replacement terminal bins.
O=(111,L,20)
E=(111,L,0)
S=(167,L,6)
ROUTES={
 'shucheng': {
  '入站／折桥水庭': [(175,L,-67),(168,L,-67),(168,L,-38),(118,L,-38),
    (118,L,-9),(115,L,-9),(115,L,0),E],
  '入站／无台阶横巷': [(176,L,6),S,(167,L,1),(117,L,1),(117,L,0),E],
  '出站／南水岸廊桥': [O,(115,L,20),(115,L,43),(164,L,43),
    (164,L,67),(171,L,67),(171,L,89)],
 },
 'anqing': {
  '入站／转折台地': [(172,L,-99),(162,L,-99),(162,L,-88),(147,L,-88),
    (147,L,-78),(147,L+1.50,-59.8),(128,L+1.50,-59.8),
    (128,L,-35),(118,L,-35),(118,L,0),E],
  '入站／直达低位步行带': [(175,L,-55),(170,L,-55),(170,L,6),S,
    (167,L,0),(121,L,0),E],
  '出站／客运雨棚一侧': [O,(116,L,20),(116,L,57),(116,L,81),
    (129,L,81),(129,L,99),(174,L,99)],
 }
}

def paint(t, a,z,b,Z, color, top=L, height=.016):
    t.b(a,top+.005,z,b,top+height,Z,color,False,190)

def base(t, fill, patches=(), holes=()):
    # Real floor regions are disjoint (not coplanar overdrawing decals).
    # A basin hole remains recessed, including under its walkable bridge.
    xs={107.,177.};zs={-112.,112.}
    for a,z,b,Z,_ in (*patches,*holes):xs|={a,b};zs|={z,Z}
    xs=sorted(xs);zs=sorted(zs)
    for a,b in zip(xs,xs[1:]):
        for z,Z in zip(zs,zs[1:]):
            x=(a+b)/2;m=(z+Z)/2
            def match(rect):return rect[0]<=x<rect[2] and rect[1]<=m<rect[3]
            dry=next((r[4] for r in patches if match(r)),fill)
            submerged=next((r[4] for r in holes if match(r)),None)
            if submerged:
                t.b(a,L-.64,z,b,L-.45,Z,'546462',True,220)
                t.b(a,L-.43,z,b,L-.407,Z,submerged,False,202)
            else:t.b(a,L-.62,z,b,L,Z,dry,True,255)

def signx(t,x,z,text,color='263e43', y=L+3.45, width=8.4):
    # Uses the same inline glyph atlas as the existing green exit signage.
    B=t.b; d=width/2
    B(x-.13,y-.56,z-d,x+.035,y+.56,z+d,color,True,181)
    for u in (-d+.31,d-.31):
        B(x-.168,L,z+u-.09,x+.075,y-.56,z+u+.09,color,True,159)
    t.signs.append(('@'+text,x+.054,y,z,width-.48,1.01,'fff1cb',1,172))

def rail(t,a,z,b,Z,color='486b65',top=L,h=.90):
    # Real low bounds keep carts/people separate from basin and lane edges.
    t.b(a,top,z,b,top+.19,Z,color,True,181)
    t.b(a,top+h-.11,z,b,top+h,Z,color,True,181)
    if b-a>Z-z:
        for x in range(math.ceil(a+.7),math.floor(b-.6),2):
            t.b(x-.075,top+.18,z,x+.075,top+h-.095,Z,color,True,136)
    else:
        for s in range(math.ceil(z+.7),math.floor(Z-.6),2):
            t.b(a,top+.18,s-.075,b,top+h-.095,s+.075,color,True,136)

def planter(t,a,z,b,Z, cap, green, y=L, tall=.46):
    t.b(a,y,z,b,y+tall,Z,cap,True,179)
    t.b(a+.16,y+tall,z+.16,b-.16,y+tall+.07,Z-.16,green,False,157)

def tree(t,x,z, form, trunk='65513a', y=L+.08):
    a,b,h,d=form
    t.b(x-.12,y,z-.12,x+.12,y+h,z+.12,trunk,True,160)
    for k,c in enumerate((a,b,a)):
        w=d*(1-.17*k)
        t.b(x-w,y+h+k*.48-.74,z-w*.82,x+w,y+h+k*.48-.11,z+w*.82,c,False,175)

def shelter(t,a,z,b,Z, timber, tile, *, high=4.55, axis='z', fold=False):
    """Open sided, physically supported platform. Axis controls the long
    span and post arrangement so piers never stand in the transfer lane."""
    B=t.b; y=L+high
    vmin,vmax=(z,Z) if axis=='z' else (a,b)
    n=max(2,round((vmax-vmin)/9)); wide=(b-a) if axis=='z' else Z-z
    def prism(u,j,h,U,J,H,c,col=True):
        if axis=='z':B(a+u,h,j,a+U,H,J,c,col,233)
        else:B(j,h,z+u,J,H,z+U,c,col,233)
    for i in range(n+1):
        v=vmin+.38+(vmax-vmin-.76)*i/n
        for u in (.36,wide-.36):
            prism(u-.15,v-.14,L,u+.15,v+.14,y-.1,timber)
        prism(.14,v-.21,y-.34,wide-.14,v+.21,y-.09,timber)
        prism(.61,v-.084,y-.466,wide-.61,v+.084,y-.386,'ffe7b1',False)
    for f in (0.,wide-.23):
        prism(f,vmin,y-.24,f+.23,vmax,y+.05,timber)
    n=10 if fold else 3
    for i in range(n):
        u=i*wide/n;U=(i+1)*wide/n
        h=(.94*(1-abs(2*(i+.5)/n-1))) if fold else (-.08*i)
        prism(u-.02,vmin-.28,y+h,U+.02,vmax+.28,y+h+.25,tile)
        if fold and i:
            prev=.94*(1-abs(2*(i-.5)/n-1))
            prism(u-.016,vmin-.22,y+min(h,prev)+.005,u+.016,vmax+.22,y+max(h,prev)+.17,tile)

def bridge(t,x,z,X,Z):
    # Visible mortised deck and real balustrades (wheelchair-scale width).
    B=t.b
    B(x,L-.265,z,X,L,Z,'9c8570',True,207)
    for q in range(math.ceil(x+.45),math.floor(X-.45),2):
        B(q-.026,L-.011,z+.25,q+.026,L-.002,Z-.25,'c9a784',False,170)
    rail(t,x,z,X,z+.19,'607976',h=1.)
    rail(t,x,Z-.19,X,Z,'607976',h=1.)

def river(t):
    # Two water rooms across the same forecourt; the true decks turn the
    # approach into a bent bridge route and divide outflow on the other side.
    holes=[(126,-64,159,-11,'467f81'),(122,31,158,66,'427478')]
    base(t,'a6b1a2',[
      (107,-9,177,8,'cccfb9'),(110,16,177,26,'81a798'),
      (159,-75,177,-61,'777c76'),(160,67,177,106,'8d9b85')], holes)
    for z0,Z,x0,X,zbridge in [(-64,-11,126,159,-38),(31,66,122,158,43)]:
        # No raised curb crosses either deck. The pier foundations are visible.
        for x in (x0-.26,X+.08):
            rail(t,x,z0-.18,x+.18,zbridge-3.2,'719088',h=.78)
            rail(t,x,zbridge+3.2,x+.18,Z+.18,'719088',h=.78)
        rail(t,x0-.26,z0-.19,X+.26,z0-.02,'719088',h=.78)
        rail(t,x0-.26,Z+.02,X+.26,Z+.19,'719088',h=.78)
        bridge(t,x0,zbridge-3.2,X,zbridge+3.2)
    # Long folding tea pavilion recognisable from both +X and across the water.
    shelter(t,162,-70,175,-42,'475b4b','537a69',axis='z',high=4.45,fold=True)
    shelter(t,160,51,175,70,'41685f','456c61',axis='z',high=3.58)
    for x,z in ((114.2,-25.5),(120,-54),(165,-23),(168,77),(169,91),(113,69)):
        planter(t,x-1.4,z-1.3,x+1.4,z+1.3,'88947c','507557',tall=.39)
        tree(t,x,z,('356650','6d8854',3.63,1.57),y=L+.4)
    signx(t,168.4,-30.2,'水岸步道','315d54',width=8.2)
    signx(t,170,55.8,'出站候车','34684f',width=7.6)
    paint(t,111.8,19.12,119.6,19.35,'326b53')
    paint(t,114.25,19.35,114.44,42.4,'326b53')
    # Discrete water reeds leave the visible sections of the channel open.
    for x,z in ((128,-59),(154,-16),(155,60),(126,60)):
        for i in range(4):
            t.b(x+i*.47,L-.43,z-.09,x+i*.47+.064,L+.39+(i%3)*.16,z+.09,
                '547762',False,139)

def terrace(t):
    # A diagonal decision sequence: two separated promenades follow the rail
    # orientation, while the main descent deliberately turns across the plaza.
    # Compared with either prior square this has two distinct usable levels.
    base(t,'a5abae',[(107,-8,177,9,'c1bdab'),(107,16,154,92,'aaa39b'),
        (137,27,160,92,'5a636a'),(160,27,177,92,'77828b'),
        (157,-111,177,-52,'6a7172')])
    B=t.b
    # Every landing and ramp supports two feet; the ground bypass is clear.
    for j in range(6):
        z=-77+j*2.52
        h=L+.25*(j+1)
        B(142,L,z,152,h,z+2.52,'a99e8c',True,225)
        paint(t,142.16,z+.17,151.84,z+.242,'ebe0c3',h)
    B(121,L,-61.88,153,L+1.50,-43.5,'a99b86',True,231)
    # The other six steps run on the far side of the landing. The total rise
    # and landings are weather-facing civil footways, rather than set dressing.
    for j in range(6):
        z=-43.5+j*1.34
        h=L+1.25-.25*j
        if h>L:
            B(123,L,z,133,h,z+1.34,'a99e8c',True,222)
        paint(t,123.14,z+.12,132.85,z+.197,'ebe0c3',h)
    for z in (-58,-53,-48):
        planter(t,134,z,149,z+1.7,'7b8d8f','698063',y=L+1.50,tall=.41)
    for z in (-58,-49):
        tree(t,149,z,('537668','657f67',2.56,1.21),y=L+1.50)
    for a,b in [(121,123),(133,153)]:
        rail(t,a,-43.89,b,-43.69,'5a7682',top=L+1.50)
    rail(t,121,-60.98,121.23,-44.06,'5a7682',top=L+1.50)
    rail(t,152.70,-61.3,152.93,-44.06,'5a7682',top=L+1.50)
    rail(t,121.18,-61.81,141.82,-61.61,'5a7682',top=L+1.50)
    # Exit feeds a full-length linear interchange. The reservable lane faces
    # away from the stairs, so mixing applies only at the short zebra itself.
    shelter(t,111.5,24,124.5,88,'435e71','546876',axis='z',high=4.14)
    shelter(t,125,92,150,104,'50666e','657887',axis='x',high=3.67)
    for z in (35,47,59,71,83):
        paint(t,140,z-.062,153.6,z+.062,'dbdfcc')
        rail(t,134.55,z-2,134.73,z+1,'81919a',h=.61)
    for x in (128,132,136,140,144):
        paint(t,x-.21,92.1,x+.23,95.7,'ede3cf')
    signx(t,126.89,51,'出站换乘','335f56',width=9)
    signx(t,147.7,-88.4,'站前步道','415a69',width=9.2)
    signx(t,169,-8.5,'安庆西站','3b5068',width=9.2)
    paint(t,114.6,21.23,116.9,21.43,'538b79')
    paint(t,114.6,21.43,114.81,82.8,'538b79')

def build(t,site):
    {'shucheng':river,'anqing':terrace}[site](t)
