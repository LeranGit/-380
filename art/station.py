"""Shared platform kit. One bay always matches one 25.5 m car, in increasing chainage."""
from pathlib import Path
from build import Mesh
import json, os
from PIL import Image, ImageFont, ImageDraw

OUT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380'
NIGHT='102f4c'
BLUE='125084'
SEA='177a89'
SNOW='f4faf9'
STEEL='637c8d'
AL='a8bdc7'
GLASS='99cad0'
YELLOW='f5bb38'
BLACK='172736'
LED='19f0a0'

def span(m,x,y,X,Y,c):
    m.box(x,y,-12.75,X,Y,12.75,c)

def fence(m,z,Z,n):
    b=m.box
    for y,Y,c in [(1.11,1.29,STEEL),(1.29,1.65,'b4d1d8'),(1.65,1.73,BLUE),(2.15,2.215,'c1d6d9'),
                  (3.16,3.24,AL),(3.24,3.32,NIGHT)]:
        b(1.934,y,z,2.008,Y,Z,c)
    for i in range(n+1):
        u=z+(Z-z)*i/n
        b(1.93,1.11,u-.036,2.035,3.31,u+.036,STEEL)
        if i<n:
            b(1.953,2.219,u+.085,1.989,3.14,u+.108,GLASS)
            b(1.953,2.22,u+.127,1.989,3.14,u+.139,GLASS)

def bay(low,high):
    m=Mesh()
    b=m.box
    # Cantilevered slab, jointed stone paving, yellow stand-back line and tactile route.
    for x,y,X,Y,c in [(1.82,-.84,7.95,.92,'9cabb4'),(1.82,.92,7.95,1.11,'ced9dc'),
        (1.82,.832,1.85,1.06,BLUE),(2.04,1.11,2.435,1.117,'a59180'),(2.435,1.11,2.497,1.118,SNOW),
        (2.497,1.11,2.924,1.124,'e7a331'),(2.924,1.11,2.97,1.118,'ffd65a'),
        (7.79,1.11,7.94,1.31,STEEL),(7.81,1.58,7.90,1.64,AL),(7.79,2.20,7.94,2.28,STEEL)]:
        span(m,x,y,X,Y,c)
    for x in [2.536,2.62,2.704,2.788,2.872]:span(m,x,1.124,x+.025,1.127,'f9be4d')
    for j in range(51):
        z=-12.75+.5*j
        b(2.498,1.126,z,2.922,1.128,z+.012,'cc9035')
    for x in [3.21,5.07,6.63]:span(m,x,1.11,x+.012,1.114,'9babb4')
    for i in range(11):
        z=-12.75+2.55*i
        b(7.80,1.29,z-.04,7.93,2.22,z+.04,STEEL)
        if i<10:b(2.06,1.11,z,7.78,1.113,z+.018,'99abb1')
    # Recessed long canopy with edge fascia, continuous soffit lights, beams, stepped corbels.
    for x,y,X,Y,c in [(1.81,5.36,8.24,5.61,'ecf1f0'),(1.78,5.28,1.94,5.55,BLUE),
        (7.99,5.26,8.27,5.56,BLUE),(2.39,5.30,2.59,5.36,'fff9df'),(4.90,5.30,5.10,5.36,'fff9df'),
        (7.48,5.30,7.65,5.36,'fff9df'),(5.76,5.18,6.38,5.35,'90a6b0')]:
        span(m,x,y,X,Y,c)
    for z in [-6.375,6.375]:
        b(5.83,-8.6,z-.45,6.34,-.84,z+.45,'8d9da6')
        b(5.78,1.11,z-.33,6.39,1.46,z+.33,STEEL)
        b(5.88,1.46,z-.225,6.30,5.19,z+.225,'e3edef')
        b(5.862,2.397,z-.235,6.321,2.557,z+.235,BLUE)
        b(1.96,5.05,z-.124,7.97,5.28,z+.124,'91aab8')
        for i in range(4):
            b(5.64-i*.335,4.43+.155*i,z-.10,6.53+i*.187,4.595+.155*i,z+.10,AL)
    # Roof-mounted bilingual wayfinding, double faced. Keep the walking path clear.
    for x in (2.98,5.82):b(x,4.343,-.046,x+.056,5.36,.046,STEEL)
    b(2.49,3.402,-.114,6.43,4.571,.114,'101a26')
    b(2.49,3.402,-.118,6.43,3.46,.118,'303746')

    for x in (3.29,5.19):b(x,4.11,8.59,x+.045,5.36,8.65,STEEL)
    b(2.91,3.52,8.55,5.65,4.12,8.69,'114443')
    # Station name on the outside railing, readable from a window.
    for z in (-1.27,1.27):b(7.56,1.11,z-.033,7.645,2.42,z+.033,STEEL)
    b(7.50,2.34,-1.82,7.65,3.305,1.82,BLUE)
    b(7.48,2.34,-1.82,7.657,2.40,1.82,SEA)
    # Three linked seats and their individual backs; dual waste bin.
    for side in (-1,1):
        for j in range(3):
            z=side*(2.82+j*.692)
            b(6.29,1.545,z-.309,6.828,1.625,z+.309,'326589')
            b(6.812,1.57,z-.317,6.914,2.157,z+.317,'2a597a')
            b(6.799,1.934,z-.235,6.811,1.978,z+.235,'689eb7')
            b(6.50,1.11,z-.065,6.61,1.552,z+.065,STEEL)
            b(6.36,1.587,z+.292,6.823,1.805,z+.327,AL)
        z=side*8.41
        b(6.29,1.11,z-.426,6.89,2.04,z+.426,STEEL)
        for j,col in [(-.21,SEA),(.21,BLUE)]:
            b(6.275,1.46,z+j-.18,6.291,1.561,z+j+.18,col)
            b(6.276,1.79,z+j-.145,6.291,1.945,z+j+.145,BLACK)
    fence(m,-10.42,10.42,10)
    for d in [-1,1]:
        if (low and d<0) or (high and d>0):
            fence(m,*(sorted((d*10.42,d*12.75))),1)
            for y,Y in [(1.11,1.36),(1.78,1.86),(2.21,2.30)]:
                b(2.02,y,d*12.69-.047,7.83,Y,d*12.69+.047,STEEL)
            for x in [2.04,3.93,5.82,7.71]:b(x,1.11,d*12.69-.05,x+.083,2.24,d*12.69+.05,STEEL)
            continue
        u=d*11.18
        fence(m,*(sorted((d*11.94,d*12.75))),1)
        for e in [-1,1]:
            z=u+e*.777
            b(1.91,1.11,z-.057,2.067,3.59,z+.057,NIGHT)
            b(2.98,1.119,z-.051,4.24,1.13,z+.051,BLUE)
            for j in range(3):
                x=3.85+.11*j
                b(x,1.13,z-.042, x+.09,1.135,z+.042,SNOW)
        b(1.91,3.32,u-.86,2.065,3.682,u+.86,NIGHT)
        b(2.065,3.32,u-.82,2.072,3.39,u+.82,BLUE)
        # Threshold and area of raised dots at each boarding point.
        b(1.706,1.012,u-.696,1.905,1.11,u+.696,AL)
        b(3.148,1.115,u-.651,3.80,1.129,u+.651,'f4faf9')
        b(3.17,1.129,u-.627,3.778,1.134,u+.627,'1662ad')
        b(3.807,1.115,u-.59,3.857,1.128,u+.59,SNOW)
        for i in range(5):
            for j in range(4):
                x=2.544+j*.096
                z=u-.32+i*.16
                b(x,1.128,z-.032,x+.063,1.137,z+.032,'ffd365')
    return m

