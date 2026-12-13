"""Recover traction bands from local field recordings. Requires NumPy/SciPy and FFmpeg.
All frequencies are acoustic and clip-specific. See SOUND.md for input provenance.
"""
import subprocess
import numpy as np
from scipy import signal,ndimage
from pathlib import Path
import hashlib
RATE=12000
# Clip index, window in seconds inside it. Cabin and platform are separate takes on A.
TIMES={'ai':('01',1.7,50.6),'ao':('03',7.1,41.0),'b':('05',3.55,53.0),
       'c':('06',19.1,45.5),'d':('07',6.7,30.5)}
def soft(u):
    u=np.clip(u,0,1)
    return u*u*(3-2*u)
def load(folder,profile):
    num,start,end=TIMES[profile]
    name,=Path(folder).glob(num+'_*.mp3')
    raw=subprocess.check_output(['ffmpeg','-nostdin','-v','error','-xerror','-i',str(name),
        '-map','0:a:0','-ac','1','-ar',str(RATE),'-f','f32le','pipe:1'])
    x=np.frombuffer(raw,np.float32)
    i,j=round(start*RATE),round(end*RATE)
    if len(x)<j: raise ValueError(str(name)+' is too short for this profile')
    print(profile,name.name,hashlib.sha256(name.read_bytes()).hexdigest()[:16],flush=True)
    return x[i:j],start

def window(f,t,profile):
    # First registration is based on the recording, never the nameplate PWM frequency.
    mask=np.zeros((len(f),len(t)),np.float32)
    def add(center,width,weight=1):
        c=np.broadcast_to(center,t.shape)
        w=np.broadcast_to(width,t.shape)
        # Interpolate in frequency with soft edges. Avoid a rectangular spectral gate.
        a=(f[:,None]-c[None,:])/w[None,:]
        v=np.exp(-.5*np.minimum(12,np.abs(a))**2)*weight
        np.maximum(mask,v,out=mask)
    if profile=='ai':
        base=np.interp(t,[0,10.9,11.5,13.5,15.5,17.5,19.5,21.5,23.5,25.5,28,30,32,34.5,36,51],
             [800,800,815,870,914,962,996,1026,1052,1078,1106,1134,1160,1207,1273,1273])
        add(base,8+4*soft((t-11)/12))
        for i,w in [(2,.87),(3,.84),(4,.50),(5,.35)]:
            add(base*i,10+5*i+10*soft(t/18),w*soft((33-t)/9))
        # Loosened lower sidebands near 636 Hz at the synchronisation transition.
        for offset in [-1,1]:
            side=637+offset*np.interp(t,[29,35,40,50],[48,60,68,78])
            add(side,7,soft((t-31)/5))
        add(2*base+42,13,.54*soft((t-33)/5))
    elif profile=='ao':
        base=np.interp(t,[7,12,14.65,16,18,19.5,21.5,24,25.7,27,30,34,40],
            [802,803,799,849,942,990,1099,1200,1267,1256,1235,1227,1219])
        add(base,10,.98-.73*soft((t-23)/1.3)*soft((30-t)/2.4))
        for i in (2,3,4):
            add(base*i,9+6*i,[0,0,.64,.87,.40][i]*soft(((24 if i==2 else 20.5)-t)/2.1))
        add(np.interp(t,[24,40],[565,540]),10,soft((t-24)/3))
        add(np.interp(t,[24,40],[680,704]),10,soft((t-24)/3))
    elif profile=='b':
        base=np.interp(t,[3,7.65,8,10,12,15,18,20.3,24,28,30,32,35,37,49,56],
            [345,346,358,429,499,604,709,778,812,844,855,897,922,935,935,939])
        for n,w in enumerate([1,.88,.74,.77,.65,.58],1):
            add(n*base,5+n*(4+4*soft((t-18)/15)),w*(1 if n<3 else soft((29-t)/10)))
    elif profile=='c':
        delta=np.interp(t,[19,21,23,25,27,29,32,35,38,41,44,46],[0,1,3,5,9,11,14,17.5,20,23,26,27])
        for n,w in enumerate([1,.78,.60,.48,.29],1):
            for side in [-1,1]:
                add((900+side*delta)*n,4+n*(2+.21*delta),w)
    else:
        base=np.interp(t,[6.7,7.5,8.5,9.5,10.5,11.5,12.5,13.5,16.5,19.5,20.5,24.5,27.5,28.5,30.5],
            [24,34,52,76,96,116,140,158,233,300,312,397,452,488,526])
        # The D's broad random-modulation component is not stationary hiss.
        add(base,6+base/73,soft((base-42)/60))
        add(1100,23+base*.067,.64)
        add(2200,65+base*.149,.99)
        for h in (355,706,1407,1758):
            mask*=1-.98*np.exp(-.5*((f[:,None]-h)/6)**2)
    return np.clip(mask,0,1)
