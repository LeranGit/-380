"""Public hall, two distinct gate elevations and interior trim.
F is the elevated forecourt/near platform, U the cross-track gallery.
Road-facing dimensions follow the saved-game coordinate system.
"""
import math
from terminal import F,U,L,INK,AL,GL,WOOD,WHITE,STONE,TEAL,RED,BROWN
COPPER='995034'; LACQUER='682f25'; OAK='a4643b'; GOLD='e6ba71'; SNOW='f5f2e9'
PEARL='e2ded7'; SLATE='65717b'; NAVY='103a84'; GLASS='8ab5c5'
CHECK='131e29'; BLUE='133fdd'; CYAN='148fca'; MATRIX='101a26'

# Bake the same type masks in both releases. A mask has one foreground, so
# separate the gate number from the small bilingual name, and isolate the
# operation-dependent status cell on the concourse display.
DISPLAY={
    'HallGate':([('检票口',10,16),('Check in',26,12)],53,'ffffff',CHECK),
    'Hall1':([('1',18,34)],22,'ffffff',CHECK),
    'Hall2':([('2',18,34)],22,'ffffff',CHECK),
    'HallBlue':([('桐城东站欢迎您',18,22)],162,'ffffff',BLUE),
    'HallAqua':([('桐城东站欢迎您',18,22)],162,'ffffff',CYAN),
    'HallLeft':([('1 站台',9,16),('请直行',27,14)],65,'ffffff',CYAN),
    'HallRight':([('2 站台',9,16),('走天桥',27,14)],65,'ffffff',CYAN),
    'HallRoute':([('桐城东 → 安庆西',18,19)],151,'f5d794',MATRIX),
    'HallP1':([('检票口 1',18,21)],86,'f4faf9',MATRIX),
}

def display_labels(label):
    for key,(lines,w,fg,bg) in DISPLAY.items():
        label('tc'+key,lines,w,36)

def display_colors():
    return {'tc'+key:(fg,bg) for key,(_,_,fg,bg) in DISPLAY.items()}

def post(t,x,z,bottom,top,r,c,solid=True):
    # Contrasting cap/base and stepped circular cross section at game resolution.
    b=t.b
    for k,(a,d) in enumerate(((.96,.29),(.83,.58),(.58,.83),(.29,.96))):
        b(x-r*a,bottom,z-r*d,x+r*a,top,z+r*d,c,solid and k==1,166)

