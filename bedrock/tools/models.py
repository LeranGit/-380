"""Convert metre boxes to Bedrock geometry in sixteenths. Uses Pillow and Noto Sans CJK to bake text."""
from pathlib import Path
import json, struct, zlib

PACK=Path(__file__).resolve().parents[1]
RP=PACK/'RP'
FABRIC_TOP=512
CABIN_TOP=1536
VEHICLE_HEIGHT=2048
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


def carriage_atlas(base,signs,upholstery):
    """Use the same UV layout on cabs and saloons. Keep the station atlas untouched."""
    import os
    from PIL import ImageDraw,ImageFont
    img=base.copy()
    draw=ImageDraw.Draw(img)
    # Below the palette, clear of the transparent swatches at x < 10.
    draw.rectangle((13,193,127,217),'#102432')
    font=ImageFont.truetype(os.environ.get('H380_FONT','/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc'),16,index=2)
    draw.text((70,204),'自动感应门',font=font,anchor='mm',fill='#faf9ec')
    signs['auto']={'uv':[15,195],'uv_size':[110,20]}
    # The direction arrow is modelled on the moving panel. Leave the centre
    # of the frosted strip blank so both sides of the arrow remain legible.
    draw.rectangle((13,219,103,240),'#dce6e9')
    draw.rectangle((13,229,103,230),'#214f9a')
    for x in range(18,102,5):
        if abs(x-58)>12:draw.rectangle((x,224,x+1,225),'#819ab2')
    signs['safety']={'uv':[16,221],'uv_size':[86,10]}
    # Rolled stainless tread with darker expansion joints on the two ends.
    draw.rectangle((13,241,103,255),'#697d89')
    for x in range(16,102,4):
        draw.line((x,243,x,253),fill='#b0c4ca',width=2)
    signs['tread']={'uv':[16,242],'uv_size':[84,12]}
    img.paste((0,0,0,0),(106,220,128,255))
    signs['clear']={'uv':[111,225],'uv_size':[5,5]}
    # Dedicated vehicle-only swatches, clear of the cab projection masks.
    # Updating seat trims must not renumber any station or track UVs.
    for color,(x,y) in upholstery.items():
        img.paste('#'+color,(x,y,x+8,y+8))
    img.save(RP/'textures/entity/carriage.png')
    return img


def cabin_atlas(assets):
    """Import the shared metre boxes and reserve only the last 16 rows for their trim."""
    from PIL import Image
    sheet=Image.open(assets/'textures/cabin.png').convert('RGBA')
    assert sheet.size==(1024,VEHICLE_HEIGHT-CABIN_TOP)
    groups={'end':[],'wash':[],'water':[],'head':[],'coach':[]}
    colors=set()
    for line in (assets/'cabin.txt').read_text(encoding='utf-8').splitlines():
        if not line.strip() or line.lstrip().startswith('#'):continue
        kind,x,y,z,X,Y,Z,color,face,u,v,w,h=line.split()
        box=list(map(float,(x,y,z,X,Y,Z)))
        assert all(box[i]<box[i+3] for i in range(3)),line
        assert face in ('north','south','east','west','up','down','none'),line
        u,v,w,h=map(int,(u,v,w,h))
        if face!='none':
            assert w and h and 0<=min(u,u+w)<=max(u,u+w)<=1024,line
            assert 0<=min(v,v+h)<=max(v,v+h)<=496,line
        groups[kind].append((box+[color],face,u,v+CABIN_TOP,w,h))
        colors.add(color)
    assert all(groups.values()) and len(colors)<=256
    swatches={}
    for i,color in enumerate(sorted(colors)):
        x,y=1016-i%128*8,504-i//128*8
        sheet.paste('#'+color,(x,y,x+8,y+8))
        swatches[color]=(x,y+CABIN_TOP)
    return sheet,groups,swatches


