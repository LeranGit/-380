"""Check the continuous exit screen banks, sight lines and mobile atlas reuse."""
from pathlib import Path
from collections import Counter
import json,sys
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'art'))
from terminal import Terminal,OUT
from posters import encode,rect,RUNS

def check():
    t=Terminal()
    assert len(t.posters)==70
    assert (OUT/'posters.txt').read_text()==encode(t)
    assert {p[6:] for p in t.posters}=={rect(i) for i in range(8)}
    panels=iter(t.posters)
    for nx,nz,wall,a,b,offset in RUNS:
        edge=a
        for j in range(round((b-a)/4.48)):
            x,y,z,dx,dz,h,*uv=next(panels)
            centre=z if nx else x
            assert abs(centre-abs(dx+dz)-edge-.042)<1e-6
            edge=centre+abs(dx+dz)+.042
            assert (nz*dx-nx*dz)>0 and abs(nx*dx+nz*dz)<1e-6
            assert tuple(uv)==rect((offset+j)%8)
            # No support column, sign, handrail or portal may pierce a screen.
            for X,Y,Z,U,V,W,*_ in t.boxes:
                if V<=y-h or Y>=y+h:continue
                assert X>=x+abs(dx) or U<=x-abs(dx) or Z>=z+abs(dz) or W<=z-abs(dz),(x,z,X,Y,Z)
        assert abs(edge-b)<1e-6
    print("70 screens, 9 continuous banks clear of the structure, 8 original poster designs PASS")
    atlas=Image.open(OUT/'textures/posters.png').convert("RGB")
    assert atlas.size==(1024,1024)
    assert len({atlas.crop((u,v,u+w,v+h)).tobytes()
                for u,v,w,h in map(rect,range(8))})==8
    small=atlas.resize((512,512),Image.Resampling.LANCZOS)
    rp=ROOT/'bedrock/RP'
    for name in ['track','sc_track','td_track','aq_track']:
        actual=Image.open(rp/f'textures/entity/{name}.png').crop((512,512,1024,1024)).convert("RGB")
        assert actual.tobytes()==small.tobytes(),name
    parts=['tc_track','tc_hall','tc_square','pair_track']
    for j,name in enumerate(parts):
        geo=json.loads((rp/f'models/entity/{name}.geo.json').read_bytes())['minecraft:geometry'][0]
        assert geo['description']['texture_height']==1024
        seen=Counter()
        for cube in geo['bones'][0]['cubes']:
            for face,uv in cube['uv'].items():
                a,b=uv['uv']
                if a>=512 and b>=512:
                    assert uv['uv_size']==[248,120]
                    seen[face,a,b]+=1
        wanted=Counter()
        for x,y,z,dx,dz,h,u,v,w,H in t.posters:
            if (0 if x<18 else 1 if x<90 else 2)!=j%3:continue
            face='north' if dx>0 else 'south' if dx<0 else 'east' if dz>0 else 'west'
            wanted[face,512+u//2,512+v//2]+=1
        assert seen==wanted,(name,seen,wanted)
    for station in ['tc','sc','td','aq']:
        for part in ['track','hall','square']:
            data=json.loads((rp/f'entity/{station}_{part}.entity.json').read_bytes())
            key='track' if station=='tc' else station+'_track'
            assert data['minecraft:client_entity']['description']['textures']['default']=='textures/entity/'+key
    print("Bedrock UVs, textures, segmented copies and both exterior stations PASS")
if __name__=='__main__':check()
