"""Alternate Purple Sword seat. Remove only Black Tiger's line addressed to Ma Sanniang.
python src/tools/union_mix.py path/to/cut.mp4 path/to/voice.onnx
Uses the local vocal separator from the previous White Cat audio project. No voice synthesis.
"""
from pathlib import Path
import subprocess,sys
import numpy as np,scipy.signal as sig,onnxruntime as ort,soundfile as sf

SR=44100
out=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/sounds/union'
def separate(src,path):
    opts=ort.SessionOptions()
    opts.intra_op_num_threads=4;opts.inter_op_num_threads=1;opts.log_severity_level=3
    net=ort.InferenceSession(str(path),opts,providers=['CPUExecutionProvider'])
    n,hop,f=7680,1024,3072
    assert len(src)==255*hop
    win=sig.windows.hann(n,sym=False).astype('float32')
    a=sig.stft(src,nperseg=n,noverlap=n-hop,nfft=n,window=win,padded=False,boundary="even")[2][:f]*win.sum()
    buf=np.stack([a.real,a.imag,a.real,a.imag],axis=0)[None].astype('float32')
    est=net.run(None,{net.get_inputs()[0].name:buf})[0][0]
    voice=(est[0]+est[2]+1j*(est[1]+est[3]))*.5
    clean=a-voice
    mask=np.abs(clean)/(np.abs(voice)+np.abs(clean)+1e-6)
    clean*=np.clip(mask*1.22,.069,1.)**1.42
    s=np.pad(clean,((0,n//2+1-f),(0,0)))
    return sig.istft(s/win.sum(),nperseg=n,noverlap=n-hop,nfft=n,window=win)[1]
def mix(clip,path):
    pcm=subprocess.check_output(['ffmpeg','-v','error','-nostdin','-i',str(clip),'-vn','-af',
         'apad,atrim=end_sample=2072700,afade=out:st=46.92:d=0.08','-ac','1','-ar',str(SR),'-f','f32le','-'])
    x=np.frombuffer(pcm,dtype='<f4').copy()
    assert len(x)==SR*47
    idx=26*SR
    src=x[idx:idx+255*1024]
    acc=separate(src,path)
    t=np.arange(len(src))/SR+26.
    def ease(a,b):
        u=np.clip((t-a)/(b-a),0.,1.)
        return u*u*(3.-2.*u)
    w=ease(27.39,27.76)*(1.-ease(31.25,31.69))
    acc*=1.35
    # Low air pass under the crossing wrists, then the released orb. No extra dialogue.
    rng=np.random.default_rng(827)
    def air(lo,hi):
        v=sig.sosfilt(sig.butter(2,[lo,hi],btype='bandpass',fs=SR,output='sos'),rng.normal(size=len(t)))
        return v/max(v.std(),.0001)
    wind=air(71,422)
    flare=air(432,2070)
    phase=2*np.pi*(90.*t+6.*(t-27.5)**3)
    acc+=(.034*wind+.019*flare)*np.exp(-((t-28.35)/.529)**2)
    acc+=(.072*wind+.032*flare+.096*np.sin(phase))*np.exp(-((t-30.51)/.473)**2)
    src[:]=src*(1.-w)+w*.955*np.tanh(acc/.955)
    dest=out/'purple.ogg'
    subprocess.run(['ffmpeg','-nostdin','-y','-v','error','-ar',str(SR),'-ac','1','-f','f32le','-i','pipe:0',
       '-map_metadata','-1','-c:a','libvorbis','-q:a','5',str(dest)],input=x.tobytes(),check=True)
    print(dest,sf.info(dest).frames)
if __name__=='__main__':mix(Path(sys.argv[1]),Path(sys.argv[2]))
