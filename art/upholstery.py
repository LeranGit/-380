"""Shared car textiles and seat-shell UV layout. Coordinates are in pixels at 1024 x 1024."""
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/harmony380'
# Each series gets its own four seat material tags. The RGB doubles as its distant colour.
SWATCH=[
 ['263668','313f73','374882','43558e'],
 ['2b304e','373d5e','3b4364','474e71'],
 ['334854','435766','4c6372','536d79'],
 ['204575','2b5086','315b94','3c68a2'],
 ['782f40','89394b','984559','a35465'],
 ['722f42','873c53','93465f','995571'],
 ['693444','834351','91505e','9d5d69'],
 ['762c38','853444','913f51','a04b5e']]
INDEX={rgb:(n,k) for n,row in enumerate(SWATCH) for k,rgb in enumerate(row)}
def seat_colors(kind,head):
    return SWATCH['ABCD'.index(kind)+4*int(head)]

def fabric_uv(box):
    if box[-1] not in INDEX:return {}
    n,k=INDEX[box[-1]]
    x,y=n%4*256,n//4*512
    if k==0:
        top=(x+3,y+270,122,141)
        side=(x+132,y+270,119,32)
        tip=(x+132,y+310,119,34)
        return {'up':top,'east':side,'west':side,'north':tip,'south':tip,'down':side}
    start,end=((73,221),(12,73),(3,12))[k-1]
    front=(x+3,y+start,122,end-start)
    back=(x+131,y+start,122,end-start)
    side=(x+3,y+422+int(start*.36),122,int((end-start)*.36))
    crown=(x+3,y+228,122,34)
    return {'north':front,'south':back,'up':crown,'down':crown,'east':side,'west':side}

