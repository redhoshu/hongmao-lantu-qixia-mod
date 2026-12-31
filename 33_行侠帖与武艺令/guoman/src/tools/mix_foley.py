"""Offline monitoring render of the actual effect cues. No soundtrack or video input."""
import csv, re, json, math, sys
from pathlib import Path as P
import numpy as np
import soundfile as sf
from scipy.signal import resample_poly
HERE=P(__file__).resolve()
project=HERE.parents[2]; base=P(sys.argv[1])
base.mkdir(parents=True,exist_ok=True)
src=(project/'src/main/java/com/guoman/dimension/client/rig/FireTheatre.java').read_text(encoding='utf8')
snd=project/'src/main/resources/assets/guoman'
bank=json.loads((snd/'sounds.json').read_text(encoding='utf-8-sig'))
def load(id,i=0):
    choices=bank[id]['sounds']
    ev=choices[i%len(choices)]
    loc=ev['name'] if isinstance(ev,dict) else ev
    assert loc.startswith('guoman:')
    data,rate=sf.read(snd/'sounds'/(loc[7:]+'.ogg'))
    if data.ndim>1:data=data.mean(axis=1)
    g=math.gcd(rate,48000)
    return resample_poly(data,48000//g,rate//g)
out=np.zeros(2584*1600)
count=0
for f,k,gain in re.findall(r's\((\d+),"([^"]+)",([\d.]+)f\)',src):
    start=int(f)*1600
    x=load(k,count)[:len(out)-start]
    out[start:start+len(x)]+=float(gain)*x
    count+=1
n=2200
out[-n:]*=np.linspace(1,0,n)
def write(stem,x):
    before=np.max(np.abs(x))
    y=x/max(.0001,before)*.84
    sf.write(base/(stem+'.wav'),y,48000,subtype='PCM_24')
    print(stem,'sec',len(x)/48000,'raw peak',before,'rms',20*math.log10(np.mean(y**2)**.5))
write('混音',out)
print('total',count,'cues')
items=['tiger_guard','tiger_advance','tiger_break','cat_blades','cat_storm','cat_charge','cat_spiral']
voices=[]
for k in items:
    voices.extend([load('huowu.'+k),np.zeros(16200)])
write('双人声线',np.concatenate(voices))
def stamp(f):
    ms=round(int(f)*1000/30)
    return "00:%02d:%02d,%03d"%(ms//60000,ms//1000%60,ms%1000)
captions=re.findall(r'new Caption\((\d+),(\d+),(true|false),"([^"]+)"\)',src)
with (base/'台词.srt').open('w',encoding='utf8') as fp:
    for i,(a,b,t,w) in enumerate(captions):
        print(i+1,file=fp)
        print(stamp(a),'-->',stamp(b),file=fp)
        print('黑心虎' if t=='true' else '白猫',w,'\n',file=fp)
