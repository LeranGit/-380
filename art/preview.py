#!/usr/bin/env python3
"""Orthographic contact sheet drawn from the actual geometry. Needs numpy and Pillow."""
import json, math
import numpy as np
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

HERE=Path(__file__).resolve().parent

def render(boxes,width,height,center,yaw,pitch,scale,bg=(229,237,241)):
    a,b=math.radians(yaw),math.radians(pitch)
    # +z points towards the front. Rays run out of the screen.
    ray=np.array([math.cos(a)*math.cos(b), math.sin(b), math.sin(a)*math.cos(b)])
    right=np.array([-math.sin(a),0,math.cos(a)])
    down=np.cross(ray,right)
    res=np.empty((height,width,3),np.uint8)
    res[:]=bg
    depth=np.full((height,width),-1e6)
    center=np.array(center)
    for *xyz,hexcolor in boxes:
        lo,hi=np.array(xyz).reshape((2,3))
        m=(lo+hi)*.5-center
        r=(hi-lo)*.5
        u0=int(np.floor((m@right-r@abs(right))*scale+width*.5))
        u1=int(np.ceil((m@right+r@abs(right))*scale+width*.5))
        v0=int(np.floor((m@down-r@abs(down))*scale+height*.5))
        v1=int(np.ceil((m@down+r@abs(down))*scale+height*.5))
        u0,v0,u1,v1=max(0,u0),max(0,v0),min(width,u1),min(height,v1)
        if u1<=u0 or v1<=v0: continue
        U=(np.arange(u0,u1)+.5-width*.5)/scale
        V=(np.arange(v0,v1)[:,None]+.5-height*.5)/scale
        d=depth[v0:v1,u0:u1]
        rgb=res[v0:v1,u0:u1]
        nearest=1e6
        furthest=-1e6
        shade=0.
        for i,factor in enumerate((.89,1.026,.78)):
            q=U*right[i]+V*down[i]-m[i]
            front=(r[i]-q)/ray[i]
            furthest=np.maximum(furthest,(-r[i]-q)/ray[i])
            shade=np.where(nearest>front,factor,shade)
            nearest=np.minimum(nearest,front)
        mask=(nearest>=furthest)&(nearest>d)
        d[mask]=nearest[mask]
        pixel=np.frombuffer(bytes.fromhex(hexcolor),np.uint8)
        rgb[mask]=np.clip(shade[mask,None]*pixel,0,255)
    return Image.fromarray(res)

def fonts(size,bold=False):
    for fn in ('DejaVuSans'+('-Bold' if bold else '')+'.ttf', 'Arial.ttf'):
        try: return ImageFont.truetype(fn,size=size)
        except OSError: pass
    return ImageFont.load_default()

def contact(models):
    W,H=1680,1336
    paper=(232,239,243)
    bg=(206,220,228)
    ink=(17,43,69)
    im=Image.new('RGB',(W,H),paper)
    d=ImageDraw.Draw(im)
    d.text((48,26),'Harmony 380',fill=ink,font=fonts(42,True))
    d.text((W-48,54),'VOXEL MODEL STUDIES    /    1 BLOCK = 1 M',fill=(44,87,123),anchor='rm',font=fonts(19,True))
    for i,k in enumerate('ABCD'):
        x=48+i%2*802
        y=108+i//2*416
        panel=render(models[k]['head'],1558,790,[0,1.78,6.65],52,15,146,bg)
        im.paste(panel.resize((779,395),Image.Resampling.LANCZOS),(x,y))
        d.text((x+24,y+332),'CRH380'+k,font=fonts(32,True),fill=ink)
    sheet=render(models['A']['pantograph'],3162,700,[0,2.80,0],.15,1.7,117,paper)
    im.paste(sheet.resize((1581,350),Image.Resampling.LANCZOS),(48,955))
    return im

if __name__=='__main__':
    data=json.loads((HERE/'models.json').read_text())
    contact(data).save(HERE/'preview.png',optimize=True)
