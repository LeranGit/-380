"""Render a small offline set of Noto CJK glyph strokes for dynamic displays.

No fonts are bundled. Glyph outlines are sampled at 18 pixels; the resource
contains only the horizontal stroke runs required by this route.
"""
import os
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT=Path(__file__).resolve().parents[1]
font=ImageFont.truetype(os.getenv("H380_FONT","/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc"),18,index=2)
chars=set("0123456789ABCDHRC站台次列车即将到达下一站分秒本站发车暂停候车环线开往行乘方向安庆西舒城东桐城东逆时针两分钟一班")
for filename in ["Circuit.java","LocalStation.java","StationDistrict.java","Lounges.java","StationInteriors.java"]:
    src=(ROOT/"src/main/java/rail380/app"/filename).read_text("utf-8")
    chars.update(c for c in src if "一"<=c<="龥")
chars.update(c for c in (ROOT/"art/shucheng.py").read_text("utf-8") if "一"<=c<="龥")
data=[]
for c in sorted(chars):
    im=Image.new("L",(22,22))
    ImageDraw.Draw(im).text((11,10),c,font=font,fill=255,anchor="mm")
    spans=[]
    for y in range(22):
        begin=-1
        for x in range(23):
            on=x<22 and im.getpixel((x,y))>=110
            if on and begin<0: begin=x
            elif not on and begin>=0:
                spans.extend((begin,y,x))
                begin=-1
    assert spans,c
    data.append("glyph"+c+" 22 22 "+" ".join(map(str,spans)))
(ROOT/"src/main/resources/assets/harmony380/loop_letters.txt").write_text(chr(10).join(data)+chr(10),encoding="utf-8")
print("Ring glyphs:",len(chars))
