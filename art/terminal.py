"""Tongcheng East public spaces. Origin at platform 1 midpoint, deck +1.11 m.
The side facing the square is +X. The axis of the tracks is +Z.
Each physical component also supplies its own collision and display distance."""
from pathlib import Path
import struct,zlib,math
OUT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380'
F,U,L=1.11,8.61,-4.39
STONE='c5cbd0'; WHITE='e5ebec'; INK='2c3947';GL='56819b';BROWN='884731';WOOD='a75c3c';AL='9cabb4';TEAL='155383';RED='cd272e'
def art_labels(label):
    for key,txt,size,w in [('roof','桐 城 东 站',29,163),('wall','城 桐 都 文',27,160),('ins','文 都 桐 城',22,122),
       ('check','检票口 1    Check in',16,165),('g2','检票口 2    Check in',16,165),
       ('entry','进站口    Entrance',16,162),('ticket','票务服务中心',16,123),('kiosk','自助售票',14,76),
       ('back','桐城东站欢迎您',16,155),('lift','无障碍电梯',16,100),('p2','2  站台',19,88),
       ('return','出站口    Exit',19,155),('screen','桐城东   →   安庆西',16,168),('help','六尺巷雷锋服务站',15,142),('atm','自动售票',13,76)]:
        label('tc'+key,[(txt,18,size)],w,36)

