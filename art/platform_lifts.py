"""Replace the decorative platform lift doors with real shafts.

The aligned lift cabin, door leaves and active call indicators are rendered
and collidable at runtime. Only the masonry, signed frames and pit are here.
Platform count/order matches LiftMotion. Body is turned to face station +Z.
"""
from terminal import F,L,AL,INK,WHITE
X0=(12.5,-21.)
Z0=-26.10

def slice_out(raw, cut):
    """Subtract a rectangular opening without deleting the surrounding slab."""
    for p in raw:
        a,b,c,d,e,f=p[:6];x,y,z,X,Y,Z=cut
        A=max(a,x); B=max(b,y); C=max(c,z)
        D=min(d,X); E=min(e,Y); F=min(f,Z)
        if min(D-A,E-B,F-C)<.00051:
            yield p;continue
        for v in ((a,b,c,A,e,f),(D,b,c,d,e,f),(A,b,c,D,B,f),
                  (A,E,c,D,e,f),(A,B,c,D,E,C),(A,B,F,D,E,f)):
            if min(v[i+3]-v[i] for i in range(3))>=.0015:
                yield (*v,*p[6:])
def install(t,site):
    coats={
        "tongcheng":("9caeb6","d4dedf","1e554c","739da7"),
        "shucheng":("899d8e","cdd7c5","385d4d","7ba995"),
        "anqing":("aa968c","e6d9ce","694d45","9d928d")
    }
    metal,face,accent,glass=coats[site]
    z=Z0
    for x in X0:
        # Leave the surrounding top slab and lower passage support untouched.
        # The cabin's aligned sill bridges the last ~0.25 m, not an air wall.
        t.boxes=list(slice_out(t.boxes,(x-1.557,L-.146,z-1.56,x+1.557,F+.029,z+1.496)))
        # Remove the outside underpass wall across the actual door frame into
        # the corridor. Reinsert the two shoulders and header below.
        t.boxes=list(slice_out(t.boxes,(x-1.86,L+.001,z+1.49,x+1.86,L+2.74,-23.05)))
        b=t.b
        # Shaft cheeks and pit back never occupy the moving envelope.
        b(x-1.76,L-.152,z-1.67,x+1.76,F+3.04,z-1.56,metal,True)
        for d in (-1,1):
            u=x+1.647*d
            b(u-.081,L-.152,z-1.56,u+.081,F+.55,z+1.499,metal,True)
            b(u-.055,F+.55,z-1.56,u+.055,F+2.84,z+1.499,glass,True,156)
            b(u-.12,F+2.83,z-1.62,u+.12,F+3.04,z+1.55,face,True,146)
        b(x-1.79,F+3.045,z-1.69,x+1.79,F+3.196,z+1.70,face,True,175)
        b(x-1.62,F+3.196,z-1.52,x+1.62,F+3.273,z+1.48,accent,False,151)
        # The bottom notch in the original passive side wall is boxed in by
        # two side jambs, header and a virtual landing door at z+1.670.
        for y in (L,F):
            for d in (-1,1):
                a=x+d*.965; c=x+d*1.79
                b(a,y,z+1.499,c,y+2.63,z+1.648,face,True,132)
                b(x+d*1.04-.015,y+.08,z+1.651,x+d*1.04+.015,y+2.55,z+1.695,accent,False,83)
                for yy in (.28,1.67,2.35):
                    b(x+d*1.69-.072,y+yy,z+1.648,x+d*1.69+.072,y+yy+.02,z+1.67,metal,False,68)
            b(x-1.79,y+2.55,z+1.499,x+1.79,y+2.78,z+1.69,accent,True,143)
            b(x-1.57,y+2.78,z+1.54,x+1.57,y+2.914,z+1.67,metal,False,131)
            b(x-1.35,y+2.584,z+1.693,x+1.35,y+2.737,z+1.704,INK,False,106)
            t.label('lift',x,y+2.658,z+1.710,2.29,.17,'f7fbef',0,94)
            # Closed-stop indicator/call key offsets match the canonical
            # x=44.892, v=-1.305 face. The real ray target is the small key.
            b(x+1.152,y+.92,z+1.668,x+1.46,y+1.412,z+1.826,INK,True,89)
            b(x+1.180,y+.995,z+1.826,x+1.436,y+1.241,z+1.876,metal,True,81)
            b(x+1.224,y+1.035,z+1.876,x+1.386,y+1.205,z+1.892,'70bcad',False,63)
            if y==L:
                # Restore a lintel flush with the underpass's y=-.84 ceiling.
                b(x-1.86,y+2.733,z+1.65,x+1.86,-.84,-23.05,face,True,144)
            # Raised skirt paint leaves a clear continuous walking strip.
            for d in (-1,1):
                u=x+d*.91
                b(u-.06,y+.008,z+1.99,u+.06,y+.022,z+2.32,accent,False,82)