def transverse_stair(t,s):
    """Looking from security towards -X: two mirrored runs along +/-Z.

    One broad stone flight next to the gallery, one escalator towards the
    windows. The stair and escalator meet the same turn at the side balcony.
    Heights and run lengths are model dimensions; the escalator is walkable.
    """
    def box(x,y,z,X,Y,Z,c,solid=False,r=132):
        t.b(x,y,s*z,X,Y,s*Z,c,solid,r)

    foot,head=17.5,32.5
    # The side balcony's return joins the floor at x=48, *behind* the top
    # tread. The open space under the balcony leads to ticketing and shops.
    box(48,U-.58,head,82.6,U,52,PEARL,True,205)
    box(48,U-.61,head,82.6,U-.03,head+.36,SNOW)
    box(78.5,U,49.58,82.65,15.51,49.7,WHITE,True)
    for z in (36,43,48):
        box(48,U,z,82.57,U+.008,z+.024,'98a7ac',False,65)
        box(55.6,7.875,z,81.3,8.03,z+.194,WHITE,False,90)
    for x in range(52,82,4):
        box(x,U,head,x+.026,U+.007,49.56,'9caaae',False,65)
    for x in (52.6,68,77):
        post(t,x,s*34.32,F,U-.58,.73,'b5b9bd')
        post(t,x,s*34.32,F,F+.19,.78,'595659',False)
        post(t,x,s*34.32,U-1.1,U-.58,.77,'666464',False)
    # A glazed balustrade at the open edge, with the gap only at the two runs.
    for a,b in [(48,48.91),(55.13,82.57)]:
        t.rail(a,U,s*head,b,s*head)
        for i in range(math.ceil((b-a)/1.75)+1):
            x=a+(b-a)*i/math.ceil((b-a)/1.75)
            box(x-.037,U,head-.045,x+.037,U+1.06,head+.045,'524846',False,105)
    box(55.15,U-1.6,32.31,82.59,U-.08,32.6,SNOW)
    box(55.16,U-1.51,32.28,82.59,U-1.05,32.31,'aebbb9',False,104)
    for i in range(12):
        x=56.4+i*2.24
        box(x-.176,U-1.45,32.24,x+.176,U-1.11,32.28,WHITE,False,98)
        box(x-.103,U-1.395,32.213,x+.103,U-1.17,32.24,'637380',False,83)

    # The handrails rise in half-step increments, keeping the rubber strip
    # continuous while staying within the box-only Java and Bedrock formats.
    def rail(x,y,z,Z,rise,c,wide):
        top=y+.99
        box(x-.037,y-.18,z,x+.037,top-.107,Z,'7795a4',True,110)
        mid=(z+Z)/2
        for a,b,h in [(z,mid,top-rise*.5),(mid,Z,top)]:
            box(x-wide,h-.106,a,x+wide,h,b,c,False,109)

    # Two 21-riser flights with a level rest in the middle. The stone nosing
    # has its own contrast band, distinct from the yellow moving-step edge.
    n=42
    rise=(U-F)/n
    rest=1.35
    going=(head-foot-rest)/n
    z=foot
    for i in range(n):
        y=F+(i+1)*rise
        Z=z+going+(rest if i+1==n//2 else 0)
        box(48.79,y-.58,z,53.24,y,Z,'b5b9bd',True,157)
        box(48.99,y,z,53.04,y+.01,z+.042,'f0e9d9',False,78)
        for x in (48.91,53.12):
            rail(x,y,z,Z,rise,'524846',.049)
            if i%5==0 or i==n-1:
                box(x-.046,y,z,x+.046,y+.9,z+.061,'524846',False,93)
        z=Z

    # Independent escalator tread profile, step fronts, brushed steel casing
    # and a glass guard on each side. Use real collision steps on both sides.
    n=38
    rise=(U-F)/n
    going=(head-foot)/n
    for i in range(n):
        y=F+(i+1)*rise
        z=foot+i*going
        Z=foot+(i+1)*going
        box(53.54,y-.68,z,55.06,y,Z,'303746',True,140)
        box(53.61,y-.023,z-.008,54.99,y+.013,z+.036,'e9b749',False,92)
        for x in (53.47,55.13):
            box(x-.134,y-.86,z,x+.134,y+.127,Z,'b9c4c7',True,143)
            rail(x,y,z,Z,rise,'172631',.071)

    # Flat moving plates and comb teeth either side of the incline. Only
    # these short terminal sections extend onto the actual landing.
    for y,z,d in [(F,foot,-1),(U,head,1)]:
        box(53.31,y+.009,z,55.29,y+.02,z+d*1.77,AL,False,85)
        box(53.59,y+.02,z,55.01,y+.033,z+d*.89,'303746',False,87)
        for i in range(18):
            x=53.61+.078*i
            box(x,y+.033,z+d*.57,x+.031,y+.044,z+d*.94,'b5b9bd',False,36)
        box(53.58,y+.034,z+d*.94,55.02,y+.049,z+d*1.03,'e9b749',False,68)
        for x in (53.47,55.13):
            box(x-.134,y,z,x+.134,y+.245,z+d*1.13,AL,True,116)
            box(x-.037,y+.245,z,x+.037,y+.878,z+d*1.13,'7795a4',True,96)
            box(x-.071,y+.877,z,x+.071,y+.99,z+d*1.13,'172631',False,103)
            # A stepped return into the end cap and status light.
            for a,b,lo,hi in [(1.13,1.26,.298,.928),(1.26,1.35,.409,.824)]:
                box(x-.068,y+lo,z+d*a,x+.068,y+hi,z+d*b,'172631',True,98)
            box(x-.061,y+.096,z+d*1.13,x+.061,y+.203,z+d*1.16,'19d699',False,72)
    # Lead-in signage reads along Z, in the direction of travel.
    box(49.57,6.13,15.4,54.78,7.07,15.6,NAVY)
    for x in (49.86,54.48):
        box(x-.029,7.07,15.47,x+.029,16.15,15.53,AL,False,118)
    # The back carries no arrow: outgoing passengers already face gate 1.
    box(49.57,6.13,15.627,54.78,7.07,15.638,NAVY,False,160)
    t.label('go2',52.175,6.60,s*15.5,4.92,1.32,'ffffff',0)

def gallery(t):
    b=t.b
    # Balcony is a partial floor, with a central view across the double-height room.
    b(18.36,U-.58,-79.12,48,U,79.12,PEARL,True,228)
    for j in [-4,-3,-2,-1,1,2,3,4]:
        z=j*10.38
        for x in (45.92,21.2):
            post(t,x,z,F,U-.58,.68,'b5b9bd')
            post(t,x,z,F,F+.19,.74,'595659',False)
            post(t,x,z,U-1.05,U-.58,.73,'666464',False)
    for j in (-1,1):
        for z in (15,25,39):
            for lo,hi,r,c in [(F,F+.52,.73,'635553'),(F+.52,15.44,.616,'65717b'),(15.44,16.5,.8,LACQUER)]:
                post(t,79.4,z*j,lo,hi,r,c)
        for x in (33,58):
            for z in (52,68):
                b(x-.52,F,j*z-.52,x+.52,16.48,j*z+.52,'c2bcb5',True)
        for z in (8.4,16.1,30.3,37.6):
            # Bronze and white corner trim, rising from the balcony.
            p=z*j
            b(44.26,U,p-.56,45.37,16.41,p+.56,'e6dfd2',True)
            for y in (U,14.5):
                b(44.15,y,p-.63,45.47,y+.27,p+.63,'b49269',False,102)
            for u in (-.41,.41):
                b(45.37,U+.3,p+u-.046,45.396,14.47,p+u+.046,'c5a483',False,86)
    for a,c in [(-79,-49.7),(-32.5,32.5),(49.7,79)]:
        t.rail(48,U,a,48,c)
        for i in range(math.ceil((c-a)/1.8)+1):
            z=a+(c-a)*i/math.ceil((c-a)/1.8)
            b(47.92,U,z-.04,48.08,U+1.06,z+.04,'bec9cc',False,94)
        b(47.92,U-.62,a,48.09,U-.05,c,'f0e9d9')
        for y in (U-.61,U-.26):b(48.08,y,a,48.12,y+.042,c,'a58062',False,115)
    for s in (-1,1):
        transverse_stair(t,s)
        # Portal at the ground-side traffic check, luggage belts either side.
        for i in range(3):
            u=s*(1.97+i*2.61)
            b(69.2,F,u-.185,71.3,2.21,u+.185,AL,True,91)
            b(69.2,2.21,u-.19,71.3,2.264,u+.19,INK,False,84)
            b(71,2.264,u-.14,71.3,2.303,u+.14,'19d699',False,55)
            b(65.62,F,u-.5,68.10,2.78,u+.50,'506171',True,100)
            b(68.1,1.85,u-.35,68.17,2.55,u+.35,'172631',False,73)
            b(68.13,1.75,u-.455,69.14,1.845,u+.455,INK,True,78)
            for k in range(5):
                v=68.22+k*.192
                b(v,1.845,u-.425,v+.089,1.87,u+.425,AL,False,43)
        b(70.37,F,s*1.38,70.8,F+2.51,s*1.58,'d9d4c7',True,130)
    b(70.37,F+2.51,-1.58,70.8,F+2.76,1.58,INK)
    b(70.41,F+2.76,-.28,70.76,F+2.83,.28,'4ac6a6')
    # Main display. The centre insert shares the train's boarding indication
    # and always refers to platform 1. The other platform is a visitor route.
    b(47.87,5.04,-7.46,48.36,7.91,7.46,CHECK)
    b(48.36,5.12,-7.37,48.43,7.83,7.37,MATRIX)
    b(48.43,6.43,-3.05,48.445,6.46,3.05,'375864',False,85)
    b(48.43,5.33,-.035,48.445,6.23,-.008,'375864',False,85)
    t.label('HallRoute',48.46,7.10,0,5.57,1.24,'f5d794')
    t.label('HallP1',48.46,5.81,1.57,2.61,1.08,'f4faf9')
    t.label('Board',48.46,5.81,-1.57,2.88,.93,'4dee91')
    for s in (-1,1):
        b(48.43,5.13,s*3.24,48.45,7.82,s*7.35,CYAN)
        t.label('HallLeft' if s>0 else 'HallRight',48.475,6.47,s*5.30,3.91,2.18)
        mural(t,48.15,5.04,12.31*s,9.35,2.86,s)
        for z in (16.85,28,34.5,41):
            b(48,5.09,s*z,48.11,7.94,s*(z+.19),COPPER,False,116)
    for i in range(9):
        b(48.03,4.77,-7.54+i*1.78,48.28,5.035,-6.18+i*1.78,COPPER,False,101)

def mural(t,x,y,z,w,h,side):
    # A small original landscape mosaic, using receding ink values over a pink wash.
    b=t.b
    b(x,y,z-w/2,x+.14,y+h,z+w/2,LACQUER,False,144)
    b(x+.14,y+.1,z-w/2+.095,x+.18,y+h-.1,z+w/2-.095,'f1e4d9',False,144)
    for i in range(28):
        u=(i+.5)/28
        a=z-(w-.26)*.5+i*(w-.26)/28
        for j,c in enumerate(['dec1ba','aa9593','737780']):
            f=.16+(.53-.12*j)*(.58+.265*math.sin(u*9+side*2+j*1.8)+.115*math.sin(u*25+side+j)+.055*math.cos(u*59+j))
            b(x+.18+j*.024,y+.36-.057*j,a,x+.204+j*.024,y+h*f,a+(w-.26)/28,c,False,98)
    for k in (0,1,2):
        r=z+side*(.5+k*.32)
        b(x+.25,y+.15+k*.068,r-1.1,x+.26,y+.188+k*.068,r+.55,'d4b6ab',False,80)
    b(x+.18,y+h*.62,z+side*w*.37,x+.21,y+h*.82,z+side*w*.354,'ba5849',False,79)

def check_in(t,x,y,z,number):
    """Backlit gate pictogram, two language lines and a tall gate numeral."""
    def mark(u,v,w,h):
        t.b(x,y+v-h/2,z-u-w/2,x+.014,y+v+h/2,z-u+w/2,'ffffff',False,80)
    for s in (-1,1):
        mark(-.737+s*.329,0,.033,.69)
        mark(-.737,s*.328,.651,.033)
    # Reader post, ticket and passenger silhouette.
    mark(-.901,-.087,.076,.353)
    mark(-.87,.094,.15,.047)
    mark(-.799,.168,.097,.055)
    mark(-.613,.184,.113,.117)
    mark(-.614,-.002,.158,.21)
    mark(-.727,.041,.107,.05)
    for u in (-.565,-.663):
        mark(u,-.173,.065,.172)
    t.label('HallGate',x+.011,y,z-.14,1.00,.69)
    t.label('Hall'+str(number),x+.011,y,z-.94,.53,.86)

def gate_display(t,f,x):
    b=t.b
    # Below the two different LED layouts, keep a continuous clear headway.
    b(x-.28,f+2.42,-7.54,x+.22,f+2.71,7.54,AL)
    for z in (-4.68,0,4.68):
        b(x+.22,f+2.444,z-.214,x+.25,f+2.64,z+.214,'114443',False,103)
        b(x+.25,f+2.476,z-.034,x+.256,f+2.617,z+.034,'4dee91',False,78)
        for h,w in [(2.521,.066),(2.55,.097)]:
            b(x+.25,f+h,z-w,x+.257,f+h+.029,z+w,'4dee91',False,78)
    if f==F:
        # Two black check-in panels flank the paired cobalt welcome screens.
        b(x-.27,f+2.69,-7.54,x+.24,f+4.29,7.54,CHECK)
        b(x+.24,f+2.734,-4.746,x+.273,f+4.251,4.746,BLUE)
        for s in (-1,1):
            check_in(t,x+.251,f+3.49,6.12*s,1)
            t.label('HallBlue',x+.291,f+3.49,2.373*s,4.49,1.00)
        b(x-.27,f+4.29,-7.54,x+.24,f+4.55,7.54,PEARL)
        for d in [-7.29,-3.63,0,3.63,7.29]:
            b(x-.08,f+4.55,d-.073,x+.077,7.87,d+.073,AL,False,112)
    else:
        # Upstairs the gate identity is below a single three-part blue ribbon.
        b(x-.27,f+2.69,-7.54,x+.24,f+4.31,7.54,CHECK)
        check_in(t,x+.26,f+3.132,0,2)
        b(x+.227,f+3.58,-7.49,x+.272,f+4.70,7.49,CYAN)
        for s in (-1,1):
            t.label('HallAqua',x+.294,f+4.144,5.032*s,4.62,1.024)
        b(x+.27,f+3.585,-2.51,x+.30,f+4.695,2.51,NAVY)
        t.label('p2',x+.319,f+4.14,0,2.58,1.03)
        b(x-.26,f+4.7,-7.5,x+.27,f+5.39,7.5,PEARL)
        for j in range(10):
            z=(j-4.5)*1.49
            b(x+.27,f+4.91,z-.145,x+.295,f+5.20,z+.145,'aebbb9',False,92)
            b(x+.295,f+4.946,z-.109,x+.301,f+5.164,z+.109,CHECK,False,88)

def gates(t):
    b=t.b
    for f,x in [(F,23.65),(U,22.55)]:
        # Eight dividers give seven lanes. An open centreline aligns exactly with the physical doorway.
        for i in range(8):
            z=(i-3.5)*1.56
            b(x-.97,f,z-.16,x+.96,f+.991,z+.16,'a3b4be',True,131)
            b(x-.93,f+.991,z-.169,x+1.01,f+1.07,z+.169,'30434e',False,102)
            b(x+.49,f+1.07,z-.103,x+.91,f+1.12,z+.103,'101a26',False,66)
            b(x+.12,f+1.07,z-.059,x+.26,f+1.09,z+.059,'6bcef4',False,55)
            b(x+.977,f+.13,z-.142,x+1.001,f+.851,z+.142,'194998',False,93)
            b(x+1.005,f+.69,z-.088,x+1.029,f+.785,z+.088,'4dee91',False,76)
            if i<7:
                b(x+.79,f+1.07,z-.059,x+.88,f+1.47,z+.059,INK,False,72)
                b(x+.72,f+1.399,z-.138,x+.93,f+1.72,z+.138,INK,False,86)
                b(x+.93,f+1.44,z-.107,x+.949,f+1.674,z+.107,'3987ca',False,66)
                b(x+1.42,f+.009,z+.68,x+2.3,f+.016,z+.89,'e8b550',False,64)
        for s in (-1,1):
            # Guide rails taper back to a clear 8 m opening.
            t.rail(x+.01,f,s*5.54,x+.01,s*8)
            t.rail(x,f,s*5.52,19.3,s*5.52)
            t.rail(19.3,f,s*5.52,19.3,s*4.12)
            for v in (5.9,7.52):
                b(x-.1,f,s*v-.079,x+.11,f+3.08,s*v+.079,'bac2c9',True,109)
                b(x+.125,f+.97,s*v-.072,x+.154,f+2.56,s*v+.072,'f5d794',False,81)
            b(x-.9,f,s*8.05-.51,x+.33,f+5.11,s*8.05+.51,'e1cfb6',True)
            b(x-.88,f,s*6.73-.65,x+.11,f+.97,s*6.73+.65,'758895',True)
            b(x+.11,f+.16,s*6.73-.49,x+.16,f+.83,s*6.73+.49,NAVY,False,75)
        gate_display(t,f,x)
    # 2nd gate: inscribed lintel reads from right to left. Couplet follows the entrance photo.
    for s in (-1,1):
        z=s*8.05
        post(t,23.04,z,U,15.63,.65,'d2c1aa')
        b(23.66,U+.34,z-.43,23.78,14.95,z+.43,'3e2924')
        b(23.78,U+.41,z-.376,23.799,14.85,z+.376,'705142')
        # In the entrance photograph the first verse is on the viewer's
        # left (+Z), opposite the lettering convention of the old UV keys.
        t.label('verseR' if s>0 else 'verseL',23.81,11.88,z,.674,5.44,'ffda89',1,72)
        for k in range(3):b(22.41,14.66+.238*k,z-.72-k*.44,24.03+.14*k,14.9+.238*k,z+.72+k*.44,COPPER)
        b(22.05,U,s*8.88,22.33,16.49,s*41,'f0e8d8',True)
        for i in range(4):
            for j in range(3):
                u=s*(10+i*1.11)
                b(22.33,10.9+j*1.015,u-.316,22.41,11.54+j*1.015,u+.316,'7e6253',False,95)
        for k in range(11):
            u=s*(14.3+k*.58)
            b(22.34,U,u-.096,22.77,15.62,u+.096,OAK,False,116)
    for i,c in enumerate(['71392c','9d5232','5a2c22','c77e49']):
        b(21.54,15.72+i*.145,-10.6-i*.54,23.48+i*.21,15.865+i*.145,10.6+i*.54,c,False,158)
    b(22.2,14,-7.53,23.12,15.72,7.53,'312524')
    b(23.12,14.085,-3.76,23.16,15.61,3.76,'cb965e')
    b(23.16,14.161,-3.653,23.21,15.53,3.653,'312524')
    t.label('ins',23.226,14.835,0,6.76,1.37,'f0c77c',1,104)
    for s in (-1,1):
        for z in [3.92,4.99]:
            b(18.37,F,z*s-.13,18.69,5.28,z*s+.13,AL,True)
        b(18.37,F+2.54,s*.02,18.64,4.15,s*3.95,INK)
        # Keep a clear, level path all the way through to platform 1.
    b(18.01,3.691,-3.96,18.37,4.60,3.96,NAVY)
    t.label('p1',18.662,4.39,0,6,1.27,'f3fffe',1,55)
    t.label('back',17.997,4.18,0,6.68,1.44,'ffffff',-1,63)

def seating(t):
    # Staggered banks leave the axial ticket lane and side aisles clear.  
    b=t.b
    for f in (F,U):
        for s in (-1,1):
            for x in (28.25,31.24,34.23,37.22,40.21,43.2):
                for h in (10.9,19.1,28.7):
                    z=h*s
                    # Warm-backed seats recorded during the October 2023 visit.
                    b(x-.38,f+.37,z-3.04,x+.371,f+.492,z+3.04,'ae7757',True,107)
                    b(x+.322,f+.486,z-3.04,x+.426,f+1.09,z+3.04,'915937',True,107)
                    b(x+.306,f+1.076,z-3.04,x+.432,f+1.12,z+3.04,'c79167',False,73)
                    for d in (-2.52,0,2.52):
                        b(x-.239,f,z+d-.045,x+.205,f+.372,z+d+.045,SLATE,False,68)
                    for i in range(9):
                        u=z-3.04+.76*i
                        b(x-.365,f+.49,u-.026,x+.43,f+.702,u+.026,'c7cdd0',False,67)
                        b(x+.302,f+.688,u-.024,x+.434,f+1.095,u+.024,'5f4338',False,51)
                    for i in (-1,1):
                        u=z+3.04*i
                        b(x-.34,f+.39,u-.05,x-.264,f+.73,u+.05,AL,False,58)

def ceiling(t):
    b=t.b
    # Layered rectangular coffers with narrow timber slats and cross luminaires.
    b(18.42,16.22,-44.65,82.69,16.49,44.65,'ddd9cc')
    for i in range(41):
        u=19.08+1.57*i
        b(u,16.116,-44.25,u+.051,16.22,44.25,'8b9191',False,136)
        if not i%4:
            b(u-.14,16.08,-44.25,u+.22,16.135,44.25,'fffce9',False,137)
    for q in (-30,0,30):
        for i,(c,d) in enumerate([('763729',.0),('eac696',.45),('71392c',.86),('f9f1d9',1.67)]):
            y=15.81-.09*i
            b(26.02+d,y,q-13.88+d,73.72-d,y+.413,q+13.88-d,c,False,156)
        for k in range(74):
            x=27.76+.597*k
            b(x,15.365,q-12.17,x+.343,15.552,q+12.17,'914932',False,126)
        for i in range(9):
            x=27.71+5.54*i
            b(x,15.24,q-12.46,x+.131,15.42,q+12.46,LACQUER,False,130)
            if i<8:
                for j in range(5):
                    z=q-9.72+4.86*j
                    b(x+2.39,15.199,z-.39,x+3.171,15.385,z+.39,'ffffec',False,103)
                    b(x+1.89,15.201,z-.15,x+3.67,15.384,z+.15,'fff6d5',False,91)
                    b(x+2.624,15.207,z-.88,x+2.937,15.383,z+.88,'fff6d5',False,91)
        for i in range(6):
            z=q-12.15+i*4.86
            b(27.64,15.23,z-.077,72.15,15.342,z+.077,LACQUER,False,127)
    # More restrained perforated soffit on the lower hall.
    for i in range(12):
        x=19.18+i*2.46
        b(x,7.88,-43,x+.052,8.028,43,AL,False,77)
        if i%3==0:
            b(x+.12,7.78,-43,x+.25,7.92,43,'fffce9',False,86)
    for s in (-1,1):
        q=s*49.7
        for i in range(43):
            x=49.64+.734*i
            b(x,8.845,q-.335*s,x+.241,14.31,q-.224*s,'994e30',False,104)
        for i in range(5):
            b(49.25,8.51+1.433*i,q-.353*s,81.61,8.666+1.433*i,q-.223*s,LACQUER,False,112)

def amenities(t):
    b=t.b
    # Ticket office. Three staffed windows and three adjacent kiosks.
    for s in (-1,1):
        for a,c in [(18,50),(57,82.7)]:b(a,F,s*51.8,c,16.5,s*52,STONE,True)
        b(50,5.61,s*51.8,57,16.5,s*52,STONE,True)
        b(48,7.75,s*52,82.71,8.21,s*79.27,PEARL,True)
        b(48,8.21,s*52,48.32,16.5,s*79.27,WHITE,True)
        b(28,U,s*52.5,47.96,16.48,s*52.79,WHITE,True)
        for x in range(44,82,4):
            b(x,7.62,s*53,x+.112,7.76,s*78,'fffde6',False,95)
        for v in (44.75,51.12):
            b(48,U,s*v-.17,48.28,15.67,s*v+.17,WHITE,True)
    t.wall(43,52.1,79.18,F,8.03,'c0bfb6')
    b(43.11,F,56,43.47,5.16,72,'864c31',True)
    b(43.45,F,56,44.37,F+.989,72,'5a382b',True)
    b(43.46,F+.98,55.87,44.47,F+1.062,72.11,'d49c68',False,96)
    for i in range(3):
        z=59+i*5
        b(43.47,2.17,z-2.19,43.53,4.054,z+2.19,'49738b',True)
        b(43.56,2.17,z-.4,43.65,2.38,z+.4,'212a35')
        b(43.471,4.054,z-2.2,43.58,4.87,z+2.2,NAVY)
        t.label('desk'+str(i),43.599,4.448,z,4.18,1.26,'ffffff',1,49)
        for d in [-1,1]:
            b(43.54,2.17,z+d*1.75,43.616,4.04,z+d*1.811,AL,False,75)
        u=56.52+i*1.56
        b(49.68,F,u-.703,50.66,3.54,u+.703,'f1ebde',True)
        b(50.66,1.27,u-.61,50.73,3.22,u+.61,'2a3441')
        b(50.73,1.4,u-.58,50.75,2.025,u+.58,'acb6b9')
        b(50.73,2.32,u-.507,50.77,3.03,u+.507,'348acd')
        b(50.78,2.63,u-.422,50.79,2.768,u+.422,WHITE,False,54)
        b(50.748,1.71,u-.29,50.78,1.81,u+.29,INK,False,52)
        b(50.74,2.147,u+.18,50.83,2.246,u+.42,'54de89',False,52)
    b(49.65,3.54,55.77,50.79,4.431,60.46,INK,True)
    t.label('kiosk',50.82,3.982,58.12,3.99,1.47)
    b(43.34,5.175,55.76,43.63,6.504,72.46,INK)
    t.label('ticket',43.655,5.84,64,9.74,2.12)
    # Optional service spaces: locations estimated, not floor-plan claims.
    for f,front,mid in ((F,49,-64),(U,44,46.8),(U,44,-46.8)):
        title='priority' if mid==-64 else 'baby' if mid>0 else 'shop'
        for v,w in [(-5.7,-1.45),(1.45,5.7)]:
            t.wall(front,mid+v,mid+w,f,f+3.48,GL)
            b(front+.17,f+.13,mid+v,front+.24,f+.92,mid+w,WOOD,False,107)
        b(front-.16,f+3.48,mid-5.71,front+.246,f+4.78,mid+5.71,NAVY,True)
        t.label(title,front+.269,f+4.12,mid,8.94,1.94)
        b(front-10,f,mid-5.72,front,f+4.78,mid-5.59,WHITE,True)
        b(front-10,f,mid+5.59,front,f+4.78,mid+5.72,WHITE,True)
        b(front-10,f,mid-5.59,front-9.8,f+4.78,mid+5.59,PEARL,True)
        b(front-10,f+4.78,mid-5.68,front,f+4.91,mid+5.68,PEARL,True)
        for i in range(3):
            x=front-3-i*2.36
            b(x-.44,f,mid-4.7,x+.45,f+.46,mid-1,'b2b9b9',True,88)
            b(x-.408,f+.46,mid-4.7,x+.453,f+.565,mid-1,'6a849b',True,89)
            b(x+.38,f+.55,mid-4.7,x+.51,f+1.073,mid-1,'506171',True,84)
    # Near-side concourse with two small wayfinding boards above the centre aisle.
    for z in (7.3,-7.3):
        b(37.2,4.14,z-2.37,37.38,4.935,z+2.37,NAVY)
        t.label('go1',37.404,4.564,z,4.36,1.38)
        for d in (-1,1):b(37.22,4.93,z+d*2.03,37.28,8.03,z+d*2.079,AL,False,96)

def interior(t):
    from booking import install
    install(t)
    gallery(t)
    gates(t)
    seating(t)
    from shucheng import furnish_hubs
    furnish_hubs(t)
    ceiling(t)
    amenities(t)
