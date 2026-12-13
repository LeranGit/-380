"""Synthesize two quiet, short sliding-door cues for both versions of the game."""
import json
import shutil
import subprocess
from pathlib import Path

import numpy as np
from scipy import signal

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/resources/assets/harmony380'
ROCK = ROOT / 'bedrock/RP/sounds'
SR = 44100


def cue(opening):
    # A soft track and brush seal follow the velocity of a smoothstep slide.
    # No impact, motor whistle, alert, or latch transient.
    span = .65
    rng = np.random.default_rng(853 + int(opening))
    t = np.arange(round(span * SR)) / (span * SR)
    def texture(lo,hi):
        f = signal.butter(2,[lo,hi],btype='bandpass',fs=SR,output='sos')
        y = signal.sosfilt(f,rng.standard_normal(t.size))
        return y / np.std(y)
    speed=4*t*(1-t)
    x=(texture(160,510) + .20*texture(620,1480))*speed**1.45
    return np.asarray(x*(.010/np.std(x)),dtype='<f4')


def build():
    java = json.loads((JAVA/'sounds.json').read_text())
    bedrock = json.loads((ROCK/'sound_definitions.json').read_text())
    for opening in (True, False):
        name = 'door_open' if opening else 'door_close'
        samples = cue(opening)
        assert np.isfinite(samples).all() and np.max(np.abs(samples)) < .82
        dest = JAVA/'sounds'/(name+'.ogg')
        subprocess.run(['ffmpeg','-y','-nostdin','-loglevel','error','-f','f32le',
                        '-ar',str(SR),'-ac','1','-i','pipe:0','-c:a','libvorbis',
                        '-q:a','5',str(dest)],check=True,input=samples.tobytes())
        shutil.copyfile(dest, ROCK/'h380'/dest.name)
        java[name] = {'sounds':['harmony380:'+name]}
        bedrock['sound_definitions']['h380.'+name] = {
            'category':'neutral','sounds':['sounds/h380/'+name]}
    (JAVA/'sounds.json').write_text(json.dumps(java,indent=2)+'\n')
    (ROCK/'sound_definitions.json').write_text(json.dumps(bedrock,indent=2)+'\n')


if __name__ == '__main__':
    build()
