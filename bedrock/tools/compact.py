"""Make an optional smaller Bedrock download without altering the source artwork.
Run package.py first. Only unused seat swatches in the five carriage sheets
are cleared. Keep a 16 px gutter and check every UV in every client geometry.
"""
from io import BytesIO
from pathlib import Path
import json
from math import floor, ceil
from zipfile import ZipFile
from hashlib import sha256
from PIL import Image
from package import archive, BASE

def unpack(data):
    with ZipFile(BytesIO(data)) as z:
        assert z.testzip() is None
        return {f:z.read(f) for f in z.namelist()}

def used_rectangles(resources, targets):
    meshes={}
    for k,v in resources.items():
        if k.endswith('.geo.json'):
            for m in json.loads(v)['minecraft:geometry']:
                meshes[m['description']['identifier']]=m
    rects={k:set() for k in targets}
    for k,v in resources.items():
        if not k.endswith('.entity.json'):continue
        entity=json.loads(v)['minecraft:client_entity']['description']
        key=entity['textures']['default']+'.png'
        if key not in targets:continue
        mesh=meshes[entity['geometry']['default']]
        meta=mesh['description']
        assert (meta['texture_width'],meta['texture_height'])==(1024,2048)
        for bone in mesh['bones']:
            for c in bone.get('cubes',[]):
                for f in c['uv'].values():
                    x,y=f['uv']
                    w,h=f['uv_size']
                    rects[key].add((floor(min(x,x+w)),floor(min(y,y+h)),ceil(max(x,x+w)),ceil(max(y,y+h))))
    assert all(rects.values())
    return rects

def compact(raw):
    addon=unpack(raw)
    key='Harmony380-RP.mcpack'
    rp=unpack(addon[key])
    # Every cab uses only its own first class column. All regular cars
    # share the four second class columns. The top and bottom are shared.
    targets={'textures/entity/cab_'+k+'.png':(256*i,1024,256*i+256,1536)
             for i,k in enumerate('abcd')}
    targets['textures/entity/carriage.png']=(0,512,1024,1024)
    rects=used_rectangles(rp,targets)
    keep=16
    for name,(l,t,r,b) in targets.items():
        img=Image.open(BytesIO(rp[name])).convert('RGBA')
        out=img.copy()
        out.paste((0,0,0,0),(0,512+keep,1024,1536-keep))
        area=(max(0,l-keep),t-keep,min(1024,r+keep),b+keep)
        out.paste(img.crop(area),area)
        stream=BytesIO()
        out.save(stream,format='PNG',compress_level=6)
        rp[name]=stream.getvalue()
        saved=Image.open(BytesIO(rp[name]))
        assert saved.size==img.size
        for x,y,X,Y in rects[name]:
            area=(max(0,x-2),max(0,y-2),min(X+2,1024),min(Y+2,2048))
            if img.crop(area).tobytes()!=saved.crop(area).tobytes():
                raise ValueError(f'Changed texture at {area} in {name}')
        print(name, len(rects[name]), 'UV rectangles identical')
    addon[key]=archive(rp.items())
    return archive(addon.items())

if __name__=='__main__':
    version=json.loads((BASE.parent/'src/main/resources/fabric.mod.json').read_text())['version']
    src=BASE.parent/'downloads'/f'Harmony380-Bedrock-{version}.mcaddon'
    dest=src.with_name(src.stem+'-compact.mcaddon')
    raw=compact(src.read_bytes())
    dest.write_bytes(raw)
    print(sha256(raw).hexdigest(),dest.name,len(raw))
