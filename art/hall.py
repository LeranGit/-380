"""Public hall, two distinct gate elevations and interior trim.
F is the elevated forecourt/near platform, U the cross-track gallery.
Road-facing dimensions follow the saved-game coordinate system.
"""
import math
from terminal import F,U,L,INK,AL,GL,WOOD,WHITE,STONE,TEAL,RED,BROWN
COPPER='995034'; LACQUER='682f25'; OAK='a4643b'; GOLD='e6ba71'; SNOW='f5f2e9'
PEARL='e2ded7'; SLATE='65717b'; NAVY='103a84'; GLASS='8ab5c5'

def post(t,x,z,bottom,top,r,c,solid=True):
    # Contrasting cap/base and stepped circular cross section at game resolution.
    b=t.b
    for k,(a,d) in enumerate(((.96,.29),(.83,.58),(.58,.83),(.29,.96))):
        b(x-r*a,bottom,z-r*d,x+r*a,top,z+r*d,c,solid and k==1,166)

def gallery(t):
    b=t.b
    # Balcony is a partial floor, with a central view across the double-height room.
    b(18.36,U-.58,-79.12,48,U,79.12,PEARL,True,228)
    for j in [-4,-3,-2,-1,1,2,3,4]:
        z=j*10.38
        for x in (45.92,21.2):
            post(t,x,z,F,U-.58,.68,'e2d4c1')
            post(t,x,z,F,F+.48,.74,'6b6056',False)
            post(t,x,z,U-1.05,U-.58,.76,'c5a483',False)
    for j in (-1,1):
        for z in (15,32,43):
            for lo,hi,r,c in [(F,F+.52,.73,'635553'),(F+.52,15.44,.616,'a64431'),(15.44,16.5,.8,LACQUER)]:
                post(t,57.45,z*j,lo,hi,r,c)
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
    for a,c in [(-79,-27.49),(-18.51,18.51),(27.49,79)]:
        t.rail(48,U,a,48,c)
        for i in range(math.ceil((c-a)/1.8)+1):
            z=a+(c-a)*i/math.ceil((c-a)/1.8)
            b(47.92,U,z-.04,48.08,U+1.06,z+.04,'bec9cc',False,94)
        b(47.92,U-.62,a,48.09,U-.05,c,'f0e9d9')
        for y in (U-.61,U-.26):b(48.08,y,a,48.12,y+.042,c,'a58062',False,115)
    for s in (-1,1):
        z=23*s
        # Two escalators flank each broad middle stair. Feet are never placed on a decorative step.
        t.stairs(63,F,z,-1,0,8.75,30)
        for i in range(30):
            x=63-i*.5; y=F+(i+1)*.25
            for a in (-1,1):
                u=z+a*2.46
                b(x-.5,y-.239,u,x,y+.009,u+a*1.83,'49515c',False,103)
                b(x-.061,y+.01,u,x,y+.022,u+a*1.83,'e9b749',False,57)
                b(x-.5,y-.145,u-a*.09,x,y+.895,u+a*.09,'7795a4',True,113)
                b(x-.5,y+.895,u-a*.108,x,y+1.011,u+a*.108,'303746',False,91)
            b(x-.063,y,z-2.32,x,y+.009,z+2.32,'999c9d',False,55)
        # Directional wayfinding on the stairs.
        b(60.1,6.02,z-2.7,60.29,6.89,z+2.7,NAVY)
        for a in (-2.25,2.25):b(60.13,6.88,z+a-.034,60.19,15.95,z+a+.034,AL,False,91)
        t.label('go2',60.305,6.455,z,5.1,1.32)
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
    # Main display on the leading edge of the mezzanine.
    b(47.87,5.04,-7.46,48.36,7.91,7.46,'342825')
    b(48.34,5.22,-7.27,48.43,7.78,7.27,'101a26')
    for i,(key,y,c) in enumerate([('back',7.38,'e2bb73'),('first',6.54,'4dee91'),('upper',5.68,'ef7358')]):
        t.label(key,48.45,y,0,11.5 if i else 9.5,1.39,c)
    for s in (-1,1):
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

def gates(t):
    b=t.b
    for f,x,key in [(F,23.65,'check'),(U,22.55,'g2')]:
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
        b(x-.27,f+2.64,-7.55,x+.18,f+3.75,7.55,'d5dbe2')
        b(x+.176,f+2.68,-7.5,x+.24,f+3.7,7.5,'131e29')
        b(x+.24,f+2.71,2.46,x+.266,f+3.67,7.42,NAVY)
        t.label(key,x+.28,f+3.225,4.94,4.8,1.66)
        t.label('screen' if f==F else 'upper',x+.265,f+3.213,-2.54,8.2,1.57,'55ef83')
        b(x+.18,f+3.82,-7.6,x+.28,f+4.1,7.6,LACQUER,False,128)
        for h in (-1,1):
            b(x-.046,f+3.75,h*7.38,x+.07,f+5.16,h*7.5,'c8b38c',False,88)
    # 2nd gate: inscribed lintel reads from right to left. Couplet follows the entrance photo.
    for s in (-1,1):
        z=s*8.05
        post(t,23.04,z,U,15.63,.65,'d2c1aa')
        b(23.66,U+.34,z-.43,23.78,14.95,z+.43,'3e2924')
        b(23.78,U+.41,z-.376,23.799,14.85,z+.376,'705142')
        t.label('verseL' if s>0 else 'verseR',23.81,11.88,z,.674,5.44,'ffda89',1,72)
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
        b(21.54,14.94+i*.309,-10.6-i*.54,24.48+i*.28,15.25+i*.31,10.6+i*.54,c,False,158)
    b(22.2,12.93,-5,24.45,15.83,5,'5f3326')
    b(24.45,13.02,-4.89,24.52,15.72,4.89,'cb965e')
    b(24.52,13.138,-4.75,24.6,15.59,4.75,'312524')
    t.label('ins',24.63,14.36,0,9.05,2.69,'f0c77c',1,104)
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
                for h in (10.9,19.1,28.7,37.1):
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
    gallery(t)
    gates(t)
    seating(t)
    ceiling(t)
    amenities(t)
