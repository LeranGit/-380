"""Procedural shared interior. The source photos are references only, never texture inputs.
Boxes are in metres, with north = -Z, west = -X. Only the named face uses its atlas rect.
"""
import math, os
from pathlib import Path
from collections import Counter
from functools import lru_cache
import numpy as np
from PIL import Image,ImageDraw,ImageFont
from upholstery import ASSETS

@lru_cache(None)
def font(n):
    return ImageFont.truetype(os.environ.get('H380_FONT','/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc'),n,index=2)

def make():
    img=Image.new('RGB',(1024,512),'#dedad0')
    dr=ImageDraw.Draw(img)
    rng=np.random.default_rng(380)
    def label(x,y,s,sz,c):
        dr.text((x,y),s,font=font(sz),anchor='mm',fill='#'+c)
    def rect(x,y,X,Y,c):
        dr.rectangle((x,y,X,Y),fill='#'+c)
    def disc(x,y,r,c):
        dr.ellipse((x-r,y-r,x+r,y+r),fill='#'+c)
    def metal(x,y,w,h,base,contrast=1):
        yy,xx=np.mgrid[:h,:w]
        u,v=xx/w,yy/h
        stripe=(16*np.sin(9*u-.4*v)+26*np.exp(-((u-.66)/.067)**2)
                -16*np.exp(-((u-.42)/.083)**2)+17*v-8)*contrast
        stripe+=rng.normal(0,1.1,(h,1)) + rng.normal(0,1.25,(h,w))
        pix=np.uint8(np.clip(stripe[:,:,None]+np.array(base)[None,None,:],0,255))
        img.paste(Image.fromarray(pix),(x,y))
    # Three pilot lamps, red unlock and green dispense buttons with recessed bezels.
    metal(0,0,400,180,[91,94,96])
    rect(0,0,399,37,'161a1e')
    rect(0,38,399,39,'a0a3a4')
    for i,(name,en,c) in enumerate([('电源','POWER','43e895'),('加热','HEATING','9a6f2c'),('缺水','REFILL','6c3332')]):
        x=50+i*91
        label(x,11,name,13,'f5f5ef')
        label(x,26,en,9,'dedfe0')
        disc(x+38,18,8,'080b0e');disc(x+38,18,6,c);disc(x+36,16,2,'cef7dd' if i==0 else 'a19276')
    for x,r,c,hi in [(129,19,'e64b2e','ff9859'),(209,27,'179860','66c78c')]:
        for off,expand,color in [(3,7,'383c3e'),(0,5,'e5e2d9'),(0,3,'a9b0b4'),(0,1,'182327'),(0,-1,c)]:
            disc(x,81+off,r+expand,color)
        dr.arc([x-r+4,85-r,x+r-4,77+r],190,305,fill='#'+hi,width=3)
    dr.rounded_rectangle((8,120,156,171),4,fill='#fffdf0')
    rect(53,124,151,167,'ffda39')
    dr.polygon([(12,163),(31,129),(50,163)],fill='#161a1c')
    dr.polygon([(17,160),(31,135),(45,160)],fill='#ffdb28')
    label(31,149,'!',16,'16181a')
    label(102,135,'小心热水',19,'191c1f')
    label(102,156,'HOT WATER',12,'242126')
    dr.rounded_rectangle((265,112,390,171),4,fill='#fffdf1')
    label(328,126,'先按红色解锁键',13,'302625')
    label(328,144,'再按绿色出水键',13,'243a34')
    label(328,161,'UNLOCK  /  WATER',9,'42474a')
    # Service hatch, recessed steel back, fasteners and circular drain perforations.
    metal(0,185,312,76,[166,168,162],.5)
    for row in range(6):
        for col in range(3):
            x=18+col*84;y=197+row*9
            rect(x,y,x+68,y+4,'e3e1db');rect(x,y,x+68,y+2,'535859')
    for i,c in enumerate(['6f7577','edeade','8f9597','3d4747']):disc(287,220,14-i*3,c)
    rect(286,215,288,225,'0c171e')
    metal(0,266,312,134,[174,179,182],.68)
    for i in range(1,11):
        r=i*10
        n=6*i
        for j in range(n):
            angle=math.tau*(j+i*.5)/n
            x=155+round(r*1.5*math.cos(angle));y=333+round(r*math.sin(angle))
            if 275<y<391 and 9<x<302:
                disc(x,y+1,3,'e0e0dc');disc(x,y,3,'313839')
    disc(155,333,6,'45484a')
    for x in (14,296):
        disc(x,380,7,'717a79');disc(x,380,5,'d8d5cc');rect(x-3,379,x+3,381,'666a69')
    metal(318,184,188,306,[105,112,118],1.4)
    metal(404,0,102,180,[198,199,194],.39)
    rect(0,405,310,489,'153e56')
    rect(0,405,310,409,'46839d')
    dr.line((27,448,33,472,63,472,70,448,27,448),fill='#f6f6ed',width=4)
    dr.arc((58,449,80,466),282,100,fill='#f6f6ed',width=4)
    for x in (39,50,61):dr.line((x,441,x-3,436,x+1,430,x-1,423),fill='#f6f6ed',width=3)
    label(188,431,'饮 用 水',31,'f6f6ed')
    label(188,466,'Drinking Water',21,'d6e8ec')
    # Additional service signs and materials, sharing the stainless steel strip.
    metal(319,184,62,115,[161,177,178],.69)
    for a in (0,19):
        dr.polygon([(320+a,239),(345+a,185),(353+a,185),(320+a,260)],fill='#c9d2d0')
    metal(319,305,62,92,[120,125,126],1.3)
    rect(384,184,508,244,'27404a')
    label(446,199,'洗 手 间',19,'fcfaf1')
    label(446,226,'TOILET',15,'f1efe7')
    rect(384,248,508,300,'e4dfd2')
    label(446,261,'废 物 口',18,'343636')
    label(446,286,'LITTER',13,'575450')
    rect(384,304,508,349,'f8f5ec')
    label(446,316,'非饮用水',16,'922b25')
    label(446,336,'NOT FOR DRINKING',10,'5b4845')
    rect(384,353,508,399,'143e54')
    label(446,365,'洗 面 台',17,'fdf9ef')
    label(446,386,'Washbasin',13,'dce6e9')
    # Brushed sliding transition plate with two banks of shallow raised ribs.
    metal(318,403,191,87,[153,154,151],.79)
    for x in range(323,507,5):
        dr.line([x,409,x,483],fill='#707477')
        dr.line([x+1,409,x+1,483],fill='#e4e2da')
    for x in (322,504):
        for y in (408,485):disc(x,y,2,'605f5c')
    # Recessed lens and gasket. The dark surround is part of the ceiling.
    rect(404,83,505,180,'e6e2d7')
    for r,c in ((46,'a69f91'),(43,'eeeade'),(39,'f9f4df'),(33,'fffef4')):
        disc(455,131,r,c)
    cards={}
    for n in (16,9):
        for i in range(n):
            for side in (-1,1):
                k=len(cards)
                x,y=512+(k%4)*128,(k//4)*24
                rect(x,y,x+127,y+23,'eae8de')
                rect(x+2,y+1,x+37,y+22,'394551')
                label(x+20,y+10,'%02d'%(i+1),18,'faf9ec')
                names='DF' if side==-1 else 'AC' if n==9 else 'ABC'
                for j,ch in enumerate(names):
                    u=x+39+int((j+.5)*86/len(names))
                    label(u,y+10,ch,17,'2f363e')
                cards[n,i,side]=(x+1,y+1,125,22)
    # A static welcome frame, separate from the live next-stop LED.
    for y in range(170):
        c=tuple(int(a+(b-a)*y/170) for a,b in zip((24,63,106),(172,204,209)))
        dr.line((512,318+y,816,318+y),fill=c)
    for i,color in enumerate(['#739ab4','#49758b','#24495d']):
        dr.polygon([(512,487)]+[(x,435+i*12+round(11*math.sin(x*.043+2*i)+4*math.sin(x*.1))) for x in range(512,818,5)]+[(817,487)],fill=color)
    label(664,351,'欢迎乘坐和谐号',27,'fffdee')
    label(664,386,'HARMONY    /    CRH 380',15,'e8f7ff')
    dr.polygon([(512,432),(694,432),(723,436),(754,445),(769,453),(757,456),(512,456)],fill='#faf8e9')
    dr.polygon([(682,433),(697,433),(732,439),(737,442),(702,442)],fill='#152f40')
    rect(512,448,747,450,'2671b7')
    for i in range(10):rect(518+15*i,437,527+15*i,443,'233e4b')
    # Anti-slip centre runner. Subdued flecks, dark edging and fine metal inserts.
    yy,xx=np.mgrid[:174,:200]
    fall=1-.28*np.exp(-np.minimum(xx,199-xx)/17)
    values=fall[:,:,None]*np.array([116,115,112])[None,None,:]+rng.normal(0,4.5,(174,200,1))
    img.paste(Image.fromarray(np.uint8(values)),(821,316))
    for x in (825,1015):rect(x,316,x+1,489,'aaa9a3')
    return img,cards

def geometry(cards):
    rows=[]
    def box(x,y,z,X,Y,Z,rgb,face='none',uv=(0,0,0,0)):
        coords=tuple(round(c,5) for c in (x,y,z,X,Y,Z))
        assert x<X and y<Y and z<Z
        assert (face=='none')==(uv==(0,0,0,0))
        assert uv[0]+uv[2]<=1024 and uv[1]+uv[3]<=496
        rows.append((kind,*coords,rgb,face,*uv))
    kind='water'
    # 710 mm end locker, 1.83 m past the partition. Leave both boarding doors clear.
    front='north'
    steel=(407,2,96,76)
    box(.763,1.12,12.174,1.476,3.304,12.227,'adaea6')
    box(.772,1.131,11.888,1.463,1.231,12.176,'6b7375')
    box(.764,1.23,11.85,1.475,1.858,12.179,'ddd8c9')
    box(.764,2.638,11.85,1.475,3.304,12.179,'e6e1d3')
    for xa,xb in ((.764,.846),(1.394,1.475)):
        box(xa,1.856,11.850,xb,2.639,12.179,'dedacc')
    box(.755,1.225,11.845,.771,3.305,12.192,'c3c3b9')
    box(1.464,1.225,11.845,1.479,3.305,12.192,'c3c3b9')
    box(.774,1.272,11.846,1.46,1.287,11.852,'989b96')
    box(.871,1.362,11.843,1.373,1.488,11.852,'939c9c',front,(2,187,308,72))
    box(.909,2.826,11.843,1.333,2.944,11.852,'153e56',front,(2,406,307,82))
    box(.751,2.826,11.869,.757,2.917,12.184,'153e56','west',(2,406,307,82))
    # Rim, steel recess, 3D spout, cup support and drain at 81 cm above floor.
    for a,b in ((.834,.864),(1.376,1.406)):
        box(a,1.838,11.838,b,2.665,12.179,'abb1b2',front,steel)
    box(.863,2.637,11.838,1.377,2.665,12.179,'c9ccca',front,steel)
    box(.863,1.838,11.838,1.377,1.918,12.179,'999d9b',front,steel)
    box(.864,2.397,11.859,1.376,2.638,12.179,'636766',front,(2,2,396,176))
    box(.866,1.918,12.136,1.374,2.4,12.18,'8b9297',front,(321,307,58,87))
    box(.862,1.916,11.855,1.378,1.931,12.142,'989d9d','up',(2,268,307,130))
    box(.858,1.91,11.84,1.382,1.94,11.857,'ced0ce')
    for w,low,h,c in ((.033,2.375,2.398,'33363b'),(.029,2.346,2.375,'bfc6c6'),
                      (.021,2.333,2.346,'959b9d'),(.015,2.329,2.333,'30353b')):
        box(1.109-w,low,11.967-w,1.109+w,h,11.967+w,c)
    # Convert the steel unit's front elevation into the left wall of the service
    # passage. The centre of its spout is at 9.43 m, 3.32 m from the joint.
    for i,(_,x,y,z,X,Y,Z,col,face,u,v,w,h) in enumerate(rows):
        newface={'north':'west','west':'south','none':'none','up':'up'}[face]
        rows[i]=(kind,round(z-11.20,4),y,round(10.55-X,4),round(Z-11.20,4),Y,
                 round(10.55-x,4),col,newface,u,v,w,h)
    # A shallow hatch and return, with the same signage visible from the boarding area.
    box(.65,1.129,8.473,1.524,3.302,9.072,'dccfb9')
    box(.65,1.129,9.797,1.524,3.302,10.323,'e3d8c5')
    box(.636,1.227,9.788,.661,3.292,9.801,'a59f94')
    box(.644,1.132,9.081,1.517,1.226,9.799,'736d66')
    box(.645,1.221,9.084,.676,1.256,9.782,'b5ac9f')
    box(.639,1.171,8.511,.657,1.239,9.061,'867f78')
    box(.636,1.171,9.815,.658,1.239,10.321,'867f78')
    # Litter chute inset alongside the dispenser.
    box(.641,1.787,8.547,.654,2.18,9.021,'a49e92')
    box(.634,1.804,8.561,.645,2.161,9.005,'64696b','west',steel)
    box(.621,1.863,8.589,.635,2.074,8.985,'3d3c3b')
    box(.619,1.894,8.599,.629,2.066,8.975,'85898b','west',(321,307,58,87))
    box(.614,1.88,8.582,.625,1.91,8.991,'cccac1')
    box(.639,2.228,8.668,.654,2.327,8.913,'e3e0d5','west',(386,250,121,48))
    # The end-on drinking water label is flush with the cabinet return.
    for i,row in enumerate(rows):
        if row[8]=='south':
            rows[i]=(kind,.901,2.713,10.389,1.338,2.836,10.394,'153e56','south',2,406,307,82)
    kind='wash'
    # The opposite car has an inset hand-wash bay instead of a second water unit.
    box(.655,1.155,8.471,1.525,3.304,8.747,'dfd3bf')
    box(.655,1.155,10.029,1.525,3.304,10.32,'dfd3bf')
    box(1.36,1.119,8.745,1.527,3.305,10.036,'e8e2d1')
    box(.704,1.21,8.743,1.365,1.865,10.039,'ac9c85')
    box(.756,1.119,8.748,1.364,1.211,10.034,'766f68')
    box(.67,2.972,8.744,1.386,3.307,10.033,'e4dccb')
    box(.758,2.951,8.851,.838,2.974,9.914,'fffbe6')
    box(.951,2.721,10.389,1.372,2.876,10.395,'153e56','south',(386,355,120,43))
    box(1.317,2.227,8.77,1.362,2.965,10.011,'85847d')
    for i in range(2):
        z=8.787+i*.609
        box(1.306,2.243,z,1.319,2.947,z+.603,'a2b4b5','west',(322,187,56,107))
    box(1.3,2.107,9.242,1.362,2.21,9.528,'f6f4ea','west',(386,305,120,43))
    # Ceramic surround with a recessed, stepped oval bowl and brushed tap.
    box(.637,1.83,8.748,1.364,1.889,10.03,'dedfd9')
    for a,b,z,Z in [(.632,.759,8.747,10.035),(1.151,1.359,8.747,10.035),
                    (.759,1.151,8.747,9.122),(.759,1.151,9.658,10.035)]:
        box(a,1.889,z,b,1.977,Z,'f4f3e9')
    for side in (0,1):
        for k in range(3):
            x=(.759+k*.023 if not side else 1.128-k*.023)
            box(x,1.889,9.122,x+.023,1.964-k*.023,9.658,'d7d8cf')
            z=9.122+k*.031 if not side else 9.627-k*.031
            box(.759,1.889,z,1.151,1.966-k*.023,z+.031,'dcddd6')
    box(.93,1.89,9.36,1.002,1.895,9.42,'727a79')
    box(1.188,1.973,9.358,1.254,2.118,9.42,'8c8c86')
    box(1.038,2.078,9.363,1.244,2.123,9.416,'b1b5b3')
    box(1.03,2.054,9.366,1.074,2.104,9.414,'767f80')
    box(1.195,2.379,8.83,1.309,2.61,8.986,'f7f6ef')
    box(1.211,2.36,8.871,1.239,2.389,8.928,'878c8e')
    box(1.19,2.419,8.849,1.197,2.446,8.97,'73a3ab')
    kind='end'
    # Continuous, light-coloured partition on the other side of the corridor.
    # The WC door is a non-interactive interior furnishing.
    box(-1.53,1.12,8.46,-.59,3.33,10.333,'d5cbb9')
    box(-.602,1.125,8.486,-.562,1.231,10.342,'827e78')
    box(-.6,1.209,8.611,-.575,3.14,9.64,'555753')
    box(-.582,1.237,8.639,-.567,3.112,9.61,'b3b2a9')
    box(-.571,1.244,8.656,-.56,3.098,9.595,'e3dac8')
    box(-.562,2.548,8.927,-.551,2.705,9.266,'294351','east',(386,186,121,56))
    box(-.56,2.416,9.017,-.552,2.475,9.177,'85857d')
    box(-.552,2.424,9.026,-.549,2.466,9.168,'87ab91')
    box(-.56,1.837,9.457,-.546,2.337,9.551,'727775')
    box(-.546,1.905,9.467,-.505,2.243,9.509,'bdc0bf')
    box(-.59,1.214,9.692,-.582,3.318,9.706,'aba79c')
    box(-.59,2.675,9.857,-.573,2.855,10.267,'a2a49b','east',(3,188,249,68))
    box(-.589,1.401,9.855,-.572,1.526,10.269,'a2a49b','east',(3,188,249,68))
    # Softly stepped corners and flush metal edging, brushed vertical grab rails.
    for side in (-1,1):
        def paired(x,y,z,X,Y,Z,c):
            a,b=sorted((side*x,side*X))
            box(a,y,z,b,Y,Z,c)
        x=.65 if side==1 else .59
        paired(x,1.12,10.318,1.523,3.302,10.35,'dacfbe')
        paired(x+.027,1.13,10.348,1.518,3.301,10.373,'d8cfbe')
        paired(x+.066,1.134,10.365,1.513,3.298,10.39,'e3dac8')
        paired(x+.07,1.166,10.382,1.495,1.237,10.397,'807d79')
        paired(x+.106,1.412,10.43,x+.14,2.666,10.471,'c3c2ba')
        for y in [1.426,2.608]:
            paired(x+.093,y,10.382,x+.152,y+.042,10.461,'808481')
        # Service panels on the far side of the boarding doors and frame.
        paired(.502,1.113,12.141,1.517,3.295,12.244,'cfc6b7')
        paired(.581,1.237,12.129,1.417,3.192,12.152,'9f9a91')
        paired(.595,1.249,12.123,1.403,3.18,12.138,'dad1bf')
        paired(.581,1.122,12.108,1.471,1.245,12.158,'858681')
        paired(.459,1.118,12.106,.565,3.129,12.34,'8f908b')
        paired(.474,1.128,12.098,.532,3.106,12.115,'c2c0b6')
        paired(.458,1.122,12.171,.496,3.095,12.75,'494c4f')
        paired(.452,1.129,12.253,.473,3.084,12.715,'a3a19d')
        paired(.449,1.13,12.327,.456,3.084,12.649,'cecbc1')
        paired(.45,1.128,12.686,.481,3.087,12.75,'51504e')
        paired(1.511,1.126,11.812,1.549,3.277,12.158,'e7dfcd')
        paired(1.513,1.122,10.386,1.551,3.269,10.547,'e3dccc')
        paired(.544,3.287,8.47,.556,3.301,12.129,'aaaca5')
    box(-.562,3.085,12.106,.562,3.133,12.323,'999894')
    box(-.467,3.078,12.208,.467,3.141,12.75,'bbb9b1')
    box(-1.514,3.302,8.424,1.514,3.475,12.244,'e3dece')
    for z in (8.96,9.91,10.989,11.775):
        box(-.086,3.294,z-.086,.086,3.304,z+.086,'e6e2d7','down',(406,84,98,94))
    box(-.62,1.109,8.476,.68,1.118,10.407,'545452')
    box(-1.517,1.108,10.396,1.517,1.117,12.15,'555453')
    box(-.464,1.113,12.133,.464,1.121,12.75,'a9aba5','up',(320,405,186,82))
    # A few flush joins on the floor, not exposed bellows inside the car.
    for z in (12.13,12.419,12.723):
        box(-.468,1.115,z,.468,1.122,z+.023,'6c706f')
    # Main compartment. Per-window warm inner reveals cover the structural
    # exterior window strip without reducing the glazing at seated eye height.
    for kind,n in (('coach',16),('head',9)):
        head=kind=='head'
        end=2.8 if head else 8.301
        pitch=(2.8+8.45)/n if head else 16.90/n
        for side in (-1,1):
            facing='west' if side>0 else 'east'
            def wall(a,y,z,b,Y,Z,c,uv=None):
                x,X=sorted([side*a,side*b])
                box(x,y,z,X,Y,Z,c,*((facing,uv) if uv else ()))
            # Inner lining hides the exterior stripe under the sill.
            wall(1.502,1.119,-8.302,1.545,1.871,end,'d0d0c8')
            wall(1.496,1.682,-8.3,1.505,1.708,end-.002,'bbbcb7')
            wall(1.482,1.87,-8.302,1.545,1.976,end,'deddd4')
            wall(1.477,1.971,-8.302,1.546,1.997,end,'f2efe6')
            wall(1.48,2.767,-8.302,1.545,2.856,end,'e3e0d4')
            wall(1.475,2.748,-8.302,1.538,2.772,end,'c0bbb0')
            wall(.877,2.874,-8.281,.942,2.912,end-.07,'e2e2d7')
            wall(.876,2.967,-8.281,.939,2.984,end-.07,'d6d5c9')
            wall(.847,3.327,-8.213,.981,3.398,end-.091,'efece3')
            wall(.626,3.399,-8.216,.838,3.42,end-.10,'fffbe8')
            for i in range(n):
                z=-8.45+i*pitch
                a=max(-8.293,z+.108)
                b=min(end-.007,z+pitch-.108)
                if i:
                    wall(1.477,1.996,z-.109,1.55,2.759,z+.109,'deddd4')
                    wall(1.468,2.552,z-.019,1.48,2.64,z+.019,'a7aba9')
                # Roller shade and bottom pull. Vary the shade height at just a few windows.
                low=2.716-(.148 if (i+side*3)%11==2 else .051 if i%6==2 else 0)
                wall(1.499,low,a,1.515,2.753,b,'ede8da')
                wall(1.487,low-.016,a,1.515,low,b,'aba99e')
                mid=(a+b)/2
                wall(1.466,2.773,mid-.192,1.482,2.847,mid+.192,'f3efe2',cards[n,i,side])
        # The video panel is mounted above the clear aisle. The LED at each end stays readable.
        for z in ((-4.436,) if head else (-5.281,5.281)):
            x=0 if head else -.196
            box(x-.054,3.305,z-.037,x+.054,3.47,z+.037,'a7aba8')
            box(x-.269,3.023,z-.034,x+.269,3.332,z+.034,'858b88')
            for sign,face in [(-1,'north'),(1,'south')]:
                a,b=sorted([z+sign*.033,z+sign*.038])
                box(x-.251,3.039,a,x+.251,3.316,b,'292e32',face,(512,319,304,167))
        lo,hi=(-.407,.407) if head else (-.559,.17)
        for j in range(n):
            a=-8.23+(end+8.225)*j/n;b=-8.23+(end+8.225)*(j+1)/n
            box(lo,1.116,a,hi,1.119,b,'777879','up',(822,317,198,172))
    return rows

def data(rows):
    return ''.join(' '.join(map(str,row))+'\n' for row in rows)

if __name__=='__main__':
    img,cards=make()
    rows=geometry(cards)
    img.save(ASSETS/'textures/cabin.png',optimize=True)
    (ASSETS/'textures/cabin.png.mcmeta').write_text('{"texture":{"blur":true,"clamp":true}}\n')
    (ASSETS/'cabin.txt').write_text(data(rows))
    print(Counter(row[0] for row in rows))
