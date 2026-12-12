"""Evaluate only temporal variation of the slab albedo, not a frame-rate benchmark."""
import numpy as np
from PIL import Image
from track import TEX,HALF

def sample(tile,phase,x):
    # Same half-pixel inset and bilinear interpolation as the Java atlas coordinates.
    h,w=tile.shape
    ix=x*(w-1)
    iy=phase*(h-1)
    a=ix.astype(int)
    b=iy.astype(int)
    rows=tile[:,a]*(1-(ix-a))+tile[:,a+1]*(ix-a)
    return rows[b]*(1-(iy-b))[:,None]+rows[b+1]*(iy-b)[:,None]

if __name__=='__main__':
    atlas=np.asarray(Image.open(TEX).convert('L'),dtype=float)
    for speed in [220,350,380]:
        for dist in [48,110]:
            phase=((np.arange(1200)*speed/3.6/60+dist)/(2*HALF))%1
            x=np.linspace(.025,.975,80)
            u,n=(780,128) if dist<82 else (916,64)
            a,b=[np.abs(np.diff(sample(tile,phase,x),axis=0)).mean() for tile in
                 (atlas[:,:512],atlas[:2*n,u:u+n])]
            print(f'{speed} km/h, {dist} m: {a:.2f} -> {b:.2f}, reduction {(1-b/a)*100:.1f}%')
            assert b<a*.32