class Terminal:
    def __init__(self):
        self.boxes=[];self.signs=[]
        self.plaza();self.exterior();self.interior();self.fixtures();self.crossing();self.tracks()
    def b(self,x,y,z,X,Y,Z,c=STONE,col=False,dist=190):
        a,b,c0=sorted((x,X)),sorted((y,Y)),sorted((z,Z))
        assert a[0]<a[1] and b[0]<b[1] and c0[0]<c0[1],(x,y,z,X,Y,Z)
        self.boxes.append((*map(lambda v:round(v,3),(a[0],b[0],c0[0],a[1],b[1],c0[1])),c,int(col),dist))
    def label(self,name,x,y,z,w,h,c='ffffff',side=1,limit=84):
        self.signs.append(('tc'+name,x,y,z,w,h,c,side,limit))
    def wall(self,x,z,Z,y,Y,c=STONE,thick=.32):self.b(x-thick/2,y,z,x+thick/2,Y,Z,c,True,255)
    def rail(self,x,y,z,X,Z):
        b=self.b
        b(x-.052,y,z-.052,X+.052,y+1.04,Z+.052,'82a1ac',True,95)
        b(x-.081,y+1.04,z-.081,X+.081,y+1.14,Z+.081,'524846',False,95)
    def stairs(self,x,y,z,dx,dz,w,count):
        # 250mm risers, 500mm going, exact shared landing heights.
        b=self.b
        for i in range(count):
            u=x+dx*.5*i;v=z+dz*.5*i;h=y+.25*(i+1)
            b(u-abs(dz)*w/2,h-.58,v-abs(dx)*w/2,u+dx*.5+abs(dz)*w/2,h,v+dz*.5+abs(dx)*w/2,'c5cfce',True)
            for a in (-1,1):
                p=u+a*dz*w/2; q=v+a*dx*w/2
                b(p-.087*abs(dz),h-.19,q-.087*abs(dx),p+dx*.5+.087*abs(dz),h+.96,q+dz*.5+.087*abs(dx),'7795a4',True,92)
                b(p-.11*abs(dz),h+.96,q-.11*abs(dx),p+dx*.5+.11*abs(dz),h+1.05,q+dz*.5+.11*abs(dx),INK,False,72)
    def plaza(self):
        b=self.b
        b(107,L-.69,-112,177,L,112,'cdd4d3',True,255)
        b(83.7,F-.76,-89,107,F,89,'c5cace',True,255)
        b(94,F,-89,105,F+.02,89,'485465',False,250)
        for z in range(-87,89,6):b(99.4,F+.021,z,99.54,F+.026,z+2.95,'f1ebe1',False,170)
        for z in range(-5,6):b(94.1,F+.021,z*.85,104.9,F+.027,z*.85+.45,WHITE)
        for z in range(-84,85,12):
            if z in [-24,-12]:continue
            b(104,L,z-.48,105.4,F-.7,z+.48,AL,True)
        for s in [-1,1]:
            # Two stairs from lower forecourt to the drop-off lane, with a guard opening on each side.
            self.stairs(118,L,s*30,-1,0,6,22)
            self.rail(106.88,F,s*33.12,106.88,s*88.95)
            self.rail(106.88,F,s*.038,106.88,s*26.88)
            for z in [13,40,66]:
                b(105,F,s*z-.125,105.25,F+5.65,s*z+.125,AL,True)
                b(103.1,F+5.55,s*z-.11,105.31,F+5.74,s*z+.11,WHITE)
            for x in [112,119,126,133,140,147]:
                p=s*10
                for y,Y,w,c in [(L,L+.58,.28,INK),(L+.58,.55,.119,STONE),(.55,.89,.275,INK),(.89,1.32,.36,'fff4cd'),(1.32,1.48,.44,INK)]:
                    b(x-w,y,p-w,x+w,Y,p+w,c,True)
            for z in [20,44,67]:
                b(108,L,s*z-.41,176,L+.025,s*z+.41,'737f88')
                for x in [123,135,147,159]:
                    p=s*(z+5)
                    b(x-1.55,L,p-1.55,x+1.55,L+.32,p+1.55,'888e89',True)
                    b(x-1.34,L+.32,p-1.34,x+1.34,L+.4,p+1.34,'6d9348')
                    b(x-.2,L+.37,p-.2,x+.2,L+3.87,p+.2,'725340',True)
                    b(x-1.77,L+2.8,p-1.77,x+1.77,L+5.15,p+1.77,'548054')
                    b(x-1.15,L+5.15,p-1.12,x+1.12,L+6.05,p+1.12,'729e55')
            # Accessible routes to both sides of the inscription.
            b(108,L,s*6.6,174,L+.031,s*6.88,'94a5aa')
            for z in [73,87,101]:
                b(109,L,s*z,171,L+.03,s*(z+10),'677786')
                for x in range(110,170,4):b(x,L+.03,s*z,x+.112,L+.05,s*(z+5),'e5eff4',False,112)
        for j in range(3):
            x=144.5+j*.65;w=8.7-j*.63
            b(x-.94,L,-w,x+.94,L+.34,w,'798487',True)
            b(x-.89,L+.34,-w+.18,x+.89,L+.48,w-.18,'637f48')
        for i in range(17):
            z=(i-8)*.77;x=145.32-.012*(i-8)**2
            b(x,L+.46,z-.366,x+.54,L+4.86,z+.366,['c68537','d69144','c7863f'][i%3],True)
        # In the photograph 文都桐城 reads right to left.
        self.label('wall',145.92,L+2.7,0,12.3,3.14,'392923',1,129)
        for x in range(112,177,6):b(x,L,-70,x+.043,L+.014,70,'a5b5bb',False,110)
        # Lower concourse. The floor spans the full exit route under both tracks.
        b(-26,L-.6,-24,107,L,-16,'b5c6ce',True,225)
        for z in (-24,-16):
            for x,X in ([(-26,107)] if z==-24 else [(-26,-23.5),(-18.5,10),(15,107)]):
                b(x,L,z-.2,X,-.72,z+.2,'9dadb2',True,172)
                b(x,-2.81,z-.23,X,-2.67,z+.23,TEAL,False,76)
        self.wall(-25.9,-24,-16,L,-.72)
        for x in range(19,107,7):b(x,-.98,-22,x+.24,-.84,-18,'fff9dd',False,75)
        for x,X in [(-26,-23),(-19,10),(15,107)]:b(x,-.84,-24,X,-.72,-16,WHITE,True,180)
        for x in (23,65,101):
            b(x-.06,-1.92,-22,x+.06,-1.03,-18,'105143')
            self.label('return',x-.07,-1.48,-20,3.77,.995,'ffffff',-1,48)
        self.label('return',107.017,.005,-20,6.65,1.15,'105143')
    def exterior(self):
        b=self.b
        b(18,F-.8,-79.5,83.7,F,79.5,'d1d5d5',True,255)
        # Recessed facade, deep white roof, terracotta screen and centre curtain wall.
        b(18,16.5,-79.5,83.7,17.15,79.5,'c2cbd1',True,255)
        b(18,17.16,-55,83.7,21.65,55,'7c4338',True,255)
        b(15,21.65,-64,87.5,22.88,64,'65798a',True,255)
        b(14.75,22.88,-64.5,88,23.71,64.5,'e3e9eb',True,255)
        b(17,23.71,-61,85,23.96,61,'a7b7c4',False,255)
        for i in range(13):b(19+i*5.3,23.96,-60,19.13+i*5.3,24.04,60,'bfccd5',False,180)
        for z in range(-54,55,2):
            b(83.72,17.16,z-.7,84.48,21.65,z+.7,BROWN,False,245)
            b(83.69,17.68,z+.71,83.86,20.7,z+1.29,GL,False,209)
            b(17.75,17.93,z-.5,18.01,21,z+.52,'9f5440',False,228)
        for x,side in [(85.7,1),(16,-1)]:
            for z in range(-15,16,3):b(x-.13,23.7,z-.079,x+.13,26.6,z+.079,'6d7e89')
            self.label('roof',x+side*.22,26.22,0,37,5.47,'e32736',side,255)
        # Central portal, alternating spine-and-window bays on both wings.
        self.wall(82.9,-17,17,5.57,17.48,'456477',.12)
        b(83.02,5.72,-16.34,83.18,16.68,16.34,GL)
        for z in range(-16,17,2):b(83.19,5.55,z-.065,83.26,16.64,z+.065,'304d62')
        for i in range(7):b(83.2,5.59+1.79*i,-16.33,83.31,5.69+1.79*i,16.33,'364959')
        for z in range(-15,16,2):
            b(83.33,14.67,z-.052,83.44,17.12,z+.052,WOOD)
        for s in (-1,1):
            for j in range(8):
                z=s*(16.6+j*1.65)
                b(82.4,F,z-.49,83.7,17.21,z+.49,'764239' if j in [0,1,7] else WOOD,True,255)
            self.wall(82.41,s*15.75,s*29.5,F,17.1,INK)
            self.wall(83.15,s*28,s*79.5,5.29,17.12,WHITE,.62)
            for j in range(7):
                z=s*(31+6.65*j)
                b(83.51,5.35,z-1.33,83.73,16.52,z+1.33,'416678')
                for a in (-.87,0,.87):b(83.75,5.38,z+a-.061,83.84,16.56,z+a+.061,'94b1c3')
                for y in [7,9,11,13,15]:b(83.76,y,z-1.34,83.8,y+.07,z+1.34,'405669')
                for a in [2.06,2.61,3.16]:b(83.46,5.42,z+s*a-.085,83.77,16.62,z+s*a+.085,'768a9a')
            for a,c in [(28,60),(65,79.49)]:self.wall(83.35,s*a,s*c,F,5.31,'344f61')
            b(82.8,4.62,s*59,85.15,5.35,s*66,INK)
            self.label('ticket',85.17,5.028,s*62.5,5.4,1.44)
            for z in [6,11,15.65]:
                b(82.86,F,s*z-.13,86.4,5.31,s*z+.13,'5397a6',True)
            b(82.7,5.28,s*.009,86.47,5.85,s*15.93,'763531')
            for z in [5.8,10.8]:b(85.98,F,s*z-.12,86.4,5.37,s*z+.12,'274652',True)
            # Side walls and returns.
            b(18,F,s*79.15,83.7,16.56,s*79.5,WHITE,True,255)
            for i in range(9):b(20+7*i,4.15,s*79.51,24+7*i,14.81,s*79.68,GL)
        b(86.42,4.35,-5.9,86.54,5.85,5.9,INK)
        self.label('entry',86.56,5.04,0,9,2.49)
        # Track side: white grid facade with rectangular windows below a terracotta clerestory.
        for a,c in [(-79.5,-4),(4,79.5)]:self.wall(18.19,a,c,F,17,WHITE)
        self.wall(18.19,-4,4,F,U,AL)
        self.wall(18.19,-4,4,13.42,17,WHITE)
        for i in range(-7,8):
            if i==0:continue
            z=10.28*i
            for y in [3.53,9.49]:
                b(17.91,y,z-3.63,18.06,y+4.27,z+3.63,'47758b')
                b(18.34,y,z-3.63,18.51,y+4.27,z+3.63,'90b2c2')
                for x in [17.78,18.52]:
                    for dz in [-2.4,-1.2,0,1.2,2.4]:b(x,y,z+dz-.051,x+.07,y+4.27,z+dz+.051,'37505f')
                    b(x,y+2.76,z-3.64,x+.093,y+2.86,z+3.64,'37505f')
            if abs(i)<=5:b(17.67,18.27,z-3.37,17.76,19.29,z+3.37,GL)
    def interior(self):
        b=self.b
        b(18.37,U-.58,-78.99,48,U,78.99,'e2ded7',True,210)
        for j in range(-7,8):
            z=j*10.4
            if j!=0:
                for x in (45.92,21.2):
                    b(x-.62,F,z-.62,x+.62,U-.58,z+.62,'aeb2b2',True,185)
                    b(x-.71,F,z-.70,x+.71,1.38,z+.70,'616975')
                    b(x-.78,7.51,z-.78,x+.78,8.03,z+.78,'716259')
            b(18.32,14.78,z-.36,82.81,16.43,z+.36,'b1b4b0',False,138)
        for a,c in [(-79,-26.7),(-19.3,19.3),(26.7,79)]:self.rail(48,U,a,48,c)
        for s in (-1,1):
            z=23*s
            self.stairs(63,F,z,-1,0,7,30)
            for i in range(30):
                x=63-i*.5
                b(x-.5,F+i*.25,z+1.71,x,F+.26+i*.25,z+3.35,'45505a',False,80)
                b(x-.5,F+i*.25,z+1.42,x,F+1.27+i*.25,z+1.58,'425363',True,75)
            for i in range(6):
                u=54+i*2.4
                b(u,F,s*52.2,u+1.2,3.17,s*53.06,AL,True)
                b(u+.11,2.25,s*52.15,u+1.09,3.06,s*52.25,INK,False,80)
                b(u+.2,2.52,s*52.08,u+.97,2.97,s*52.19,'1568bd',False,64)
            for a,c in [(1,50),(57,78)]:
                b(a+17 if a==1 else a,F,s*51.8,c,7.69,s*52,STONE,True)
            self.wall(43,s*56,s*72,F,6.38,'905338')
            b(43.1,2.1,s*57,43.45,4.62,s*71,'446071')
            b(43,1.11,s*56,44.02,2.16,s*72,'b1764d',True)
            b(43.16,4.62,s*56,43.7,6.27,s*72,INK)
            self.label('ticket',43.72,5.42,s*64,9.12,2.11)
            for i in range(3):
                u=s*(59+5*i)
                b(43.46,3.84,u-1.75,43.57,4.52,u+1.75,'0b63bf')
            b(52,3.48,s*56,52.3,4.44,s*61,INK)
            self.label('kiosk',52.32,3.99,s*58.5,4.45,1.56)
            # 2 banks of security lanes, unobstructed centre.
            for i in range(3):
                u=s*(1.97+i*2.61)
                b(69.2,F,u-.185,71.3,2.21,u+.185,AL,True,91)
                b(69.2,2.21,u-.19,71.3,2.264,u+.19,INK,False,84)
                b(71,2.264,u-.14,71.3,2.303,u+.14,'19d699',False,55)
                b(65.62,F,u-.5,68.10,2.78,u+.50,'506171',True,100)
                b(68.1,1.85,u-.35,68.17,2.55,u+.35,'172631',False,73)
            # Terracotta seat backs, metal arms, divided by transverse circulation.
            for floor in [F,U]:
                for x in [27,30.5,34,37.5,41,44]:
                    for h in (10,19,30,39):
                        cz=s*h
                        b(x-.37,floor+.394,cz-3.05,x+.37,floor+.503,cz+3.05,'9e6b4b',True,95)
                        b(x+.31,floor+.497,cz-3.05,x+.43,floor+1.101,cz+3.05,'915937',True,100)
                        for a in [-2.46,0,2.46]:
                            b(x-.15,floor,cz+a-.096,x+.23,floor+.395,cz+a+.096,AL,False,58)
                        for a in range(9):
                            v=cz-3.04+.76*a
                            b(x-.37,floor+.49,v-.027,x+.43,floor+.71,v+.027,'a9bac0',False,52)
                            b(x+.286,floor+.69,v-.022,x+.444,floor+1.095,v+.022,'674835',False,43)
        # Box coffers with a dark wood frame, inset lights and centred floral studs.
        for z in (-39,0,39):
            b(29.5,15.08,z-16.73,74,15.54,z+16.73,'503127',False,154)
            b(30.3,15.01,z-15.93,73.2,15.12,z+15.93,'f8ead1',False,150)
            b(31,14.922,z-15.21,72.5,15.062,z+15.21,'714735',False,137)
            b(33,14.881,z-13.1,70.55,14.977,z+13.1,'efe8d6',False,136)
            for j in range(8):
                v=33+j*5.36
                b(v,14.736,z-13.1,v+.118,14.883,z+13.1,STONE,False,95)
                if j==7:continue
                for t in range(5):
                    p=z-10.48+5.24*t
                    b(v+2.31,14.72,p-.32,v+2.98,14.885,p+.32,'fffee7',False,82)
            for j in range(6):
                v=z-13.1+5.24*j
                b(33,14.73,v,70.55,14.89,v+.11,STONE,False,90)
        for i in range(9):
            z=(i-4)*1.69
            b(21.84,U,z-.154,23.46,U+1.14,z+.154,'b0b9bf',True)
            b(21.78,U+1.14,z-.167,23.51,U+1.216,z+.167,'385262')
            b(23.22,U+1.216,z-.11,23.45,U+1.23,z+.11,'36f6b1')
        for s in (-1,1):
            z=8.1*s
            b(20,U,z-.59,21.42,15.89,z+.59,'8c8177',True)
            b(20,14.22,z-.87,21.78,15.89,z+.87,'543b31')
        b(20.28,11.44,-7.55,21.41,14.88,7.55,'302d2c')
        b(21.41,12.30,-7.54,21.53,13.78,7.54,'174baf')
        self.label('ins',21.443,14.36,0,6.52,1.58,'f0c99a')
        self.label('back',21.55,13.055,0,9.5,1.81)
        self.label('check',21.44,11.85,0,7.34,1.35)
        b(47.94,5.73,-7,48.35,7.85,7,INK)
        b(48.35,5.97,-6.71,48.42,7.55,6.71,'11589f')
        self.label('screen',48.46,6.74,0,12.1,2.12)
        for z in range(-50,51,3):
            b(48,7.23,z-.141,48.04,7.53,z+.141,'727679',False,60)
    def fixtures(self):
        b=self.b
        # Floor joints and continuous perimeter edging help read the scale inside the hall.
        for y,X in [(F,83.53),(U,47.98)]:
            for i in range(20,round(X),4):b(i,y,-78,i+.025,y+.007,78,'9caaae',False,65)
            for i in range(-76,77,4):b(18.4,y,i,X,y+.008,i+.022,'98a7ac',False,65)
        # The help counter below the balcony. Luggage lanes to either side stay open.
        for x,z,c in [(51,-9,'856043'),(51,9,'e2e7df')]:
            b(x,F,z-2.05,x+1.33,2.16,z+2.05,c,True,96)
            b(x-.14,2.16,z-2.17,x+1.48,2.24,z+2.17,'51413a',False,90)
            b(x+.68,2.24,z-.45,x+.83,2.78,z+.45,INK,False,67)
            b(x+.77,2.27,z-.4,x+.84,2.75,z+.4,'316e9a',False,52)
            b(x,3.51,z-2.33,x+.17,4.22,z+2.33,'14466d')
            for t in [-2,2]:b(x+.01,2.15,z+t-.065,x+.12,3.51,z+t+.066,AL,False,64)
            self.label('help',x+.186,3.864,z,4.55,1.13,'f4faf6',1,68)
        for z in [-13,-7,0,7,13]:
            if z:b(79,F,z-.065,79.26,4.31,z+.065,'425560',True,99)
        b(79,4.31,-13.12,79.29,4.54,13.12,'425560')
        # Overhead ribs, dark timber borders, lighting and underside beams.
        for z in range(-66,67,12):
            b(19,7.72,z-.21,47.96,8.04,z+.21,'aebbb9',False,103)
            for x in [26,39]:b(x,7.66,z-.31,x+4.5,7.74,z+.31,'fffbe0',False,90)
        for s in (-1,1):
            z=s*49.7
            b(48.4,8.51,z-.12,78.5,14.5,z+.12,'d6d5cf',True)
            b(50.9,9.7,z-.19,76.25,13.38,z+.19,'7199ac',False,118)
            for h,w in [(10.6,.05),(11.83,.05),(13.29,.11)]:
                b(50.86,h,z-.23,76.27,h+w,z+.23,INK,False,93)
            for x in range(51,77,2):
                b(x,9.6,z-.226,x+.079,13.38,z+.226,INK,False,83)
            # Lift door surrounds and status display.
            x=38.4;z=s*49.1
            b(x,F,z-1.95,x+1.69,7.82,z+1.95,'788f99',True)
            for t in [-1,1]:b(x+1.7,F,z+t*.07,x+1.81,4.23,z+t*1.12,'b9c4c7',False,74)
            b(x+1.72,4.29,z-1.57,x+1.84,5.02,z+1.57,INK)
            self.label('lift',x+1.85,4.65,z,3.1,1.11)
        # Top and bottom of the square. Vertical supports under the elevated road.
        for z in range(-78,79,6):
            if -26<z<-15:continue
            b(99.3,L,z-.22,100.1,.51,z+.22,AL,True,146)
            b(99.14,.12,z-.49,100.22,.47,z+.49,WHITE,False,137)
        for z,Z in [(-112,-33),(-27,27),(33,112)]:
            if z!=-27:b(106.65,L,z,106.96,.43,Z,'687b88',True,198)
        for z,Z in [(-27,-24),(-16,27)]:b(106.65,L,z,106.96,.43,Z,'71818b',True,200)
        # Keep the bridge over the truss clear. Ribbed soffit and station platform clock.
        for z in range(-99,100,6):
            if 2<z<19:continue
            b(-26.42,5.392,z-.08,-16.81,5.5,z+.08,AL,False,120)
        for i in [-72,-48,-24,0,24,48,72,96]:
            b(-22.44,4.54,i-.062,-22.35,5.53,i+.062,INK,False,145)
        for x in [12.5,-21]:
            for j in range(6):
                b(x-2.75,12.53-.86*j,4+2.5*j,x+2.75,12.84-.86*j,6.51+2.5*j,WHITE,False,177)
            for d in [-1,1]:
                for j in [4.25,11.5,18.75]:
                    z=j
                    b(x+d*2.626-.09,F,z-.094,x+d*2.626+.09,12.49-(j-4.25)*.288,z+.094,AL,False,145)
    def crossing(self):
        b=self.b
        # Stairs to the mezzanine overpass and down to the exit underpass.
        # Keep the 8 m centre lane free all the way from the first platform to the hall.
        for x in (12.5,-21):
            a=x-2.5;h=x+2.5
            g,H=(7.95,18) if x>0 else (-26.5,-16.84)
            b(g,F-.59,-5,H,F,102,STONE,True,232)
            b(g,F-.59,-102,H,F,-16,STONE,True,232)
            for u,v in [(g,a),(h,H)]:b(u,F-.596,-16,v,F,-5,STONE,True)
            self.stairs(x,F,19,0,-1,5,30)
            self.stairs(x,L,-16,0,1,5,22)
            for z in [-16,-5]:
                if z==-5:continue
                self.rail(a,F,z,h,z)
            for xx in (a,h):self.rail(xx,F,-16,xx,-5)
            # Exit signs, lift lobby and glazed shaft.
            b(a,3.69,-5.27,h,4.44,-5.17,'185645')
            for xx in (x-1.53,x+1.53):
                for z in [-29.58,-26.51]:b(xx-.098,F,z-.099,xx+.098,11.44,z+.099,INK,True,149)
            b(x-1.51,1.11,-29.52,x+1.51,11.26,-26.54,'6993a0',True,150)
            b(x-1.64,11.26,-29.68,x+1.64,11.52,-26.41,AL)
            for dx in [-.89,0]:b(x+dx,1.11,-26.516,x+dx+.879,3.44,-26.43,'a9bdc6',False,85)
            b(x-1.53,3.54,-26.5,x+1.53,4.15,-26.41,INK)
        # Bridge through the station, divided glazed spans and Warren truss.
        b(-26.5,U-.67,-4,18.4,U,4,'9eadaf',True,255)
        b(-26.5,13.33,-4.29,18.12,13.74,4.29,'e1e9eb',True,255)
        self.wall(-26.31,-4,4,U,13.37,GL)
        for s in (-1,1):
            z=s*4
            for x,X in [(-26.5,-23.5),(-18.5,10),(15,18)] if s>0 else [(-26.5,18)]:
                b(x,U,z-.087,X,13.39,z+.087,'78a1ae',True,215)
            for i in range(8):
                x=-26.5+5.56*i
                if s>0 and i in (1,6,7):continue
                b(x,U,z-.098,x+.144,13.54,z+.098,'ced5da',False,205)
                for j in range(13):
                    y=8.63+(.349*j if i%2==0 else .349*(12-j))
                    b(x+.428*j,y,z-.23,x+.428*j+.492,y+.554,z+.23,'e1e7e9',False,156)
        for x in range(-25,17,4):b(x,13.19,-3.93,x+.15,13.36,3.93,'ffffe3',False,84)
        # No rail across either landing. Open bay positions line up with the stairs below.
        for x in [-21.0,12.5]:
            b(x-2.47,11.42,3.64,x+2.47,12.42,3.8,INK)
        self.rail(-26.43,F,-102,-26.43,102)
        for z in [-102,102]:
            self.rail(-26.43,F,z,-16.84,z)
            self.rail(7.95,F,z,17.98,z)
        self.rail(17.97,F,79.5,17.97,102)
        self.rail(17.97,F,-102,17.97,-79.5)
    def tracks(self):
        b=self.b
        # Only the structural deck here. The rail, plinth and fittings use the same
        # parametric module as the live route, independently culled by camera distance.
        b(-18.46,-.91,-102,1.83,-.70,102,'797875',False,255)
        # A recessed platform face. Leave the exit stair void open behind the facing.
        b(-17.35,-.71,-102,-16.97,.54,102,'65686b',False,255)
        b(-17.15,.18,-102,-16.94,.25,102,'3c4145',False,136)
        b(-17.02,.53,-102,-16.832,.71,102,'989b9d',False,222)
        b(-16.85,.71,-102,-16.818,.81,102,'656565',False,182)
        for z in range(-101,102,4):
            b(-17.07,-.69,z-.16,-16.853,.53,z+.16,'949798',False,148)
            b(-16.867,.82,z-.019,-16.834,1.09,z+.019,'737881',False,112)
        for x in [-5,-10,-15]:
            b(x-.037,5.57,-102,x+.037,5.63,102,INK,False,185)
        # A drain channel and precast covers between each pair of tracks.
        for x in [-2.5,-7.5,-12.5]:
            b(x-.191,-.698,-102,x+.191,-.647,102,'434444',False,135)
            for side in [-1,1]:b(x+side*.18,-.657,-102,x+side*.214,-.622,102,'adada5',False,130)
            for z in range(-102,102,2):
                b(x-.147,-.647,z+.033,x+.147,-.625,z+1.969,'777875',False,60)
        for z in (-90,-60,-30,30,60,90):
            b(-12.65,-.70,z-.16,-12.35,6.86,z+.16,'64747b')
            b(-15.4,6.20,z-.12,-4.65,6.36,z+.12,'6d787e')
        for z in [-102,102]:
            b(-26.5,-6.98,z-.13,1.8,-.90,z+.13,AL)
        b(-26.47,5.49,-102,-23.73,5.85,102,WHITE)
        b(-18.42,5.49,-102,-16.81,5.85,102,WHITE)
        for a,c in [(-102,3.91),(19.09,102)]:
            b(-23.73,5.49,a,-18.42,5.85,c,WHITE)
        b(-17.22,F,-102,-17.01,F+.025,102,'e2a539')
        b(-17.97,F,-102,-17.51,F+.023,102,'edb04d')
        for z in range(-96,100,12):
            if 0<z<20:continue
            b(-20.43,F,z-.32,-19.85,5.5,z+.32,WHITE,True)
            b(-20.18,F,z-.33,-20.09,5.43,z+.33,'6d8393')
            for i in range(5):b(-20.5-i*.29,4.43+i*.218,z-.29,-19.78+i*.29,4.66+i*.218,z+.29,'d6dddc')
            if z%24:continue
            b(-19.65,3.61,z-.117,-17,4.57,z+.117,'233f56')
            b(-19.04,4.56,z-.056,-18.94,5.5,z+.056,INK)
            b(-22.88,3.59,z-.13,-21.93,4.54,z+.13,INK)
            b(-22.8,3.67,z-.149,-22.01,4.46,z+.149,'faf9ec')
            b(-22.428,4.03,z-.16,-22.37,4.388,z+.16,INK)
            b(-22.69,4.015,z-.16,-22.37,4.075,z+.16,INK)
            self.label('p2',-18.327,4.067,z,2.31,1.28,'ffffff',0,61)
    def encode(self):
        data=bytearray(struct.pack('>II',len(self.boxes),len(self.signs)))
        for *p,c,s,d in self.boxes:data.extend(struct.pack('>6fiBB',*p,int(c,16),s,d))
        for key,x,y,z,w,h,c,s,d in self.signs:
            data.extend(struct.pack('>H',len(key))+key.encode()+struct.pack('>5fibB',x,y,z,w,h,int(c,16),s,d))
        return zlib.compress(data,9)
if __name__=='__main__':
    obj=Terminal();(OUT/'terminal.bin').write_bytes(obj.encode())
    print(len(obj.boxes),'parts',sum(b[-2] for b in obj.boxes),'collisions',len(obj.signs),'signs')
