"""Shared original track art. Metres, Y up, Z along increasing chainage.
Each half-panel has four pairs of seats. Twelve modules close exactly at 32 m.
"""
import math
from pathlib import Path
import struct
import zlib

OUT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380'
TEX=OUT/'textures/track.png'
HALF=8/3
PITCH=2/3
AXIS=.754
SLAB=-.315
# Coordinates of the elastic strip relative to one rail, one side.
CLIP=[(.061,-.061,-.145),(.106,-.079,-.096),(.142,-.072,-.082),(.163,-.052,-.102),
      (.161,-.030,-.121),(.139,-.022,-.122),(.105,-.023,-.123),(.091,-.014,-.123),
      (.089,.014,-.123),(.105,.023,-.123),(.139,.022,-.122),(.161,.030,-.121),
      (.163,.052,-.102),(.142,.072,-.082),(.106,.079,-.096),(.061,.061,-.145)]


def atlas():
    """Author the concrete in track coordinates, including the footprint of the raised fasteners."""
    import numpy as np
    from PIL import Image,ImageDraw,ImageFilter
    rng=np.random.default_rng(380)
    def noise(w,h):
        return np.array(Image.fromarray(rng.normal(size=(h,w)).astype('f')).resize((512,1024),Image.Resampling.BICUBIC))
    x=np.linspace(-1.25,1.25,512)[None,:]
    z=np.linspace(0,HALF*2,1024)[:,None]
    dx=np.abs(x)-AXIS
    r=np.abs(dx)
    dz=np.abs(z%PITCH-PITCH*.5)
    # Cement, long brush marks, fine aggregate, pinholes, iron runoff under each foot.
    cement=noise(8,12)*4+noise(37,68)*3+noise(256,310)*3+noise(512,1024)*5.8+noise(480,19)*1.8
    cement-=np.maximum(0,noise(512,1024)-1.8)*29
    cement+=np.minimum(0,noise(278,479)+1.85)*13
    patina=np.exp(-((dx+.022)/.252)**2)*(1+noise(95,48)*.24+noise(51,500)*.12)
    ao=np.exp(-(dx/.111)**2)*29+np.exp(-((dx-.068)/.085)**6)*21
    ao=ao+24*np.exp(-((dx-.026)/.296)**8-((dz-.04)/.153)**6)
    # A broad contact penumbra beneath the concrete pad and a narrower rail shadow.
    ao+=np.exp(-((dx+.035)/.356)**10-((dz-.012)/.19)**10)*31
    ao+=np.exp(-((dx+.145)/.061)**8)*13
    cement-=ao+8*np.exp(-((np.abs(x)-1.22)/.031)**2)
    # Recessed expansion line, chamfer and three grout plugs.
    l=np.minimum(z,2*HALF-z)
    cement+=np.where(l<.032,-97,np.where(l<.041,-45,np.where(l<.052,15,0)))
    for i in (1,4,7):
        rad=np.hypot(x,z-i*PITCH)
        cement+=np.where(rad<.062,-12,np.where(rad<.070,-46,np.where(rad<.082,8,0)))
    rgb=np.stack([cement+184-patina*26,cement+181-patina*37,cement+171-patina*39],2)
    tile=Image.fromarray(np.clip(rgb,15,241).astype('uint8'))
    dr=ImageDraw.Draw(tile)
    # Registered projection for the distance tiers and the mobile seat tops.
    for i in range(8):
        for axis in (-AXIS,AXIS):
            def xy(a,b): return (round((axis+a+1.25)*511/2.5),round(128*i+64+b*192))
            def rectangle(a,b,u,v,col):
                dr.rectangle([xy(a,b),xy(u,v)],'#'+col)
            rectangle(-.237,-.122,.237,.122,'565452')
            rectangle(-.221,-.093,.221,.093,'25292a')
            for s in (-1,1):
                def box(a,b,u,v,c):rectangle(*[min(a*s,u*s),b,max(a*s,u*s),v,c])
                box(.209,-.113,.275,.113,'9c9992')
                box(.217,-.107,.268,.105,'cbc7bc')
                box(.188,-.096,.215,.096,'454346')
                box(.171,-.093,.183,.093,'83766c')
                box(.063,-.085,.085,.085,'867a6c')
                path=[xy(s*u,v) for u,v,_ in CLIP]
                for t,shade in [(6,'272524'),(4,'675b50'),(1,'b8a393')]:
                    dr.line(path,fill='#'+shade,width=t,joint='curve')
                for radius,col in [(8,'292727'),(6,'8a8178'),(5,'494039'),(3,'a8a098')]:
                    dr.regular_polygon((xy(s*.128,0),radius),6,fill='#'+col)
    sheet=Image.new('RGB',(1024,1024),'#ffffff')
    sheet.paste(tile)
    for u,n,blur in [(516,256,1.7),(780,128,4.0),(916,64,9.5)]:
        small=tile.filter(ImageFilter.GaussianBlur(blur)).resize((n,n*2),Image.Resampling.LANCZOS)
        # At grazing angles a pixel covers several rail seats along Z but only
        # a few centimetres across X. Low-pass Z periodically, without blurring
        # the gauge line into the slab. The two half-panels use the same image.
        if n<=128:
            sigma=(36 if n==128 else 116)*n/512
            spectrum=np.exp(-2*(np.pi*sigma*np.fft.rfftfreq(2*n))**2)
            values=np.fft.rfft(np.asarray(small),axis=0)
            filtered=np.fft.irfft(values*spectrum[:,None,None],axis=0)
            small=Image.fromarray(np.clip(filtered+.5,0,255).astype('uint8'))
        sheet.paste(small,(u,0))
    # Four longitudinal steel finishes. Head polish, weathered web, dark foot and concrete edge.
    for j,(base,tint,amp) in enumerate([((219,222,222),(14,15,17),3),((113,78,60),(15,13,11),6),
                                       ((96,63,46),(13,11,10),7),((159,157,150),(8,8,9),5)]):
        bands=(noise(78,8)*.38+noise(86,100)*.25+noise(8,18)*.41)[:480,:112]
        a=rng.normal(size=(480,112,1))*amp+np.array(base)+bands[:,:,None]*np.array(tint)
        sheet.paste(Image.fromarray(np.clip(a,12,255).astype('uint8')),(524+124*j,532))
    # An indexed texture keeps the mobile pack small, with a neutral swatch for solid facets.
    return sheet.quantize(colors=224,method=Image.Quantize.MEDIANCUT,dither=Image.Dither.NONE)


