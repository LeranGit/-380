"""Exercise packaged, physically solid Plaza routes; export the same routes
for Minecraft VoxelShape and in-game walk testing. Does not use a game clock."""
import argparse
import struct
import sys
from pathlib import Path
from zlib import decompress

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'art'))
from terminal import Terminal,L,F,OUT
from walk05 import read_solids, walk, routes, platform_one
from squares import ROUTES

ASSETS={'shucheng':('shucheng',0),'tongcheng':('terminal',11),'anqing':('anqing',22)}

def raw_parts(path):
    b=decompress(path.read_bytes())
    n,m=struct.unpack_from('>II',b)
    return tuple(struct.iter_unpack('>6fiBB',b[8:8+n*30]))

def independent_core(before,after):
    # These are frozen zones, not asserted using the new Python generator:
    # all potentially converging pieces up to and including exit façade.
    def core(p):return tuple(a for a in raw_parts(p) if a[0]<107)
    assert core(before)==core(after),f'{after.name}: x<107 structure changed'

def main():
    p=argparse.ArgumentParser()
    p.add_argument('waypoints',type=Path)
    p.add_argument('--baseline',type=Path,help='Path to the 0.9.5 asset directory')
    args=p.parse_args()
    glyph={s.split(maxsplit=1)[0][5:] for s in (OUT/'loop_letters.txt').read_text().splitlines()}
    lines=[]
    total,moves,directions=0,0,0
    for site,(bin_name,st) in ASSETS.items():
        t=Terminal(site=site)
        asset=OUT/f'{bin_name}.bin'
        body=asset.read_bytes()
        assert decompress(body)==decompress(t.encode()),f'{asset} stale'
        assert all(-27<=a and b<=177 and -112.01<=z and Z<=112.01 and -5.20<=y and Y<=28
                   for a,y,z,b,Y,Z,*_ in t.boxes if a>=107),f'{site} beyond collision/clearing extent'
        assert all(set(key[1:])<=glyph|{' '} for key,*_ in t.signs if key.startswith('@')),site
        if args.baseline:
            orig='shucheng' if site=='shucheng' else 'terminal'
            independent_core(args.baseline/f'{orig}.bin',asset)
            if site=="tongcheng": assert (args.baseline/"terminal.bin").read_bytes()==body,"Tongcheng East must be bit-identical"
        solids=read_solids(body)+list(platform_one())
        legacy=[(k,v) for k,v in routes() if k.startswith(('Plaza to main hall','Forecourt return',
                       'Lower exit','Level gate','P1 to plaza','P2 to plaza'))]
        cases=list(legacy)
        # Exercise every arrival and connection as a full combined journey:
        # follow the new approach through both historical side stairs to the
        # unpaid hall; follow each platform down through the L1 exit to the new branch.
        for name,xyz in ROUTES.get(site,{}).items():
            cases.extend([(name,xyz),(name+' 回程',xyz[::-1])])
            if name.startswith('入站'):
                for old,oldpts in legacy[:3]:
                    if not old.startswith('Plaza to'):continue
                    open_joint=[(111,L,0),(102.5,L,0)]
                    cases.append((name+' 接 '+old,xyz+open_joint[1:]+oldpts[4:]))
            elif name.startswith('出站'):
                for old,oldpts in legacy:
                    if old.endswith('to plaza') and old.startswith(('P1','P2')):
                        # The two converge on the original real exit before
                        # the new outer agency; use x111 rather than x117 to
                        # avoid walking out and then back into the junction.
                        cases.append((old+' 接 '+name,oldpts[:-1]+xyz))
        for name,xyz in cases:
            n,rise=walk(solids,xyz)
            assert rise<=.251,(site,name,rise)
            lines.append('\t'.join([str(st),name]+[','.join(str(q) for q in v) for v in xyz]))
            directions+=1;moves+=n
        print(f'{st+1:02} {site}: {len(cases)} traversable public/legacy paths; {len(t.boxes)} boxes, {len(t.signs)} signs; {len(glyph)} available glyphs')
        total+=len(cases)
    # One actual horizontal crossover at x=76,y=-4.39,z=20, none of the
    # new land-side paths reaches the paid-side gate or re-enters it.
    for site,paths in ROUTES.items():
        assert all(x>=111 for path in paths.values() for x,y,z in path),site
    args.waypoints.write_text('\n'.join(lines)+'\n',encoding='utf8')
    print(f'PASS {total} paths, {moves} sampled positions; original station core unchanged={bool(args.baseline)}')
if __name__=='__main__':main()
