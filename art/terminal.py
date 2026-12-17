"""Tongcheng East public spaces. Origin at platform 1 midpoint, deck +1.11 m.
The side facing the square is +X. The axis of the tracks is +Z.
Each physical component also supplies its own collision and display distance."""
from pathlib import Path
import struct,zlib,math
OUT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380'
F,U,L=1.11,8.61,-4.39
STONE='c5cbd0'; WHITE='e5ebec'; INK='2c3947';GL='56819b';BROWN='884731';WOOD='a75c3c';AL='9cabb4';TEAL='155383';RED='cd272e'
GLAZING={'82a1ac','7795a4','78a1ae','83ad9d'}
def art_labels(label):
    for key,txt,size,w in [('roof','桐 城 东 站',29,163),('wall','城 桐 都 文',27,160),('ins','城 桐 都 文',26,130),
       ('check','检票口 1    Check in',16,165),('g2','检票口 2    Check in',16,165),
       ('entry','进站口    Entrance',16,162),('ticket','票务服务中心',16,123),('kiosk','自助售票',14,76),
       ('back','桐城东站欢迎您',16,155),('lift','无障碍电梯',16,100),('p2','2  站台',19,88),
       ('Fare','12306  自助购票',19,155),('screen','桐城东   →   安庆西',16,168),('help','六尺巷雷锋服务站',15,142),('Scan','进站安检',17,76),
       ('p1','1 站台    Platform 1',16,172),('service','站内服务区',16,118),('go1','↑  1 站台',18,96),('go2','↑  检票口 2',18,108),
       ('priority','重点旅客候车室',16,141),('baby','母婴候车室',16,108),('shop','便利店',16,80),
       ('info','综合服务台',15,104),('first','1 站台   请直行',16,140),('upper','2 站台   请走天桥',16,149),
       ('desk0','1  综合服务',16,103),('desk1','2  售票',16,103),('desk2','3  改签',16,103),
       ('town','桐 城 东',17,95),('down','↓  出站  1F',17,109),('gateA','1 站台  ↓',16,96),('gateB','2 站台  ↓',16,96)]:
        label('tc'+key,[(txt,18,size)],w,36)

    from wayfinding import panel_labels
    panel_labels(label)
    from hall import display_labels
    display_labels(label)
    for tag,word in [('verseL','文章甲天下'),('verseR','冠盖满京华')]:
        label('tc'+tag,[(c,11+22*i,19) for i,c in enumerate(word)],22,110)

