#!/usr/bin/env python3
"""Offline, scripted passenger announcements. No recordings or network calls.

Read docs/voice.md for the exact model, style provenance, file hashes and
commands. This script is NOT run during compilation or inside Minecraft.
"""
from __future__ import annotations
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
import argparse
import json
import os
import re
import subprocess
import numpy as np
from scipy import signal

ROOT = Path(__file__).resolve().parents[1]
MODEL = {
    "model.onnx": "94b973941b1852754f979be5d5e20be666d5c81d9bb886b88ae1dc85c9b895ca",
    "tokenizer.json": "5715a60b09d5e4b9074435d68c6ccd5675b9d48b220e109fdea3cda681e23d15",
    "zf_001.bin": "0a89ec12bb93fb9c74077924daf02568baad64e1f869389f5aaee01a386035f8",
    "zf_008.bin": "23e20843a71fb8c5f6b984c8d4e74dd590251aeb8f620cb07a57e1485d726b0c",
    "zf_019.bin": "ab5906846335ac1227c47fd04be8b7b10a47c3ee77729296cc4c0f3f8fe79073",
}
# Fixed, fully reviewed phonemes, not automatic guesses from a city-name dictionary.
# Third-tone sandhi applies across the prefix/suffix boundary. 圩 in a lowland
# place name means an embanked polder (wéi); 长 in this line's names is cháng.
PRONUNCIATION = """
舒 shu ㄕㄨ1   城 cheng ㄔㄥ2   东 dong ㄉ中1   安 an ㄢ1   庆 qing ㄑ应4   西 xi ㄒㄧ1
晓 xiao ㄒ要3  桃 tao ㄊㄠ2   溪 xi ㄒㄧ1   白 bai ㄅㄞ2   马 ma ㄇㄚ3
石 shi ㄕ十2   桥 qiao ㄑ要2   清 qing ㄑ应1  龙 long ㄌ中2   眠 mian ㄇ言2
疏 shu ㄕㄨ1   文 wen 文2   孔 kong ㄎ中3   青 qing ㄑ应1   桐 tong ㄊ中2
双 shuang ㄕ王1  港 gang ㄍㄤ3   练 lian ㄌ言4   潭 tan ㄊㄢ2   朱 zhu ㄓㄨ1
宜 yi ㄧ2   红 hong ㄏ中2   新 xin ㄒ阴1   临 lin ㄌ阴2  长 chang ㄔㄤ2  大 da ㄉㄚ4
畈 fan ㄈㄢ4   田 tian ㄊ言2   原 yuan 元2   庄 zhuang ㄓ王1   圩 wei 为2
岭 ling ㄌ应3  岫 xiu ㄒ又4   岗 gang ㄍㄤ3   麓 lu ㄌㄨ4   峰 feng ㄈㄥ1
洲 zhou ㄓㄡ1  湾 wan 万1   渡 du ㄉㄨ4   浦 pu ㄆㄨ3   坞 wu ㄨ4   林 lin ㄌ阴2
松 song ㄙ中1  竹 zhu ㄓㄨ2
"""
units = PRONUNCIATION.split()
D = {k: (roman, syllable) for k, roman, syllable in zip(*[iter(units)] * 3, strict=True)}
RATE = 24000

def names():
    src = (ROOT/"src/main/java/rail380/app/Circuit.java").read_text("utf-8")
    def read(key):
        part = src.split(" "+key+"=",1)[1].split(";",1)[0]
        return re.findall(r'"([一-龥]+)"',part)
    prefixes = read("PREFIX")
    endings = read("END")
    assert len(prefixes)==23 and len(endings)==20
    return ["舒城东","桐城东","安庆西"] + [
        p+e for i,p in enumerate(prefixes) if i not in (0,11,22) for e in endings
    ]

def spelling(name):
    return {"舒城东":"Shucheng East","桐城东":"Tongcheng East","安庆西":"Anqing West"}.get(
        name,"".join(D[x][0] for x in name).capitalize())

def pron(name):
    phon = [D[k][1] for k in name]
    for i in range(len(phon)-1):
        if phon[i][-1]=="3" and phon[i+1][-1]=="3":
            phon[i]=phon[i][:-1]+"2"
    return "".join(phon)

def digest(data):
    return sha256(data).hexdigest()

