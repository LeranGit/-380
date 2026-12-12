"""Convert metre boxes to Bedrock geometry in sixteenths. No external libraries."""
from pathlib import Path
import json, struct, zlib

PACK=Path(__file__).resolve().parents[1]
RP=PACK/'RP'
def write(path,obj):
    f=RP/path
    f.parent.mkdir(exist_ok=True,parents=True)
    f.write_text(json.dumps(obj,separators=(',',':'),ensure_ascii=False)+'\n',encoding='utf-8')
def png(w,h,rgb):
    def chunk(tag,raw):
        return struct.pack('>I',len(raw))+tag+raw+struct.pack('>I',zlib.crc32(tag+raw)&0xffffffff)
    data=b''.join(b'\0'+b''.join(rgb(x,y) for x in range(w)) for y in range(h))
    return (b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,2,0,0,0))
            +chunk(b'IDAT',zlib.compress(data,9))+chunk(b'IEND',b''))

def bridge():
    deck=[[-2.7,-1.15,-4.01,2.7,-.3,4.01,'afbac4'],[-1.8,-.30,-4.01,1.8,-.22,4.01,'6e7880'],
          [-.024,5.582,-4.02,.024,5.635,4.02,'403f48']]
    for j in range(-4,4):deck.append([-1.18,-.22,j+.34,1.18,-.132,j+.66,'464d51'])
    for a in [-.73,.73]:deck.append([a-.068,-.132,-4.01,a+.068,0,4.01,'bfcdd8'])
    for a in [-2.6,2.6]:deck.append([a-.087,-.3,-4.01,a+.087,.39,4.01,'d2d8db'])
    return deck
def main():
    train=json.loads((PACK.parent/'art/models.json').read_bytes())
    models={k.lower()+'_'+kind:parts for k,family in train.items() for kind,parts in family.items()}
    models['deck']=bridge()
    models['pillar']=bridge()+[[-1.35,-58,-.98,1.35,-1.60,.98,'879297'],[-2.38,-1.6,-1.38,2.38,-1.15,1.38,'9fa9ae'],
        [-2.42,.39,-.08,-2.25,6.38,.08,'636b76'],[-2.27,6.2,-.06,.58,6.37,.06,'636b76'],
        [-.034,5.635,-.03,.034,6.2,.03,'5c6370']]
    bp=PACK/'BP/entities'
    obj=json.loads((bp/'deck.json').read_bytes())
    obj['minecraft:entity']['description']['identifier']='h380:pillar'
    (bp/'pillar.json').write_text(json.dumps(obj,indent=2)+'\n')
    palette=sorted(set(box[-1] for boxes in models.values() for box in boxes))
    assert len(palette)<=256
    pixels=[bytes.fromhex(c) for c in palette]+[b'\0\0\0']*(256-len(palette))
    (RP/'textures/entity').mkdir(exist_ok=True,parents=True)
    (RP/'textures/entity/rail.png').write_bytes(png(128,128,lambda x,y:pixels[(y//8)*16+x//8]))
    write('render_controllers/rail.json',{'format_version':'1.8.0','render_controllers':{'controller.render.h380':{
        'geometry':'Geometry.default','materials':[{'*':'Material.default'}],'textures':['Texture.default']}}})
    ids={}
    for name,boxes in models.items():
        # Reuse identical coach geometries for all four train families.
        mesh=ids.setdefault(json.dumps(boxes),name)
        identifier='geometry.h380.'+mesh
        if mesh==name:
            cubes=[]
            for x,y,z,X,Y,Z,c in boxes:
                i=palette.index(c)
                face={'uv':[8*(i%16)+3,8*(i//16)+3],'uv_size':[2,2]}
                # Bedrock uses model north (-Z) for the forward vector. Runtime yaw 0 faces +Z.
                cubes.append({'origin':[round(n*16,5) for n in [x,y,-Z]],
                              'size':[round(n*16,5) for n in [X-x,Y-y,Z-z]],
                              'uv':{k:face for k in ['north','east','south','west','up','down']}})
            desc={'identifier':identifier,'texture_width':128,'texture_height':128,
                  'visible_bounds_width':30,'visible_bounds_height':68 if name=='pillar' else 10,
                  'visible_bounds_offset':[0,-26 if name=='pillar' else 2,0]}
            write('models/entity/'+mesh+'.geo.json',{'format_version':'1.12.0','minecraft:geometry':[
                {'description':desc,'bones':[{'name':'body','pivot':[0,0,0],'cubes':cubes}]}]})
        write('entity/'+name+'.entity.json',{'format_version':'1.10.0','minecraft:client_entity':{'description':{
          'identifier':'h380:'+name,'materials':{'default':'entity_alphatest'},'textures':{'default':'textures/entity/rail'},
          'geometry':{'default':identifier},'render_controllers':['controller.render.h380']}}})
    def icon(x,y):
        # Pixel emblem based on the sloped cab, inset windscreen and blue band.
        x//=4;y//=4
        c='142e49'
        if x>1 and x<30 and y==25:c='4c789c'
        if 3<=x<=28 and 7<=y<=23 and x<min(29,9+(y-7)*1.6):
            c='ebf4f8' if y<21 else '8ba1b5'
            if 9<=y<=13 and x<8+(y-9)*1.7:c='1b384d'
            if y in [17,18]:c='007bb5'
            if 19<=x<=22 and y==16:c='ffbf48'
        return bytes.fromhex(c)
    for folder in [RP,PACK/'BP']:(folder/'pack_icon.png').write_bytes(png(128,128,icon))
    print('Bedrock models:',len(models),'entities,',len(ids),'unique meshes,',len(palette),'colours')
if __name__=='__main__':main()
