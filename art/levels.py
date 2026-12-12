"""Visible substructure gives the waiting hall, tracks and platforms a common raised datum."""
from terminal import F,L,U,AL,TEAL,WHITE,STONE,INK
def base_and_platform(t):
    b=t.b
    # Ground beside and below the station. Split across the through passage.
    for a,c in [(-102,-24),(-16,102)]:
        b(-26.65,L-.63,a,83.7,L,c,'929d9e',True,255)
        for x,X,h in [(-26.48,-16.88,.52),(-16.85,1.8,-.91),(1.86,7.95,-.84),(7.95,18,.52),(18,83.7,.31)]:
            for z in range(-96,98,12):
                if z<a or z>c or (x>=18 and abs(z)>78):continue
                if -17<=z<=-5 and (x==7.95 or x< -20):continue
                for u in [x+2.21] if X-x<9 else [x+2.12,X-2.12]:
                    b(u-.53,L,z-.67,u+.53,h-.24,z+.67,'859099',True,213)
                    b(u-.77,h-.64,z-.91,u+.77,h,z+.91,'a2acb3',False,212)
                b(x,h-.26,z-.83,X,h,z+.83,'a2acb3',False,183)
    # Elevated hall's retaining perimeter and abutments, open only at the lower passage.
    for z in (-79.26,79.26):b(18,L,z-.19,83.67,.31,z+.19,'8696a1',True,251)
    for x in (18,83.46):
        for a,c in [(-79.45,-24),(-16,79.45)]:
            b(x,L,a,x+.24,.31,c,'89959a',True,234)
            for y in (-3.91,-1.06,-.39):b(x-.06,y,a,x+.325,y+.091,c,STONE,False,135)
    # Surface of the two platforms. Board colours refer to queuing areas, not train operation.
    for z in (-89,-64,-38,-13,13,38,64,89):
        for x,d in [(2.68,1),(-17.27,-1)]:
            for i,c in enumerate(['ed9372','97c96b','469fdd','ac82ac','e8b351']):
                q=z+(i-2)*.67
                b(x,F+.018,q-.251,x+d*.442,F+.032,q+.251,c,False,74)
                b(x+.09*d,F+.034,q-.14,x+d*.223,F+.041,q+.14,'f2f4ee',False,51)
    for i in range(-96,101,4):
        for x,X in [(-26.4,-16.91),(8.03,17.9)]:
            if -16<=i<-4:continue
            b(x,F,i,X,F+.009,i+.02,'9199a1',False,91)
    # Extra station name boards and a pair of forked canopy supports.
    for z in (-84,-60,-36,36,60,84):
        b(-26.38,F+1.05,z-2.11,-26.24,F+2.15,z+2.11,TEAL)
        t.label('town',-26.22,F+1.595,z,4,1.59,'ffffff',1,113)
        for d in (-1,1):
            for i in range(7):
                x=-20.14+d*(i*.419)
                y=4.28+i*.173
                b(x-.26,y,z-.14,x+.26,y+.258,z+.14,'f6f6ec',False,141)
    for x in (12.5,-21):
        t.label('gateA' if x>0 else 'gateB',x,11.922,3.72,4.26,1.47,'f7fffe',0,69)
        t.label('down',x,4.04,-5.22,3.94,1.26,'f8fff9',0,63)
    # Top of the platform stair and glass bridge envelopes. Thin structural mullions.
    for side in (-1,1):
        z=side*4
        for i in range(40):
            x=-26.4+i*1.13
            if side>0 and (-23.63<x<-18.44 or 9.94<x<15.08):continue
            b(x,U,z-.155,x+.052,13.34,z+.155,'dce7ee',False,118)
        for a,c in ([(-26.5,18)] if side<0 else [(-26.5,-23.5),(-18.5,10),(15,18)]):
            b(a,U+.96,z-.142,c,U+1.05,z+.142,'637380',False,127)
            b(a,12.73,z-.142,c,12.79,z+.142,'dbe4e6',False,152)
    # Framed exit vestibule, visible beneath the drop-off road.
    for s in (-1,1):
        z=-20+s*3.69
        b(104.44,L,z-.14,107.32,.22,z+.14,'455563',True,168)
        b(105.52,L,-20+2.96*s,105.89,-.74,-20+s*3.58,'5e7e8e',True,130)
    b(106.91,-.96,-24.16,107.39,.19,-15.84,'184b4a',False,167)
    t.label('return',107.415,-.393,-20,6.26,1.73,'f8fffe',1,116)
    for x in (73,91):
        for i in range(6):
            z=-20+(i-2.5)*1.38
            b(x-.78,L,z-.128,x+.78,L+.96,z+.128,AL,True,82)
            b(x-.79,L+.96,z-.128,x+.79,L+1.02,z+.128,INK,False,82)
            b(x-.791,L+1.022,z-.07,x-.52,L+1.033,z+.07,'4dee91',False,82)
