"""Twin lift shafts. In-game leaves and moving cars are drawn separately.
The public lobby is outside both doors, clear of the centre aisle.
"""
from terminal import F, U, INK, AL, WHITE


def cut_gallery(t, z):
    # Trim the upper slab, light strips, expansion joints and ribs. The
    # original lower slab stays intact along the entire bottom of the well.
    left, right = 41.25, 44.71
    near, far = z-1.73, z+1.73
    old, t.boxes = t.boxes, []
    for item in old:
        x,y,a,X,Y,A,c,col,dist = item
        if Y < 7.6 or y > U+.02 or X <= left or x >= right or A <= near or a >= far:
            t.boxes.append(item)
            continue
        lo, hi = max(x,left), min(X,right)
        for u,v,b,B in ((x,lo,a,A),(hi,X,a,A),(lo,hi,a,near),(lo,hi,far,A)):
            if u < v and b < B:
                t.b(u,y,b,v,Y,B,c,col,dist)


def install(t):
    b=t.b
    for z in (-5.5,5.5):
        cut_gallery(t,z)
        # The matching runtime shapes for landing shutters only affect
        # walkers. Trips use an independently controlled passenger seat.
        top=12.15
        b(41.2,F,z-1.80,41.38,top,z+1.80,'78a1ae',True)
        b(41.2,top,z-1.8,44.8,top+.23,z+1.8,INK,True)
        for side in (-1,1):
            b(41.38,F,z+side*1.62,44.62,top,z+side*1.8,'78a1ae',True)
            b(44.62,F,z+side*.94,44.8,top,z+side*1.8,AL,True)
            for x in (41.19,42.945,44.52):
                w=.29 if x!=42.945 else .11
                b(x,F,z+side*1.605,x+w,top,z+side*1.821,INK,False,133)
            for y in (F+.10,F+3.51,U-.29,U+3.39):
                b(41.18,y,z+side*1.633,44.64,y+.11,z+side*1.854,INK,False,132)
        for y,cap in ((F,U),(U,top)):
            b(44.62,y+2.55,z-.94,44.8,cap,z+.94,AL,True)
            b(44.8,y+2.56,z-1.72,44.87,y+3.32,z+1.72,INK,False,136)
            t.label('lift',44.886,y+2.93,z,3.19,1.075,'ffffff',1,80)
            for s in (-1,1):
                b(44.805,y,z+s*.951,44.87,y+2.556,z+s*1.01,INK,False,117)
                b(44.811,y+.18,z+s*1.67,44.841,y+2.382,z+s*1.70,WHITE,False,91)
            # Receiver, call button and floor arrow. Arrow points at the
            # destination on this landing, not the current car position.
            b(44.801,y+.87,z-1.47,44.863,y+1.89,z-1.14,INK,False,100)
            b(44.865,y+1.045,z-1.38,44.887,y+1.195,z-1.23,AL,False,79)
            for j in range(4):
                a=1.59+(.04*j-.06)*(1 if y==F else -1)
                w=.113-.027*j
                b(44.865,y+a,z-1.305-w,44.884,y+a+.04,z-1.305+w,'4dee91',False,90)
            # A high-contrast rectangular landing strip drawn flush with
            # the hall tiles and set back from the opening.
            b(44.96,y+.009,z-1,45.2,y+.02,z+1,'e2a539',False,85)
