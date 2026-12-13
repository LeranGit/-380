"""Check both packs and optionally reconstruct a same-gain cabin preview from game cues."""
from concurrent.futures import ThreadPoolExecutor
import json
from pathlib import Path
import subprocess
import sys

import numpy as np
from scipy import signal

ROOT=Path(__file__).resolve().parents[1]
JAVA=ROOT/'src/main/resources/assets/harmony380'
BE=ROOT/'bedrock/RP/sounds'
RATE=24000
STEP=4*RATE
EXTRA=round(.23*RATE)

def db(x):
    return 10*np.log10(max(np.mean(x*x),1e-14))

def decode(path):
    raw=subprocess.check_output(['ffmpeg','-v','error','-xerror','-nostdin',
        '-threads','1','-i',str(path),'-ac','1','-ar',str(RATE),'-f','f32le','pipe:1'])
    return np.frombuffer(raw,np.float32)

def read(name):
    path=JAVA/'sounds'/(name+'.ogg')
    assert path.read_bytes()==(BE/'h380'/path.name).read_bytes(),name
    x=decode(path)
    assert len(x)==STEP+EXTRA and np.max(np.abs(x))<.97,name
    return x

def check_keys():
    java=json.loads((JAVA/'sounds.json').read_text())
    mobile=json.loads((BE/'sound_definitions.json').read_text())['sound_definitions']
    for name in ['door_open','door_close']:
        p=JAVA/'sounds'/(name+'.ogg')
        assert p.read_bytes()==(BE/'h380'/p.name).read_bytes()
    for key in ('door_open','door_close',*(k for k in java if k.startswith(('motor_','rolling_')))):
        assert java[key]['sounds']==['harmony380:'+key]
        assert mobile['h380.'+key]['sounds']==['sounds/h380/'+key]
    assert len([k for k in java if k.startswith(('motor_','rolling_'))])==214

def mix(series,channel,pool):
    # Last six slots include a second pass through the loop.
    names=[f'motor_{series}_{channel}_{i:02d}' for i in range(26)]
    names += [f'rolling_{channel}_{i}' for i in range(3)]
    clips=list(pool.map(read,names))
    y=np.zeros(32*STEP+EXTRA,dtype=np.float32)
    for i,x in enumerate(clips+clips[-3:]):
        y[i*STEP:i*STEP+len(x)]+=x
    y*=.85 if channel=='in' else .87
    return y

def section(y,a,b):
    return y[round(a*RATE):round(b*RATE)]

def test(y,series,channel):
    # A narrow stationary peak around a fan tone is audible even when RMS is low.
    cruise=section(y,116,128)
    f,s=signal.welch(cruise,RATE,nperseg=RATE)
    ratio=10*np.log10(s[(f>=45)&(f<2400)].max()/s.sum())
    cuts=[(2,12),(16,20),(24,28),(36,40),(48,60),(116,128)]
    values=[db(section(y,a,b)) for a,b in cuts]
    print(series.upper(),channel,'RMS dBFS',np.round(values,1),
          'cruise peak bin / total dB %.2f'%ratio,flush=True)
    assert values[0]>values[1]>values[2] and values[0]-values[-1]>15
    assert -52<values[-1]<(-46 if channel=='in' else -38)
    assert ratio < -13
    # Every stitch including the first restart stays within its local room tone.
    for t in range(56,125,4):
        delta=db(section(y,t,t+.23))-db(section(y,t-1,t+1))
        assert abs(delta)<3.5,(series,channel,t,delta)
    assert np.allclose(section(y,104.3,116),section(y,116.3,128),atol=2e-6)

def preview(y,out):
    # At 416 s the train is cruising. Its cycle starts in slot 0, as at 104 s.
    # Use raw cue gains, no normalisation. Crossfade only the edit over 100 ms.
    a=section(y,0,61).copy()
    b=section(y,104,112).copy()
    n=RATE//10
    w=np.linspace(0,np.pi/2,n)
    a[-n:]=a[-n:]*np.cos(w)+section(y,115.9,116)*np.sin(w)
    b[-n:]*=np.cos(w)
    x=np.concatenate([a,b])
    subprocess.run(['ffmpeg','-v','error','-nostdin','-y','-f','f32le','-ar',str(RATE),
       '-ac','1','-i','pipe:0','-c:a','libmp3lame','-b:a','128k','-metadata',
       'title=CRH380A 车内 · 起步至约 90 km/h · 01:01 转入 350 km/h 巡航',
       '-metadata','comment=CRH380AL motor excerpt by Hi Public Transport System, https://www.youtube.com/watch?v=lpfS8gejQHQ',
       str(out)],input=x.tobytes(),check=True)
    z=decode(out)
    assert abs(len(x)-len(z))<10 and np.max(np.abs(z))<.97
    for start,end in ((2,12),(24,28),(62,68)):
        assert abs(db(section(x,start,end))-db(section(z,start,end)))<1.0
    print('Audio preview:',out,len(z)/RATE,'seconds')

if __name__=='__main__':
    check_keys()
    with ThreadPoolExecutor(2) as pool:
        for typ in 'abcd':
            for side in ('in','out'):
                y=mix(typ,side,pool)
                test(y,typ,side)
                if typ=='a' and side=='in' and len(sys.argv)>1:preview(y,Path(sys.argv[1]))
