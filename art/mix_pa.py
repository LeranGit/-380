"""Mix private bilingual PA previews from corresponding TTS MP3 source pairs."""
import numpy as np
from scipy import signal
from pathlib import Path
from subprocess import run, check_output
SR=24000
def ff(*args):return ['ffmpeg','-nostdin','-loglevel','error','-threads','1',*args]
def read(file):
    return np.frombuffer(check_output(ff('-i',file,'-ac','1','-ar',str(SR),'-f','f32le','-')),dtype='<f4').astype(float)
def save(file,y):
    run(ff('-y','-f','f32le','-ar',str(SR),'-ac','1','-i','-','-map_metadata','-1','-c:a','libvorbis','-q:a','5',file),input=y.astype('<f4').tobytes(),check=True)
def rms(y):return np.sqrt(np.mean(y**2))
def db(a):return 20*np.log10(np.maximum(a,1e-8))
def timing(y):
    frames=rms_by_block(y)
    active=np.flatnonzero(frames>10**(-50/20))
    return active[0]/100,(active[-1]+1)/100
def rms_by_block(y):
    return np.sqrt(np.mean(y[:len(y)//240*240].reshape(-1,240)**2,axis=1))
# Short, sparse train interior reflections. Deliberately no chime or extra ambient sound.
h=np.zeros(int(.18*SR));h[0]=1
for delay,gain in [(0.0092,.064),(.0144,-.038),(.0195,.052),(.033,.026),(.042,.017),(.049,-.013)]:
    h[round(delay*SR)]=gain
t=np.arange(len(h))/SR
h+=np.random.default_rng(86).normal(0,.003,len(t))*(t>.012)*np.exp(-t/.043)
def pa(y):
    y=signal.sosfilt(signal.butter(2,[145,7050],'bandpass',fs=SR,output='sos'),y)
    y+=.115*signal.sosfilt(signal.butter(2,[1150,3150],'bandpass',fs=SR,output='sos'),y)
    y=signal.fftconvolve(y,h)
    levels=rms_by_block(y)
    y*=10**(-16.5/20)/rms(levels[levels>.014])
    return np.tanh(y*.94)*1.05
for name in ['sc','tc','aq','smoke']:
    pair=[]
    for lang in ['zh','en']:
        src='g'+name+('_en' if lang=='en' else '')+'.mp3'
        voice=pa(read(src))
        x=np.zeros(SR*7//2)
        first=timing(voice)[0]
        i=round(((.1 if lang=='zh' else .04)-first)*SR)
        x[max(0,i):i+len(voice)]=voice[max(0,-i):]
        x[:240]*=np.sin(np.linspace(0,np.pi/2,240))**2
        assert np.max(abs(x))<.9
        pair.append(x)
        print(name,lang,timing(x),'peak',round(db(np.max(np.abs(x))),1),'rms',round(db(rms(x)),1))
        save(f'pa_{name}_{lang}.ogg',x)
    full=np.concatenate(pair)
    out=f'pa_{name}.ogg'
    save(out,full)
    check=read(out)
    assert abs(len(full)-len(check))<1024 and np.max(np.abs(check))<.95
    print(out,'length',len(check)/SR,'peak',round(db(np.max(np.abs(check))),2),'rms',round(db(rms(check)),2))