def leaf(gate,sign):
    m=Mesh()
    def strip(x,y,z,X,Y,Z,c):
        m.box(x,y,*[min(sign*z,sign*Z)],X,Y,max(sign*z,sign*Z),c)
    if gate:
        for y,Y,c in [(1.127,1.26,AL),(1.26,1.625,'8ab8c3'),(1.625,1.704,BLUE),
                      (2.118,2.215,'b7cccf'),(3.12,3.272,AL)]:
            strip(1.843,y,0,1.903,Y,.743,c)
        for z in [0,.688]:strip(1.842,1.12,z,1.906,3.285,z+.053,NIGHT)
        strip(1.847,1.69,.055,1.907,2.59,.091,YELLOW)
        strip(1.903,2.149,.127,1.909,2.188,.359,SNOW)
        for j,l in enumerate([.025,.058,.091,.124]):
            strip(1.907,2.166-l,.055+j*.034,1.917,2.166+l,.089+j*.034,SNOW)
        strip(1.855,2.217,.473,1.894,3.116,.49,GLASS)
    else:
        # Single plug door. The two halves share one displacement and form one oval window.
        for y,Y,c in [(1.117,1.54,'d5e1e8'),(1.54,1.664,'20569b'),(1.664,1.85,SNOW),
                      (1.85,1.911,NIGHT),(2.85,2.91,NIGHT),(2.91,3.254,'e4edf0')]:
            # End the dark lintel/sill at the window cutout. Extending under
            # the white cheek left coincident inner faces, shimmering at speed.
            extent=.338 if c==NIGHT else .628
            strip(1.615,y,0,1.692,Y,extent,c)
        strip(1.615,1.85,.338,1.693,2.91,.628,SNOW)
        strip(1.614,1.912,.271,1.694,2.85,.338,NIGHT)
        for i,w in enumerate([.165,.098,.058,.021]):
            strip(1.614,1.909+i*.052,.27-w,1.694,1.962+i*.052,.272,NIGHT)
            strip(1.614,2.799-i*.052,.27-w,1.694,2.851-i*.052,.272,NIGHT)
        strip(1.604,1.119,.605,1.699,3.254,.629,BLACK)
        if sign==1:
            strip(1.692,1.817,.411,1.704,1.913,.507,SEA)
            strip(1.581,1.725,.397,1.615,2.011,.433,STEEL)
    return m

