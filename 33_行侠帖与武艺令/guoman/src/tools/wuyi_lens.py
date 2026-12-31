"""Local single title strip. Only the baked mark is distributed."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageFilter
import numpy as np
def strip():
    root=Path(__file__).resolve().parents[1]/"main/resources/assets/guoman/textures/gui/chord"
    root.mkdir(parents=True,exist_ok=True)
    shape=(420,108); atlas=Image.new("RGBA",(shape[0],shape[1]*6))
    for index,first in enumerate("双三四五六七"):
        mask=Image.new("L",shape)
        for i,(letter,sz,y) in enumerate(zip(first+"剑合璧",(109,102,95,99),(48,47,54,55))):
            font=ImageFont.truetype('C:/Windows/Fonts/STXINGKA.TTF',sz)
            d=ImageDraw.Draw(mask)
            x1,y1,x2,y2=d.textbbox((0,0),letter,font=font)
            d.text((52+i*88-(x1+x2)//2,y-(y1+y2)//2),letter,font=font,fill=255,stroke_width=1)
        layer=Image.new("RGBA",shape,(26,12,5,0))
        layer.putalpha(mask.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.GaussianBlur(1.4)))
        y,x=np.indices((108,420))
        k=(np.sin(y*.076+x*.011)*.25+.44+np.random.default_rng(94).random(x.shape)*.19)
        fill=np.stack((k*28+230,k*85+170,k*173+54,np.array(mask)),axis=-1)
        layer.alpha_composite(Image.fromarray(fill.clip(0,255).astype('uint8')))
        d=ImageDraw.Draw(layer)
        d.rounded_rectangle((363,13,409,97),6,fill=(182,40,26,240),outline=(255,202,124,255),width=2)
        font=ImageFont.truetype('C:/Windows/Fonts/simkai.ttf',37)
        for i,c in enumerate("齐心"):
            d.text((386,34+i*36),c,font=font,anchor='mm',fill=(255,240,185,255),stroke_width=1)
        atlas.alpha_composite(layer,(0,index*shape[1]))
    atlas.save(root/'name.png',optimize=True)
if __name__=='__main__':strip()
