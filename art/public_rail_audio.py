#!/usr/bin/env python3
"""Synthesize original public-release Harmony380 audio. No audio inputs or network."""
from __future__ import annotations

import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import math
from pathlib import Path
import shutil
import subprocess
import tempfile

import numpy as np
from scipy import signal

RATE = 24_000
STRIDE = RATE * 4
OVERLAP = 5_520  # 0.23 s, existing game clip protocol
START_KMH = 200
ROOT = Path(__file__).resolve().parents[1]


def ramp(x):
    u = np.clip(x, 0, 1)
    return (u * u * (3 - 2 * u)).astype(np.float32, copy=False)


def db(level):
    return 10 ** (level / 20)


def band(x, lo, hi, fs=RATE):
    sos = signal.butter(2, [lo, hi], btype="bandpass", fs=fs, output="sos")
    return signal.sosfilt(sos, x).astype(np.float32)


def noise(n, lo, hi, rng, fs=RATE):
    x = band(rng.standard_normal(n, dtype=np.float32), lo, hi, fs)
    return x / max(1e-8, x.std())


def phase(frequency, rate=RATE):
    return (np.cumsum(frequency, dtype=np.float64) / rate % 1 * math.tau).astype(np.float32)


def gauss(t, c, w):
    return np.exp(-((t - c) / w) ** 2).astype(np.float32)


def level(x, rms):
    return (x * (rms / max(1.e-9, x.std()))).astype(np.float32)


def profile(length,cap):
    """Ask the shipped Java Pilot for its actual per-tick acceleration curve."""
    if length < 2500 or length > 100000:
        raise ValueError("profile length outside [2500,100000] m")
    with tempfile.TemporaryDirectory(prefix="public-rail-") as folder:
        p = Path(folder)
        src = p / "AudioTrajectory.java"
        src.write_text("""
import rail380.sim.Pilot;
public class AudioTrajectory {
    public static void main(String[] args) {
        double cap=Double.parseDouble(args[1]);
        var p=new Pilot(Double.parseDouble(args[0]),cap,new double[]{0},new double[]{cap},6);
        // Same sample operator as Circuit.speed(int,double).
        for(int i=0; i<=660; i++)
            System.out.println((p.positionAt(i+.5)-p.positionAt(i-.5))*72);
    }
}
""", encoding="utf-8")
        javac = ([shutil.which("javac")] if shutil.which("javac") else
                 ["java", "-m", "jdk.compiler/com.sun.tools.javac.Main"])
        subprocess.run([*javac, "-encoding", "UTF-8", "-d", str(p), str(src),
                        str(ROOT / "sim/src/main/java/rail380/sim/Pilot.java")], check=True)
        data = subprocess.check_output(["java", "-cp", str(p), "AudioTrajectory", str(length),str(cap)], text=True)
    knots = np.fromstring(data, sep="\n").astype(np.float32)
    if max(knots) <= START_KMH:
        raise ValueError("reference line never reaches 200 km/h")
    idx=int(np.argmax(knots>=START_KMH))
    t200 = float(np.interp(START_KMH, knots[:idx+1], np.arange(idx+1) / 20))
    groups = 8
    if not (15<t200<29) or len(knots)<groups*80+5:
        raise ValueError(f"Circuit envelope changed: 200km/h at {t200:.3f}s")
    t = (np.arange(groups * STRIDE + OVERLAP, dtype=np.float64) / RATE).astype(np.float32)
    speed = np.interp(t * 20, np.arange(len(knots)), knots, right=knots[-1]).astype(np.float32)
    return t, speed, t200, groups


def spatial(x, inside):
    if inside:
        a = .73 * band(x, 55, 1580) + .11 * band(x, 1300, 3150) + .16 * band(x, 74, 390)
        taps = [(.007, .112), (.016, -.076), (.022, .061), (.039, .047)]
    else:
        a = .89 * band(x, 43, 5900) + .11 * band(x, 520, 1440)
        taps = [(.013, .077), (.027, -.070), (.051, .092), (.089, .038)]
    y = a.copy()
    for delay, amount in taps:
        i = int(delay * RATE)
        y[i:] += amount * a[:-i]
    return y


