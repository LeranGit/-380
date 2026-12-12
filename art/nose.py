"""Metre-scale end shells, fitted trim and lamp arrays. No game or image dependencies."""
from pathlib import Path
import math, struct, zlib
from functools import lru_cache
from math import sin,cos,pi,sqrt,atan2
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/harmony380'
# z, half width, crown, shoulder, keel, superellipse order
TABLE={
'A':[(3,1.68,3.71,1.82,.85,5.4),(4,1.657,3.615,1.808,.86,4.05),(5.35,1.586,3.14,1.79,.846,3.25),(6.7,1.48,2.61,1.709,.79,2.8),(8.5,1.344,2.255,1.463,.561,2.54),(10,1.17,2.00,1.25,.461,2.31),(11,1.016,1.817,1.15,.455,2.09),(11.59,.852,1.711,1.107,.473,2.0)],
'B':[(3,1.68,3.71,1.82,.85,5.4),(5.20,1.664,3.66,1.8,.837,4.35),(6.8,1.604,3.353,1.7,.774,3.2),(8.27,1.548,2.674,1.58,.505,2.6),(9.87,1.431,2.269,1.33,.392,2.4),(11.12,1.194,1.998,1.2,.392,2.17),(11.71,1.014,1.858,1.147,.429,2.1)],
'C':[(3,1.68,3.71,1.82,.85,5.4),(4.35,1.651,3.65,1.8,.826,4.74),(5.8,1.615,3.167,1.72,.844,3.41),(7,1.536,2.63,1.64,.691,2.82),(8.82,1.377,2.298,1.442,.47,2.41),(10.5,1.167,1.98,1.215,.38,2.27),(11.59,.958,1.744,1.08,.4,2.13)],
'D':[(3,1.68,3.71,1.82,.85,5.4),(5.41,1.658,3.694,1.8,.822,4.65),(7,1.627,3.344,1.77,.76,3.31),(8.8,1.548,2.663,1.595,.469,2.95),(10.5,1.344,2.08,1.29,.352,2.55),(11.56,1.041,1.865,1.102,.341,2.38)]}
CAB={'A':(4.45,6.7),'B':(6.22,8.5),'C':(4.74,6.99),'D':(6.59,8.82)}
def mix(a,b,t):return a+(b-a)*t
def clamp(t):return min(1,max(0,t))
def shade(c,f):
    return sum(max(0,min(255,round((c>>i&255)*f)))<<i for i in (16,8,0))
def seq(a,b,n):return [mix(a,b,i/n) for i in range(n+1)]
def pairs(a):return zip(a,a[1:])
def hermite(r,z,i):
    for j,(a,b) in enumerate(pairs(r)):
        if z<=b[0]:
            p,q=r[max(0,j-1)],r[min(j+2,len(r)-1)]
            d=b[0]-a[0]; t=(z-a[0])/d
            l=(b[i]-p[i])/(b[0]-p[0]);h=(q[i]-a[i])/(q[0]-a[0])
            return mix(a[i],b[i],t*t*(3-2*t))+d*t*(1-t)*((1-t)*l-t*h)
    return r[-1][i]
@lru_cache(maxsize=16384)
def profile(k,z):
    table=TABLE[k]; joint=table[-1][0]
    if z<=joint:return tuple(hermite(table,z,i) for i in range(1,6))
    _,w,h,c,b,n=table[-1]
    f=sqrt(max(0,1-((z-joint)/(12.55-joint))**2))
    return w*f,c+(h-c)*f,c,c+(b-c)*f,n

def ring(k,z,a):
    w,h,c,b,n=profile(k,z)
    s,t=sin(a),cos(a)
    r=(abs(s)**n+abs(t)**n)**(-1/n)
    return (s*w*r,c+t*r*(h-c if t>0 else c-b),z)
def crown(k,x,z,d=0):
    w,h,c,b,n=profile(k,z)
    return x,c+(h-c)*max(.00001,1-abs(x/w)**n)**(1/n)+d,z
def flank(k,z,y,d=0):
    w,h,c,b,n=profile(k,z)
    return (w*max(.00001,1-abs((y-c)/(h-c if y>c else c-b))**n)**(1/n)+d,y,z)

def normal(v):
    a,b,c=v[0],v[1],v[2]
    ab=[j-i for i,j in zip(a,b)]
    ac=[j-i for i,j in zip(a,c)]
    return tuple(ab[i]*ac[j]-ab[j]*ac[i] for i,j in ((1,2),(2,0),(0,1)))