def panels(terminal=False):
    path=os.environ.get('H380_FONT','/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc')
    font=lambda size:ImageFont.truetype(path,size,index=2)
    images={}
    def label(key,lines,w,h):
        im=Image.new('L',(w,h))
        for text,y,size in lines:
            face=font(size)
            g=ImageDraw.Draw(im)
            x0,y0,x1,y1=g.textbbox((0,0),text,font=face)
            assert x1-x0<=w and y1-y0+2*abs(y-h/2)<=h+2, (text,x1-x0,y1-y0)
            g.text(((w-x0-x1)//2,int(y-(y0+y1)/2)),text,font=face,fill=255)
        images[key]=im.point(lambda v:255 if v>=104 else 0)
    for k,a,b in [('A','桐 城 东','Tongchengdong'),('B','安 庆 西','Anqingxi')]:
        label(k,[(a+' 站',12,22),(b+' Railway Station',31,10)],163,40)
    label('exit',[('↓ 出站  1F   Exit',11,16)],130,22)
    label('brand',[('和 谐 号',11,20)],99,23)
    for series in 'ABCD':label('type'+series,[('CRH380'+series,8,14)],82,17)
    label('nextA',[('终到  桐城东',9,15)],100,19)
    label('nextB',[('终到  安庆西',9,15)],100,19)
    label('route',[('桐城东   ↔   安庆西',9,14)],136,19)
    for i in range(1,9):
        label('car'+str(i),[('%02d  车厢'%i,8,13)],64,17)
    label('one',[('1',13,25)],20,27)
    for j in range(10):label('n'+str(j),[(str(j),8,15)],12,17)
    if terminal:
        from terminal import art_labels
        art_labels(label)
    return images

def line_panels():
    images=panels(True)
    path=os.environ.get('H380_FONT','/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc')
    def stamp(key,txt,w=160,h=36,size=19,sub=None):
        im=Image.new("L",(w,h));g=ImageDraw.Draw(im)
        for word,y,s in [(txt, h/2 if not sub else h*.32,size)]+([(sub,h*.8,10)] if sub else []):
            while True:
                f=ImageFont.truetype(path,s,index=2)
                l,t,r,b=g.textbbox((0,0),word,font=f)
                if r-l<w-2:break
                s-=1
            g.text(((w-l-r)//2,round(y-(t+b)/2)),word,font=f,fill=255)
        images[key]=im.point(lambda v:255 if v>=104 else 0)
    for i,(name,roman) in enumerate([('舒城东','Shuchengdong'),('桐城东','Tongchengdong'),('安庆西','Anqingxi')]):
        spaced=' '.join(name)+' 站'
        stamp('station'+str(i),spaced,163,40,22,roman+' Railway Station')
        stamp('next'+str(i),'下一站  '+name,106,19,15)
        stamp('here'+str(i),'本站  '+name,100,19,15)
        stamp('toward'+str(i),'开往  '+name,148,23,18)
        if i==1:continue
        root='line'+str(i)+'tc'
        stamp(root+'Name',spaced,164,46,27,roman+' Railway Station')
        stamp(root+'roof',spaced,163,36,29)
        for k in ['back','HallAqua','HallBlue']:stamp(root+k,name+'站欢迎您',162,36,20)
        stamp(root+'help','旅客服务中心',142,36,16)
        for k in ['wall','ins']:stamp(root+k,('舒 城 东 站' if i==0 else '安 庆 西 站'),150,36,26)
        for k,word in [('verseL','一路平安行'),('verseR','旅途常顺意')]:
            im=Image.new('L',(22,110));g=ImageDraw.Draw(im)
            for j,han in enumerate(word):g.text((11,11+j*22),han,font=ImageFont.truetype(path,18,index=2),fill=255,anchor='mm')
            images[root+k]=im.point(lambda v:255 if v>=104 else 0)
    stamp('autoDoor','自动门',52,17,15)
    for i in ['C3801','C3802']:stamp(i,i,60,20,16)
    for a,b in [(0,0),(0,2),(2,0),(2,2)]:
        n=['舒城东','桐城东','安庆西']
        stamp('hall'+str(a)+str(b),'1 '+n[a]+'   2 '+n[b] if a!=b else '经桐城东 → '+n[a],184,36,18)
    stamp('both','双线往返',86,36,19)
    for lane in range(2):stamp('check'+str(lane),str(lane+1)+' 站台',86,36,19)
    return images

def main():
    OUT.mkdir(parents=True,exist_ok=True)
    kit={'bay':bay(False,False),'low':bay(True,False),'high':bay(False,True)}
    for s,name in [(-1,'L'),(1,'R')]:
        kit['gate'+name]=leaf(True,s)
        kit['door'+name]=leaf(False,s)
    (OUT/'fittings.json').write_text(json.dumps({'kit':kit},separators=(',',':'))+'\n')
    with (OUT/'letters.txt').open('w') as out:
        for key,im in line_panels().items():
            runs=[]
            for y in range(im.height):
                start=-1
                for x in range(im.width+1):
                    hit=x<im.width and im.getpixel((x,y))>0
                    if hit and start<0:start=x
                    if not hit and start>=0:
                        runs.extend([start,y,x])
                        start=-1
            print(key,*im.size,*runs,file=out)
    print({k:len(v) for k,v in kit.items()})
if __name__=='__main__':main()