class Voice:
    def __init__(self, folder, cache):
        import onnxruntime as ort
        self.cache = cache
        cache.mkdir(parents=True,exist_ok=True)
        for name,h in MODEL.items():
            if digest((folder/name).read_bytes())!=h:
                raise ValueError(f"Model input changed: {name}")
        self.tokens = json.loads((folder/"tokenizer.json").read_bytes())["model"]["vocab"]
        self.styles = np.mean([np.fromfile(folder/key,"<f4").reshape(-1,256)
                               for key in MODEL if key.endswith(".bin")],axis=0)
        options=ort.SessionOptions()
        options.intra_op_num_threads=2
        options.inter_op_num_threads=1
        options.execution_mode=ort.ExecutionMode.ORT_SEQUENTIAL
        self.model=ort.InferenceSession(folder/"model.onnx",options,providers=["CPUExecutionProvider"])

    def __call__(self, text, speed=.975, split_after=None):
        key=digest(json.dumps([MODEL,text,speed],sort_keys=True).encode())
        path=self.cache/(key+".pcm")
        ids=[self.tokens[x] for x in text]
        timing=path.with_suffix(".frames")
        if not path.is_file() or not timing.is_file():
            audio,frames=self.model.run(None,{
                "input_ids":np.asarray([[0,*ids,0]],np.int64),
                "style":self.styles[len(ids)-1:len(ids)],
                "speed":np.asarray([speed],np.float32)
            })
            assert np.sum(frames)*600==len(audio)
            frames.astype("<i4").tofile(timing)
            tmp=path.with_suffix(".tmp")
            audio.astype("<f4").tofile(tmp)
            tmp.replace(path)
        x=np.fromfile(path,"<f4").astype(np.float64)
        # Do not cut off plosives, aspirated initials or quiet finals.
        f=np.flatnonzero(np.abs(x)>.008*np.max(np.abs(x)))
        trim=max(0,f[0]-2000)
        x=x[trim:f[-1]+2950]
        x=signal.sosfilt(signal.butter(2,[105,6850],"bandpass",fs=RATE,output="sos"),x)
        rms=np.sqrt(np.mean(x*x))
        x=.81*np.tanh(x*(.116/rms))
        x[:280]*=np.linspace(0,1,280)
        x[-380:]*=np.linspace(1,0,380)
        if split_after is None:
            return x
        frames=np.fromfile(timing,"<i4")
        assert text.startswith(split_after)
        # Phone-aligned split within the punctuation pause, not a search
        # for silence inside the (possibly two-syllable) station name.
        comma=len(split_after.rstrip())
        cut=600*int(frames[:comma].sum())-trim
        onset=600*int(frames[:1+len(split_after)].sum())-trim
        envelope=signal.convolve(np.abs(x),np.ones(800)/800,mode="same")
        a,b=cut-1720,onset-750
        assert 0<a<b<len(x)
        start=a+int(np.argmin(envelope[a:b]))
        phrase=x[start:].copy()
        phrase[:220]*=np.linspace(0,1,220)
        assert len(phrase)>.47*RATE
        return x,phrase

def gap(s):
    return np.zeros(round(RATE*s))

def chime(a,b):
    y=gap(.97)
    for chord,at in ((a,.04),(b,.30)):
        part=y[round(at*RATE):]
        t=np.arange(len(part))/RATE
        env=np.minimum(1,t/.016)*np.minimum(1,(t[-1]-t)/.18)*np.exp(-6*t)
        for i,amp in ((1,.127),(2.009,.024),(3,.009)):
            part+=amp*env*np.sin(2*np.pi*chord*i*t)
    return y

def encode(x):
    raw=subprocess.check_output([
        "ffmpeg","-loglevel","error","-nostdin","-f","f32le","-ar",str(RATE),"-ac","1",
        "-i","pipe:0","-map_metadata","-1","-flags:a","+bitexact","-fflags","+bitexact",
        "-ar","16000","-c:a","libvorbis","-q:a","0","-threads","1","-f","ogg","pipe:1"
    ],input=x.astype("<f4").tobytes())
    assert raw[:4]==b"OggS"
    return raw

def clips(voice,limit=None):
    # A whole sentence per event, not a queue of delays dependent on frame rate.
    no_smoking=np.concatenate((chime(740,554),voice("ㄅㄣ3ㄘㄭ4/ㄌㄝ4ㄔㄜ1/ㄑ元2ㄌㄝ4/ㄐ阴4言1.",1.06),
        gap(.19),voice("smˈOkɪŋ ɪz pɹəhˈɪbətᵻd θɹuːˈaʊt ðə tɹˈAn.",1.045),gap(.16)))
    yield "safety",no_smoking
    next_zh="ㄒ压4ㄧ2ㄓㄢ4. "
    near_zh="ㄐㄧ2ㄐ阳1/ㄉㄠ4ㄉㄚ2, "
    next_en=voice("nˈɛkst stˈAʃən,")
    near_en=voice("əɹˈIvɪŋ æt,")
    for i,name in enumerate(names()[:limit]):
        whole,zh=voice(next_zh+pron(name)+".",.925,split_after=next_zh)
        # Proper names stay in Mandarin. Only the directional suffixes of the
        # three established stops are translated on the English channel.
        en=zh
        if i<3:
            en=voice(["ʃˈuːtʃˌɛŋ ˈiːst.","tˈʊŋtʃˌɛŋ ˈiːst.","ˈɑːntʃˌɪŋ wˈɛst."][i],.97)
        for tag,head,first,second in [
            ("next",chime(554,740),whole,next_en),
            ("near",chime(830,622),np.concatenate((voice(near_zh.rstrip()),zh)),near_en)]:
            yield f"{tag}_{i:03d}",np.concatenate(
                (head,first,gap(.26),second,gap(.08),en,gap(.18)))

def pack(folder,cache,dest,limit):
    meta={"model":MODEL,"rate":16000,"assets":{},"stations":[]}
    for name in names()[:limit]:
        meta["stations"].append({"zh":name,"en":spelling(name),"phon":pron(name)})
    voice=Voice(folder,cache)
    dest.mkdir(parents=True,exist_ok=True)
    with ZipFile(dest/"pa-next.zip","w") as nxt, ZipFile(dest/"pa-near.zip","w") as near:
        for n,(key,samples) in enumerate(clips(voice,limit)):
            data=encode(samples)
            meta["assets"][key]={"sha256":digest(data),"samples":len(samples)*2//3}
            bank=near if key.startswith("near_") else nxt
            bank.writestr(ZipInfo(key+".ogg"),data,compress_type=ZIP_DEFLATED)
            if n%40==0 or limit:
                print(n,key,round(len(samples)/RATE,3),len(data),flush=True)
    (dest/"pa-manifest.json").write_text(
        json.dumps(meta,ensure_ascii=False,indent=2,sort_keys=True)+"\n",encoding="utf-8")

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("model",type=Path)
    p.add_argument("workdir",type=Path)
    p.add_argument("destination",type=Path)
    p.add_argument("--limit",type=int)
    args=p.parse_args()
    pack(args.model,args.workdir,args.destination,args.limit)
