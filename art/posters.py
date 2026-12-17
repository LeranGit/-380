"""Recessed, consecutive light boxes for the underground exit passage.

The two stair openings, turn corners, gate bank and final doorway are left
free. Shared coordinates are in metres. dx,dz point to the reader's right.
"""
from pathlib import Path
from math import sin
import os

# (axis normal, wall, useful interval, campaign offset). The extra depth on
# the first outer wall bridges the actual support columns below the platforms.
RUNS=(
    (0,1,-24,-25.42,53.53,0), (0,-1,-16,-18.17,9.7,3), (0,-1,-16,15.30,45.58,6),
    (-1,0,54,-23.10,15.57,2), (1,0,46,-15.58,23.57,7),
    (0,1,16,54.43,74.65,1), (0,1,16,77.35,100.72,5),
    (0,-1,24,46.45,74.65,4), (0,-1,24,77.35,100.72,2))
W,H=496,240
def rect(i):
    return 8+512*(i%2),8+256*(i//2),W,H

def mount(t,level):
    for nx,nz,wall,start,stop,offset in RUNS:
        depth=.768 if wall==-24 else .318
        centre=level+1.68
        count=round((stop-start)/4.48)
        pitch=(stop-start)/count
        def strip(a,b,y,Y,z,Z,col,hit=False):
            c=wall+(nx+nz)*z
            C=wall+(nx+nz)*Z
            if nx:t.b(c,y,a,C,Y,b,col,hit,96)
            else:t.b(a,y,c,b,Y,C,col,hit,96)
        # The housing is solid. The thin screen, mullions and lit reveals
        # do not introduce multiple overlapping colliders at each seam.
        low,high=centre-1.08,centre+1.08
        keep=list(range(count))
        if wall==-24:
            from platform_lifts import X0
            # Suppress full screens across the two egress lift portals, not
            # just their paint. Preserve the pitch, image order and neighbors.
            keep=[j for j in keep if all(start+(j+1)*pitch<=x-1.90
                                      or start+j*pitch>=x+1.90 for x in X0)]
        runs=[]
        for j in keep:
            if runs and runs[-1][1]==j:runs[-1][1]+=1
            else:runs.append([j,j+1])
        for j,k in runs:
            a,b=start+j*pitch,start+k*pitch
            strip(a,b,low-.078,high+.078,.17,depth-.049,'64747b',True)
            strip(a,b,low-.039,high+.039,depth-.049,depth-.012,'172736')
            for y in (low-.061,high+.043):
                strip(a+.01,b-.01,y,y+.016,depth-.050,depth-.022,'fff9dd')
        for j in keep:
            p=start+(j+.5)*pitch
            x,z=(wall+nx*depth,p) if nx else (p,wall+nz*depth)
            hw=(pitch-.084)*.5
            # Quads meet across a thin charcoal mullion. Reverse only the
            # reading axis on the opposite wall, never the poster lettering.
            t.posters.append((x,centre,z,nz*hw,-nx*hw,1.08,*rect((offset+j)%8)))

def encode(t):
    return ''.join(' '.join(f'{v:.6f}' for v in row)+'\n' for row in t.posters)

def mobile_atlas(full,assets):
    """The upper half holds station signage. Track UVs end by x=444 below."""
    from PIL import Image
    atlas=Image.open(assets/'textures/posters.png').convert('RGB')
    assert full.size==atlas.size==(1024,1024)
    full.paste(atlas.resize((512,512),Image.Resampling.LANCZOS),(512,512))

def mobile_faces(t,cube,section,j,origin):
    # Bedrock's local +Z is negated and east is at min mesh X. As for
    # cabin_parts, choose only the visible wall-facing side of each screen.
    for x,y,z,dx,dz,hh,u,v,w,h in t.posters:
        if section(x)!=j:continue
        x-=origin
        if dx:
            a,b,c,e=abs(dx),.003,0,(-.003 if dx>0 else .003)
            face='north' if dx>0 else 'south'
        else:
            a,b,c,e=.003,abs(dz),(.003 if dz>0 else -.003),0
            face='east' if dz>0 else 'west'
        element=cube([x+c-a,y-hh,z+e-b,x+c+a,y+hh,z+e+b,'172736'])
        element['uv'][face]={'uv':[512+u//2,512+v//2],'uv_size':[w//2,h//2]}
        yield element

def save(t,out):
    atlas=illustrate()
    (out/'textures').mkdir(parents=True,exist_ok=True)
    atlas.save(out/'textures/posters.png',optimize=True)
    (out/'posters.txt').write_text(encode(t),encoding='ascii')


def illustrate():
    """Eight original campaigns for the route. All art is baked offline."""
    from PIL import Image, ImageDraw, ImageFont
    from functools import lru_cache
    S=3
    out=Image.new('RGB',(1024,1024),'#182632')
    ink='#183238'; cream='#fff4d9'
    font=os.environ.get('H380_FONT','/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc')
    serif=Path('/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc')
    @lru_cache(maxsize=18)
    def face(size,book):
        return ImageFont.truetype(str(serif) if book and serif.is_file() else font,size*S,index=2)
    def text(x,y,s,size,c,book=False,anchor='lm'):
        g.text((x*S,y*S),s,fill=c,font=face(size,book),anchor=anchor)
    def poly(c,*xy):
        g.polygon([round(i*S) for i in xy],fill=c)
    def line(c,w,*xy):
        g.line([round(i*S) for i in xy],fill=c,width=max(1,round(w*S)),joint='curve')
    def box(c,x,y,X,Y,r=0):
        g.rounded_rectangle(tuple(round(i*S) for i in (x,y,X,Y)),radius=r*S,fill=c)
    def oval(c,x,y,rx,ry):
        g.ellipse(tuple(round(i*S) for i in (x-rx,y-ry,x+rx,y+ry)),fill=c)
    def birds(c,x,y):
        for i,j,k in [(0,0,1),(15,-14,.75),(27,4,.6)]:
            line(c,1.45,x+i-8*k,y+j-4*k,x+i-3*k,y+j-3*k,x+i,y+j,x+i+4*k,y+j-4*k,x+i+8*k,y+j-5*k)
    def ridge(c,y,amp,phase):
        path=[0,H]
        for x in range(0,W+2,2):
            wave=sin(x*.042+phase)+.43*sin(x*.103-phase)+.12*sin(x*.39+phase*2)
            path.extend([x,y+wave*amp])
        poly(c,*path,W,H)
    def begin(col):
        nonlocal im,g
        im=Image.new('RGB',(W*S,H*S),col)
        g=ImageDraw.Draw(im)
    def end(i):
        x,y,w,h=rect(i)
        panel=im.resize((w,h),Image.Resampling.LANCZOS)
        # Extend edge pixels into the padding, including at lower mip levels.
        out.paste(panel,(x,y))
        for sy,dy in [(0,y-8),(h-1,y+h)]:
            out.paste(panel.crop((0,sy,w,sy+1)).resize((w,8)),(x,dy))
        for sx,dx in [(0,x-8),(w-1,x+w)]:
            out.paste(panel.crop((sx,0,sx+1,h)).resize((8,h)),(dx,y))
    im=g=None
    # A street perspective based on the white courtyard walls of Six Feet Alley.
    begin('#ffedc8')
    oval('#ef7642',340,84,56,56)
    birds(ink,266,47)
    for x,y,c in [(394,77,'#ad6043'),(318,106,'#c69263'),(285,120,'#7d5641')]:
        box(c,x-49,y,x+41,166)
        poly(ink,x-56,y+4,x-38,y-4,x-28,y-15,x+23,y-15,x+37,y-5,x+52,y+4)
    poly('#a96a4f',223,240,316,150,348,150,482,240)
    for y in (163,171,183,201,226):
        line('#dfad7b',1,220,y,490,y)
    for s,c in [(-1,'#fff8e4'),(1,'#cb7457')]:
        X=lambda d:330+s*d
        poly(c,X(11),132,X(60),78,X(60),54,X(98),32,X(98),15,X(176),-10,
             X(176),240,X(117),240,X(11),164)
        poly('#593735',X(11),160,X(150),220,X(150),240,X(113),240,X(11),165)
        line(ink,6,X(9),133,X(63),79,X(63),53,X(101),33,X(101),13,X(176),-12)
        for x,z in [(89,92),(49,120),(27,137)]:
            poly(ink,X(x),z,X(x+14),z-9,X(x+14),151,X(x),151)
    line('#c24c31',2,28,40,79,40)
    text(28,68,'安徽  /  桐城',15,'#a44027')
    text(24,123,'六尺巷',56,ink,True)
    text(28,179,'去老街，走一走',20,ink)
    end(0)
    # Tea tin, unfurled leaves and a cup.
    begin('#073d36')
    oval('#175944',399,124,153,153)
    oval('#092e2b',357,207,117,11)
    box('#dcbb77',306,48,412,201,7)
    box('#f5e2aa',311,50,394,199,5)
    for y in (57,69,183,191):line('#91703d',1.4,306,y,411,y)
    oval('#15624c',358,125,34,42)
    text(358,112,'小',21,cream,True,'mm')
    text(358,136,'花',21,cream,True,'mm')
    for x,y,d in [(231,125,-1),(239,146,1),(263,98,-1),(278,106,1),(428,164,1),(446,179,1)]:
        poly('#9bc563',x,y,x+21*d,y-10,x+38*d,y-43,x+12*d,y-34)
        line('#d9dc79',1,x,y,x+22*d,y-24)
    oval('#f4e6c1',280,163,58,13)
    poly('#e1dfbd',222,163,338,163,324,201,309,209,251,209,236,201)
    oval(cream,280,163,58,11)
    oval('#a3bf4d',280,165,50,7)
    line('#49783d',2,265,167,283,162,290,162)
    text(28,52,'一 盏 新 绿',18,'#e3bf71',True)
    text(25,112,'桐城小花',46,cream,True)
    text(29,164,'把春天带回家',21,cream)
    line('#e3bf71',2,30,196,143,196)
    end(1)
    # Zhenfeng pagoda by the river.
    begin('#ed734f')
    oval('#ffdb8f',354,109,94,94)
    birds('#783240',247,60)
    ridge('#be5042',170,5,1)
    box('#382e53',0,182,496,240)
    for i in range(22):
        x=248+(i*129)%160
        line('#ec845b',1.5,x,186+i*2.5,x+18+i%5*8,186+i*2.5)
    for i in range(7):
        y=184-i*19
        w=42-3.6*i
        box('#38263c',351-w*.7,y-16,351+w*.7,y)
        poly('#251f38',351-w-6,y-20,351-w*.7,y-18,351,y-32,351+w*.7,y-18,
             351+w+6,y-20,351+w-2,y-13,351-w+2,y-13)
        for a in (-.5,-.25,0,.25,.5):box('#ffbc62',350+w*a,y-10,352+w*a,y-4)
    line('#251f38',2.2,351,22,351,46)
    poly('#211830',382,174,423,165,449,128,460,125,475,96,496,87,496,225,427,207)
    text(27,45,'长江之畔',18,cream)
    text(23,114,'安 庆',67,cream,True)
    text(29,203,'在振风塔下，看一场日落',18,'#ffdeb3')
    end(2)
    # Luggage advertisement.
    begin('#ffe251')
    poly('#ffaf38',246,240,496,28,496,240)
    oval('#bd6b31',370,212,100,7)
    for x,y,k,c,hi,lo in [(365,73,.87,'#075877','#3c8fa3','#053658'),(279,103,.69,'#f05231','#ff875f','#ce3125')]:
        def shell(color,a,b,u,v,r=0):box(color,x+a*k,y+b*k,x+u*k,y+v*k,r*k)
        for i in (26,81):
            shell(ink,i,-54,i+6,4)
            shell('#193848',i-6,143,i+8,161,5)
        shell('#193848',23,-60,90,-48,5)
        shell(lo,0,0,115,150,15)
        shell(c,0,0,103,150,13)
        for i in range(15,102,16):
            shell(lo,i,15,i+7,135,3)
            shell(hi,i,15,i+2,135,1)
        shell(ink,33,28,69,42,2)
        shell(cream,40,34,62,36)
    text(28,39,'轻 行  /  TRAVEL',16,'#934326')
    text(23,96,'出发就好',54,'#13264a')
    text(28,160,'轻行旅行箱',22,'#13264a')
    line('#13264a',3,30,191,103,191,94,182)
    end(3)
    # Lake island silhouettes and lateen sails.
    begin('#b6f1ed')
    oval('#fff4c9',367,72,47,47)
    ridge('#61bfc2',133,15,1)
    ridge('#318a9a',154,12,0)
    box('#0893af',0,156,W,H)
    for i in range(15):
        x=196+(i*145)%255
        line('#79dcdd',1,x,158+i*6,x+49,158+i*6)
    for x,y,r in [(75,187,125),(429,174,109),(207,199,30),(472,222,130)]:
        oval('#22575a',x,y,r,r*.137)
        line('#c9dc9c',1.8,x-r,y,x+r,y)
    for x,y,k in [(291,202,1),(249,180,.46),(344,175,.26)]:
        poly('#fffce7',x,y,x,y-69*k,x-31*k,y)
        poly('#ff6947',x+4*k,y,x+4*k,y-56*k,x+22*k,y)
        poly(ink,x-32*k,y+2,x+23*k,y+2,x+15*k,y+8*k,x-25*k,y+8*k)
    birds('#257987',230,55)
    text(27,46,'舒城  /  SHUCHENG',15,'#1d5970')
    text(21,99,'万佛湖',55,'#073f52',True)
    text(26,208,'湖光山色，等你入画',17,cream)
    end(4)
    # Fountain pen and stationery.
    begin('#252541')
    poly('#34385f',318,0,496,0,496,240,150,240)
    poly('#fff0c4',291,153,374,172,444,117,496,147,496,240,171,240)
    poly('#d6b787',291,153,374,172,330,240,171,240)
    for i in range(7):
        line('#dda373',1,395-i*6,172+i*10,445-i*5,134+i*10)
    poly('#db9c60',338,121,387,154,303,192)
    poly('#ffe097',338,121,353,134,303,192)
    line(ink,1.6,303,192,348,156)
    oval(ink,348,156,4,4)
    poly('#080e20',327,110,400,154,496,26,496,0,431,0)
    for j in (0,7,34):line('#fbd388',4,331+j,106-j,400+j,148-j)
    line('#404977',9,394,78,466,0)
    text(29,47,'墨 川   /   书 写',16,'#fbd388')
    text(26,105,'落笔有声',53,'#fff4ce',True)
    text(29,163,'墨川铱金笔',18,'#fff4ce')
    end(5)
    # Granite peaks at sunrise.
    begin('#fcdca7')
    oval('#e45830',336,76,52,52)
    ridge('#edaf6a',159,13,3)
    for x,y,w,c in [(409,59,78,'#bd6548'),(298,112,70,'#88424d'),(454,31,65,'#592f49'),(235,126,110,'#60334b')]:
        poly(c,x-w,H,x-w*.56,y+74,x-w*.22,y+54,x-w*.15,y+14,x,y,x+w*.21,y+24,x+w*.24,y+42,x+w,H)
        for i in range(3):
            line('#f6b573',1.6,x-i*3,y+16+i*13,x-3-i*4,y+63+i*10)
    ridge('#f8e0cb',191,9,8)
    ridge('#fff2d7',214,8,4)
    for x,y in [(444,214),(466,198),(487,224)]:
        line('#202d40',4,x,y+36,x,y-54,x-14,y-67)
        for i in range(3):
            a=x+12*(-1)**i
            oval('#202d40',a,y-24-i*21,30-5*i,7)
    text(27,41,'日 出 云 海',19,'#ac4830')
    text(22,104,'黄 山',63,'#4e2842',True)
    text(27,160,'登高望远',20,'#4e2842')
    birds('#793447',226,61)
    end(6)
    # Bottled water.
    begin('#025bae')
    oval('#1486cf',355,123,133,133)
    oval('#48aee6',355,123,111,111)
    for i in range(5):
        line('#66e8ee',1.5,0,201+9*i,266,178+6*i,487,125+11*i)
    box('#bdeefd',317,64,400,219,18)
    poly('#d9faff',319,75,342,39,375,39,399,75)
    box('#f5ffff',340,22,377,43,3)
    for x in range(344,376,5):line('#9dd1e5',1.2,x,24,x,40)
    for y in (85,94,176,185,194):line('#5db3d8',2,320,y,397,y)
    box('#fffdeb',316,102,401,166,2)
    text(358,124,'云涧',24,'#125eab',True,'mm')
    poly('#2982bd',320,166,345,148,362,159,379,140,397,166)
    line('#f8ffff',4,328,72,328,99)
    text(25,56,'云 涧  /  WATER',17,'#c6f3ff')
    text(22,111,'一口清凉',50,'#ffffff')
    text(26,166,'云涧饮用水',19,'#c6f3ff')
    end(7)
    return out