def make():
    import numpy as np
    from PIL import Image,ImageDraw
    atlas=Image.new('RGB',(1024,1024))
    for n,tags in enumerate(SWATCH):
        x,y=n%4*256,n//4*512
        first=n>=4
        style=n%4
        def cloth(w,h,shape,top=0):
            v,u=np.mgrid[:h,:w]
            a=(u+.5)/w
            b=(v+.5)/h
            # Folded piping, shoulder bolsters and a centre pad with soft seam shadows.
            edge=np.minimum(a,1-a)
            base=np.array(list(bytes.fromhex(tags[1])),float)
            if not first and style==0:base=np.array([33,47,85])
            # Diffuse sky light and occlusion under the bolsters. Stitch lines
            # curve to follow the raised pad even on the simpler mobile mesh.
            def bump(q,t):return np.exp(-(q/t)**2)
            shine=.99+.12*np.cos(b*2.88)+.075*(1-a)
            shine+=.18*bump(edge-.073,.065)-.43*bump(edge-.018,.036)
            if shape=='front':
                line=.119+.02*bump(b-.17,.2)-.036*bump(b-.72,.18)
                head=.254+.026*np.cos(5.4*(a-.5))
                hem=.069+.14*bump(edge,.088)
                inner=np.clip((edge-line)*88+.4,0,1)
                shine+=inner*(.24*bump(b-.113,.089)-.20*bump(b-head,.05)-.14*bump(b-.49,.18)+.17*bump(b-.72,.105))
                shine+=.17*bump(edge-line+.033,.039)-.25*bump(edge-line,.010)-.08*bump(edge-line-.025,.032)
                shine+=inner*(-.10*bump(b-head,.011)+.072*bump(b-head+.024,.022))
                shine+=.147*bump(b-hem,.047)-.345*bump(b-.97,.071)
                shine-=.14*bump(edge-line-.023,.005)*((v%4)<3)
                shine+=.15*bump(edge-.044,.006)-.24*bump(edge-.053,.007)
                shine*=1-.09*bump(b-.81,.1)*np.cos(24*a)
            elif shape=='back':
                shine*=.91
                shine+=.095*bump(b-.08,.14)-.13*bump(b-.27,.016)
                shine-=.13*bump(b-.68,.12)
            elif shape=='pad':
                shine*=.96
                shine+=.20*bump(b-.84,.14)-.39*bump(b-.085,.153)
                shine-=.13*bump(edge-.133-.019*b,.012)+.17*bump(b-.986,.044)
                shine-=.08*bump(edge-.145,.019)*bump(b-.52,.26)
                shine+=.086*bump(edge-.075,.042)
            elif shape=='side':
                shine*=.86
                shine+=.12*bump(a-.78,.13)-.165*bump(edge-.11,.012)
            elif shape=='top':
                shine+=.08
            elif shape=='tip':
                shine+=.11*np.cos(4.5*b)-.15*bump(b-.85,.04)+.15*bump(b-.18,.072)
            # Subtle warp, weft and mottling at three textile scales.
            grain=(np.cos((u+v)*2.02)+np.sin((v-u)*1.35))*1.6+np.sin(.27*v+.8*np.sin(.25*u))*1.4
            grain+=np.random.default_rng(4901+n+w+h).normal(0,2.55,(h,w))
            col=base[None,None,:]+grain[:,:,None]
            if not first and style==0:
                # As woven on the 380A: small square mustard and pale-blue
                # accents in paired rows. The grid follows the seat contour.
                yy=v+top+.65*np.cos(a*5)*np.sin(b*5)
                row=np.floor((yy+4)/10)
                xx=u+.65*np.sin(6*b)+.18*np.sin(14*a)
                dx,dy=(xx+.8)%10-5,(yy+4)%10-5
                dot=np.clip(1.87-np.maximum(np.abs(dx),np.abs(dy)*1.1),0,1)
                accent=np.where((row%4<2)[:,:,None],np.array([135,166,203]),np.array([208,177,99]))
                col+=((accent-col)*((dot*.83)[:,:,None]))
            elif not first and style==1:
                col+=(2.6*np.cos((u+v*.75)*.85))[:,:,None]
            elif not first and style==2:
                col+=np.where(((u+(v//10%2)*5)%10<2)&(v%10<3),17,0)[:,:,None]
            else:
                # A low contrast woven diamond or floral jacquard, depending on the car.
                if first:
                    motif=(np.abs(((u+v)%26)-13)<1)|(np.abs(((u-v)%26)-13)<1)
                else:
                    xx=u%85-42;yy=(v+(u//85%2)*40)%85-42
                    d=np.hypot(xx,yy)
                    motif=(np.abs(d-12-4*np.cos(6*np.arctan2(yy,xx)))<.72)|(np.abs(d-6)<.7)
                col+=(motif*10)[:,:,None]
            return Image.fromarray(np.uint8(np.clip(col*shine[:,:,None],0,255)))
        tile=Image.new('RGB',(256,512),'#'+tags[1])
        tile.paste(cloth(128,224,'front'),(0,0))
        tile.paste(cloth(128,224,'back'),(128,0))
        tile.paste(cloth(128,40,'top'),(0,225))
        tile.paste(cloth(128,148,'pad'),(0,267))
        tile.paste(cloth(128,81,'side'),(0,421))
        tile.paste(cloth(128,38,'side'),(128,267))
        tile.paste(cloth(128,40,'tip'),(128,307))
        d=ImageDraw.Draw(tile)
        # The moulded tray, latch and hinge are separate moving geometry.
        # Only the elastic literature net sits flush against the upholstery.
        d.rounded_rectangle((146,158,237,211),5,fill='#171f2b')
        for p in range(147,228,6):
            d.line((p,162,p+9,207),fill='#4b505b',width=1)
            d.line((p+9,162,p,207),fill='#363d4a',width=1)
        for q in range(165,208,7):d.line((149,q,235,q),fill='#414652')
        d.rounded_rectangle((146,157,237,163),2,fill='#343c49',outline='#757a80')
        if style==3 or first:
            for off in [0,128]:
                h=46 if off==0 else 22
                d.rectangle((off+34,0,off+93,h),fill='#e8e2d7')
                d.line((off+35,h-3,off+92,h-3),fill='#b2ada3',width=1)
                if off==0:
                    d.rounded_rectangle((57,19,70,22),1,fill='#af5556')
            d.rectangle((34,225,93,264),fill='#e8e2d7')
        atlas.paste(tile,(x,y))
    atlas.save(ASSETS/'textures/seats.png',optimize=True)
    (ASSETS/'textures/seats.png.mcmeta').write_text('{"texture":{"blur":true,"clamp":true}}\n')
    with (ASSETS/'seats.txt').open('w') as out:
        for color,(n,k) in INDEX.items():
            uv=fabric_uv([color])
            print(color,k,*[x for face in ('north','south','east','up') for x in uv[face]],file=out)

if __name__=='__main__':make()
