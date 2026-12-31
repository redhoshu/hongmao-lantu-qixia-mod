"""Extract the four swishes used by White Cat's ordinary EF attack windows.
Usage: python src/tools/white_foley.py ../vfx28/sound
Source is the user's soundtrack minus the estimated voices (white_sound.py).
"""
import argparse,csv,json,subprocess
from pathlib import Path
import soundfile as sf
import numpy as np
from scipy import signal,ndimage
from white_sound import ASSETS,RATE,SAMPLES
CUTS=[
    ('old_sun',422,431,157,'白猫挥剑','White Cat swings'),
    ('gate',452,466,207,'白猫格架回锋','White Cat parries'),
    ('falling_sun',251,263,93,'白猫翻身下劈','White Cat cuts down'),
    ('burning_sky',1292,1314,62,'白猫翻腕卷焰','White Cat whirls the flames')
]
def cut(x,first,last,hp):
    # Separate transients from sustained tonal material. Keep a little air at
    # the top; the rumble and choral bed must not restart with each short move.
    a,b=first*SAMPLES,(last+1)*SAMPLES; pad=SAMPLES*16
    chunk=x[a-pad:b+pad]
    freq,t,Z=signal.stft(chunk,RATE,nperseg=1300,noverlap=1160)
    amp=np.abs(Z)
    harmonic=ndimage.median_filter(amp,size=(1,47))
    transient=ndimage.median_filter(amp,size=(15,1))
    mask=transient**2/(transient**2+(harmonic*2.66)**2+1e-11)
    mask=ndimage.gaussian_filter(mask,sigma=(1.25,1.75))
    residual=Z*(.063+.937*mask)
    _,v=signal.istft(residual,RATE,nperseg=1300,noverlap=1160)
    y=signal.sosfilt(signal.butter(3,hp,fs=RATE,btype='highpass',output='sos'),v)[pad:pad+b-a]
    s=int(.006*RATE);n=int(.115*RATE)
    y[:s]*=np.sin(np.linspace(0,np.pi/2,s))**2
    y[-n:]*=np.cos(np.linspace(0,np.pi/2,n))**2
    y=np.tanh(y*.085/np.sqrt(np.mean(y*y)))
    y*=min(.082/np.sqrt(np.mean(y*y)),.80/np.max(np.abs(y)))
    return y
def build(folder):
    x,rate=sf.read(folder/'bed.wav')
    assert rate==RATE and x.ndim==1
    with (folder/'普通招式声音.csv').open('w',encoding='utf-8-sig',newline='')as f:
        w=csv.writer(f);w.writerow(['动作','字幕','声效','原音轨','源起帧','源末帧含','秒','采样数','峰值 dBFS'])
        for move,first,last,hp,zh,en in CUTS:
            ident='swing_'+move
            y=cut(x,first,last,hp)
            name=ASSETS/(ident+'.ogg')
            subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(RATE),'-ac','1','-i','-',
                            '-c:a','libvorbis','-q:a','6',str(name)],input=y.astype('<f4').tobytes(),check=True)
            z,r=sf.read(name)
            assert r==rate and len(z)==len(y) and .045<max(abs(z))<.998
            w.writerow([move,zh,ident,'bed',first,last,round(len(z)/r,6),len(z),round(20*np.log10(np.max(abs(z))),2)])
            print(ident,len(z),round(np.max(abs(z)),4))
if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('folder',type=Path)
    build(parser.parse_args().folder)
