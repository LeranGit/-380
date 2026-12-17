"""Portable static glTF of the station, stock and signage. No third-party models."""
import struct,json,sys,math
from pathlib import Path
from functools import lru_cache
from nose import Skin,ASSETS,shade
from terminal import Terminal, GLAZING
from array import array

doc={'asset':{'version':'2.0','generator':'Harmony380 model exporter'},
     'scenes':[{'nodes':[]}],'scene':0,'nodes':[],'meshes':[],'bufferViews':[],'accessors':[],
     'extensionsUsed':['KHR_materials_unlit'],'materials':[]}
for name,alpha in [('Paint',1),('Glazing',.35)]:
    doc['materials'].append({'name':name,'doubleSided':True,'extensions':{'KHR_materials_unlit':{}},
        'pbrMetallicRoughness':{'baseColorFactor':[1,1,1,alpha],'metallicFactor':0,'roughnessFactor':.8},
        'alphaMode':'BLEND' if alpha<1 else 'OPAQUE'})
# Plane normals on the two elevated inscriptions face outward to avoid mirrored letters.
doc['materials'].append(dict(doc['materials'][0],name='Roof',doubleSided=False))
blob=bytearray()
def pad(buf,fill=b'\0'):return buf+fill*(-len(buf)%4)
def accessor(values,kind,dimension,extra):
    n=len(doc['bufferViews'])
    if sys.byteorder!='little':values.byteswap()
    raw=values.tobytes()
    doc['bufferViews'].append({'buffer':0,'byteOffset':len(blob),'byteLength':len(raw)})
    blob.extend(pad(raw))
    doc['accessors'].append(dict(bufferView=n,componentType=kind,type='SCALAR' if dimension==1 else 'VEC'+str(dimension),count=len(values)//dimension,**extra))
    return len(doc["accessors"])-1

@lru_cache(maxsize=4096)
def linear(c):
    def f(v):
        a=v/255
        return a/12.92 if a<.04045 else ((a+.055)/1.055)**2.4
    return tuple(f(c>>i&255) for i in (16,8,0))
glyphs={}
for line in ((ASSETS/'letters.txt').read_text()+(ASSETS/'loop_letters.txt').read_text()).splitlines():
    key,*data=line.split()
    glyphs[key]=list(map(int,data))
class Model:
    def __init__(self):self.v=array('f');self.c=array('f');self.i=array('I')
    def face(self,points,c):
        n=len(self.v)//3
        for v,rgb in zip(points,c if isinstance(c,tuple) else (c,)*4):
            self.v.extend(v);self.c.extend(linear(rgb))
        self.i.extend((n,n+1,n+2,n+2,n+3,n))
    def box(self,x,y,z,X,Y,Z,c):
        if x>=X or y>=Y or z>=Z:return
        c=int(c,16)
        v=[(x,y,z),(X,y,z),(X,Y,z),(x,Y,z),(x,y,Z),(X,y,Z),(X,Y,Z),(x,Y,Z)]
        for a,l in [((0,4,7,3),.81),((1,2,6,5),.89),((0,1,5,4),.65),((3,7,6,2),1),((1,0,3,2),.78),((4,5,6,7),.91)]:
            self.face([v[i] for i in a],shade(c,l))
    def text(self,key,x,y,z,w,h,c,side):
        if key.startswith('@'):
            chars=key[1:];pitch=min(w/len(chars),h*1.12)
            for i,ch in enumerate(chars):
                u=pitch*(i-(len(chars)-1)*.5)
                self.text('glyph'+ch,x if side else x+u,y,z-u*side if side else z,pitch,h,c,side)
            return
        W,H,*runs=glyphs[key]
        for a,b,d in zip(*[iter(runs)]*3):
            low=y+h*(.5-(b+1)/H);high=low+h/H
            p=w*(a/W-.5);q=w*(d/W-.5)
            if abs(side)==2:
                k=side//2
                x0=x+k*h*(b/H-.5)
                x1=x0+k*h/H
                self.face([(x0,y,z-k*p),(x1,y,z-k*p),(x1,y,z-k*q),(x0,y,z-k*q)],int(c,16))
            elif side:self.face([(x,low,z-p*side),(x,low,z-q*side),(x,high,z-q*side),(x,high,z-p*side)],int(c,16))
            else:
                # Opposite faces need opposite reading directions.
                for sign in [-1,1]:
                    t=z+sign*(.076 if key=='exit' else .124)
                    self.face([(x+sign*p,low,t),(x+sign*q,low,t),
                               (x+sign*q,high,t),(x+sign*p,high,t)],int(c,16))
    def finish(self,name,glass=False):
        lo=[min(self.v[j::3]) for j in range(3)]
        hi=[max(self.v[j::3]) for j in range(3)]
        assert len(self.c)==len(self.v) and max(self.i)<len(self.v)//3
        pa=accessor(self.v,5126,3,{'min':lo,'max':hi});ca=accessor(self.c,5126,3,{})
        ia=accessor(self.i,5125,1,{})
        doc['scenes'][0]['nodes'].append(len(doc['nodes']))
        doc['nodes'].append({'name':name,'mesh':len(doc['meshes'])})
        doc['meshes'].append({'name':name,'primitives':[dict(attributes={'POSITION':pa,'COLOR_0':ca},indices=ia,material=2 if name=="屋顶与天花" else int(glass))]})
def tracks():
    from track import TEX,HALF,module
    # Concentrate swept steel and bolts at the inspection viewpoints. All four lanes
    # keep a continuous rail profile and UV-mapped seats from one end to the other.
    m=Model()
    uv=array('f')
    templates={(l,h):module(l,h%2,h==2) for l in range(3) for h in range(3)}
    for lane in (0,-5,-10,-15):
        for i in range(77):
            start=-102+i*HALF
            level=0 if lane==-5 and start>86 else 1 if start>80 else 2
            for face in templates[level,2 if i==76 else i%2]:
                m.face([(x+lane,y,start+z) for x,y,z,u,v,c in face],tuple(c for *_,c in face))
                for x,y,z,u,v,c in face:uv.extend((u,v))
    m.finish('无砟轨道与扣件')
    primitive=doc['meshes'][-1]['primitives'][0]
    primitive['attributes']['TEXCOORD_0']=accessor(uv,5126,2,{})
    primitive['material']=3
    img=TEX.read_bytes()
    doc['images']=[{'bufferView':len(doc['bufferViews']),'mimeType':'image/png'}]
    doc['bufferViews'].append({'buffer':0,'byteOffset':len(blob),'byteLength':len(img)})
    blob.extend(pad(img))
    doc['textures']=[{'source':0}]
    doc['materials'].append(dict(doc['materials'][0],name='Slab, rail and fittings',
        pbrMetallicRoughness={'baseColorTexture':{'index':0},'metallicFactor':0,'roughnessFactor':.8}))


def main(path,shucheng=False):
    term=Terminal(shucheng);groups=[Model() for _ in range(5)];glass=Model()
    for x,y,z,X,Y,Z,c,*_ in term.boxes:
        if c in GLAZING:
            if Y-y<min(X-x,Z-z):
                u=(y+Y)*.5
                points=[(x,u,z),(X,u,z),(X,u,Z),(x,u,Z)]
            elif X-x<Z-z:
                u=(x+X)*.5
                points=[(u,y,z),(u,y,Z),(u,Y,Z),(u,Y,z)]
            else:
                v=(z+Z)*.5
                points=[(x,y,v),(X,y,v),(X,Y,v),(x,Y,v)]
            glass.face(points,int(c,16))
            continue
        i=0 if (x+X)*.5<18 else 1 if (x+X)*.5<86 else 2
        if Y<=.52:i=3
        if y>=14.6 and 13<=(x+X)*.5<=91:i=4
        groups[i].box(x,y,z,X,Y,Z,c)
    for key,x,y,z,w,h,c,side,r in term.signs:
        if shucheng and 'line0'+key in glyphs:key='line0'+key
        groups[4 if y>20 else 0 if x<18 else 1 if x<89 else 2].text(key,x,y,z,w,h,c,side)
    for group,name in zip(groups,['站场与天桥','站房及室内','站前广场','一层出站与下部结构','屋顶与天花']):group.finish(name)
    kit=json.loads((ASSETS/'fittings.json').read_bytes())['kit']
    m=Model()
    for j in range(8):
        s=(j-3.5)*25.5
        for x,y,z,X,Y,Z,c in kit['low' if j==0 else 'high' if j==7 else 'bay']:
            if j==3 and Y<0 and z<0:continue
            if Y<0:y=max(-4.39,y)
            if x>7.72 and y<2.32 and j in [3,4]:
                if j==3:Z=min(Z,8.75)
                else:z=max(z,-8.75)
            m.box(x,y,z+s,X,Y,Z+s,c)
        for d in [-1,1]:
            if j==0 and d<0 or j==7 and d>0:continue
            t=s+d*11.18
            for b in kit['gateL']+kit['gateR']:
                x,y,z,X,Y,Z,c=b;m.box(x,y,z+t,X,Y,Z+t,c)
            m.text('car'+str(8-j),2.081,3.538,t,.892,.215,'ffffff',1)
        m.text('exit',4.28,3.838,s+8.62,2.514,.431,'ffffff',0)
        for side in (-1,1):
            m.text('station0' if shucheng else 'A',7.573+side*.094,2.865,s,3.216,.785,'ffffff',side)
        glass.face([(1.932,1.61,s-12.75),(1.932,1.61,s+12.75),(1.932,3.12,s+12.75),(1.932,3.12,s-12.75)],0x82bdc6)
    m.box(-.036,5.582,-102,.036,5.645,102,'364552')
    m.finish('一站台及屏蔽门')
    cars=json.loads(Path(__file__).with_name('models.json').read_bytes())['A']
    for i in range(8):
        m=Model();s=(i-3.5)*25.5;d=-1 if i<4 else 1
        head=i in [0,7]
        for x,y,z,X,Y,Z,c in cars['head' if head else 'pantograph' if i in (2,5) else 'coach']:
            m.box(*((x,y,s+z,X,Y,s+Z,c) if d>0 else (-X,y,s-Z,-x,Y,s-z,c)))
        for side in [-1,1]:
            a=2.8 if head else 10.24
            glass.face([(1.64*side,y,s+d*z) for z,y in [(-10.24,1.96),(a,1.96),(a,2.87),(-10.24,2.87)]],0x15374d)
            for j in ([-1] if head else [-1,1]):
                for x,y,z,X,Y,Z,c in kit['doorL']+kit['doorR']:
                    x,X=sorted((x*side,X*side));z,Z=sorted((s+d*(11.18*j+z),s+d*(11.18*j+Z)))
                    m.box(x,y,z,X,Y,Z,c)
            if head:m.text('brand',side*1.68,3.187,s-d*1.76,1.94,.243,'182636',side)
        if head:
            for q,rgb,t in Skin('A').faces:
                colors=(0xef4339,)*4 if d<0 and t==2 else (0x728799,)*4 if d<0 and t==1 else rgb
                m.face([(x*d,y,s+d*z) for x,y,z in q],colors)
        m.finish('CRH380A / 0'+str(8-i))
    tracks()
    glass.finish('玻璃',True)
    doc['buffers']=[{'byteLength':len(blob)}]
    data=pad(json.dumps(doc,separators=(',',':')).encode(),b' ')
    path.write_bytes(struct.pack('<4s4I',b'glTF',2,28+len(data)+len(blob),len(data),0x4E4F534A)+data+struct.pack('<II',len(blob),0x004E4942)+blob)
    print(path,len(blob),'bytes',len(doc['nodes']),'nodes')
if __name__=='__main__':main(Path(sys.argv[1]),'--shucheng' in sys.argv[2:])
