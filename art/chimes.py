"""Produce original short mono UI chimes with low-peak, tapered envelopes."""
import math, array, sys, subprocess, json
from pathlib import Path
out=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380'
(out/'sounds').mkdir(exist_ok=True)
rate=44100
tones={'gate_alarm':[(0,940,.125)],'gate_pass':[(0,660,.115),(.107,990,.158)],
       'issued':[(0,523,.095),(.075,659,.115),(.15,784,.16)],
       'closing':[(0,740,.17),(.245,554,.18),(.49,740,.17),(.735,554,.18)]}
for name,notes in tones.items():
    samples=array.array('h')
    for i in range(int(rate*max(t+d for t,_,d in notes))):
        value=0
        for t,f,d in notes:
            x=i/rate-t
            if 0<=x<d:
                env=min(x/.009,1,(d-x)/.021)
                value+=env*(math.sin(2*math.pi*f*x)+.079*math.sin(4*math.pi*f*x))
        samples.append(round(11000*value))
    if sys.byteorder!='little':samples.byteswap()
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','s16le','-ar',str(rate),'-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','5',str(out/'sounds'/(name+'.ogg'))],input=samples.tobytes(),check=True)
registry=out/'sounds.json'
definitions=json.loads(registry.read_text()) if registry.exists() else {}
definitions.update({k:{'sounds':['harmony380:'+k]} for k in tones})
registry.write_text(json.dumps(definitions,indent=2)+'\n')
