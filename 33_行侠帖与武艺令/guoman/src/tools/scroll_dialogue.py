"""Remove the seven editorial announcements from the supplied six-chapter cut.
No TTS, synthesis or time stretch. Re-use only phase-matched music from this edit.
For both mixes run python src/tools/scroll_alt.py full_cut.mp4 path/to/voice.onnx
"""
import subprocess
import numpy as np
import scipy.signal as ss
sr=44100
samp=lambda t:round(t*sr)
from scipy.ndimage import gaussian_filter
refs=[[4277672,8634368]]*2+[[4277672]]*2+[[-4277672]]*2+[[-8634368,-4356696]]
def spec(y):return ss.stft(y,sr,nperseg=3072,noverlap=3072-147)[2]
def wave(z):return ss.istft(z,sr,nperseg=3072,noverlap=3072-147)[1]
def bed(x,t,shifts,dur=2.49):
 a=samp(t); b=samp(t+dur)
 base=spec(x[a:b]);ref=np.array([spec(x[a+d:b+d]) for d in shifts])
 def filt(w):return gaussian_filter(w,[1,5])
 r=ref.mean(axis=0);cov=filt((base*r.conj()).real);p=filt(abs(r)**2);q=filt(abs(base)**2)
 k=cov/(np.sqrt(p*q)+1e-9)
 lev=np.clip(cov/(p+1.e-9),.12,1.3)
 m=np.clip((k-.15)/.5,0.,1.)**.62
 bg=(m*lev)*r
 return base,bg

# Offsets measured on the owner's 30fps edit. The opening has no character speech.
starts=[0,2.85,43.35,83.1,142.8,189.85,207.85]
cuts=[(0,1.74),(.32,1.72),(.52,1.96),(.23,1.79),(.12,1.5),(.93,2.34),(.38,1.76)]
def clean(x):
    for i,(t,shifts,(lo,hi)) in enumerate(zip(starts,refs,cuts)):
        Z,B=bed(x,t,shifts,2.6)
        ts=np.arange(Z.shape[1])*147/sr
        f=np.arange(Z.shape[0])[:,None]*sr/3072
        def ramp(v):return .5-.5*np.cos(np.pi*np.clip(v,0,1))
        def gate(l,r,d=.04):return ramp((ts-l+d)/d)*ramp((r+d-ts)/d)
        if not i:
            # Align the next two repeats underneath the original fade-in.
            z1,z2=[spec(x[a:a+samp(2.6)]) for a in shifts]
            coh=gaussian_filter((z1*z2.conj()).real,[.8,5])/(gaussian_filter(abs(z1)**2+abs(z2)**2,[.8,5])*.5+1e-9)
            Y=.56*(z1+z2)*ramp((coh-.05)/.75)*ramp((ts-.6)/1.35)
        else:
            # The actor's shouted calls are above the narrator's formants.
            rem=Z-B
            def band(lo,hi,width=160):return ramp((f-lo+width)/width)*ramp((hi+width-f)/width)
            def sections(seq):
                return np.maximum.reduce([gate(a,b,.032)*band(l,h) for a,b,l,h in seq])
            masks=[[],
               [(.83,1.14,3020,4120),(1.12,1.48,1650,4550),(1.5,1.74,1070,4350),(.94,1.03,800,980)],
               [(.8,1.36,2260,4400),(1.43,2.04,1560,4110),(.88,1.16,425,605)],
               [(1.2,1.78,511,1300)],
               [(.34,.7,467,580),(.58,1.,1520,4500),(1.08,1.55,1050,5300)],
               [(1.12,1.63,1540,4720),(1.86,2.43,1410,4950),(1.18,1.5,514,615),(2.2,2.45,550,910)],
               [(.71,.97,1520,3600),(.99,1.75,1600,4710),(.7,.93,491,695),(1.33,1.57,596,705)]]
            keep=sections(masks[i])
            if i in (3,6):
                # hold the harmonics of the song (dominant reverb in this edit)
                keep=np.maximum(keep,band(571,609,34)*gate(.75,1.8))
            keep=np.maximum(keep,.72*ramp((140-f)/55))
            Y=B*1.13+rem*keep*1.16
            if i in (1,6):
                a=samp(t)
                z1,z2=[spec(x[a+d:a+d+samp(2.6)]) for d in shifts]
                coh=gaussian_filter((z1*z2.conj()).real,[.8,5])/(gaussian_filter(abs(z1)**2+abs(z2)**2,[.8,5])*.5+1.e-9)
                m=(1.-ramp((ts-1.45)/.25))*(.20 if i==1 else .88)
                Y+=m*(.56*(z1+z2)*ramp((coh-.05)/.75)-B)
        w=gate(lo,hi,.065 if i else .2)
        y=wave(Z*(1-w)+Y*w)[:samp(2.6)]
        x[samp(t):samp(t)+len(y)]=np.clip(y,-1.,1.)
    return x

def pcm(clip):
    buf=subprocess.check_output(['ffmpeg','-nostdin','-loglevel','error','-i',str(clip),'-map','0:a:0','-vn',
       '-af','aresample=44100,apad,atrim=end_sample=10657500,afade=t=out:ns=1764:ss=10655736',
       '-ac','1','-ar',str(sr),'-f','f32le','-'])
    x=np.frombuffer(buf,dtype='<f4').copy()
    assert len(x)==1470*7250
    # The edit has an exact 4,277,672 sample music loop between these calls.
    y=x[3*sr:4*sr];z=x[3*sr+4277672:4*sr+4277672]
    if y@z<.12*(y@y):raise ValueError('Expected original 94f6 clip at 30 fps')
    return clean(x)

def write(path,x):
    path.parent.mkdir(parents=True,exist_ok=True)
    subprocess.run(['ffmpeg','-nostdin','-y','-v','error','-ar',str(sr),'-ac','1','-f','f32le','-i','pipe:0',
         '-map_metadata','-1','-c:a','libvorbis','-q:a','5',str(path)],input=x.astype('<f4').tobytes(),check=True)
