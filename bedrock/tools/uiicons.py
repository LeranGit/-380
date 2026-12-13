"""Small original, text-free glyphs for the Bedrock action form buttons."""
from pathlib import Path
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1]/'RP'/'textures'/'ui'/'h380'
ROOT.mkdir(exist_ok=True,parents=True)
blue='#008de5';sky='#27baff';dark='#0664b8';pale='#cbf4ff';white='#ffffff'
for key in ('search','train','board','pay','gate','ticket','back'):
    img=Image.new('RGBA',(128,128))
    d=ImageDraw.Draw(img)
    def box(coords,fill,r=0):d.rounded_rectangle(coords,r,fill=fill)
    def path(coords,fill,width):d.line(coords,fill=fill,width=width,joint='curve')
    def dot(coords,fill):d.ellipse(coords,fill=fill)
    box((5,5,122,122),white,28)
    for row in range(11,117):
        h=(row-11)/105
        c=(int(22*(1-h)),int(183-58*h),int(255-28*h))
        edge=11+round(21-max(0,441-max(0,abs(row-63.5)-31.5)**2)**.5)
        d.line((edge,row,127-edge,row),c,1)
    if key=='search':
        path([(67,68),(96,97)],white,12);dot((26,24,83,81),white);dot((36,34,73,71),blue)
    if key=='board':
        box((24,28,102,90),white,9);box((31,35,95,83),dark,5)
        for j in (45,59,73):
            path([(39,j),(56,j)],sky,5);path([(65,j),(86,j)],white,5)
        box((58,86,68,99),white);box((43,96,83,101),white,2)
    if key=='train':
        path([(47,83),(32,102)],white,8);path([(80,83),(95,102)],white,8)
        box((31,22,96,89),white,17);box((48,27,79,32),sky,2)
        box((37,38,90,65),dark,7);box((61,38,66,66),white)
        for x in (44,84):dot((x-5,71,x+5,81),blue)
    if key=='pay':
        d.polygon([(25,55),(45,31),(82,31),(102,55),(64,100)],white)
        d.polygon([(34,55),(49,38),(78,38),(93,55),(64,90)],'#11ba6a')
        d.polygon([(34,55),(49,38),(78,38),(93,55)],'#75ffad')
        d.polygon([(52,55),(63,38),(76,55),(64,90)],'#d8ffe1')
    if key=='gate':
        for x in (24,84):
            box((x,26,x+19,100),white,5);box((x+4,36,x+15,45),'#11ba6a',2)
        path([(64,92),(64,37)],white,7);path([(47,54),(64,37),(81,54)],white,8)
    if key=='ticket':
        box((20,35,107,92),white,8)
        for x in (18,108):dot((x-9,55,x+9,72),blue)
        for y in (41,54,67,80):box((75,y,79,y+6),sky,2)
        box((35,49,65,56),dark,3);box((35,66,58,73),blue,3)
    if key=='back':
        path([(58,30),(26,63),(58,96)],white,11);path([(32,63),(102,63)],white,11)
    img.resize((48,48),Image.Resampling.LANCZOS).save(ROOT/(key+'.png'),optimize=True)
