"""Generate the onboard LED glyph sheet and the immutable station-name index."""
import os,string
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from pa_voice import names, spelling

ROOT=Path(__file__).resolve().parents[1]
assets=ROOT/"src/main/resources/assets/harmony380"
font=os.getenv("H380_FONT","/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc")
chinese=ImageFont.truetype(font,19,index=2)
latin=ImageFont.truetype(font,21,index=2)
stations=names()
assert len(stations)==len(set(stations))==403
(assets/"pa.tsv").write_text("".join(f"{x}\t{spelling(x)}\n" for x in stations),encoding="utf-8")
alphabet=set(" "+string.ascii_letters+"".join(stations)+"下一站本站即将到达本次列车全列禁烟")
assert len(alphabet)<=512
sheet=Image.new("RGB",(1024,512),"#0b1119")
d=ImageDraw.Draw(sheet)
info=[]
for i,ch in enumerate(sorted(alphabet)):
    cjk=ord(ch)>127
    f=chinese if cjk else latin
    x,y=32*(i%32),32*(i//32)
    w=round(f.getlength(ch))+int(cjk)
    assert 0<w<=28
    # Every glyph occupies its actual advance, including the blank space.
    d.text((x+2,y+14 if cjk else y+13),ch,font=f,anchor="lm",fill="#ffcc62" if cjk else "#a2f1ed")
    info.append(f"{ord(ch)} {w}\n")
(assets/"pa-glyphs.txt").write_text("".join(info),encoding="ascii")
dest=assets/"textures/pa_led.png"
sheet.save(dest,optimize=True)
dest.with_suffix(".png.mcmeta").write_text('{"texture":{"blur":true,"clamp":true}}\n')
print(f"LED atlas: {len(info)} glyphs and {len(stations)} names")