def recover(x,start,profile):
    L=3072; hop=192
    f,u,z=signal.stft(x,RATE,window='hann',nperseg=L,noverlap=L-hop)
    t=u+start;f=f.astype('float32');t=t.astype('float32')
    mask=window(f,t,profile)
    mag=np.abs(z)
    # Track the non-tonal floor on either side of each narrow band; suppress clicks
    # with a temporal median, preserving the field recording's original phase.
    local=ndimage.gaussian_filter(mag*(1-mask),[15,2])/(ndimage.gaussian_filter(1-mask,[15,2])+.001)
    snr=mag/(local+.0000001)
    div=(.90 if profile=='d' else 1.45)
    gain=(.12+.88*snr**2/(snr**2+div**2))
    gain=ndimage.gaussian_filter(gain,[.6,2.0])
    if profile in ('ai','ao'):
        transient=ndimage.median_filter(mag,size=(1,13))
        gain*=np.minimum(1.,(2.4*transient+.000002)/(mag+.0000001))
    def synth(m):
        return signal.istft(m,RATE,window='hann',nperseg=L,noverlap=L-hop)[1][:len(x)].astype('float32')
    y=synth(z*mask*gain)
    # A short block limiter prevents any one mic bump or HVAC harmonic dominating.
    env=np.sqrt(np.maximum(1e-12,ndimage.uniform_filter1d(y*y,size=RATE//3)))
    slow=np.sqrt(np.maximum(1e-12,ndimage.uniform_filter1d(y*y,size=RATE*2)))
    ref=np.percentile(slow,70)
    y*=np.minimum(1,2.65*ref/(env+1e-8))
    y*=np.clip(ref/(slow+1e-8),.49,2.8)**.66
    y*=.086/max(.000001,np.std(y))
    y*=soft(np.arange(len(y))/(.40*RATE))*soft(np.arange(len(y))[::-1]/(RATE*.60))
    outside=mask<.02; core=mask>.48
    def ratio(a):
        return 10*np.log10(max(1e-18,np.sum(np.abs(a[core])**2))/max(1e-18,np.sum(np.abs(a[outside])**2)))
    _,_,restored=signal.stft(y,RATE,window='hann',nperseg=L,noverlap=L-hop)
    print('band / remainder dB',round(ratio(z),2), round(ratio(restored),2),
          'gain before levelling dB',round(20*np.log10(np.std(synth(z*mask*gain))/np.std(x)),1),flush=True)
    return y
def extract(folder,profile,out=None):
    x,start=load(folder,profile)
    y=recover(x,start,profile)
    if out:
        np.save(Path(out)/(profile+'_field.npy'),x)
        np.save(Path(out)/(profile+'_clean.npy'),y)
    return signal.resample_poly(y,2,1).astype('float32')
if __name__=='__main__':
    import sys
    for profile in TIMES:extract(sys.argv[1],profile,sys.argv[2])
