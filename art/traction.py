"""Build 24 kHz cues for the shuttle. Run python3 art/traction.py PATH_TO_UNZIPPED_RECORDINGS.
Source clips, processing windows and game timing are described in SOUND.md.
"""
import sys
from field_audio import extract
from pathlib import Path
import json, subprocess, shutil
import numpy as np
from scipy import signal, ndimage
from concurrent.futures import ThreadPoolExecutor

root=Path(__file__).resolve().parents[1]
ja=root/'src/main/resources/assets/harmony380'
be=root/'bedrock/RP'
rate=24000
stride=rate*4
overlap=int(rate*.23)
N=stride*26+overlap
t=np.arange(N,dtype='float64')/rate
raw=subprocess.check_output(['node','--input-type=module','-e',"""import {sample} from './bedrock/BP/scripts/motion.js';
console.log(JSON.stringify(Array.from({length:2201},(_,t)=>sample('shuttle',false,t).kmh)));"""],cwd=root)
speed=np.array(json.loads(raw))
kmh=np.float32(np.interp(t*20,np.arange(len(speed)),speed))
v=kmh/np.float32(3.6)
t=np.float32(t)
d=np.float32(np.cumsum(v,dtype='float64')/rate)
rng=np.random.default_rng(381)

def band(x,lo,hi):
    sos=signal.butter(2,[lo,hi],btype='bandpass',fs=rate,output='sos')
    return signal.sosfilt(sos,x).astype('float32')
def noise(lo,hi):
    x=band(rng.standard_normal(N,dtype='float32'),lo,hi)
    return x/x.std()
def ramp(x):
    u=np.clip(x,0,1)
    return u*u*(3-2*u)
def gauss(x,c,w):return np.exp(-((x-c)/w)**2)
def ph(frequency):
    # Keep accumulation and reduction in double precision even above 100,000 cycles.
    return np.float32((np.cumsum(frequency,dtype='float64')*(1/rate)%1)*(2*np.pi))
sin=np.sin
def emit(pair):
    key,x=pair
    assert np.isfinite(x).all() and np.max(np.abs(x))<.985
    fn=ja/'sounds'/(key+'.ogg')
    subprocess.run(['ffmpeg','-loglevel','error','-nostdin','-y','-f','f32le','-ar',str(rate),
      '-ac','1','-i','pipe:0','-threads','1','-c:a','libvorbis','-q:a','4',str(fn)],input=np.float32(x).tobytes(),check=True)
    shutil.copyfile(fn,be/'sounds/h380'/(key+'.ogg'))
    return key

def ambience():
    # Only diffuse rolling, cabin air and wind survive into the long-distance loop.
    # Keep any narrow lines below the wheel bed as soon as the train is moving.
    fan=.014*noise(62,164)+.008*noise(148,408)+.0024*noise(780,2080)
    fan*=1+.046*noise(.2,1.5)
    idle=(.006*sin(ph(100+.03*noise(.4,2.5)))+.003*sin(ph(77+.4*noise(.15,1.4))))
    idle*=1-ramp((kmh-4)/22)
    roll=(.022*noise(41,155)+.014*noise(155,460)+.006*noise(490,1650)+.0026*noise(1870,4300))
    roll*=1+.050*noise(.5,3)+.055*sin(d*(2*np.pi/5.5))+.036*sin(d*(2*np.pi/25.5))
    wind=(.010*noise(105,410)+.008*noise(320,1510)+.0032*noise(1250,4750))
    wind*=1+.069*noise(.2,1.3)
    return (idle + fan*(1-.67*ramp(kmh/45))
            +roll*(.46*ramp(kmh/25)+.54*ramp(kmh/105))
            +wind*ramp((kmh-16)/106))

bed=ambience()
def release():
    # Short brake release and initial movement. No second door chime.
    hiss=(.018*noise(440,2350)+.011*noise(1300,6950))*(gauss(t,.43,.29)+.43*gauss(t,.91,.35))
    return hiss+(.05*noise(60,200)+.025*noise(260,650))*(gauss(t,.19,.039)+.42*gauss(t,.33,.022))

