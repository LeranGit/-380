"""Check pack references, assemble deterministic BP + RP packs and read both back."""
from pathlib import Path
from io import BytesIO
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
from hashlib import sha256
from struct import unpack
import json,sys,uuid

BASE=Path(__file__).resolve().parents[1]
def read(path):return json.loads(path.read_bytes())
def archive(items):
    out=BytesIO()
    with ZipFile(out,'w') as z:
        for name,data in sorted(items):
            z.writestr(ZipInfo(name),data,compress_type=ZIP_DEFLATED)
    raw=out.getvalue()
    with ZipFile(BytesIO(raw)) as z:
        assert z.testzip() is None and len(z.namelist())==len(items)
        for name,data in items:assert z.read(name)==data
    return raw

def check_cabin(ident,bones,animation):
    """Verify that each joint has one dispenser, clear of both entrance and aisle."""
    head=ident.endswith('_head')
    car="query.property('h380:car')"
    rules={'water_back':f'{car} >= 5'}
    if not head:rules['water_front']=f'{car} >= 2 && {car} <= 4'
    assert {k for k in bones if k.startswith('water_')}==set(rules)
    for name,rule in rules.items():
        assert animation[name]=={'scale':f'({rule}) ? 1.0 : 0.0'}
        turn=name=='water_back'
        other=name.replace('water','wash')
        assert animation[other]=={'scale':f'({rule}) ? 0.0 : 1.0'}
        assert all(abs(p['origin'][0]+p['size'][0]*.5)-p['size'][0]*.5 > .46*16 for p in bones[other])
        front='west' if turn else 'east'
        assert any(p['uv'][front]['uv'][1]<2032 for p in bones[name]),(ident,name,'missing fascia')
        for p in bones[name]:
            x,y,z=(v/16 for v in p['origin'])
            w,h,t=(v/16 for v in p['size'])
            # Convert both local orientations to the same physical coordinates.
            x,z=(-x-w,z) if turn else (x,-z-t)
            assert .48<x<x+w<1.55 and 8.43<z<z+t<10.50,(ident,name,'door overlap',p)
            assert all(uv['uv'][1]>=1536 for uv in p['uv'].values())
    details=[face for name,parts in bones.items() if name in rules or name=='body'
             for p in parts for face in p['uv'].values() if face['uv'][1]>=1536]
    assert len(details)>sum(len(bones[name])*6 for name in rules),(ident,'missing cabin fittings')
    for uv in details:
        x,y=uv['uv']
        w,h=uv['uv_size']
        assert w and h and 0<=min(x,x+w)<=max(x,x+w)<=1024
        assert 1536<=min(y,y+h)<=max(y,y+h)<=2048

