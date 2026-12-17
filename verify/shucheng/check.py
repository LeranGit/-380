"""Read baked Java resources; check envelopes, operational path and both door banks."""
from pathlib import Path
from struct import Struct, unpack_from
from zlib import decompress
import sys

root=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(root/'art'))
from terminal import F,U,Terminal
from walk05 import routes,walk,platform_one,Blocked

assets=root/'src/main/resources/assets/harmony380'
def resource(name,expected):
    payload=(assets/(name+'.bin')).read_bytes()
    assert payload==expected.encode(),name+' does not match its source'
    raw=decompress(payload)
    n,m=unpack_from('>II',raw)
    assert n<=16000 and m<=300
    format=Struct('>6fiBB')
    spatial=list(format.iter_unpack(raw[8:8+n*format.size]))
    # Mirror StationCollision.terminal for a shuttle, as opposed to trusting
    # the source's decorative flag alone.
    c=[]
    for x,y,z,X,Y,Z,_,solid,_ in spatial:
        if (x<0 and 5.56<y<5.58 and Z-z>200) or (abs(x+12.65)<.00001 and y<0) or (abs(x+15.4)<.00001 and y>6):continue
        if not solid and Y-y<.03:continue
        c.append((x,y,z,X,Y,Z))
    return c

def measure(name,solids,points):
    n,step=walk(solids,points)
    assert step<.251
    print(f'PASS {name} · {n} probes / max step {step:.3f}m')
    return n

old=resource('terminal',Terminal())
north=resource('shucheng',Terminal(shucheng=True))
overlap=len(set(old)&set(north))
assert len(north)>overlap+850, (len(north),overlap)
assert len(old)>overlap+750,(len(old),overlap)
print(f'Collision parts: Shucheng {len(north)} / shared {overlap} / other hubs {len(old)}')
hall=lambda x,z:(x,F,z)
top=lambda x,z:(x,U,z)
n=0; successes=0
physical=[]
def physical_route(kind,name,way):
    physical.append((kind,name,way))
closed=north+list(platform_one())
opened=north+list(platform_one(True))
for name,way in routes():
    if 'side room' in name:continue # Those rooms are now different.
    n+=measure(name,closed,way);successes+=1
    physical_route('walk',name,way)

add=[
    ('public waiting', [hall(76,0),hall(81.9,0),hall(81.9,-23),hall(79.2,-23)]),
    ('history before security', [hall(76,0),hall(81.9,0),hall(81.9,21),hall(78.3,21)]),
    ('tearoom after security', [hall(76,0),hall(47.5,0),hall(47.5,-33.5),hall(39.0,-33.5),hall(39.0,-31.8)]),
    ('garden after security', [hall(76,0),hall(47.5,0),hall(47.5,33.5),hall(40.0,33.5),hall(40.0,30.6),hall(37.6,30.6)]),
    ('municipal map room', [hall(76,0),hall(63.45,0),hall(63.45,-42.5),hall(60.0,-42.5)]),
    ('long waiting wing', [hall(76,0),hall(64.75,0),hall(64.75,39.5),hall(61.6,39.5)]),
    ('other ticket kiosk', [hall(76,0),hall(56.8,0),hall(56.8,53.9),hall(53.6,53.9),hall(53.6,59),hall(51.7,59)]),
    ('observation gallery', [top(46.7,0),top(46.7,-56.1),top(29.8,-56.1),(19.05,U+.18,-56.1)]),
    ('upper study', [top(46.7,0),top(46.7,38.6),top(35.6,38.6)]),
    ('upper tea annex', [top(47,0),top(47,41.15),top(64.85,41.15)]),
    ('upper courtyards', [top(47,0),top(47,-41.65),top(64.85,-41.65)]),
]
for side in (-1,1):
    add.extend([
        ('lower lift'+str(side),[hall(76,0),hall(48,0),hall(48,side*5.5),hall(46,side*5.5)]),
        ('upper lift to platform bridge'+str(side),[top(46,side*5.5),top(47,side*5.5),top(47,0),top(17,0)]),
    ])
for name,way in add:
    n+=measure(name,closed,way)
    n+=measure(name+' return',closed,way[::-1]);successes+=2
    physical_route('walk',name,way)
    physical_route('walk',name+' return',way[::-1])

for j in range(8):
    for d in (-1,1):
        if (j==0 and d<0) or (j==7 and d>0):continue
        z=(j-3.5)*25.5+d*11.18
        n+=measure(f'platform doorway {j+1}/{d}',opened,[hall(4.5,0),hall(4.5,z),hall(1.84,z)])
        successes+=1
        try: walk(closed,[hall(4.5,z),hall(1.84,z)])
        except Blocked: pass
        else: raise AssertionError('Closed door opens')

# Unlike the original unpartitioned hall, the sides don't bypass the
# ticket-validation line. Verify all ground-floor open-body-width offsets.
blocked=0
for i in range(25,791):
    z=i*.1
    for sign in (-1,1):
        try:walk(closed,[hall(81.1,z*sign),hall(68.8,z*sign)])
        except Blocked:blocked+=1
        else:raise AssertionError(f'Outside the gate still connects at {z*sign}')
print(f'PASS {successes} routes / {n} traversed samples / {blocked} landside bypass probes blocked')
# All Chinese masks used by this station have a built-in offline glyph.
lanterns=(assets/'loop_letters.txt').read_text()
for sign in Terminal(shucheng=True).signs+Terminal().signs:
    if sign[0].startswith('@'):
        assert all('glyph'+c+' ' in lanterns for c in sign[0][1:]),sign[0]

if len(sys.argv)==2:
    path=Path(sys.argv[1])
    for side in (-1,1):
        for z in (14,29,47,73):
            physical_route('block','possible fare bypass '+str(side*z),[hall(72.1,side*z),hall(69,side*z)])
    path.write_text(''.join('\t'.join((k,name,*(','.join(str(x) for x in p) for p in way)))+'\n'
                            for k,name,way in physical),encoding='utf-8')
