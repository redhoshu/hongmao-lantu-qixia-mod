"""Mix the alternate Purple Sword chapter from the owner's 94f6… clip only.
Usage: python src/tools/scroll_alt.py reference.mp4 path/to/voice.onnx
No synthesis. A matching local [batch,4,3072,256] vocal separator is needed only for re-export.
"""
from pathlib import Path
import subprocess, sys
import numpy as np
import soundfile as sf
from union_mix import SR,out,separate
N=7250
def mix(clip,model):
    total=1470*N
    from scroll_dialogue import pcm,write
    x=pcm(clip)
    write(out/'scroll.ogg',x)
    start=6618*1470
    part=x[start:start+255*1024]
    samples=start+np.arange(len(part))
    frame=samples/1470
    def ease(a,b):
        u=np.clip((frame-a)/(b-a),0.,1.)
        return u*u*(3.-2.*u)
    bed=separate(part,model)
    weight=ease(6640,6651)*(1-ease(6773,6785))
    rms=lambda x:np.sqrt(np.mean(x*x))
    section=weight>.98
    gain=np.clip(.654*rms(part[section])/max(.001,rms(bed[section])),.54,1.46)
    print('Ma line / bed RMS',rms(part[section]),rms(gain*bed[section]))
    part[:]=part*(1-weight)+weight*.99*np.tanh(bed*(gain/.99))
    dest=out/'scroll_alt.ogg'
    write(dest,x)
    assert sf.info(dest).frames==total
    print(dest,total)
if __name__=='__main__':mix(Path(sys.argv[1]),Path(sys.argv[2]))
