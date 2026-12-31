"""The far side of the End tear. Run locally with Python 3 + numpy + Pillow."""
from pathlib import Path
import numpy as np
from PIL import Image
def bake():
    dim=512
    y,x=np.indices((dim,dim));x=(x-255.5)/256;y=(y-255.5)/256
    a=np.arctan2(y,x)
    r=np.hypot(x,y)
    rng=np.random.default_rng(2256)
    def noise(k):
        field=Image.fromarray(rng.standard_normal((k,k)).astype('float32'))
        return np.asarray(field.resize((dim,dim),Image.Resampling.BICUBIC))
    f=noise(10)*.46+noise(21)*.26+noise(48)*.17+noise(138)*.107+noise(300)*.065
    q=a+r*6.2+f*.16
    arc=np.sin(q*7+.88*np.sin(q*3)+.41*f)+.24*np.sin(23*q+f)+.29*np.cos(4*q-r)
    p=(.55+.24*arc+.23*f)*(.92-.51*np.minimum(r,1))+np.exp(-7.8*r*r)*.81
    color=np.stack([np.interp(p,[0,.18,.35,.52,.72,.91,1.1,1.47],c) for c in (
        [25,80,170,224,255,255,255,255],[8,18,32,55,108,164,217,254],[42,51,28,12,9,32,110,213])],-1)
    color+=np.round(noise(400))[:,:,None]*2
    out=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/textures/prologue/ember.png'
    out.parent.mkdir(parents=True,exist_ok=True)
    Image.fromarray(np.clip(color,0,255).astype(np.uint8)).save(out)
if __name__=='__main__':bake()