def underlay(t, kmh, inside, rng):
    n = len(t)
    k = ramp(kmh / 36)
    high = ramp(kmh / 200)
    # Airborne and structure-borne noise are independent filtered processes.
    fan = .032 * noise(n, 55, 160, rng) + .010 * noise(n, 175, 485, rng)
    wheel = .038 * noise(n, 43, 151, rng) + .032 * noise(n, 153, 483, rng)
    grain = .017 * noise(n, 425, 1140, rng) + .008 * noise(n, 1210, 2250, rng)
    wind = .020 * noise(n, 100, 420, rng) + .011 * noise(n, 690, 2840, rng)
    if not inside:
        wind += .016 * noise(n, 2420, 5500, rng)
    wheel *= 1 + .10 * noise(n, .65, 2.2, rng)
    y = (fan * (1 - .76 * k) + (wheel + grain * .84) * (.55*k + .45*high)
         + wind * (high * .92 + k * .08))
    y = spatial(y, inside)
    target = db(-43.5 if inside else -36.5)
    norm = y[kmh > 145] if np.count_nonzero(kmh > 145) else y
    return y * (target / norm.std())


# Perceived identities, not measured spectra, reverse-engineered control laws, or recordings.
# Diameter, shaft ratio and growth ladders are artistic parameters for this simulation.
PROFILES = {
    "a": ((.86, 2.35), (436, 5.45, 1.11), (24, 66), (.75, .39, .14, .08)),
    "b": ((.92, 2.49), (586, 4.15, .83), (16, 54), (.83, .24, .28, .11)),
    "c": ((.92, 2.37), (703, 3.42, .66), (28, 88), (.66, .32, .18, .07)),
    "d": ((.89, 2.43), (835, 4.86, .93), (10, 42), (.52, .39, .31, .20)),
}


def motor(series, t, kmh, rng):
    (diameter, ratio), (initial, gradient, bend), (switch1, switch2), mix = PROFILES[series]
    n = len(t)
    slow = noise(n, .28, 2.5, rng)
    flutter = noise(n, 1.1, 7.2, rng)
    rotor_hz = (kmh / 3.6) / (math.pi * diameter) * ratio
    rotor = phase(rotor_hz)
    f = initial + gradient * kmh + bend * np.sqrt(kmh + 1) * 9 + 1.5 * flutter
    fm = phase(2.8 + .21 * rotor_hz + .42 * slow)
    p = phase(f)
    s1 = ramp((kmh-switch1+3.3)/6.6)
    s2 = ramp((kmh-switch2+5.0)/10.0)
    # Soft overlap between the three power-electronics regimes; phase never resets at sector boundaries.
    if series == "a":
        a = np.sin(p + .21*np.sin(fm)) + .32*np.sin(p*2 + .43*np.sin(rotor))
        b = np.sin(phase(f*.73 + .59*rotor_hz)) + .23*np.sin(phase(1.36*f + .7*rotor_hz))
        c = .63*np.sin(phase(.63*f + .72*rotor_hz)) + .31*np.sin(phase(1.51*f))
    elif series == "b":
        a = np.sin(p + .46*np.sin(fm)) + .31*np.sin(phase(.71*f))
        b = .89*np.sin(phase(f*.61 + 1.9*rotor_hz)) + .30*np.sin(phase(f*1.12 + rotor_hz))
        c = .69*np.sin(phase(f*.91 + .83*rotor_hz)) + .27*np.sin(phase(f*.414 + 1.9*rotor_hz))
    elif series == "c":
        a = .61*np.sin(p) + .53*np.sin(phase(f-(9+.57*rotor_hz)))
        b = .66*np.sin(phase(.84*f+1.04*rotor_hz)) + .57*np.sin(phase(.82*f-1.36*rotor_hz))
        c = .63*np.sin(phase(.60*f+1.77*rotor_hz)) + .51*np.sin(phase(.74*f-1.21*rotor_hz))
    else:
        a = .8*np.sin(p + .68*np.sin(fm)) + .34*np.sin(2*p + .37*np.sin(rotor))
        b = .74*np.sin(phase(f*1.18) + .66*np.sin(fm)) + .44*np.sin(phase(.52*f+2.1*rotor_hz))
        c = .47*np.sin(phase(f*1.35+1.7*rotor_hz) + .74*np.sin(fm)) + .40*np.sin(phase(f*.5+2.8*rotor_hz))
    inverter = (a*(1-s1) + b*s1*(1-s2) + c*s2) * (1 + .040*slow + .036*np.sin(2*rotor))
    frame = .56*np.sin(phase(79 + 1.1*rotor_hz)) + .28*np.sin(3.46*rotor)
    mesh = .73*np.sin(phase(5 + 26.5*rotor_hz) + .51*np.sin(3*rotor)) + .20*np.sin(phase(8 + 53*rotor_hz))
    hash_noise = noise(n, 370, 2340, rng) * (.48 + .52*ramp(kmh/12))
    x = (mix[0]*inverter + mix[1]*frame + mix[2]*mesh + mix[3]*hash_noise) * ramp(t/1.5)
    # Remain faintly tonal above 150. Shut off at 200 exactly rather than fading at a fixed clip count.
    speed_db = np.interp(kmh,[0,12,28,55,90,125,155,175,191,200],
                         [0,0,-1,-4,-8,-13,-17,-20,-27,-38])
    return x, (10**(speed_db/20)).astype(np.float32) * (1-ramp((kmh-180)/20))