# Index the recorded motor layer to speed milestones in the same profile used by
# both clients. Duration changes use a pitch-preserving stretch, never a pitch ramp.
END_KMH={'ai':60.0,'ao':67.5,'b':72.0,'c':46.5,'d':40.5}
def timed(profile,source):
    end=np.interp(END_KMH[profile],speed,np.arange(len(speed))/20)
    tempo=(len(source)/rate)/end
    raw=subprocess.check_output(['ffmpeg','-v','error','-nostdin','-f','f32le','-ar',str(rate),
        '-ac','1','-i','pipe:0','-af','rubberband=tempo=%.9f:transients=smooth:phase=laminar:window=long'%tempo,
        '-f','f32le','pipe:1'],input=source.tobytes())
    x=np.frombuffer(raw,dtype='float32')
    assert abs(len(x)/rate-end)<.65,(len(x),end)
    z=np.zeros(N,'float32')
    z[:len(x)]=x
    z*=ramp(t/.44)*ramp((end-t)/(end*.21))
    z*=.066/np.std(z[:int(end*rate)])
    print('field',profile,round(end,3),'s to',END_KMH[profile],'km/h',flush=True)
    return z

# Attenuation of the actual motor stem, not of a four-second composite clip.
# Interpolate dB at every sample of the official in-game acceleration timetable.
DB_POINTS=[(0,0),(10,0),(15,-1),(20,-3.5),(30,-9),(40,-16),(50,-24),(60,-34),(72,-46)]
def motor_gain(k):
    speeds,levels=zip(*DB_POINTS)
    return np.float32(10**(np.interp(k,speeds,levels)/20))

def drive(series):
    # Low shaft/body resonances only bridge release to wheel movement. No
    # synthetic gear whine in the cruise loop or in the final startup cues.
    diameter,ratio={'a':(.86,69/29),'b':(.92,2.429),'c':(.92,2.429),'d':(.92,2.40)}[series]
    shaft=v/(diameter*np.pi)*ratio
    rotor=ph(shaft)
    gear=ph(shaft*(29 if series=='a' else 28)+.21*noise(.1,5))
    body=.006*sin(6*rotor)+.003*sin(12*rotor)+.0013*sin(24*rotor)
    mesh=.004*sin(gear+.32*sin(2*rotor))+.001*sin(2*gear)
    weight=ramp(kmh/13)*(1-ramp((kmh-18)/32))
    return (body+mesh)*weight*(.91+.13*noise(.3,1.9))

def fieldmix(profile,field,mechanical,air,inside):
    end=np.interp(END_KMH[profile],speed,np.arange(len(speed))/20)
    # Give ambience its own quiet calibrated floor. Do not replace the
    # departing motor with louder wind, wheel or fan noise.
    cabin=quiet[inside]+transfer((.39 if inside else .56)*mechanical
                                +air*(.23 if inside else .53),inside)
    if inside:
        if profile=='ai':
            motor=.85*band(field,76,3450)+.15*band(field,85,900)
        else:
            motor=.80*band(field,68,1740)+.22*band(field,75,3100)+.09*band(field,70,470)
        y=motor+.071*np.roll(motor,181)-.042*np.roll(motor,318)
    else:
        motor=band(field,54,5270)
        y=motor+.096*np.roll(motor,420)+.074*np.roll(motor,1219)-.058*np.roll(motor,2075)
    # Control the moving microphone's automatic gain BEFORE applying the
    # speed envelope. Never normalise individual cues after the fade.
    active=y[int(rate*1.5):int(rate*end*.8)]
    target=.065 if inside else .085
    ref=np.std(active)
    local=np.sqrt(np.maximum(1e-12,ndimage.uniform_filter1d(y*y,size=3*rate)))
    y*=np.clip(ref/(local+1e-8),.49,2.25)**.85
    y*=target/np.std(active)
    return cabin+(.58*np.tanh(y/.58))*motor_gain(kmh)*ramp((END_KMH[profile]-kmh)/6)

