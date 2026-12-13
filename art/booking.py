"""Interactive 12306 kiosks are an addition for the game, before the check."""
from terminal import F,INK,AL,WHITE

def install(t):
    b=t.b
    # A single sign faces the forecourt. The client adds the personal status lamps.
    b(70.32,F+2.76,-1.57,70.88,F+3.60,1.57,'102f4c',False,100)
    t.label('Scan',70.895,F+3.19,0,2.57,1.14,'ffffff',1,60)
    for s in (-1,1):
        z=3.3*s
        def cub(x,y,a,X,Y,A,c,solid=False):
            b(x,F+y,z+a,X,F+Y,z+A,c,solid,83)
        cub(72.63,0,-.86,73.54,.17,.86,INK,True)
        cub(72.65,.16,-.81,73.44,2.61,.81,WHITE,True)
        cub(73.44,.26,-.74,73.48,2.60,.74,'103a84')
        cub(73.48,.42,-.64,73.55,1.06,.64,AL)
        cub(73.55,.79,-.38,73.57,.89,.38,INK)
        cub(73.48,1.19,-.656,73.51,2.21,.656,INK)
        cub(73.51,1.24,-.60,73.54,2.16,.60,'348acd')
        cub(73.54,1.42,-.48,73.56,1.99,.48,'f5f2e9')
        cub(73.56,1.807,-.4,73.58,1.909,.4,'103a84')
        cub(73.56,1.56,-.32,73.58,1.68,.32,'19d699')
        cub(73.48,1.09,-.84,73.79,1.18,.84,AL)
        cub(73.56,1.18,-.57,73.73,1.20,-.24,INK)
        cub(73.56,1.18,.31,73.74,1.20,.61,'19d699')
        cub(72.47,2.57,-1.345,73.53,3.31,1.345,'102f4c')
        cub(72.51,3.31,-1.32,73.50,3.356,1.32,'148fca')
        t.label('Fare',73.544,F+2.95,z,2.535,.694,'ffffff',1,68)
        # A gem set into the mantel echoes the one in the ticket UI.
        for i,r in enumerate([.10,.16,.16,.16,.10]):
            cub(73.49,2.248+.06*i,-r,73.565,2.308+.06*i,r,'19d699')
        cub(73.566,2.37,-.065,73.574,2.46,.065,'ffffff')