def check_gangways(ident,properties,geo,animation):
    """The script, rendered apertures and movement bounds must agree in local metres."""
    bones={bone['name']:bone['cubes'] for bone in geo['bones']}
    assert len(bones)==len(geo['bones'])
    assert properties['h380:opening']['range']==[-1,1]
    assert properties['h380:car']['range']==[1,8]
    assert all('coach_number_'+str(i) in bones for i in range(1,9))
    assert geo['description']['texture_height']==2048
    check_cabin(ident,bones,animation)
    assert properties['h380:tray']['range']==[0,1] and properties['h380:panel']['range']==[0,69631]
    assert len(bones['tray_leaf'])>=12 and len(bones['tray_latch'])==1
    assert 'h380:tray' in animation['tray_leaf']['rotation'][0] and 'h380:tray' in animation['tray_latch']['rotation'][2]
    seats=[p for p in bones['body'] if any(512<=uv['uv'][1]<1536 for uv in p['uv'].values())]
    # Six fabric pieces per seat, in 9 rows of 4 or 16 rows of 5.
    count=9*4 if ident.endswith('_head') else 16*5
    assert sum(c.get('rotation')==[-4,0,0] and len(c['pivot'])==3 for c in seats)==count*5
    assert len(seats)==6*count,(ident,'missing seat pieces')
    upholstery=[uv for p in seats for uv in p['uv'].values()]
    assert len(upholstery)==6*len(seats)
    col='abcd'.index(ident[5])*256
    row=1024 if ident.endswith('_head') else 512
    for t in upholstery:
        u,v=t['uv']
        w,h=t['uv_size']
        assert col<=u<=col+256 and col<=u+w<=col+256
        assert row<=v<=row+512 and row<=v+h<=row+512
    for end,d in [('front',1),('back',-1)]:
        prop='h380:gang_'+end
        assert properties[prop]=={'type':'float','range':[0,1],'default':0,'client_sync':True}
        prefix='gang_'+end+'_'
        if ident.endswith('_head') and d==1:
            assert not any(name.startswith(prefix) for name in bones)
            continue
        # One uninterrupted glass panel; half open still has one free edge.
        assert {n[len(prefix):] for n in bones if n.startswith(prefix)}=={'panel','moving','open'}
        name=prefix+'panel'
        assert animation[name]['position']==[f"{d*15.04} * query.property('{prop}')",0,0]
        leaf=bones[name]
        edges=[d*(p['origin'][0]+i*p['size'][0])/16 for p in leaf for i in [0,1]]
        assert abs(min(edges)+.46)<1e-5 and abs(max(edges)-.46)<1e-5
        for p in leaf:
            for i in [0,1]:
                z=-d*(p['origin'][2]+i*p['size'][2])/16
                assert 8.345<z<8.409,(ident,end,'outside pocket',z)
        mid=[p for p in leaf if p['origin'][1]<2.45*16<p['origin'][1]+p['size'][1]
             and p['origin'][0]<.40*16 and p['origin'][0]+p['size'][0]>-.40*16]
        assert len(mid)==1 and mid[0]['size'][0]>=.83*16,(ident,end,'divided glass panel')
        assert all(mid[0]['uv'][face]['uv']==[2,216] for face in ('north','south'))
        full=d*float(animation[name]['position'][0].split()[0])/16
        assert 0<min(edges)+full/2<.025 and .46<min(edges)+full<max(edges)+full<1.53
        for lamp in ['moving','open']:assert prop in animation[prefix+lamp]['scale']
        # Bedrock +Z points opposite the source model. Check the walking line,
        # including the transition between the two 12.75 m half-car meshes.
        sill=False
        for c in bones['body']:
            x,y,z=(v/16 for v in c['origin'])
            w,h,t=(v/16 for v in c['size'])
            lo,hi=sorted((-d*z,-d*(z+t)))
            if x<.31 and x+w>-.31 and hi>8.24 and lo<12.75:
                assert y>=2.835 or y+h<=1.123,(ident,end,'blocked aisle',c)
                if x<-.31 and x+w>.31 and abs(hi-12.75)<1e-5 and abs(y+h-1.12)<1e-5:sill=True
        assert sill,(ident,end,'missing gangway floor')