def transfer(x,inside):
    # Short diffuse reflections and different passbands for saloon and platform.
    if inside:
        a=.63*band(x,48,1320)+.21*band(x,65,310)+.20*band(x,310,715)+.09*band(x,550,2730)
        taps=[(.005,.16),(.0087,-.11),(.014,.084),(.024,.061),(.036,-.051),(.050,.035)]
    else:
        a=.87*band(x,45,6800)+.14*band(x,420,1670)
        taps=[(.012,.108),(.028,-.091),(.047,.13),(.077,.08),(.109,-.057),(.137,.042)]
    y=a.copy()
    for delay,w in taps:
        j=int(delay*rate)
        y[j:]+=w*a[:-j]
    return .87*np.tanh((2.17 if inside else 2.23)*y)

def room_tone(inside):
    # RMS targets are post-player-volume at a nominal gain of .85 (cabin)
    # or .87 (exterior before distance). This is one scalar per channel.
    floor_db,volume=(-49.0,.85) if inside else (-40.5,.87)
    x=transfer(bed,inside)
    level=np.std(x[23*stride:26*stride])
    return x*(10**(floor_db/20)/(level*volume))

quiet={inside:room_tone(inside) for inside in [True,False]}

def slices(series,inside,x):
    tag='in' if inside else 'out'
    curve=ramp(np.arange(overlap,dtype='float32')/overlap)
    # The final three startup cues already contain just the moving air
    # and wheel bed. Repeat exactly that 12 s excerpt, not a different cut.
    # Equal-power crossfade at the one boundary made of unrelated material.
    for i in range(26 if series else 3):
        lo=stride*i+(0 if series else 23*stride)
        clip=x[lo:lo+stride+overlap].copy()
        if not series and i==0:
            clip[:overlap]*=np.sin(curve*np.pi*.5)
        elif i:
            clip[:overlap]*=curve
        else:
            clip[:overlap]*=ramp(np.arange(overlap,dtype='float32')/(rate*.025))
        clip[-overlap:]*=np.cos(curve*np.pi*.5) if lo==25*stride else 1-curve
        name='motor_%s_%s_%02d'%(series,tag,i) if series else 'rolling_%s_%d'%(tag,i)
        yield name,clip

def build(folder):
    (be/'sounds/h380').mkdir(exist_ok=True,parents=True)
    defs=json.loads((ja/'sounds.json').read_text())
    for k in list(defs):
        if k.startswith(('rolling','motor')):
            del defs[k]
    mobile={}
    with ThreadPoolExecutor(max_workers=2) as pool:
        for series in 'abcd-':
            x=drive(series) if series!='-' else None
            air=release() if series!='-' else 0
            cached=None
            for inside in [True,False]:
                if x is None:
                    y=quiet[inside]
                else:
                    key=('ai' if inside else 'ao') if series=='a' else series
                    if cached is None or series=='a':
                        cached=timed(key,extract(folder,key))
                    y=fieldmix(key,cached,x,air,inside)
                # Verify that winding tones, fan harmonics and release tails
                # cannot be carried into the unbounded cruise loop.
                assert np.array_equal(y[23*stride:],quiet[inside][23*stride:])
                for key in pool.map(emit,slices(series if x is not None else '',inside,y)):
                    defs[key]={'sounds':['harmony380:'+key]}
                    mobile['h380.'+key]={'category':'neutral','sounds':['sounds/h380/'+key]}
                print(series,'in' if inside else 'out','peak %.3f rms %.3f'%(np.max(np.abs(y)),np.std(y)),flush=True)
                del y
            del x,air
    assert len(mobile)==214
    path=be/'sounds/sound_definitions.json'
    if path.is_file():
        previous=json.loads(path.read_text())['sound_definitions']
        mobile.update({k:v for k,v in previous.items() if not k.startswith(('h380.motor_', 'h380.rolling_'))})
    (ja/'sounds.json').write_text(json.dumps(defs,indent=2)+'\n')
    (be/'sounds/sound_definitions.json').write_text(json.dumps({'format_version':'1.14.0','sound_definitions':mobile},indent=2)+'\n')
    print(len(mobile),'registered sounds')

if __name__=='__main__':
    if len(sys.argv)!=2:raise SystemExit('Usage: python3 art/traction.py EXTRACTED_CLIP_DIRECTORY')
    from field_audio import TIMES
    folder=Path(sys.argv[1])
    for num,_,_ in TIMES.values():
        if len(list(folder.glob(num+'_*.mp3')))!=1:raise SystemExit('Missing or ambiguous input '+num)
    build(folder)
