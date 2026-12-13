"""Verify recorded digests and decode both current sound packs. Requires ffmpeg."""
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
import json
from pathlib import Path
import subprocess
import numpy as np

ROOT=Path(__file__).resolve().parents[1]
JAVA=ROOT/'src/main/resources/assets/harmony380'
BE=ROOT/'bedrock/RP/sounds'
manifest=json.loads((ROOT/'art/synthetic-audio.json').read_bytes())
assets=manifest['assets']
java=json.loads((JAVA/'sounds.json').read_bytes())
mobile=json.loads((BE/'sound_definitions.json').read_bytes())['sound_definitions']

def test(name):
    ref=assets[name]
    file=JAVA/'sounds'/(name+'.ogg')
    assert sha256(file.read_bytes()).hexdigest()==ref['sha256'],name
    assert java[name]['sounds']==['harmony380:'+name],name
    if 'h380.'+name in mobile:
        assert mobile['h380.'+name]['sounds']==['sounds/h380/'+name],name
        assert file.read_bytes()==(BE/'h380'/file.name).read_bytes(),name
    pcm=subprocess.check_output(['ffmpeg','-nostdin','-v','error','-xerror','-threads','1','-i',str(file),
                                 '-ac','1','-ar',str(ref['rate']),'-f','f32le','pipe:1'])
    signal=np.frombuffer(pcm,np.float32)
    peak=np.max(np.abs(signal))
    assert .001<peak<.97 and np.all(np.isfinite(signal)),(name,peak)
    assert abs(len(signal)-ref['duration']*ref['rate'])<=256,(name,len(signal))

if __name__=='__main__':
    required={f'motor_{v}_{side}_{n:02}' for v in 'abcd' for side in ('in','out') for n in range(8)}
    required.update(f'rolling_{side}_{n}' for side in ('in','out') for n in range(3))
    required.update(('door_open','door_close','pa_sc','pa_tc','pa_aq','pa_smoke'))
    assert {'h380.'+k for k in required}==set(mobile)
    assert required=={p.stem for p in (BE/'h380').rglob('*.ogg')}
    required.update(('brake_in','brake_out','closing','gate_alarm','gate_pass','issued'))
    assert required==set(assets)==set(java)=={p.stem for p in (JAVA/'sounds').rglob('*.ogg')}
    with ThreadPoolExecutor(max_workers=2) as jobs:
        list(jobs.map(test,sorted(required)))
    print(f"Decoded all {len(required)} original Ogg files; {len(mobile)} Bedrock matches; no legacy samples.")