def main():
    from train_shapes import bake
    assert (BASE/'BP/scripts/train-shapes.js').read_text()==bake(), 'Run python3 -B bedrock/tools/train_shapes.py after changing train geometry'
    bp,rp=BASE/'BP',BASE/'RP'
    manifests=[read(d/'manifest.json') for d in (bp,rp)]
    a,b=manifests
    guids=[uuid.UUID(m['uuid']) for manifest in manifests for m in [manifest['header'],*manifest['modules']]]
    assert len(guids)==len(set(guids))
    assert a['dependencies'][0]=={k:b['header'][k] for k in ['uuid','version']}
    assert (bp/a['modules'][1]['entry']).is_file()
    assert {'module_name':'@minecraft/server-ui','version':'2.0.0'} in a['dependencies']
    assert (bp/'scripts/ticket-ui.js').exists() and (bp/'scripts/journey.js').exists()
    for icon in ('search','board','train','gate','pay','back','ticket'):
        assert (rp/'textures/ui/h380'/(icon+'.png')).is_file()
    family={f'h380:{series}_{part}' for series in 'abcd' for part in ('head','coach','pantograph')}
    family.update(['h380:deck','h380:pillar','h380:tc_track','h380:tc_hall','h380:tc_square','h380:walker'])
    family.update(f'h380:stop_{t}{i}' for t in 'ab' for i in range(1,9))
    animations=read(rp/'animations/doors.animation.json')['animations']
    check=set()
    valid_meshes={read(path)['minecraft:geometry'][0]['description']['identifier'] for path in (rp/'models/entity').glob('*.json')}
    controller=read(rp/'render_controllers/rail.json')['render_controllers']
    for p in (bp/'entities').glob('*.json'):
        x=read(p)['minecraft:entity'];ident=x['description']['identifier']
        assert ident=='h380:'+p.stem
        y=read(rp/'entity'/(p.stem+'.entity.json'))['minecraft:client_entity']['description']
        assert y['identifier']==ident and y['geometry']['default'] in valid_meshes
        assert (rp/(y['textures']['default']+'.png')).is_file()
        assert all(ref in controller for ref in y['render_controllers'])
        assert ('minecraft:rideable' in x['components'])==(ident.endswith(('_head','_coach')) or ident=='h380:walker')
        if ident=='h380:walker':
            assert x['components']['minecraft:rideable']['seats']==[{'position':[0,.93,0]}]
            assert x['components']['minecraft:physics']=={'has_gravity':False,'has_collision':False}
            assert y['textures']['default']=='textures/entity/carriage'
        assert 'minecraft:transient' in x['components']
        train=ident.endswith(('_head','_coach','_pantograph'))
        if train or ident=='h380:walker':
            with (rp/(y['textures']['default']+'.png')).open('rb') as image:
                assert unpack('>II',image.read(24)[16:])==(1024,2048),(ident,'wrong carriage atlas size')
        if train:assert 'properties' in x['description']
        if 'properties' in x['description']:
            properties=x['description']['properties']
            assert all(prop['client_sync'] for prop in properties.values())
            if ident.endswith('_hall'):
                assert set(properties)=={'h380:'+k for k in ['l_level','l_door','r_level','r_door','alarm']}
            else:assert 'h380:opening' in properties
            anim=animations[y['animations']['doors']]
            geo=read(rp/'models/entity'/(y['geometry']['default'].split('.')[-1]+'.geo.json'))['minecraft:geometry'][0]
            assert set(anim['bones'])=={b['name'] for b in geo['bones'] if b['name']!='body'}
            if train:
                assert y['geometry']['info'] in valid_meshes
                assert y['render_controllers']==['controller.render.h380','controller.render.h380_info']
                assert (rp/(y['textures']['info']+'.png')).read_bytes()==(BASE.parent/'src/main/resources/assets/harmony380/textures/passenger_info.png').read_bytes()
                check_gangways(ident,properties,geo,anim['bones'])
        check.add(ident)
    family.update('h380:'+s+'_'+part for s in ['sc','td','aq'] for part in ['track','hall','square'])
    family.update('h380:stop_'+s+str(i) for s in 'snxi' for i in range(1,9))
    assert check==family,check^family
    packs=[]
    for d in [bp,rp]:
        entries=[]
        for path in sorted(d.rglob('*')):
            if not path.is_file() or path.suffix not in ['.json','.js','.png','.ogg']:continue
            if path.suffix=='.json':read(path)
            entries.append((path.relative_to(d).as_posix(),path.read_bytes()))
        packs.append(('Harmony380-'+d.name+'.mcpack',archive(entries)))
    with ZipFile(BytesIO(packs[1][1])) as resource:
        sounds=json.loads(resource.read('sounds/sound_definitions.json'))['sound_definitions']
        required=[f'motor_{model}_{mix}_{i:02d}' for model in 'abcd' for mix in ('in','out') for i in range(8)]
        required.extend(f'rolling_{mix}_{i}' for mix in ('in','out') for i in range(3))
        assert len(set(required))==70
        required.extend(['door_open','door_close','pa_sc','pa_tc','pa_aq','pa_smoke'])
        assert set(sounds)=={'h380.'+k for k in required}
        assert {n for n in resource.namelist() if n.endswith('.ogg')}=={'sounds/h380/'+k+'.ogg' for k in required}
        manifest = json.loads((BASE.parent/'art/synthetic-audio.json').read_bytes())['assets']
        for key in required:
            refs=sounds['h380.'+key]['sounds']
            assert refs==['sounds/h380/'+key]
            data = resource.read(refs[0]+'.ogg')
            if not data.startswith(b'OggS') or sha256(data).hexdigest()!=manifest[key]['sha256']:
                raise ValueError('Unknown or modified public sound: '+key)
        print(len(required),'motor, rolling, PA and door audio files verified inside resource pack')
    raw=archive(packs)
    dest=BASE.parent/'build/verified/Harmony380-Bedrock-0.8.8-legacy-synth.mcaddon'
    dest.parent.mkdir(parents=True,exist_ok=True)
    dest.write_bytes(raw)
    print(len(check),'entity pairs validated,',len(raw),'bytes',sha256(raw).hexdigest())
if __name__=='__main__':main()