# Mode 1 is a running lamp. Mode 2 is the paired red tail lamp. Mode 3 identifies the windscreen.
class Skin:
    def __init__(self,k,near=True):
        self.k=k; self.near=near; self.faces=[]
        self.shell();self.cheeks();self.canopy();self.eyes();self.badge()
    def quad(self,q,c,mode=0,mirror=False):
        if not isinstance(c,tuple):c=(c,)*4
        if sum(t*t for t in normal(q))<1e-18:
            q=q[2:]+q[:2];c=c[2:]+c[:2]
        if sum(t*t for t in normal(q))<1e-18:return
        self.faces.append((q,c,mode))
        if mirror:self.faces.append((tuple((-x,y,z) for x,y,z in reversed(q)),c[::-1],mode))
    def shell(self):
        k=self.k;joint=TABLE[k][-1][0]
        def rim(z):
            f=clamp((z-3)/(joint-3))
            # Silver apron grows over the cheek and rolls under the coupling cover.
            return .21+2.48*f**1.16 if k=='A' else 1.58
        def outer(z,f,section,col):
            a=mix((0,rim(z))[section],(rim(z),pi)[section],f)
            x,y,_=ring(k,z,a)
            w,h,c,b,n=profile(k,z)
            nx=abs(sin(a))**(n-1);ny=math.copysign(abs(cos(a))**(n-1),cos(a))
            theta=atan2(nx*max(.01,h-c),ny*max(.01,w))
            v=max(0,(z-joint)/(12.55-joint))
            # A narrow highlight follows the change of curvature along the shoulder.
            light=.755+.195*cos(theta)+.045*sin(theta)+.061*v
            if col==0xb5c3d0:
                light+=.128*math.exp(-((theta-.63)/.21)**2)+.052*math.exp(-((theta-1.73)/.13)**2)
            else:light+=.061*math.exp(-((theta-.95)/.32)**2)
            light=mix(light,.81,v**7)
            return (x,y,z),shade(col,light)
        cuts=[3.]
        for a,b in pairs(TABLE[k]):cuts+=seq(a[0],b[0],math.ceil((b[0]-a[0])/(.38 if self.near else 1.25)))[1:]
        cuts.extend(joint+(12.55-joint)*sin(a) for a in seq(0,pi/2,8 if self.near else 4)[1:])
        for u,v in pairs(cuts):
            for s in (0,1):
                metal=(s==0 and k=='A') or u>=joint and k=='A'
                col=0xb5c3d0 if metal else 0xf6f9fb
                count=(13 if k=='A' else 11) if self.near else 5
                for a,b in pairs(seq(0,1,count)):
                    p,c=zip(*(outer(z,f,s,col) for z,f in ((u,a),(v,a),(v,b),(u,b))))
                    self.quad(p,c,mirror=True)
        for a,b in pairs(seq(0,pi,44 if self.near else 16)):
            q=[]
            for z,t in ((joint-.015,a),(joint+.016,a),(joint+.016,b),(joint-.015,b)):
                x,y,z=ring(k,z,t)
                q.append((x+.006*sin(t),y+.006*cos(t),z))
            self.quad(tuple(q),0x273847,mirror=True)
        # Centre split of the two halves of the cover.
        w,h,c,b,n=profile(k,joint)
        for u,v in pairs(seq(0,pi,28 if self.near else 10)):
            q=[]
            for x,t in ((-.007,u),(-.007,v),(.007,v),(.007,u)):
                q.append((x,c+cos(t)*((h-c if t<=pi/2 else c-b)+.009),joint+(12.55-joint)*sin(t)+.009*sin(t)))
            self.quad(tuple(q),0x526271)
    def strip(self,func,u,v,n,c,mirror=True,mode=0):
        for a,b in pairs(seq(u,v,n)):
            self.quad((func(a,0),func(b,0),func(b,1),func(a,1)),c,mode,mirror)
    def cheeks(self):
        k=self.k;top,foot=CAB[k]
        end=foot+(.21 if k=='A' else .76)
        # Local parameter goes from the saloon towards the point of the mask.
        def swept(t,r,lift=.009):
            z=mix(2.998,end,t)
            low=1.826+.019*t
            high=3.055-(1.17 if k=='A' else .764)*t**1.82
            return flank(k,z,mix(high,low,r),lift)
        n=20 if self.near else 7
        self.strip(swept,0,1,n,0x1b2a3b)
        if self.near:
            for i,(a,b) in enumerate(((.025,.332),(.376,.674),(.71,.885))):
                for x,y,d,col in [(0.,1.,.014,0x4a5b67),(.038,.962,.019,0x13212e),(.09,.91,.022,0x263d4c),(.15,.25,.025,0x354e5e)]:
                    self.strip(lambda t,r:swept(t,.068+mix(x,y,r)*.852,d),a+x*.064,b-x*.064,7,col)
        finish=foot+(1.28 if k=='A' else 1.75)
        def band(t,r):
            z=mix(3,finish,t)
            h=1.626-.032*t-.253*t**5
            return flank(k,z,h+(.086-.084*t**5)*(1-2*r),.011)
        self.strip(band,0,1,n,0x16539d)
        if k=='B':
            self.strip(lambda t,r:flank(k,mix(finish-.015,finish-1.15,t),1.334+.651*t-r*(.09-.085*t),.016),0,1,10,0x154b96)
        if not self.near:return
        # Underframe service covers, fasteners and louvres ahead of the leading bogie.
        for z,h,w,dy in [(3.52,1.25,.36,.145),(4.60,1.126,.087,.135),(4.91,1.245,.181,.057)]:
            self.strip(lambda t,r:flank(k,z+w*t,h-r*dy,.011),0,1,3,0x5d7180)
            self.strip(lambda t,r:flank(k,z+.013+(w-.026)*t,h-.012-r*(dy-.024),.014),0,1,3,0xc8d3da if w>.3 else 0x263442)
        for z in [3.165,3.33,3.495,3.66,3.825,3.99]:
            self.strip(lambda t,r:flank(k,z+.078*t,1.031-r*.089,.012),0,1,1,0x536370)
        for z in [3.052,5.26,7.12]:
            self.strip(lambda t,r:flank(k,z+.009*r,1.505-.475*t,.006),0,1,6,0x9aaab1)
    def patch(self,bounds,a,b,n,m,d,c,mirror=False,mode=0):
        # A strip of the upper skin, ordered from rear to front, then left to right.
        def pt(t,u):
            l,r=bounds(t)
            return crown(self.k,mix(l,r,u),t,d)
        for t,T in pairs(seq(a,b,n)):
            for u,U in pairs(seq(0,1,m)):
                rgb=tuple(c(x,y) for x,y in ((t,u),(T,u),(T,U),(t,U))) if callable(c) else c
                self.quad((pt(t,u),pt(T,u),pt(T,U),pt(t,U)),rgb,mode,mirror)
    def oval(self,x,z,w,h,d,c,mirror=False,mode=0,p=2,lean=0):
        def b(t):
            u=(t-z)/h
            r=w*max(.00005,1-abs(u)**p)**(1/p)
            return x+lean*u-r,x+lean*u+r
        self.patch(b,z-h,z+h,10 if self.near else 4,2 if w>.27 else 1,d,c,mirror,mode)
    def line(self,a,b,r,d,c,mirror=False):
        x,z=a;X,Z=b
        if Z<z:x,X,z,Z=X,x,Z,z
        if Z-z<.01:Z=z+.01
        self.patch(lambda t:(mix(x,X,(t-z)/(Z-z))-r,mix(x,X,(t-z)/(Z-z))+r),z,Z,6,1,d,c,mirror)
    def canopy(self):
        k=self.k;top,foot=CAB[k]
        z=(top+foot)*.5;h=(foot-top)*.5
        if k=='D':
            self.patch(lambda t:(-.95+.12*(t-foot),.95-.12*(t-foot)),foot-.32,foot+1.59,9,10,.019,0x1a2734)
        def layer(w,extra,d,col):
            lo=top-extra;hi=foot+extra
            def b(t):
                v=(t-z)/(h+extra)
                r=w*(1-.084*v)*max(.00001,1-abs(v)**3.3)**.368
                return -r,r
            self.patch(b,lo,hi,20 if self.near else 9,14 if self.near else 7,d,col,mode=3)
        layer(1.158,.39,.029,0x556373)
        layer(1.127,.35,.041,0x11202b)
        if self.near:
            layer(1.02,.118,.052,0x445a69)
            layer(.987,.072,.064,0x0a141e)
        def glazing(t,u):
            f=(t-top)/(foot-top)
            v=.71+.58*(1-f)-.172*abs(u-.5)
            return shade(0x28465b,v)
        layer(.94,-.021,.081,glazing)
        if not self.near:return
        # Wiper pivot with two arms, a narrow rubber blade and a small cowl.
        self.line((.045,foot+.163),(-.609,foot-1.212),.023,.104,0x0a1119)
        self.line((-.013,foot+.132),(-.661,foot-1.241),.016,.109,0x465561)
        self.line((-.489,foot-.39),(-.781,top+.242),.031,.119,0x111923)
        self.line((-.481,foot-.398),(-.772,top+.252),.009,.124,0x5b6870)
        self.oval(0,foot+.153,.113,.128,.105,0x0a1218)
        self.oval(0,foot+.155,.045,.064,.121,0x6e7d8b)
        self.oval(0,top-.208,.212,.086,.069,0x718998,p=3)
        self.oval(0,top-.215,.185,.051,.076,0xe4f4fb,mode=1,p=3)
    def eyes(self):
        k=self.k;top,foot=CAB[k]
        rear,front,x0,x1,half={'A':(6.88,9.01,1.128,.554,.219),'B':(9.04,10.984,.887,.643,.221),
          'C':(6.84,8.45,1.262,.91,.196),'D':(7.966,10.28,1.306,.819,.205)}[k]
        def center(t):return mix(x0,x1,t)+.047*sin(pi*t)
        def housing(scale,d,c):
            def bounds(z):
                t=(z-rear)/(front-rear)
                u=clamp((t-.5)/scale+.5)
                r=half*scale*(.012+max(0,sin(pi*u))**(.61 if k in 'AC' else .246))*(.45+.86*u if k=='A' else 1)
                return center(t)-r,center(t)+r
            self.patch(bounds,mix(front,rear,.5+scale/2),mix(rear,front,.5+scale/2),16 if self.near else 7,4 if self.near else 2,d,c,True)
        housing(1,.024,0x293947)
        housing(.943,.032,0x99adba)
        housing(.857,.041,0x405561 if k!='D' else 0x101b28)
        if self.near:
            for n in range(5):
                t=.165+n*.035
                self.line((center(t)-.061,mix(rear,front,t)),(center(t)+.059,mix(rear,front,t+.019)),.017,.052,0xc2d5df,True)
        for i,t in enumerate([.443,.662,.808] if k in 'AC' else [.39,.697]):
            x=center(t);z=mix(rear,front,t)
            w=.113 if i<2 else .068
            if self.near:
                self.oval(x,z,w+.028,w*1.66,.055,0xb4c6cf,True,lean=-.032)
                self.oval(x,z,w+.009,w*1.45,.061,0x182f40,True,lean=-.034)
            self.oval(x,z,w*.843,w*1.25,.07,0xffedbf if i==0 else 0xd3eeff,True,1 if i==0 else 2,lean=-.031)
            if self.near:self.oval(x,z,w*.528,w*.72,.078,0xfffdfa,True,1 if i==0 else 2,lean=-.017)
    def badge(self):
        if not self.near:return
        # Upright from a front-facing observer. Bake the existing three-character mask into the skin.
        k=self.k
        z={'A':9.475,'B':8.961,'C':9.38,'D':9.562}[k]
        data=next(l for l in (ASSETS/'letters.txt').read_text().splitlines() if l.startswith('brand ')).split()
        w,h,*runs=map(int,data[1:])
        for x,y,X in zip(*[iter(runs)]*3):
            a,b=((x-w*.5)*.0183,(X-w*.5)*.0183)
            self.patch(lambda t:(a,b),z+(y-h*.5)*.032,z+(y+1-h*.5)*.032,1,1,.037,0xf9fbfc if k=='D' else 0x152434)
def encode():
    raw=bytearray(b'H38F')
    for k in TABLE:
        for near in (True,False):
            s=Skin(k,near); raw.extend(struct.pack('>I',len(s.faces)))
            print(k,'near' if near else 'far',len(s.faces))
            for q,colors,mode in s.faces:
                raw.append(mode)
                for p,c in zip(q,colors):
                    raw.extend(struct.pack('>hhh',*(round(n*2500) for n in p)))
                    raw.extend(c.to_bytes(3,'big'))
    return zlib.compress(raw,9)
if __name__=='__main__':(ASSETS/'nose.bin').write_bytes(encode())