def rgb(h):return int(h,16) if isinstance(h,str) else h
def mul(c,f):
    return sum(min(255,round((rgb(c)>>i&255)*f))<<i for i in (0,8,16))


def module(lod,half,short=False):
    """Return quads with position, UV and sRGB. Each LOD retains the same rail bearing surfaces."""
    q=[]
    def face(points,c,uv=None):
        if uv is None:uv=[(1010,512)]*4
        if not isinstance(c,tuple):c=(c,)*4
        q.append(tuple((*p,u/1024,v/1024,rgb(k)) for p,(u,v),k in zip(points,uv,c)))
    def strip(x,y,X,Y,c,tex=-1):
        uv=None
        if tex!=-1:
            u=528+124*tex
            uv=[(u,540),(u,1004),(u+102,1004),(u+102,540)]
        face([(x,y,0),(x,y,HALF),(X,Y,HALF),(X,Y,0)],c,uv)
    def deckuv(p):
        idx=max(0,lod-1)
        w=[512,256,128,64][idx];u=[0,516,780,916][idx]
        return [(u+.5+(x+1.25)*(w-1)/2.5,.5+(z/HALF+half)*(w-.5)) for x,y,z in p]
    def top(x,y,z,X,Z,c='ffffff',textured=False):
        p=[(x,y,z),(x,y,Z),(X,y,Z),(X,y,z)]
        face(p,c,deckuv(p) if textured else None)
    def raised(x,z,u,v,h,w,d,H,c,top_uv=False):
        low=[(x-u,h,z-v),(x-u,h,z+v),(x+u,h,z+v),(x+u,h,z-v)]
        high=[(x-w,H,z-d),(x-w,H,z+d),(x+w,H,z+d),(x+w,H,z-d)]
        for j,f in enumerate([.69,.74,.89,.86]):
            tone=mul(c,f)
            if u>.24:
                shade=mul('ffffff',f)
                face([low[j-1],low[j],high[j],high[j-1]],(mul(shade,.71),mul(shade,.71),shade,shade),
                     [(902,582),(1010,583),(1010,651),(902,650)])
            else:face([low[j-1],low[j],high[j],high[j-1]],tone)
        face(high,'ffffff' if top_uv else c,deckuv(high) if top_uv else None)
    def bolt(x,z):
        # Six flats plus a raised cap on the screw spike.
        for rad,h,H,col in [(.037,-.14,-.103,'685f52'),(.024,-.103,-.074,'9a8977')]:
            pts=[(x+rad*math.cos(i*math.pi/3),z+rad*math.sin(i*math.pi/3)) for i in range(6)]
            for i,(a,b) in enumerate(pts):
                u,v=pts[i-1]
                face([(u,h,v),(a,h,b),(a,H,b),(u,H,v)],mul(col,[1,.74,.6,.56,.72,.86][i]))
            t=[(u,H,v) for u,v in pts]
            face(t[:4],col)
            face([t[3],t[4],t[5],t[0]],col)
    def clip(x,z,sign):
        # Low-poly swept rod. Consecutive loops share vertices at the bends.
        last=None
        for j,(u,v,y) in enumerate(CLIP):
            a,b,_=CLIP[max(0,j-1)];c,d,_=CLIP[min(j+1,len(CLIP)-1)]
            k=.011/math.hypot(c-a,d-b)
            nx,nz=k*(b-d),k*(c-a)
            row=[(x+sign*(u+n*nx),y+h,z+v+n*nz) for n,h in [(-1,0),(-.46,.009),(.42,.009),(1,0),(0,-.011)]]
            if last:
                for i,col in enumerate(['423832','847567','b7ab98','5c5147','302d2b']):
                    face([last[i-1],row[i-1],row[i],last[i]],col)
            last=row
    top(-1.25,SLAB,0,1.25,HALF,textured=True)
    for sign in [-1,1]:
        x=sign*AXIS
        if lod==4:
            strip(sign*1.25,SLAB,sign*1.54,-.70,'797773')
            strip(x,-.231,x,-.004,'714c38')
            strip(x-.0365,0,x+.0365,0,'bfbbb6')
            continue
        # Continuous lower concrete base and a recessed longitudinal cable ledge.
        strip(sign*1.25,SLAB,sign*1.25,-.55,'d1cabe' if lod<2 else '8a8682',3 if lod<2 else -1)
        strip(sign*1.25,-.55,sign*1.54,-.55,'dad9d5',3 if lod<2 else -1)
        strip(sign*1.54,-.55,sign*1.54,-.705,'827f79')
        if lod<=2:
            strip(sign*1.221,SLAB+.004,sign*1.25,SLAB+.002,'aaa99f')
            strip(sign*1.32,-.546,sign*1.34,-.546,'787672')
        if lod<2:
            # Faceted rail section. A continuous bright band is narrower than the head itself.
            contour=[(-.075,-.176),(-.075,-.161),(-.018,-.147),(-.009,-.131),
                     (-.009,-.053),(-.0365,-.042),(-.0365,-.01),(-.026,0),
                     (.018,0),(.031,-.002),(.0365,-.011),(.0365,-.042),(.009,-.053),
                     (.009,-.131),(.018,-.147),(.075,-.161),(.075,-.176)]
            for (a,b),(c,d),t,sh in zip(contour,contour[1:],
                    [2,1,1,1,2,1,0,0,0,0,1,2,1,1,1,2],
                    [.66,.91,.74,.76,.42,1.04,.68,1,.89,.56,1,.39,.88,.9,1.04,.82]):
                strip(x+a,b,x+c,d,mul('ffffff',sh),t)
            strip(x-.075,-.176,x+.075,-.176,'392920')
        else:
            if lod==2:
                strip(x-.075,-.165,x+.075,-.165,'7a5340')
            strip(x-.025,-.171,x-.0365,0,'664231')
            strip(x+.025,-.171,x+.0365,0,'8a5438')
            strip(x-.0365,0,x+.0365,0,'c9c8c1')
        if lod>=3:continue
        for j in range(4):
            z=(j+.5)*PITCH
            if lod==2:
                raised(x,z,.312,.159,SLAB,.253,.111,-.197,'bdb9b1',True)
                continue
            raised(x,z,.329,.178,SLAB,.276,.12,-.224,'b7b3a9',lod!=0)
            for s in (-1,1):
                raised(x+s*.246,z,.042,.114,-.225,.027,.101,-.169,'bab7ac')
            raised(x,z,.21,.096,-.224,.21,.096,-.193,'47423e',lod!=0)
            raised(x,z,.091,.09,-.193,.091,.09,-.176,'33302d')
            for s in (-1,1):
                if lod==1:
                    raised(x+s*.13,z,.051,.064,-.196,.033,.037,-.113,'65594d')
                    continue
                raised(x+s*.091,z,.034,.088,-.193,.022,.084,-.145,'625a51')
                raised(x+s*.187,z,.025,.094,-.193,.019,.092,-.146,'383738')
                bolt(x+s*.128,z)
                clip(x,z,s)
    if short:
        # 204 = 76 full modules plus two seats. Do not squash the fasteners at the end.
        end=HALF/2
        cropped=[]
        for face in q:
            if min(t[2] for t in face)>=end:continue
            if max(t[2] for t in face)>end:
                # Every straddling face is longitudinal, so clipping preserves the quad.
                assert all(t[2] in (0,HALF) for t in face)
                new=[]
                for i,t in enumerate(face):
                    if t[2]==0:new.append(t);continue
                    a=face[i-1] if face[i-1][2]==0 else face[(i+1)%4]
                    new.append((*t[:2],end,(t[3]+a[3])/2,(t[4]+a[4])/2,t[5]))
                face=tuple(new)
            cropped.append(face)
        q=cropped
    return q


def encode():
    buf=bytearray(b'H3T1')
    for lod in range(5):
        for half in range(3):
            quads=module(lod,half%2,half==2)
            buf.extend(struct.pack('>I',len(quads)))
            for q in quads:
                for x,y,z,u,v,c in q:buf.extend(struct.pack('>5fI',x,y,z/HALF,u,v,c))
    return zlib.compress(buf,9)


if __name__=='__main__':
    TEX.parent.mkdir(parents=True,exist_ok=True)
    atlas().save(TEX,optimize=True)
    TEX.with_suffix('.png.mcmeta').write_text('{"texture":{"blur":true,"clamp":true}}\n')
    (OUT/'track.bin').write_bytes(encode())
    print('Track quads per module', [len(module(l,0)) for l in range(5)])