def clip_series(x, count, *, looping=False):
    shape = ramp(np.arange(OVERLAP, dtype=np.float32) / OVERLAP)
    for i in range(count):
        clip = x[i*STRIDE:(i+1)*STRIDE+OVERLAP].copy()
        if i == 0:
            clip[:OVERLAP] *= (np.sin(shape * (math.pi/2)) if looping else
                               ramp(np.arange(OVERLAP, dtype=np.float32) / (RATE*.024)))
        else:
            clip[:OVERLAP] *= shape
        clip[-OVERLAP:] *= np.cos(shape*(math.pi/2)) if i+1 == count else 1-shape
        yield i, clip


def note(x, rate, begin, pitch, volume, decay):
    a = round(begin * rate)
    t = np.arange(len(x) - a, dtype=np.float32) / rate
    y = np.exp(-t/decay)*np.sin(math.tau*pitch*t)
    y += .15*np.exp(-t/(decay*.44))*np.sin(math.tau*pitch*2.03*t+.2)
    y += .07*np.exp(-t/(decay*.23))*np.sin(math.tau*pitch*2.87*t)
    x[a:] += y * volume * ramp(t/.019)


def fx():
    # All cues are authored here, not recordings. Keep legacy durations and rates.
    r = 44100
    specs = {
        "door_open": .65, "door_close": .65, "closing": .914989,
        "gate_alarm": .124989, "gate_pass": .264989, "issued": .31,
        "pa_sc": 7.0, "pa_tc": 7.0, "pa_aq": 7.0, "pa_smoke": 7.0,
        "brake_in": 4.23, "brake_out": 4.23
    }
    for i,(key,duration) in enumerate(specs.items()):
        rate = r if duration<1 else RATE
        n = round(duration*rate)
        t = np.arange(n, dtype=np.float32)/rate
        x = np.zeros(n,dtype=np.float32)
        if key.startswith("door_"):
            rng=np.random.default_rng(3981+i)
            x = (.0009*noise(n,85,295,rng,rate)+.00061*noise(n,428,875,rng,rate))
            x *= ramp((t-.02)/.115)*ramp((duration-t)/.19)
            if key=="door_close":
                x += .00015*noise(n,500,850,rng,rate)*gauss(t,.545,.044)
            x=level(x,.0105)  # With the existing .105 playback gain, about -59.5 dBFS.
        elif key=="closing":
            for start,pitch in ((.045,571),(.278,699),(.512,571)):
                note(x,rate,start,pitch,.235,.075)
        elif key=="gate_alarm":
            note(x,rate,.005,618,.206,.047)
        elif key=="gate_pass":
            note(x,rate,.01,580,.174,.067); note(x,rate,.088,768,.154,.065)
        elif key=="issued":
            note(x,rate,.01,490,.156,.066); note(x,rate,.097,650,.128,.073)
        elif key.startswith("pa_"):
            env={
              "pa_sc":((.19,523.25),(.38,659.25),(.57,783.99)),
              "pa_tc":((.19,523.25),(.38,698.46),(.57,783.99)),
              "pa_aq":((.19,587.33),(.38,698.46),(.57,880.00)),
              "pa_smoke":((.19,659.25),(.48,523.25))
            }[key]
            for start,pitch in env:
                note(x,rate,start,pitch,.103,.132)
            q=int(.045*RATE)
            x[q:]+=.13*x[:-q]
            x*=1-ramp((t-1.25)/.43)
        else:
            rng=np.random.default_rng(5712+i)
            inside=key.endswith("_in")
            squeal = np.sin(phase(905-72*t+23.2*noise(n,.8,2.6,rng)) + .40*np.sin(math.tau*7.3*t))
            air = .62*noise(n,320,1280,rng)+.31*noise(n,1210,3010,rng)
            hum = .26*noise(n,70,180,rng)
            x=(.10*squeal*gauss(t,2.10,.71)+air*(gauss(t,1.09,.82)+.52*gauss(t,2.43,.41))
               +hum*gauss(t,.85,.64))
            x=spatial(x,inside)
            x=level(x,.0062 if inside else .0166)
        x *= ramp(t/.007) * ramp((duration-t)/(.019 if duration<=1 else .18))
        yield key, rate, x.astype(np.float32,copy=False)


