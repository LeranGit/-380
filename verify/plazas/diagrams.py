"""Orthographic physical layout diagram read from the shipping terminal BINs.
Not a Minecraft screenshot; the plan overlays the tested pedestrian routes."""
from pathlib import Path
import struct,sys
from zlib import decompress
from PIL import Image,ImageDraw,ImageFont
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'art'))
from squares import ROUTES
from terminal import OUT
BASE=Path(sys.argv[1]); BASE.mkdir(parents=True,exist_ok=True)
names={
 'shucheng':('shucheng','01  舒城东','折桥水庭  ·  两道横桥把进站和南侧出站分开'),
 'tongcheng':('terminal','12  桐城东','文都街场  ·  北公交脊、中轴步行与南候车庭'),
 'anqing':('anqing','23  安庆西','台地接驳  ·  北折阶台地、低位直达和南长廊换乘'),
}
font='/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc'
def ft(n):return ImageFont.truetype(font,n,index=2)
def basic(n,w=1152,h=551):
    img=Image.new('RGB',(w,h),'#f8f4ea');d=ImageDraw.Draw(img)
    d.rounded_rectangle((14,14,w-14,h-14),radius=15,fill='#e8e8de')
    f,note=names[n][1:]
    d.text((48,27),f,font=ft(35),fill='#27333a')
    d.text((49,87),note,font=ft(22),fill='#475b59')
    return img,d
def parts(id):
    b=decompress((OUT/f'{id}.bin').read_bytes())
    n,_=struct.unpack_from('>II',b)
    return list(struct.iter_unpack('>6fiBB',b[8:8+30*n]))
def point(x,z):
    return 53+(z+112)*4.60,143+(x-99)*3.45
def arrow(d,pts,col,width=6):
    d.line(pts,fill='#f7f4e7',width=width+3,joint='curve')
    d.line(pts,fill=col,width=width,joint='curve')
    for a,b in zip(pts,pts[1:]):
        dx=b[0]-a[0];dy=b[1]-a[1];l=max(1,(dx**2+dy**2)**.5)
        if l<24:continue
        cx=a[0]+dx*.61;cy=a[1]+dy*.61;u=dx/l;v=dy/l
        d.polygon([(cx+u*9,cy+v*9),(cx-u*6-v*5,cy-v*6+u*5),(cx-u*6+v*5,cy-v*6-u*5)],fill=col)
for site,(id,_,_) in names.items():
    im,d=basic(site)
    d.rectangle((*point(99,-112),*point(177,112)),fill='#8e9992')
    boxes=parts(id)
    for x,y,z,X,Y,Z,c,s,_ in sorted(boxes,key=lambda v:v[4]):
        if X<=99 or x>=177 or Z<=-112 or z>=112 or Y<=-4.87:continue
        d.rectangle((*point(max(99,x),max(-112,z)),*point(min(177,X),min(112,Z))),fill=((c>>16)&255,(c>>8)&255,c&255))
    for i,(path,ps) in enumerate(ROUTES.get(site,{}).items()):
        arrow(d,[point(x,z) for x,y,z in ps],('#1f625e','#375c8f','#a26036')[i])
        d.line((55+350*i,448,86+350*i,448),fill=('#1f625e','#375c8f','#a26036')[i],width=5)
        d.text((97+350*i,431),path,font=ft(19),fill='#344448')
    px,py=point(167,6)
    d.ellipse((px-6,py-6,px+6,py+6),fill='#fff4cb',outline='#4f4635',width=2)
    d.text((54,502),'按成品几何绘制，非游戏帧。小圆点为 /h380 plaza，图顶边邻站房；路线越过屋顶处表示从雨棚下走。',font=ft(17),fill='#4b5553')
    im.save(BASE/(f'{site}-plan.png'))