def cabin_parts(parts,cube,colors,turn=False):
    # In local metres the north and west faces are at min Z and min X.
    # The mesh negates Z and Bedrock locates the east face at min mesh X.
    # Turning a car 180 degrees therefore cancels both horizontal swaps.
    opposite={'north':'south','south':'north','west':'east','east':'west'}
    result=[]
    for box,face,u,v,w,h in parts:
        if turn:
            x,y,z,X,Y,Z,col=box
            box=[-X,y,-Z,-x,Y,-z,col]
            if face in ('up','down'):u,v,w,h=u+w,v+h,-w,-h
        else:
            face=opposite.get(face,face)
        element=cube(box,colors=colors)
        if face!='none':
            element['uv'][face]={'uv':[u,v],'uv_size':[w,h]}
        result.append(element)
    return result


def gangway(d,cube,cubes,bones,animations):
    """One end in local metres. The matching half belongs to the next car."""
    end='front' if d>0 else 'back'
    opening=f"query.property('h380:gang_{end}')"
    def part(x,y,z,X,Y,Z,col,key=None,faces=('north','south'),side=1):
        x,X=sorted((x*side,X*side))
        z,Z=sorted((z*d,Z*d))
        return cube([x,y,z,X,Y,Z,col],key,faces if key else ())
    def pair(*args):
        for side in (-1,1):cubes.append(part(*args,side=side))
    def across(w,y,z,Y,Z,*args):
        cubes.append(part(-w,y,z,w,Y,Z,*args))
    def moving(name,items,transform):
        name='gang_'+end+'_'+name
        bones.append({'name':name,'pivot':[0,0,0],'cubes':items})
        animations[name]=transform

    # The pocket in the existing partition runs from 8.345 m to 8.409 m.
    # All leaf details stay within it, including when fully retracted.
    # One 920 mm panel disappears into the left jamb when seen from the
    # saloon. Mirror the travel AND the arrow for the opposite end.
    def leaf(*args):return part(*args,side=d)
    panel=[
        leaf(-.46,1.12,8.349,-.448,2.84,8.391,'171e26'),
        leaf(-.448,1.12,8.352,.46,1.485,8.388,'e1edec'),
        leaf(-.448,1.12,8.348,.46,1.197,8.392,'b5c6ce'),
        leaf(-.448,1.485,8.352,-.418,2.84,8.388,'283e51'),
        leaf(.418,1.485,8.352,.46,2.84,8.388,'283e51'),
        leaf(-.418,1.485,8.353,.418,1.509,8.387,'283e51'),
        leaf(-.418,2.772,8.353,.418,2.84,8.387,'283e51'),
        leaf(-.418,1.509,8.366,.418,2.772,8.374,'637c8d','glass'),
        leaf(-.418,2.085,8.362,.418,2.17,8.378,'637c8d','safety'),
        leaf(-.083,2.124,8.358,.036,2.14,8.382,'214f9a')
    ]
    for k in range(5):
        x=.036+.01*k
        h=.03-.005*k
        panel.append(leaf(x,2.132-h,8.358,x+.01,2.132+h,8.382,'214f9a'))
    moving('panel',panel,{'position':[f'{d*15.04} * {opening}',0,0]})

    # Bidirectional sensor, full-width lintel, status ribbons on both sides.
    across(.46,2.844,8.309,3.089,8.445,'d3dee4')
    across(.677,2.926,8.445,3.187,8.494,'102432')
    across(.535,2.951,8.237,3.153,8.501,'102432','auto')
    across(.178,2.848,8.266,2.919,8.484,'25303b')
    across(.058,2.861,8.26,2.899,8.49,'637c8d')
    pair(.21,2.867,8.295,.445,2.896,8.456,'283e51')
    for name,col,condition in [('moving','f5bb38',f'{opening} > 0.001 && {opening} < 0.999'),
                               ('open','26f6a1',f'{opening} >= 0.999')]:
        moving(name,[part(.213,2.869,8.289,.442,2.894,8.462,col,side=s) for s in (-1,1)],
               {'scale':f'({condition}) ? 1.0 : 0.0'})

    # Shared vestibule finish; keep the threshold and the exterior sleeves underneath.
    across(.48,1.11,8.257,1.12,8.501,'91a5b3','tread',('up',))
    across(.491,1.068,12.212,1.12,12.75,'91a5b3','tread',('up',))
    across(1.322,.863,12.55,1.068,12.75,'354450')
    pair(.492,1.068,12.55,1.212,3.103,12.75,'171e26')
    across(1.212,3.103,12.55,3.326,12.75,'171e26')
    for z in (12.565,12.629,12.693):
        pair(.55,.954,z,1.291,3.081,z+.034,'354450')
        across(1.291,3.145,z,3.365,z+.034,'354450')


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
    cars=set(models)
    train_colors={box[-1] for car in cars for box in models[car]}
    train_colors.update(['aeb2b2','727679','d6d5cf','535b64','b1b4b0','e2ded7','faf9ec','d69144'])
    from led_controller import make_info
    from trays import add_trays
    # Invisible carrier for aisle movement. The rider can turn without rotating the car.
    models['walker']=[[-.01,0,-.01,.01,.02,.01,'102432']]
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
    from station import line_panels
    custom=line_panels()
    # Freeze existing palette indices so a new concrete colour never changes the cab UVs.
    base=(PACK/'tools/palette.txt').read_text().splitlines()
    common=[boxes for name,boxes in models.items() if name not in cars]
    palette=base+sorted(({b[-1] for boxes in common+list(kit.values()) for b in boxes}|
                   {'26f6a1','f5bb38','e85640','102f4c', '172736','818383','afaca6','b6b2a7','4b4642','504944','554f48','5e443a','7a5140','c4c7c7'})-set(base))
    assert len(palette)<384
    upholstery={color:(896+(i%16)*8,384+(i//16)*8)
                for i,color in enumerate(sorted(train_colors-set(palette)))}
    assert len(upholstery)<=256
    swatches={col:(i%16*8,i//16*8) for i,col in enumerate(palette)}
    swatches.update(upholstery)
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
    from posters import mobile_atlas, mobile_faces
    mobile_atlas(full,PACK.parent/'src/main/resources/assets/harmony380')
    full.save(RP/'textures/entity/track.png')
    # Reuse geometry and replace the atlas for each destination. All three
    # structures share UVs and elevator animations, but have distinct signs.
    from PIL import ImageDraw,ImageFont
    for station,code in enumerate(['sc','td','aq']):
        rail=img.copy()
        def repaint(key,source,fg='ffffff',bg='102f4c'):
            x,y=signs[key]['uv']
            w,h=signs[key]['uv_size']
            rail.paste('#'+bg,(x-1,y-1,x+w+1,y+h+1))
            mask=custom[source] if source in custom else Image.new('L',(w,h))
            if source not in custom:
                d=ImageDraw.Draw(mask)
                size=min(h-2,int((w-1)/len(source)))
                d.text((w/2,h/2),source,font=ImageFont.truetype('/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc',size,index=2),anchor='mm',fill=255)
            rail.paste('#'+fg,(x,y,x+w,y+h),mask.resize((w,h)))
        repaint('A','station'+str(station))
        if station!=1:
            for k in ['tcName','tcroof','tcwall','tcins','tcback','tcHallAqua','tcHallBlue','tchelp','tcverseL','tcverseR']:
                fg,bg={'tcroof':('db2233','e0e9ec'),'tcwall':('ffffff','275570'),'tcins':('ffce9d','392827')}.get(k,('ffffff','154f73' if station==2 else '20564d'))
                repaint(k,'line'+str(station)+k,fg,bg)
        for key,word in [('tcTrain','舒城东 ↔ 安庆西'),('tcTrain2','舒城东 ↔ 安庆西'),('tcTime','tcCars'),('tcTrial','C3801'),('tcPhoto','C3802'),('tcBoard','请看门灯'),('tcOct','请看门灯'),('tcDemo','tcBlue'),('tcHallRoute','舒城东  桐城东  安庆西'),('tcHallP1','双线往返')]:
            repaint(key,word)
        rail.save(RP/('textures/entity/'+code+'.png'))
        roadtex=full.copy();roadtex.paste(rail)
        roadtex.save(RP/('textures/entity/'+code+'_track.png'))
    from upholstery import fabric_uv,INDEX
    assets=PACK.parent/'src/main/resources/assets/harmony380'
    seats=Image.open(assets/'textures/seats.png').convert('RGBA')
    assert seats.size==(1024,CABIN_TOP-FABRIC_TOP)
    details,interior,trim=cabin_atlas(assets)
    carriage=carriage_atlas(img,signs,upholstery)
    mobile_heads={k.lower()+'_head':mobile(k,carriage,RP) for k in 'ABCD'}
    # Keep the original 512 rows of cab UVs, glazing and labels unscaled.
    # Add the common Java seat textures below, after painting all four noses.
    for sheet in ['carriage','cab_a','cab_b','cab_c','cab_d']:
        path=RP/'textures/entity'/(sheet+'.png')
        atlas=Image.new('RGBA',(1024,VEHICLE_HEIGHT))
        with Image.open(path) as top:
            assert top.size==(1024,FABRIC_TOP)
            atlas.paste(top)
        atlas.paste(seats,(0,FABRIC_TOP))
        atlas.paste(details,(0,CABIN_TOP))
        atlas.save(path)
    write('render_controllers/rail.json',{'format_version':'1.8.0','render_controllers':{'controller.render.h380_info':make_info(write),'controller.render.h380':{
        'geometry':'Geometry.default','materials':[{'*':'Material.default'}],'textures':['Texture.default']}}})
    def cube(box,key=None,faces=(),colors=swatches):
        x,y,z,X,Y,Z,c=box
        u,v=colors[c]
        flat={'uv':[u+3,v+3],'uv_size':[2,2]}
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
        template='deck' if is_stop or hall else 'a_head' if name=='walker' else name
        source=json.loads((bp/(template+'.json')).read_bytes())
        definition=source['minecraft:entity']['description']
        definition['identifier']='h380:'+name
        if name=='walker':
            definition.pop('properties',None)
            components=source['minecraft:entity']['components']
            components['minecraft:type_family']['family']=['h380','h380_train','h380_walker','inanimate']
            components['minecraft:rideable']['seats']=[{'position':[0,.93,0]}]
        if is_stop or is_train:
            definition['properties']={'h380:opening':{'type':'float','range':[0.0,1.0],'default':0.0,'client_sync':True}}
        if name=='tc_hall':
            definition['properties']={'h380:'+key:{'type':'float','range':[0.0,1.0],'default':0.0,'client_sync':True}
                for key in ('l_level','l_door','r_level','r_door','alarm')}
        if is_train and name.endswith('_coach'):
            ride=json.loads((bp/'a_head.json').read_bytes())['minecraft:entity']['components']['minecraft:rideable']
            ride['seats']=[{'position':[-.815,.93,.47]}]
            source['minecraft:entity']['components']['minecraft:rideable']=ride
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
        if is_train:
            # Use the same seat atlas as Java. Split the lower cushion at
            # its seams so the wings wrap forward without tiling the fabric.
            pieces=[]
            for box,base in zip(boxes,cubes):
                if box[6] not in INDEX:
                    pieces.append(base)
                    continue
                x,y,z,X,Y,Z,tag=box
                k=INDEX[tag][1]
                row_z=z-(.119,.114,.080,.098)[k]
                cuts=(0,.15,.85,1) if k==1 else (0,1)
                for left,right in zip(cuts,cuts[1:]):
                    bolster=.026 if k==1 and (left==0 or right==1) else 0
                    element=cube([x+(X-x)*left,y,z,x+(X-x)*right,Y,Z+bolster,tag])
                    if k:
                        element['pivot']=[round((x+X)*8,5),31.2,round(-(row_z+.18)*16,5)]
                        element['rotation']=[-4,0,0]
                    for face,(u,v,w,h) in fabric_uv(box).items():
                        if face not in ('east','west'):
                            u+=w*(1-right if face=='south' else left)
                            w*=right-left
                        assert 0<=u<=1024 and 0<=u+w<=1024 and 0<=v<=1024 and 0<=v+h<=1024
                        element['uv'][face]={'uv':[round(u,4),v+FABRIC_TOP],'uv_size':[round(w,4),h]}
                    pieces.append(element)
            cubes=pieces
        if name=='walker':
            cubes=[cube(boxes[0],'clear',['north','south','east','west','up','down'])]
        road=name in ('deck','pillar','tc_track')
        if name in ('deck','pillar'):
            way(cubes,cube,0,-4,8,True)
        if name=='tc_track':
            for lane in [-5,-10,-15]:way(cubes,cube,lane,-102,204,False)
        if name in mobile_heads:cubes.extend(mobile_heads[name])
        if hall:
            j=stations.index(name)
            cubes.extend(mobile_faces(halls,cube,section,j,origin[j]))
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
        if name=='tc_hall':
            # tc_hall is anchored at X=54, local +Z is mesh -Z.
            # Move the two cars and all door leaves independently of the hall.
            for side,z in [('l',5.5),('r',-5.5)]:
                def part(x,y,a,X,Y,A,col):
                    return [x-54,y+1.11,z+a,X-54,Y+1.11,z+A,col]
                l=f"query.property('h380:{side}_level')"
                d=f"query.property('h380:{side}_door')"
                rise=f'120.0 * {l}'
                frame=[part(41.49,-.14,-1.52,44.47,.002,1.52,'9cabb4'),
                       part(41.49,2.67,-1.52,44.47,2.82,1.52,'e5ebec'),
                       part(41.49,.002,-1.52,41.58,2.67,1.52,'9cabb4'),
                       part(41.94,2.644,-.78,44.1,2.669,.78,'fff9dd'),
                       part(44.47,2.54,-1.52,44.53,2.67,1.52,'2c3947')]
                for a in (-1.52,1.43):
                    frame.append(part(41.58,0,a,44.47,2.67,a+.09,'e5ebec'))
                for a in (-1.52,.94):
                    frame.append(part(44.47,0,a,44.53,2.54,a+.58,'9cabb4'))
                add(side+'_cab',frame,[0,rise,0])
                for sign,tag in [(-1,'a'),(1,'b')]:
                    lo,hi=sorted([0,sign*.94])
                    slide=f'{-sign*15.04} * {d}'
                    add(side+'_leaf_'+tag,[part(44.47,0,lo,44.53,2.54,hi,'9cabb4'),
                        part(44.459,.07,lo+.022,44.47,2.512,hi-.022,'e5ebec')],[0,rise,slide])
                    for offset,level,test in [(0,'lower','< 0.001'),(7.5,'upper','> 0.999')]:
                        add(side+'_'+level+'_'+tag,[part(44.66,offset,lo,44.74,offset+2.54,hi,'2c3947'),
                            part(44.74,offset+.02,lo+.018,44.75,offset+2.515,hi-.018,'9cabb4'),
                            part(44.75,offset+1,lo+.08,44.76,offset+2.21,hi-.08,'7199ac')],
                            [0,0,f'{l} {test} ? {slide} : 0.0'])
            add('scan_alarm',[[16.88,3.908,-.52,16.902,4.011,.52,'e85640'],
                              [16.8,1.15,-1.58,16.84,3.618,-1.39,'e85640'],
                              [16.8,1.15,1.39,16.84,3.618,1.58,'e85640']],[0,0,0])
            animations['scan_alarm']={'scale':"query.property('h380:alarm')"}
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
            add_trays(head,cube,cubes,bones,animations)
            definition['properties']['h380:tray']={'type':'float','range':[0,1],'default':0,'client_sync':True}
            definition['properties']['h380:panel']={'type':'int','range':[0,69631],'default':4,'client_sync':True}
            cubes.extend(cabin_parts(interior['head' if head else 'coach'],cube,trim))
            # The dispenser belongs to the high-mileage end of cars 08..02.
            # Cars 08..05 run with a 180-degree local yaw, including at rest.
            car="query.property('h380:car')"
            for end,turn,test in [('back',True,f'{car} >= 5'),('front',False,f'{car} >= 2 && {car} <= 4')]:
                if head and not turn:continue
                cubes.extend(cabin_parts(interior['end'],cube,trim,turn))
                tag='water_'+end
                items=cabin_parts(interior['water'],cube,trim,turn)
                bones.append({'name':tag,'pivot':[0,0,0],'cubes':items})
                animations[tag]={'scale':f'({test}) ? 1.0 : 0.0'}
                wash='wash_'+end
                bones.append({'name':wash,'pivot':[0,0,0],'cubes':cabin_parts(interior['wash'],cube,trim,turn)})
                animations[wash]={'scale':f'({test}) ? 0.0 : 1.0'}
            for side in [-1,1]:
                cubes.append(cube(translate([1.637,1.961,-8.45,1.639,2.867,2.8 if head else 8.45,'637c8d'],flip=side<0),'windows',['east','west']))
            if head:
                for side in [-1,1]:
                    cubes.append(cube(translate([1.656,3.064,-2.914,1.671,3.307,-.657,'e9eff1'],flip=side<0),'brand',['east','west']))
                    cubes.append(cube(translate([1.661,1.269,-3.537,1.676,1.481,-2.121,'e9eff1'],flip=side<0),'type'+name[0].upper(),['east','west']))
            for d,tag in [(-1,'n'),(1,'p')]:
                if head and d>0:continue
                gangway(d,cube,cubes,bones,animations)
                for side,letter in [(-1,'l'),(1,'r')]:
                    parts=[translate(b,z=11.18*d,flip=side<0) for b in kit['doorL']+kit['doorR']]
                    # Script sends signed opening to select the platform-facing side on mirrored cars.
                    v=f"math.clamp({float(side)} * query.property('h380:opening'),0.0,1.0)"
                    add('leaf'+tag+letter,parts,[f"{side*1.744} * math.min(1.0, {v}/0.16)",0,f"{d*20.352} * math.max(0.0,({v}-0.16)/0.84)"])
            definition['properties']['h380:opening']['range']=[-1.0,1.0]
            for end in ('front','back'):
                definition['properties']['h380:gang_'+end]={'type':'float','range':[0.0,1.0],'default':0.0,'client_sync':True}
            definition['properties']['h380:car']={'type':'int','range':[1,8],'default':1,'client_sync':True}
            # Each physical car keeps its own number when the line reverses.
            for n in range(1,9):
                tag='coach_number_'+str(n)
                plaques=[]
                for d in ([-1] if head else [-1,1]):
                    z,Z=sorted([d*8.335,d*8.419])
                    plaques.append(cube([.556,2.54,z,1.236,2.721,Z,'102f4c'],'car'+str(n),['north','south']))
                bones.append({'name':tag,'pivot':[0,0,0],'cubes':plaques})
                animations[tag]={'scale':f"query.property('h380:car') == {n} ? 1.0 : 0.0"}
            (bp/(name+'.json')).write_text(json.dumps(source,indent=2)+'\n')
        mesh=ids.setdefault(json.dumps(bones),name)
        identifier='geometry.h380.'+mesh
        if mesh==name:
            height=VEHICLE_HEIGHT if is_train or name=='walker' else 1024 if road or hall else 512
            desc={'identifier':identifier,'texture_width':1024,'texture_height':height,
                  'visible_bounds_width':236 if hall else 32,'visible_bounds_height':68 if name=='pillar' or hall else 20,
                  'visible_bounds_offset':[0,-26 if name=='pillar' else 0,0]}
            write('models/entity/'+mesh+'.geo.json',{'format_version':'1.12.0','minecraft:geometry':[
                {'description':desc,'bones':bones}]})
        desc={'identifier':'h380:'+name,'materials':{'default':'entity_alphablend' if is_train or is_stop or hall else 'entity_alphatest'},'textures':{'default':'textures/entity/rail'},
              'geometry':{'default':identifier},'render_controllers':['controller.render.h380']}
        if road or hall:desc['textures']['default']='textures/entity/track'
        if is_train or name=='walker':desc['textures']['default']='textures/entity/carriage'
        if is_train:
            desc['textures']['info']='textures/entity/passenger_info'
            desc['geometry']['info']='geometry.h380.info_'+('head' if head else 'coach')
            desc['render_controllers'].append('controller.render.h380_info')
        if name in mobile_heads:desc['textures']['default']='textures/entity/cab_'+name[0]
        if animations:
            anim_id='animation.h380.'+mesh
            animated[anim_id]={'loop':True,'bones':animations}
            desc.update({'animations':{'doors':anim_id},'scripts':{'animate':['doors']}})
        write('entity/'+name+'.entity.json',{'format_version':'1.10.0','minecraft:client_entity':{'description':desc}})
    write('animations/doors.animation.json',{'format_version':'1.8.0','animations':animated})
    # Two continuous rails are streamed separately. The opposite island already
    # contains stairs and a roof, so it receives only the edge and sliding doors.
    import copy
    def clone(old,new,texture,geometry=None):
        src=json.loads((bp/(old+'.json')).read_text())
        src['minecraft:entity']['description']['identifier']='h380:'+new
        (bp/(new+'.json')).write_text(json.dumps(src,indent=2)+'\n')
        y=json.loads((RP/'entity'/(old+'.entity.json')).read_text())
        d=y['minecraft:client_entity']['description']
        d['identifier']='h380:'+new;d['textures']['default']='textures/entity/'+texture
        if geometry:d['geometry']['default']='geometry.h380.'+geometry
        write('entity/'+new+'.entity.json',y)
    geo=json.loads((RP/'models/entity/tc_track.geo.json').read_text())
    a=geo['minecraft:geometry'][0]
    a['description']['identifier']='geometry.h380.pair_track'
    prior=a['bones'][0]['cubes']
    # The generator emits body, then three decorative railways, then wayfinding.
    rails=[];way(rails,cube,-5,-102,204,False)
    count=len(models['tc_track'])
    a['bones'][0]['cubes']=prior[:count]+prior[count+3*len(rails):]
    write('models/entity/pair_track.geo.json',geo)
    for code,letter in zip(['sc','td','aq'],'snx'):
        for part in ['track','hall','square']:
            clone('tc_'+part,code+'_'+part,code+'_track','pair_track' if part=='track' else None)
        for j in range(1,9):clone('stop_a'+str(j),'stop_'+letter+str(j),code)
    for j in range(1,9):
        old='stop_a'+str(j);new='stop_i'+str(j)
        clone(old,new,'td',new)
        geo=json.loads((RP/('models/entity/'+old+'.geo.json')).read_text())
        a=geo['minecraft:geometry'][0];a['description']['identifier']='geometry.h380.'+new
        a['bones'][0]['cubes']=[c for c in a['bones'][0]['cubes'] if
            c['origin'][0]>=1.67*16 and c['origin'][0]+c['size'][0]<=2.10*16 and c['origin'][1]>=16 and c['origin'][1]+c['size'][1]<60]
        write('models/entity/'+new+'.geo.json',geo)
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
    print('Bedrock models:',len(models),'entities,',len(ids),'unique meshes,',len(swatches),'colours')
if __name__=='__main__':main()
