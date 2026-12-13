"""Passenger exit on the plaza's left, looking towards -X.
Only the facade side and ground-level alignment are user-confirmed. The two
bends link the existing stair footings to that side under the waiting hall.
"""
from terminal import L, WHITE, INK, TEAL, AL
EXIT_Z=20.0
TURN_X=50.0
GATES_X=76.0
FASCIA='105143'

def passage(t):
    b=t.b
    # Lower slabs are supplied by levels and forecourt. The three runs
    # meet flush, with no coincident floor faces.
    def wall(a,c,v,across=False):
        for w,y,h,col,solid in ((.18,L,-.72,'d6dddc',True),(.193,L,L+.225,'64747b',False),
                               (.197,L+1.31,L+1.447,FASCIA,False),(.198,L+1.48,L+1.503,TEAL,False)):
            if across:b(v-w,y,a,v+w,h,c,col,solid,162)
            else:b(a,y,v-w,c,h,v+w,col,solid,162)
    wall(-26,54,-24)
    for a,c in ((-26,-23.5),(-18.5,10),(15,46)):wall(a,c,-16)
    wall(-24,-16,-25.9,True)
    wall(-24,16,54,True)
    wall(-16,24,46,True)
    for z,x in [(16,54),(24,46)]:
        wall(x,101,z)
        wall(104.35,107,z)
    for x,X in [(-26,-23.5),(-18.5,10),(15,54)]:
        b(x,-.84,-24,X,-.72,-16,WHITE,True,180)
    b(46,-.84,-16,54,-.72,16,WHITE,True,180)
    b(46,-.84,16,107,-.72,24,WHITE,True,180)
    # Recessed light strips and wall plinths terminate before both turns.
    for z,a,c in [(-20,-17,47),(20,54,101)]:
        for x in range(a,c,5):
            b(x,-.949,z-2.51,x+.23,-.84,z+2.51,'fff9dd',False,90)
            for d in (-1,1):
                q=z+3.789*d
                b(x,L+.25,q-.02,x+.035,-.966,q+.02,AL,False,71)
    for z in range(-20,24,5):
        b(47.52,-.949,z,52.48,-.84,z+.23,'fff9dd',False,90)
    from posters import mount
    mount(t,L)
    # Guide line runs just beside the walking axis, leaving the gate sill clear.
    for x,X,z in [(-21,49.48,-19.38),(49.48,74.32,20.62),(77.67,100.95,20.62),(104.37,116,20.62)]:
        b(x,L,z-.12,X,L+.014,z+.12,'e2a539',False,114)
    b(49.26,L,-19.26,49.50,L+.014,20.5,'e2a539',False,114)
    for x,z in ((49.38,-19.38),(49.38,20.62),(74.32,20.62),(77.67,20.62)):
        b(x-.25,L+.014,z-.25,x+.25,L+.021,z+.25,'edb04d',False,90)
    # The first turn is to the right when walking towards +X. At the second
    # turn the passenger is facing +Z, so +X is now on their left.
    for x,z,name in [(-7,-20,'outAhead'),(26,-20,'outAhead'),(52.9,-20,'outRight'),
                     (70,20,'outAhead'),(96,20,'outAhead')]:
        b(x-.06,-1.92,z-2.19,x+.06,-1.04,z+2.19,FASCIA)
        for d in (-1,1):b(x-.025,-1.04,z+d*1.63-.03,x+.025,-.84,z+d*1.63+.03,INK,False,74)
        t.label(name,x-.074,-1.48,z,4.075,.95,'ffffff',-1,52)
    b(47.79,-1.92,22.83,52.21,-1.04,23.04,FASCIA)
    for x in (48.35,51.65):b(x-.03,-1.04,22.91,x+.03,-.84,22.96,INK)
    t.label('outLeft',50,-1.48,22.935,4.08,.95,'ffffff',0,47)
    b(47.79,-1.92,23.066,52.21,-1.04,23.09,FASCIA,False,78)
    # Floor chevrons reinforce the turns without obscuring the tactile strip.
    for x,z,dx,dz in [(8,-20,1,0),(39,-20,1,0),(50,-15,0,1),(50,1,0,1),
                       (50,12,0,1),(57,20,1,0),(84,20,1,0),(94,20,1,0),(108,20,1,0)]:
        for i in range(5):
            for s in (-1,1):
                offset=.094*i*s
                u=x+dx*(.3-.111*i)+dz*offset
                v=z+dz*(.3-.111*i)+dx*offset
                b(u-.08,L+.009,v-.08,u+.08,L+.018,v+.08,FASCIA,False,52)

def portal(t):
    b=t.b
    # Ground-level ticket gates. The central lane and the two adjacent
    # lanes are tested with a 600 mm wide body, in both travel directions.
    for i in range(6):
        z=EXIT_Z+(i-2.5)*1.38
        x=GATES_X
        b(x-.78,L,z-.128,x+.78,L+.96,z+.128,AL,True,96)
        b(x-.79,L+.96,z-.128,x+.79,L+1.02,z+.128,INK,False,92)
        b(x-.791,L+1.022,z-.07,x-.52,L+1.033,z+.07,'4dee91',False,72)
        b(x-.801,L+.17,z-.095,x-.78,L+.919,z+.095,FASCIA,False,72)
        b(x-.813,L+.72,z-.049,x-.801,L+.825,z+.049,'4dee91',False,66)
        b(x-.426,L+1.021,z-.099,x-.147,L+1.064,z+.099,'2c3947',False,74)
        b(x-.411,L+1.064,z-.08,x-.161,L+1.074,z+.08,'6bcef4',False,69)
    # White metal surround, recessed glass doors and green bilingual fascia.
    for d in (-1,1):
        z=EXIT_Z+3.68*d
        b(104.46,L,z-.137,107.36,.23,z+.137,'455563',True,170)
        b(106.98,L,z-.195,107.45,-.32,z+.195,WHITE,True,162)
        b(107.45,L,z-.183,107.49,L+.52,z+.183,AL,False,140)
        b(105.48,L,20+2.78*d,105.59,-1.56,20+3.54*d,'78a1ae',True,144)
        for a in (2.78,3.54):
            b(105.46,L,20+d*a-.048,105.64,-1.53,20+d*a+.048,INK,True,162)
        b(105.45,L+1.18,20+2.78*d,105.65,L+1.27,20+3.54*d,FASCIA,False,91)
        b(107.18,-1.535,20+3.145*d,107.43,-.41,20+3.225*d,'4dee91',False,128)
    b(106.92,-1.58,15.91,107.393,-.29,24.09,INK,False,185)
    b(107.392,-1.51,16.01,107.438,-.4,23.99,FASCIA,False,185)
    b(107.022,-.29,15.81,107.48,-.192,24.19,WHITE,False,185)
    b(107.052,-1.608,16,107.44,-1.58,24,WHITE,False,158)
    t.label('outMain',107.46,-.965,EXIT_Z,7.16,1.244,'ffffff',1,152)
    # Infill under the right-hand span formerly occupied by the exit.
    for k in range(5):
        a=-23.71+1.483*k
        b(105.91,L,a,106.41,.29,a+1.493,'89959a',True,193)
        b(106.41,L,a,106.54,.28,a+.104,'d6dddc',False,159)
        b(106.41,L+.34,a+.11,106.459,-.38,a+1.467,'7199ac',False,174)
    b(106.47,L,-23.75,106.59,L+.35,-16.26,AL,False,134)