class Terminal:
    def __init__(self, shucheng=False, *, site=None):
        site=site or ("shucheng" if shucheng else "tongcheng")
        if site not in {"shucheng","tongcheng","anqing"}: raise ValueError(site)
        shucheng=site=="shucheng"
        self.boxes=[];self.signs=[];self.posters=[]
        from forecourt import plaza
        from facade import exterior
        from hall import interior
        from levels import base_and_platform
        plaza(self,site);self.subway()
        if shucheng:
            # Retain the civil interface, not Tongcheng East's station skin.
            from shucheng import structure, rooms
            from hall import gallery, gates
            from booking import install
            structure(self);install(self);gallery(self);gates(self);rooms(self)
        else:
            exterior(self);self.back();interior(self)
        self.fixtures();self.crossing();self.tracks();base_and_platform(self)
        from wayfinding import platform_details
        platform_details(self)
        from platform_lifts import install as install_platform_lifts
        install_platform_lifts(self,site)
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
    def subway(self):
        from egress import passage
        passage(self)
    def back(self):
        b=self.b
        # Track side: white grid facade with rectangular windows below a terracotta clerestory.
        for a,c in [(-79.5,-4),(4,79.5)]:self.wall(18.19,a,c,F,17,WHITE)
        self.wall(18.19,-4,4,4.61,U,AL)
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
            if abs(i)<=4:b(17.67,18.27,z-3.37,17.76,19.29,z+3.37,GL)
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
            self.label('help' if z<0 else 'info',x+.186,3.864,z,4.55,1.13,'f4faf6',1,68)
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
        # Two full-height passenger lifts between the main hall and gallery.
        from lift07 import install
        install(self)
        # Top and bottom of the square. Vertical supports under the elevated road.
        for z in range(-78,79,6):
            if 15<z<26:continue
            b(99.3,L,z-.22,100.1,.51,z+.22,AL,True,146)
            b(99.14,.12,z-.49,100.22,.47,z+.49,WHITE,False,137)
        # Keep the bridge over the truss clear. Ribbed soffit and station platform clock.
        for z in range(-99,100,6):
            if 2<z<19:continue
            b(-26.42,5.392,z-.08,-16.81,5.5,z+.08,AL,False,120)
        for i in [-72,-48,-24,0,24,48,72,96]:
            b(-22.44,4.54,i-.062,-22.35,5.53,i+.062,INK,False,145)
        # A folded roof with joined risers and framed glass along both stairs.
        for x in [12.5,-21]:
            for j in range(6):
                z=4+2.5*j
                y=12.53-.86*j
                b(x-2.75,y,z,x+2.75,y+.31,z+2.5,WHITE,False,177)
                b(x-2.74,y+.31,z,x+2.74,y+(.86 if j else .80),z+.115,'c7d1d3',False,177)
                for d in (-1,1):
                    a=x+2.621*d
                    sill=U-1.25*j
                    b(a-.077,sill,z,a+.077,y,z+.13,AL,False,151)
                    b(a-.042,sill,z+.13,a+.042,y,z+2.5,'78a1ae',False,151)
                    b(a-.055,sill,z+.13,a+.055,sill+.09,z+2.5,AL,False,145)
                    if j in (0,3,5):
                        p=z+2.34 if j==5 else z+.04
                        b(a-.091,F,p,a+.091,y,p+.15,AL,False,155)
                b(x-1.11,y-.072,z+1.14,x+1.11,y,z+1.31,'fffde4',False,97)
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
            # Exiting stairs retain the original signage. The platform
            # shaft is added after all hall/slab structures are assembled.
            b(a,3.69,-5.27,h,4.44,-5.17,'185645')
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
            b(-26.5,L-.5,z-.13,1.8,-.90,z+.13,AL)
        b(-26.47,5.49,-102,-23.73,5.85,102,WHITE)
        b(-18.42,5.49,-102,-16.81,5.85,102,WHITE)
        for a,c in [(-102,3.91),(19.09,102)]:
            b(-23.73,5.49,a,-18.42,5.85,c,WHITE)
        for z in range(-96,100,12):
            if 0<z<20 or z==-12:continue
            # Offset only this canopy column away from the full-width lift
            # approach, along the platform's cross section, not down its axis.
            dx=1.31 if z==-24 else 0
            b(-20.43+dx,F,z-.32,-19.85+dx,5.5,z+.32,WHITE,True)
            b(-20.18+dx,F,z-.33,-20.09+dx,5.43,z+.33,'6d8393')
            for i in range(5):b(-20.5-i*.29+dx,4.43+i*.218,z-.29,-19.78+i*.29+dx,4.66+i*.218,z+.29,'d6dddc')
            if z%24:continue
            b(-22.88,3.59,z-.13,-21.93,4.54,z+.13,INK)
            b(-22.8,3.67,z-.149,-22.01,4.46,z+.149,'faf9ec')
            b(-22.428,4.03,z-.16,-22.37,4.388,z+.16,INK)
            b(-22.69,4.015,z-.16,-22.37,4.075,z+.16,INK)
    def encode(self):
        data=bytearray(struct.pack('>II',len(self.boxes),len(self.signs)))
        for *p,c,s,d in self.boxes:data.extend(struct.pack('>6fiBB',*p,int(c,16)|(0x1000000 if c in GLAZING else 0),s,d))
        for key,x,y,z,w,h,c,s,d in self.signs:
            encoded=key.encode('utf-8')
            data.extend(struct.pack('>H',len(encoded))+encoded+struct.pack('>5fibB',x,y,z,w,h,int(c,16),s,d))
        return zlib.compress(data,9)
if __name__=='__main__':
    obj=Terminal();(OUT/'terminal.bin').write_bytes(obj.encode())
    north=Terminal(shucheng=True);(OUT/'shucheng.bin').write_bytes(north.encode())
    south=Terminal(site='anqing');(OUT/'anqing.bin').write_bytes(south.encode())
    from posters import save
    save(obj,OUT)
    print(len(obj.posters),'illuminated posters')
    print(len(obj.boxes),'parts',sum(b[-2] for b in obj.boxes),'collisions',len(obj.signs),'signs')
    print('Shucheng East:',len(north.boxes),'parts',len(north.signs),'signs')
    print('Anqing West:',len(south.boxes),'parts',len(south.signs),'signs')
