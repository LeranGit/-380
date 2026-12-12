"""Convert metre boxes to Bedrock geometry in sixteenths. Uses Pillow and Noto Sans CJK to bake text."""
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
    return [[-2.7,-1.15,-4.01,2.7,-.70,4.01,'afbac4'],
            [-.024,5.582,-4.02,.024,5.635,4.02,'403f48'],
            [-2.64,-.70,-4.01,-2.49,.36,4.01,'d2d8db']]


def way(cubes,cube,centre,start,length,detail):
    # One four-metre UV panel contains six paired fasteners. Keep the 8 m entity budget.
    def block(x,y,z,X,Y,Z,c,top=None,steel=None):
        v=cube([centre+x,y,z,centre+X,Y,Z,c])
        if top is not None:
            u,v0,w,h=top
            v['uv']['up']={'uv':[u,v0],'uv_size':[w,h]}
        if steel:
            for face in ['east','west']:
                v['uv'][face]={'uv':[steel,781],'uv_size':[54,227]}
        cubes.append(v)
    end=start+length
    block(-1.54,-.71,start,1.54,-.52,end,'818383')
    for n in range(length//4):
        z=start+4*n
        block(-1.25,-.52,z+.008,1.25,-.315,z+3.992,'afaca6',(1,513,254,382))
        if detail:
            for j in range(6):
                r=z+(j+.5)*2/3
                for axis in (-.754,.754):
                    x=128+axis*102.4
                    v=544+j*64
                    block(axis-.287,-.315,r-.132,axis+.287,-.204,r+.132,'b6b2a7',(x-29,v-13,58,26))
                    block(axis-.201,-.204,r-.093,axis+.201,-.176,r+.093,'4b4642',(x-21,v-9,42,18))
                    for side in [-1,1]:
                        a=axis+side*.128
                        block(a-.042,-.176,r-.048,a+.042,-.104,r+.048,'504944',(x+side*13-4,v-5,8,10))
    for axis in [-.754,.754]:
        # A dark low plinth bridges the seat height where the distant fasteners are baked.
        if not detail:block(axis-.066,-.315,start,axis+.066,-.176,end,'554f48')
        block(axis-.075,-.176,start,axis+.075,-.153,end,'5e443a',steel=389)
        block(axis-.012,-.153,start,axis+.012,-.047,end,'7a5140',steel=327)
        block(axis-.0365,-.047,start,axis+.0365,0,end,'c4c7c7',(264,781,54,227),327)


def main():
    train=json.loads((PACK.parent/'art/models.json').read_bytes())
    models={k.lower()+'_'+kind:parts for k,family in train.items() for kind,parts in family.items()}
    models['deck']=bridge()
    models['pillar']=bridge()+[[-1.35,-58,-.98,1.35,-1.60,.98,'879297'],[-2.38,-1.6,-1.38,2.38,-1.15,1.38,'9fa9ae'],
        [-2.42,-.70,-.08,-2.25,6.38,.08,'636b76'],[-2.27,6.2,-.06,.58,6.37,.06,'636b76'],
        [-.034,5.635,-.03,.034,6.2,.03,'5c6370']]
    bp=PACK/'BP/entities'
    obj=json.loads((bp/'deck.json').read_bytes())
    obj['minecraft:entity']['description']['identifier']='h380:pillar'
    (bp/'pillar.json').write_text(json.dumps(obj,indent=2)+'\n')
    # Train and platform doors move as named bones. A single property drives both sides of each opening.
    import sys
    sys.path.insert(0,str(PACK.parent/'art'))
    from station import panels
    kit=json.loads((PACK.parent/'src/main/resources/assets/harmony380/fittings.json').read_bytes())['kit']
    for end in 'ab':
        for i in range(1,9):
            models[f'stop_{end}{i}']=kit['low' if i==8 else 'high' if i==1 else 'bay']
    from terminal import Terminal, GLAZING
    from skin import mobile
    halls=Terminal()
    # Split the hall into three independently streamed sections.
    stations=['tc_track','tc_hall','tc_square']
    origin=[0,54,135]
    def section(x):return 0 if x<18 else 1 if x<90 else 2
    for key in stations:models[key]=[]
    for x,y,z,X,Y,Z,col,solid,dist in halls.boxes:
        if dist<58 and not solid:continue
        j=section((x+X)*.5)
        models[stations[j]].append([x-origin[j],y,z,X-origin[j],Y,Z,col])
    labels=panels(True)
    # Freeze existing palette indices so a new concrete colour never changes the cab UVs.
    base=(PACK/'tools/palette.txt').read_text().splitlines()
    palette=base+sorted(({b[-1] for boxes in list(models.values())+list(kit.values()) for b in boxes}|
                   {'26f6a1','f5bb38','e85640','102f4c', '172736','818383','afaca6','b6b2a7','4b4642','504944','554f48','5e443a','7a5140','c4c7c7'})-set(base))
    assert len(palette)<384
    from PIL import Image
    img=Image.new("RGB",(1024,512))
    for i,col in enumerate(palette):
        x,y=i%16*8,i//16*8
        img.paste('#'+col,(x,y,x+8,y+8))
    # The upper right of the unpainted station atlas is reserved for new
    # wayfinding. Cab textures may reuse this area for their nose projections.
    from wayfinding import panel_colors, STATES
    from hall import display_colors
    colors={**panel_colors(),**display_colors()}
    # Put the new exit signs in the full-width strip with the hall labels.
    egress={k: colors.pop(k) for k in list(colors) if k.startswith('tcout')}
    egress['tcdown']=('ffffff','185645')
    signs={}
    skyline=[2]*506
    def pack(key,mask,fg,bg):
        # A short skyline accommodates narrow, rotated floor labels without
        # wasting full rows of the station atlas.
        w,h=mask.size
        rowY,start=min((max(skyline[x:x+w+3]),x) for x in range(len(skyline)-w-2))
        assert rowY+h<254,(key,rowY,h)
        skyline[start:start+w+3]=[rowY+h+3]*(w+3)
        rowX=start+516
        img.paste('#'+bg,(rowX-1,rowY-1,rowX+w+1,rowY+h+1))
        img.paste('#'+fg,(rowX,rowY,rowX+w,rowY+h),mask)
        signs[key]={'uv':[rowX,rowY],'uv_size':[w,h]}
    extra=[]
    for key,(fg,bg) in colors.items():
        mask=labels[key]
        if key.startswith('tcMark') or key in ('tcStay','tcStripe'):
            extra.append((key+'L',mask.transpose(Image.Transpose.ROTATE_90),fg,bg))
        else:extra.append((key,mask,fg,bg))
    for key,mask,fg,bg in sorted(extra,key=lambda v:-v[1].height):
        pack(key,mask,fg,bg)
        if key.endswith('L'):
            u,v=signs[key]['uv']
            w,h=signs[key]['uv_size']
            signs[key[:-1]+'R']={'uv':[u+w,v+h],'uv_size':[-w,-h]}
    x,y=132,2
    for key,mask in labels.items():
        w,h=mask.size
        if key in colors or key[2:] in STATES:continue
        if key.startswith('tc'):
            if key=='tcroof':x,y=6,257
            if key.startswith('tcverse'):
                x,y=(956 if key.endswith('L') else 986),260
            elif x+w>=949:x=6;y+=39
            assert y+h<510
        else:
            if x+w>=510:y+=43;x=132
            assert y+h<256
        bg='114443' if key=='exit' else '125084' if key in ['one'] or key.startswith('n') else '102f4c'
        if key in ['brand'] or key.startswith('type'):bg='e9eff1'
        fg='182636' if bg=='e9eff1' else 'fcffff'
        if key.startswith('tc'):
            bg='102f4c'
            if key in egress:fg,bg=egress[key]
            if key=='tcroof':fg='db2233';bg='e0e9ec'
            if key=='tcwall':fg='b12722';bg='cb8541'
            if key=='tcins' or key.startswith('tcverse'):fg='ffce9d';bg='392827'
            if key=='tcscreen':fg='55ef83';bg='131e29'
        img.paste('#'+bg,(x-1,y-1,x+w+1,y+h+1))
        img.paste('#'+fg,(x,y,x+w,y+h),mask)
        signs[key]={'uv':[x,y],'uv_size':[w,h]}
        x+=w+5
    (RP/'textures/entity').mkdir(exist_ok=True,parents=True)
    img=img.convert('RGBA')
    for k,col in [('glass',(102,169,190,66)),('windows',(18,46,68,119))]:
        y=214 if k=='glass' else 234
        img.paste(col,(0,y,10,y+10))
        signs[k]={'uv':[2,y+2],'uv_size':[4,4]}
    img.save(RP/'textures/entity/rail.png')
    # Only track entities bind the second atlas. Keep vehicle and hall mappings unchanged.
    full=Image.new('RGBA',(1024,1024),'white')
    full.paste(img)
    atlas=Image.open(PACK.parent/'src/main/resources/assets/harmony380/textures/track.png').convert('RGB')
    small=atlas.resize((512,512),Image.Resampling.LANCZOS)
    full.paste(small,(0,512))
    # Centre the outer joints on the module ends instead of the middle two seats.
    full.paste(small.crop((0,320,256,512)),(0,704))
    full.save(RP/'textures/entity/track.png')
    mobile_heads={k.lower()+'_head':mobile(k,img,RP) for k in 'ABCD'}
    write('render_controllers/rail.json',{'format_version':'1.8.0','render_controllers':{'controller.render.h380':{
        'geometry':'Geometry.default','materials':[{'*':'Material.default'}],'textures':['Texture.default']}}})
    def cube(box,key=None,faces=()):
        x,y,z,X,Y,Z,c=box
        i=palette.index(c)
        flat={'uv':[8*(i%16)+3,8*(i//16)+3],'uv_size':[2,2]}
        return {'origin':[round(n*16,5) for n in [x,y,-Z]],
                'size':[round(n*16,5) for n in [X-x,Y-y,Z-z]],
                'uv':{k:signs[key] if k in faces else flat for k in ['north','east','south','west','up','down']}}
    def translate(box,x=0,z=0,flip=False):
        a,b,c,d,e,f,col=box
        return [(-d if flip else a)+x,b,c+z,(-a if flip else d)+x,e,f+z,col]
    animated={}
    ids={}
    for name,boxes in models.items():
        hall=name in stations
        is_stop=name.startswith('stop_')
        is_train=name.split('_')[-1] in ['coach','head','pantograph']
        source=json.loads((bp/('deck.json' if is_stop or hall else name+'.json')).read_bytes())
        definition=source['minecraft:entity']['description']
        definition['identifier']='h380:'+name
        if is_stop or is_train:
            definition['properties']={'h380:opening':{'type':'float','range':[0.0,1.0],'default':0.0,'client_sync':True}}
        if is_stop:
            source['minecraft:entity']['components']['minecraft:type_family']['family']=['h380','h380_stop','inanimate']
        (bp/(name+'.json')).write_text(json.dumps(source,indent=2)+'\n')
        if name in ['stop_a4','stop_a5']:
            cut=[]
            for x,y,z,X,Y,Z,c in boxes:
                if name=='stop_a5' and Y<0 and z<0:continue
                if x>7.72 and y<2.32:
                    if name=='stop_a4':z=max(z,-8.75)
                    else:Z=min(Z,8.75)
                if z<Z:cut.append([x,y,z,X,Y,Z,c])
            boxes=cut
        cubes=[cube(b,'glass',['north','south','east','west','up','down'])
               if hall and b[-1] in GLAZING else cube(b) for b in boxes]
        road=name in ('deck','pillar','tc_track')
        if name in ('deck','pillar'):
            way(cubes,cube,0,-4,8,True)
        if name=='tc_track':
            for lane in [-5,-10,-15]:way(cubes,cube,lane,-102,204,False)
        if name in mobile_heads:cubes.extend(mobile_heads[name])
        if hall:
            j=stations.index(name)
            for key,x,y,z,w,h,c,side,dist in halls.signs:
                if section(x)!=j:continue
                x-=origin[j]
                if abs(side)==2:
                    cubes.append(cube([x-h/2,y-.004,z-w/2,x+h/2,y,z+w/2,'102f4c'],
                                      key+('L' if side>0 else 'R'),['up']))
                    continue
                u,v=(.006,w*.5) if side else (w*.5,.127)
                # A common slab is used for two-faced signs so no box is
                # embedded behind the old signboard's steel frame.
                cubes.append(cube([x-u,y-h*.5,z-v,x+u,y+h*.5,z+v,'102f4c'],key,['east','west'] if side else ['north','south']))
        bones=[{'name':'body','pivot':[0,0,0],'cubes':cubes}]
        animations={}
        def add(bone,items,pos):
            bones.append({'name':bone,'pivot':[0,0,0],'cubes':[cube(b) for b in items]})
            animations[bone]={'position':pos}
        q="query.property('h380:opening')"
        if is_stop:
            letter=name[-2].upper()
            num=int(name[-1])
            if letter=='B':
                for side in [-1,1]:
                    t=side*6.375
                    cubes.append(cube([5.858,1.46,t-.245,6.328,5.168,t+.245,'125084']))
            cubes.append(cube([1.969,1.65,-10.42,1.971,3.19,10.42,'637c8d'],'glass',['east','west']))
            if letter=='B':
                cubes.append(cube([3.28,3.504,-.121,6.28,4.32,.121,'102f4c'],letter,['north','south']))
                cubes.append(cube([2.61,3.584,-.124,3.091,4.21,.124,'125084'],'one',['north','south']))
            cubes.append(cube([7.489,2.427,-1.63,7.665,3.25,1.63,'102f4c'],letter,['east','west']))
            cubes.append(cube([3.03,3.606,8.546,5.54,4.038,8.694,'114443'],'exit',['north','south']))
            for d,tag in [(-1,'n'),(1,'p')]:
                if (num==8 and d<0) or (num==1 and d>0):continue
                z=d*11.18
                cubes.append(cube([1.896,3.42,z-.426,2.08,3.65,z+.426,'102f4c'],'car'+str(num),['east','west']))
                if letter=='B':cubes.append(cube([3.4,1.134,z-.114,3.72,1.141,z+.114,'125084'],'n'+str(num),['up']))
                for sign,part in [(-1,'L'),(1,'R')]:
                    add('gate'+tag+part,[translate(b,z=z) for b in kit['gate'+part]],[0,0,f'{-sign*11.984} * {q}'])
                    u=z+.37*sign
                    bones[-1]['cubes'].append(cube([1.867,1.65,u-.329,1.869,3.12,u+.329,'637c8d'],'glass',['east','west']))
            for state,col in enumerate(['e85640','f5bb38','26f6a1']):
                indicators=[]
                for d in [-1,1]:
                    if num==8 and d<0 or num==1 and d>0:continue
                    for side in [-1,1]:
                        z=d*11.18+side*.623
                        indicators.append([1.89,3.51,z-.105,2.09,3.61,z+.105,col])
                add('lamp'+str(state),indicators,[0,0,0])
                animations['lamp'+str(state)]={'scale':f'({q} < 0.001 ? 0 : ({q} > 0.999 ? 2 : 1)) == {state} ? 1.0 : 0.0'}
        if is_train:
            head=name.endswith('_head')
            for side in [-1,1]:
                cubes.append(cube(translate([1.637,1.961,-10.24,1.639,2.867,2.8 if head else 10.24,'637c8d'],flip=side<0),'windows',['east','west']))
            if head:
                for side in [-1,1]:
                    cubes.append(cube(translate([1.656,3.064,-2.914,1.671,3.307,-.657,'e9eff1'],flip=side<0),'brand',['east','west']))
                    cubes.append(cube(translate([1.661,1.269,-3.537,1.676,1.481,-2.121,'e9eff1'],flip=side<0),'type'+name[0].upper(),['east','west']))
            for d,tag in [(-1,'n'),(1,'p')]:
                if head and d>0:continue
                for side,letter in [(-1,'l'),(1,'r')]:
                    parts=[translate(b,z=11.18*d,flip=side<0) for b in kit['doorL']+kit['doorR']]
                    # Script sends signed opening to select the platform-facing side on mirrored cars.
                    v=f"math.clamp({float(side)} * query.property('h380:opening'),0.0,1.0)"
                    add('leaf'+tag+letter,parts,[f"{side*1.744} * math.min(1.0, {v}/0.16)",0,f"{d*20.352} * math.max(0.0,({v}-0.16)/0.84)"])
            definition['properties']['h380:opening']['range']=[-1.0,1.0]
            (bp/(name+'.json')).write_text(json.dumps(source,indent=2)+'\n')
        mesh=ids.setdefault(json.dumps(bones),name)
        identifier='geometry.h380.'+mesh
        if mesh==name:
            desc={'identifier':identifier,'texture_width':1024,'texture_height':1024 if road else 512,
                  'visible_bounds_width':236 if hall else 32,'visible_bounds_height':68 if name=='pillar' or hall else 20,
                  'visible_bounds_offset':[0,-26 if name=='pillar' else 0,0]}
            write('models/entity/'+mesh+'.geo.json',{'format_version':'1.12.0','minecraft:geometry':[
                {'description':desc,'bones':bones}]})
        desc={'identifier':'h380:'+name,'materials':{'default':'entity_alphablend' if is_train or is_stop or hall else 'entity_alphatest'},'textures':{'default':'textures/entity/rail'},
              'geometry':{'default':identifier},'render_controllers':['controller.render.h380']}
        if road:desc['textures']['default']='textures/entity/track'
        if name in mobile_heads:desc['textures']['default']='textures/entity/cab_'+name[0]
        if animations:
            anim_id='animation.h380.'+mesh
            animated[anim_id]={'loop':True,'bones':animations}
            desc.update({'animations':{'doors':anim_id},'scripts':{'animate':['doors']}})
        write('entity/'+name+'.entity.json',{'format_version':'1.10.0','minecraft:client_entity':{'description':desc}})
    write('animations/doors.animation.json',{'format_version':'1.8.0','animations':animated})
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
