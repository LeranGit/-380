"""Both renderers sample a 160x26 moving window. No text is painted on the shell."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import os,shutil
assets=Path(__file__).resolve().parents[1]/'src/main/resources/assets/harmony380/textures'
def generate():
    img=Image.new('RGB',(1024,2048),'#0b1119')
    font=ImageFont.truetype(os.getenv('H380_FONT','/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc'),80,index=2)
    latin=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',84)
    def put(text,x,y,width,height,f=font):
        l,t,r,b=f.getbbox(text)
        src=Image.new('L',(r-l,b-t))
        ImageDraw.Draw(src).text((-l,-t),text,font=f,fill=255)
        alpha=src.resize((width,height),Image.Resampling.LANCZOS)
        img.paste('#ffc34d',(x,y,x+width,y+height),alpha)
    for n in range(381):
        x,y=168*(n%6)+4,30*(n//6)+2
        put('时速',x+4,y+3,41,20)
        put(str(n),x+104-17*len(str(n)),y+3,len(str(n))*16,20,latin)
        put('km/h',x+110,y+7,46,15,latin)
    for i,(zh,en) in enumerate([('下一站  舒城东','Next station  Shucheng East'),('下一站  桐城东','Next station  Tongcheng East'),('下一站  安庆西','Next station  Anqing West'),('本次列车全列禁烟','Smoking is prohibited throughout the train')]):
        y=30*(64+i)+2
        put(zh,166,y+2,154,22)
        put(en,340,y+3,430 if i==3 else 296,21,latin)
    img.save(assets/'passenger_info.png',optimize=True)
    (assets/'passenger_info.png.mcmeta').write_text('{"texture":{"blur":true,"clamp":true}}\n')
    shutil.copyfile(assets/'passenger_info.png',assets.parents[5]/'bedrock/RP/textures/entity/passenger_info.png')
if __name__=='__main__':generate()
