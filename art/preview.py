"""Draw the four nose variants using the Java renderer that the mod ships."""
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
root=Path(__file__).resolve().parents[1]
if __name__=='__main__':
    subprocess.run(['bash','client/tools/tour.sh','stills'],cwd=root,check=True)
    out=Image.new('RGB',(1640,1044),'#edf3f7')
    g=ImageDraw.Draw(out)
    style=ImageFont.truetype('DejaVuSans-Bold.ttf',26)
    for j,n in enumerate([0,16,17,18]):
        x=20+810*(j%2);y=20+509*(j//2)
        g.text((x,y),'CRH380'+'ABCD'[j],font=style,fill='#0e3047')
        im=Image.open(root/f'build/tour{n}.png')
        out.paste(im.resize((790,444),Image.Resampling.LANCZOS),(x,y+43))
    out.save(root/'art/preview.png',optimize=True)