def emit(folder, sample):
    key,rate,x=sample
    if not np.isfinite(x).all() or max(abs(x))>=.96:
        raise ValueError(f"signal clipped or invalid: {key}")
    out=folder/(key+".ogg")
    subprocess.run(["ffmpeg","-loglevel","error","-nostdin","-y","-f","f32le","-ar",str(rate),
                    "-ac","1","-i","pipe:0","-map_metadata","-1","-flags:a","+bitexact","-fflags","+bitexact",
                    "-c:a","libvorbis","-q:a","4","-threads","1",str(out)],input=x.tobytes(),check=True)
    return key, {
        "duration": len(x)/rate, "rate":rate, "peak_dbfs":round(20*math.log10(max(1.e-12,max(abs(x)))),2),
        "rms_dbfs":round(20*math.log10(max(1.e-12,float(np.sqrt(np.mean(x*x))))),2),
        "sha256":hashlib.sha256(out.read_bytes()).hexdigest()
    }


def build(args):
    t,kmh,seam,groups=profile(args.profile_length,args.profile_cap)
    xdir=args.output.resolve()
    xdir.mkdir(parents=True,exist_ok=True)
    print(f"Pilot reaches speed 200 at {seam:.3f}s; use STARTUP_CLIPS={groups}, encoded through {4*groups+.23:.2f}s",flush=True)
    parts={}
    with tempfile.TemporaryDirectory(prefix="public-rail-pack-") as spool, ThreadPoolExecutor(max_workers=args.jobs) as pool:
        folder=Path(spool)
        run=lambda cues: parts.update(pool.map(lambda x:emit(folder,x),cues))
        for inside in [True,False]:
            tag="in" if inside else "out"
            bed=underlay(t,kmh,inside,np.random.default_rng(380421+inside))
            for i,series in enumerate("abcd"):
                raw,envelope=motor(series,t,kmh,np.random.default_rng(380700+i))
                take=spatial(raw,inside)
                t_nom=take[(t>=2)&(kmh<23)]
                take*=db(-25.2 if inside else -22.2)/t_nom.std()
                m=take*envelope
                if np.any(m[kmh>=200]):
                    raise AssertionError("traction survives 200 km/h")
                x=bed+m
                run((f"motor_{series}_{tag}_{seg:02d}",RATE,clip) for seg,clip in clip_series(x,groups))
                print(f"synthesized {series.upper()} {tag} ({groups} clips)",flush=True)
            tt=np.arange(3*STRIDE+OVERLAP,dtype=np.float32)/RATE
            loop=underlay(tt,np.full_like(tt,200),inside,np.random.default_rng(381521+inside))
            run((f"rolling_{tag}_{seg}",RATE,clip) for seg,clip in clip_series(loop,3,looping=True))
        run(fx())
        for f in folder.glob("*.ogg"):
            shutil.copyfile(f,xdir/f.name)
    about={
        "description":"Original mathematical synthesis, CC0-1.0; not field recordings or voices.",
        "clip_seconds":4.23,"clip_stride_seconds":4.0,"overlap_seconds":.23,
        "nominal_profile_m":args.profile_length,"nominal_profile_cap_kmh":args.profile_cap,"time_to_200_s":round(seam,6),
        "startup_clips":groups,"assets":dict(sorted(parts.items()))
    }
    if args.manifest:
        args.manifest.write_text(json.dumps(about,indent=2)+"\n",encoding="utf-8")
    if args.events:
        args.events.write_text(json.dumps({key:{"sounds":["harmony380:"+key]} for key in sorted(parts)},
                                          indent=2)+"\n",encoding="utf-8")
    print(f"wrote {len(parts)} mono Oggs to {xdir}",flush=True)


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("output",type=Path,help="Staging directory for generated Ogg files.")
    p.add_argument("--profile-length",type=int,default=6364,help="Reference stop-to-stop Circuit leg length in meters.")
    p.add_argument("--profile-cap",type=int,choices=[225,350],default=350)
    p.add_argument("--jobs",type=int,choices=range(1,5),default=2)
    p.add_argument("--manifest",type=Path)
    p.add_argument("--events",type=Path,help="Optional sounds.json event map; no in-place project edits.")
    build(p.parse_args())


if __name__=="__main__":
    main()
