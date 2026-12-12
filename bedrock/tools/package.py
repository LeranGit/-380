"""Check pack references, assemble deterministic BP + RP packs and read both back."""
from pathlib import Path
from io import BytesIO
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
from hashlib import sha256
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
def main():
    bp,rp=BASE/'BP',BASE/'RP'
    manifests=[read(d/'manifest.json') for d in (bp,rp)]
    a,b=manifests
    guids=[uuid.UUID(m['uuid']) for manifest in manifests for m in [manifest['header'],*manifest['modules']]]
    assert len(guids)==len(set(guids))
    assert a['dependencies'][0]=={k:b['header'][k] for k in ['uuid','version']}
    assert (bp/a['modules'][1]['entry']).is_file()
    family={f'h380:{series}_{part}' for series in 'abcd' for part in ('head','coach','pantograph')}
    family.update(['h380:deck','h380:pillar','h380:tc_track','h380:tc_hall','h380:tc_square'])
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
        assert ('minecraft:rideable' in x['components'])==ident.endswith('_head')
        assert 'minecraft:transient' in x['components']
        if 'properties' in x['description']:
            assert x['description']['properties']['h380:opening']['client_sync']
            anim=animations[y['animations']['doors']]
            geo=read(rp/'models/entity'/(p.stem+'.geo.json'))['minecraft:geometry'][0]
            assert set(anim['bones'])=={b['name'] for b in geo['bones'] if b['name']!='body'}
        check.add(ident)
    assert check==family
    packs=[]
    for d in [bp,rp]:
        entries=[]
        for path in sorted(d.rglob('*')):
            if not path.is_file() or path.suffix not in ['.json','.js','.png']:continue
            if path.suffix=='.json':read(path)
            entries.append((path.relative_to(d).as_posix(),path.read_bytes()))
        packs.append(('Harmony380-'+d.name+'.mcpack',archive(entries)))
    raw=archive(packs)
    dest=BASE.parent/'downloads/Harmony380-Bedrock-0.3.0-alpha.3.mcaddon'
    dest.parent.mkdir(exist_ok=True)
    dest.write_bytes(raw)
    print(len(check),'entity pairs validated,',len(raw),'bytes',sha256(raw).hexdigest())
if __name__=='__main__':main()
