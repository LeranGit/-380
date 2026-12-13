"""Bake the original ticket header from vector shapes. Requires librsvg and Cairo."""
from pathlib import Path
from random import Random
import ctypes as C
r=Random(380)
v=['<svg xmlns="http://www.w3.org/2000/svg" width="592" height="192" viewBox="0 0 592 192"><defs>']
a=v.append
for name,axis,stops in [('sky','y2="100%" x2="0%"',['1474c5','84cfec','ffebc3','fcca8c']),('fog','x2="100%"',['06326a','084c88','0d68a5','0e79b2']),('shell','y2="100%" x2="0%"',['fffce9','f6ffff','ecf7fd','b5d2de']),('glass','y2="100%" x2="0%"',['356385','183956','37648a'])]:
    a(f'<linearGradient id="{name}" {axis}>')
    for i,c in enumerate(stops):
        alpha=([1,.94,.48,0][i] if name=='fog' else 1)
        a(f'<stop offset="{i/3}" stop-color="#{c}" stop-opacity="{alpha}"/>')
    a('</linearGradient>')
a('</defs>')
def color(c):return 'url(#'+c+')' if len(c)!=6 else '#'+c
def box(x,y,w,h,c,q=0):a(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{q}" fill="{color(c)}"/>')
def dot(x,y,q,c):a(f'<circle cx="{x}" cy="{y}" r="{q}" fill="{color(c)}"/>')
def path(d,c):a(f'<path d="{d}" fill="{color(c)}"/>')
box(0,0,592,192,'sky')
dot(444,42,25,'fff1bf')
for x,y,h in [(270,20,55),(490,36,87),(393,55,68),(256,42,80)]:
    path(f'M{x} {y} q{h*.4} -2 {h*.6} -2 q6 -7 16 0 l{h*.3} 2 Z','e2f5f6')
for k,c in enumerate(['7fb3c8','578fa8','306480']):
    z=86+k*19
    pts=['M0 180']
    for x in range(-8,632,22):pts.append(f'L{x} {z-r.randint(0,9)-r.randint(3,34)*(1 if x<312 or x>460 else .25)}')
    path(''.join(pts)+'V180Z',c)
for x,y in [(348,28),(360,22),(370,33)]:
    path(f'M{x} {y}q4 -2 6 2q4 -4 8 -2q-5 .5 -8 4q-3 -4 -6 -4','13496b')
# Raised station, curtain wall bays and the tiled double eaves.
box(292,87,270,50,'f5ecdc')
for x in range(296,562,14):box(x,90,11,5,'49728a')
box(334,65,175,54,'a4452f')
for x in range(342,499,20):
    box(x,71,15,35,'glass');box(x,72,14,1,'e7b57d')
    box(x+7,72,1,28,'7795a4');box(x,80,15,1,'7795a4')
    box(x-5,69,2,39,'ef8452')
path('M311 52 Q333 59 356 55 L477 55 Q511 58 532 52 L510 67 L334 67Z','193b54')
path('M317 54 Q349 60 366 57 L491 57 L525 54 L509 63 L335 63Z','3d6080')
box(332,65,179,4,'642b26')
box(333,68,177,2,'fbba64')
for i in range(45):box(337+i*3.76,66,1.4,3,'be6742')
for i in range(8):
    x=447+i*11
    path(f'M{x} 57 l7 -15 3 15Z','2e536d') if i==7 else None
def tree(x,y,q):
    c=r.choice([['902f24','cc4524','f78523','ffc34c'],['b05218','db7d0e','ffae16','ffdb67'],['762d26','b84022','ea5624','ff9652']])
    box(x-q*.06,y,q*.12,q*2.5,'794834')
    for k in range(4):
        for j in range(10):
            xx=x+r.uniform(-.78,.78)*q
            yy=y+abs(xx-x)*.42+r.uniform(-.26,.42)*q-k*q*.27
            dot(xx,yy,r.uniform(.13,.42)*q,c[k])
for x in range(42,340,13):tree(x,r.randint(69,109),r.randint(12,29))
for x in range(500,637,12):tree(x,r.randint(69,91),r.randint(15,28))
for x in [110,181,207,258,477,548]:tree(x,r.randint(98,108),r.randint(14,26))
# Side view of the eight-car shuttle on a viaduct.
box(0,155,592,37,'2a5267')
for y,c in [(157,'b8b3ac'),(161,'678092'),(166,'a9adad')]:box(0,y,592,3,c)
for x in range(55,600,85):path(f'M{x} 169h40l-11 8v15h-18v-15Z','72919c')
box(288,137,313,17,'183858')
for x in [323,444,492,574]:
    for dx in [0,14]:
        dot(x+dx,149,6,'142c43');dot(x+dx,149,3,'51647b')
path('M224 138Q227 133 255 127C276 123 295 95 333 95 H602V145H278Q246 145 226 142Q222 141 224 138Z','shell')
path('M224 138Q246 140 267 140Q299 137 313 137H596V145H272Q226 145 224 138Z','8eb3cc')
path('M232 135Q262 134 290 126Q315 120 349 121H596V126H350Q313 125 282 131Q252 136 232 135Z','1159a0')
path('M268 123L284 111Q300 100 316 99L326 100L309 113Q296 118 268 123Z','17344d')
path('M278 118L302 105L317 102L307 109Z','437895')
path('M242 131L254 127L264 127L251 131Z','335e80')
path('M244 131L253 128L259 128L252 130Z','fff6bf')
for x in [338,488]:
    box(x,98,12,43,'849eac',2);box(x+1,99,10,41,'e0f1f6',2);box(x+2,105,8,12,'163956',1)
    box(x+1,121,10,5,'1159a0')
for x in list(range(359,464,14))+list(range(504,604,14)):
    box(x,104,11,12,'173852',2);box(x+1,105,9,3,'41678a',1)
box(472,95,7,50,'2d4659');box(475,98,1.2,46,'7293a1')
for i in range(3):path(f'M{310+i*4} 133l6 -4h2l-6 4Z','386286')
for x in range(0,206,19):tree(x,r.randint(153,180),r.randint(20,39))
box(0,0,326,192,'fog')
a('</svg>')
out=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380/textures/booking.png'
svg=''.join(v).encode()
lib=C.CDLL('librsvg-2.so.2')
cairo=C.CDLL('libcairo.so.2')
ptr=C.c_void_p
def call(lib,fn,r,args,*vals):
    f=getattr(lib,fn);f.restype=r;f.argtypes=args
    return f(*vals)
img=call(lib,'rsvg_handle_new_from_data',ptr,[C.c_char_p,C.c_size_t,ptr],svg,len(svg),None)
assert img
surface=call(cairo,'cairo_image_surface_create',ptr,[C.c_int]*3,0,592,192)
ctx=call(cairo,'cairo_create',ptr,[ptr],surface)
assert call(lib,'rsvg_handle_render_cairo',C.c_int,[ptr,ptr],img,ctx)
assert not call(cairo,'cairo_surface_write_to_png',C.c_int,[ptr,C.c_char_p],surface,bytes(out))
