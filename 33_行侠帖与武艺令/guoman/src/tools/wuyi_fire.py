"""Periodic noise lookup for the in-engine shock front, seed fixed for both client paths."""
from pathlib import Path
import numpy as np
from scipy.ndimage import gaussian_filter, map_coordinates
from PIL import Image

def bake(file):
    rng=np.random.default_rng(12574)
    N=512
    y,x=np.mgrid[:N,:N]
    def n(sigma):
        field=gaussian_filter(rng.standard_normal((N,N)),sigma=sigma,mode='wrap')
        return (field-field.mean())/field.std()
    def octave(s):
        return sum(n(s/(2**j))*(.59**j) for j in range(6))
    w=octave(37);z=octave(39)
    cloud=map_coordinates(octave(41),(y+14*z,x+14*w),order=1,mode='grid-wrap')
    pyro=octave(27)
    fissure=abs(map_coordinates(pyro,(y+7*w,x-7*z),order=1,mode='grid-wrap'))
    colors=np.stack((.5+.164*cloud,.5+.17*pyro,np.exp(-1.9*fissure),.5+.19*n(5)),axis=-1)
    file.parent.mkdir(parents=True,exist_ok=True)
    Image.fromarray((np.clip(colors,0,1)*255+.5).astype('uint8')).save(file)
    Path(str(file)+'.mcmeta').write_text('{"texture":{"blur":true,"clamp":false}}\n',encoding='utf8')
if __name__=='__main__':
    bake(Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/textures/fx/last_sun.png')
