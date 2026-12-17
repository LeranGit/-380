"""Strict positional checks from instrumented real Minecraft client/server runs."""
from dataclasses import dataclass
from pathlib import Path
import hashlib,re,sys
@dataclass(frozen=True)
class Frame:
    car:int
    mm:int
    stroke:int
    state:int
    carrier:bool
    x:float
    y:float
    z:float
    mount:bool
    text:str
pat=r"LIFT_(CLIENT|SERVER) (\w+) Frame\[car=(\d+), mm=(\d+), stroke=(\d+), state=(\d+), rider=(true|false)\] Place\[x=([^,]+), y=([^,]+), z=([^\]]+)\] mount=(true|false)(.*)"
JAR="c10efda711d76090201f35d6dd2f5373e10eed73c9d044a5cc517b3f21bd552c"
def load(f,strict=True):
    f=Path(f)
    raw=f.read_text()
    assert hashlib.sha256((f.parent/'mods/Harmony380.jar').read_bytes()).hexdigest()==JAR,f
    if strict:
        assert 'PROBE normal stop' in raw and 'All dimensions are saved' in raw,f
        assert not any(x in raw for x in ('PROBE FAILED','WALK BLOCKED','moved wrongly','moved too quickly','Lift move differed','重新载入后已从井道返回')),f
        assert not re.search(r"action=/(tp|teleport|h380 (lift\b|coach|leave|platform|hall|back))",raw),f
    v={'SERVER':{},'CLIENT':{}}
    for row in raw.splitlines():
        m=re.search(pat,row)
        if m:
            owner,key,id,mm,stroke,state,rider,x,y,z,mount,after=m.groups()
            assert key not in v[owner]
            v[owner][key]=Frame(int(id),int(mm),int(stroke),int(state),rider=='true',float(x),float(y),float(z),mount=='true',after)
    for owner,m in v.items():
        for k,p in m.items():
            if strict:
                assert not p.mount
                if owner=='SERVER':
                    # Changing level never grants railway validation or consumes a fare.
                    assert 'h380.fare' in p.text and 'h380.validated' in p.text and 'h380.boardchecked' not in p.text,(f,k)
    return v,raw
def near(a,b,eps=.004):return abs(a-b)<eps
def still(a,b):
    return all(near(getattr(a,k),getattr(b,k)) for k in ('x','y','z'))
def normal(path):
    v,raw=load(path);t=v['SERVER']
    assert set(t)==set(v['CLIENT']) and len(t)>=20
    a,b=t['closedApproach'],t['wrongAimClosed']
    assert near(a.x,45.031,.035) and a.state==b.state==0 and a.stroke==b.stroke==0 and still(a,b)
    a,b,c=t['summoned'],t['stoodOutside'],t['walkedAboard']
    assert a.stroke==b.stroke==c.stroke==12 and a.x>45.7 and c.x<44.18 and still(a,b) and near(c.y,1.127)
    assert still(c,t['noMovement']) and still(c,t['landedInside']) and t['jumpedInside'].y-c.y>.6
    e=t['heldDoor']
    assert e.x>43.58 and e.stroke==12 and e.mm==1110 and e.state==2
    a,b=t['genuineStop'],t['genuineStill']
    assert a.state==b.state==6 and a.stroke==b.stroke==0 and a.mm==b.mm and still(a,b)
    assert 'minecraft:barrier' in a.text and 'minecraft:barrier' in b.text
    c,d=t['rising'],t['movedInCab']
    assert c.state==d.state==4 and c.mm>a.mm and 'minecraft:light' in c.text and abs(d.z-c.z)>.45
    a,b=t['upperOpened'],t['walkedUpper']
    assert a.mm==b.mm==8610 and a.stroke==b.stroke==12 and near(a.y,8.627) and near(b.y,8.610)
    assert a.x<44.19 and b.x>45.75
    a,b,c,d=(t[k] for k in ['atClosedUpper','otherCalled','otherEmpty','otherAtUpper'])
    assert all(x.car==3 for x in (a,b,c,d)) and a.state==0 and b.state==c.state==4 and c.mm>a.mm and d.mm==8610 and d.stroke==12
    assert near(a.x,45.031,.04) and still(a,b) and still(a,c) and still(a,d)
    a,b,c=(t[k] for k in ['descending','lowerOpened','walkedLower'])
    assert all(x.car==3 and 'minecraft:light' in x.text for x in (a,b,c)) and a.state==5
    assert 1.127<a.y<8.627 and near(b.y,1.127) and near(c.y,1.110) and b.x<44.19 and c.x>45.75
    assert len(re.findall(r'action=/h380 goto 12',raw))==1
    assert '安检' in raw and '已选 2 层' in raw and '已选 3 层' in raw
    return len(t),raw
def shortened(path):
    v,raw=load(path);t=v['SERVER']
    m=re.findall(r'LIFT_GAP omitted (\d) dockingRider=(true|false) phase=(\d)',raw)
    assert [x[0] for x in m]==list('1234') and all(x[1]=='true' for x in m)
    a,b,c=t['gapAperture'],t['gapSettled'],t['gapWalked']
    assert a.mm==b.mm==c.mm==8610 and still(a,b) and near(a.y,8.627) and near(c.y,8.61) and c.x>45.75
    assert all(not p.carrier for p in (v['CLIENT']['gapSettled'],v['CLIENT']['gapWalked']))
    return len(t),raw
if __name__=='__main__':
    a,_=normal(sys.argv[1]);b,_=shortened(sys.argv[2])
    print(f"LIFT_CLIENT_PASS {a} paired positions; LIFT_GAP_PASS {b} paired positions; Native entrance, steps, two landings, real obstruction and shared fare verified.")

