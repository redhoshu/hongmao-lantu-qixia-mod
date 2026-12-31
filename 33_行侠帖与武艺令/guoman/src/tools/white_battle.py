"""Cut the short, spatial events for the 198-tick live fight. The unabridged cinema
soundtrack stays at the source rate. Requires the output of white_sound.py --report.
python src/tools/white_battle.py ../vfx28/sound
"""
from pathlib import Path
import argparse, csv, subprocess, json
import numpy as np
import soundfile as sf
from white_sound import ASSETS, RATE, SAMPLES, track

# name, channel, first, last inclusive, tempo (preserve pitch), target rms, zh_CN, en_US
CUTS=[
    ('live_huo','voice',603,674,1.58,-19,'白猫 · 火舞','White Cat · Fire...'),
    ('live_feng','voice',763,820,1.57,-19,'白猫 · 旋风','White Cat · Whirlwind!'),
    ('live_what','voice',984,1009,1.16,-20,'黑心虎 · 你……','Black Tiger · You...'),
    ('live_reply','voice',1272,1333,1.28,-20,'白猫 · 正是火舞旋风剑法！','White Cat · The Blazing Whirlwind sword art!'),
    ('live_dive','voice',2109,2279,1.64,-19.5,'白猫 · 火舞旋风！','White Cat · Blazing Whirlwind!'),
    ('live_rush','bed',720,754,1.0,-23.5,'旋风卷林','Wind tears through the forest'),
    ('live_pillar','bed',1514,1540,1.0,-21,'火柱落地','A pillar of fire lands'),
    ('live_blast','bed',2304,2341,1.0,-20.5,'火浪爆开','A wave of flame bursts out'),
    ('live_ash','bed',2352,2407,1.08,-24,'热浪与碎石','Hot wind and falling gravel')
]
# Source-frame edits in the sustained vowels only. Preserve the X and F consonants
# and catch the attack of the fourth syllable on tick 169 of the live encounter.
VOWELS=((2120,2127),(2154,2198),(2225,2230))
WHEN={'live_huo':8,'live_feng':39,'live_rush':34,'live_what':65,'live_reply':92,'live_pillar':121,
    'live_dive':138,'live_blast':169,'live_ash':182}
def tighten(crop,first):
    n=round(.021*RATE)
    blend=np.sin(np.linspace(0,np.pi/2,n))**2
    for a,b in reversed(VOWELS):
        i=(a-first)*SAMPLES; j=(b-first)*SAMPLES
        # Equalise phase locally so no consonant is cut and the seam stays smooth.
        ref=crop[i:i+n]; span=127
        win=crop[j-span:j+n+span]
        offset=int(np.argmax(np.correlate(win,ref,'valid')))-span
        j+=offset
        crop=np.concatenate((crop[:i],ref*(1-blend)+crop[j:j+n]*blend,crop[j+n:]))
    return crop
def lip(wav):
    # A small envelope (60 Hz, three samples per tick) follows the final edited file.
    a=[]
    for start in range(0,len(wav),735):
        rms=np.sqrt(np.mean(wav[start:start+735]**2))
        a.append(np.clip((20*np.log10(rms+1e-7)+41)/24,0,1))
    return np.round(np.convolve([0]+a+[0],[.18,.64,.18],'valid'),4).tolist()
def install(x,spec):
    ident,stem,first,last,rate,db,zh,en=spec
    crop=x[first*SAMPLES:(last+1)*SAMPLES]
    if ident=='live_dive':crop=tighten(crop,first)
    # Roll off the residual low rumble in the dialogue stem only. Short fades avoid
    # clicks while keeping the leading edge of each cut aligned to its game tick.
    filters=['highpass=f=71' if stem=='voice' else 'highpass=f=34']
    if rate!=1:filters.append('atempo='+str(rate))
    def pipe(*args):
        return ['ffmpeg','-v','error','-y','-f','f32le','-ac','1','-ar',str(RATE),'-i','-',*args]
    pcm=subprocess.run(pipe('-af',','.join(filters),'-f','f32le','-'),input=crop.astype('<f4').tobytes(),stdout=subprocess.PIPE,check=True)
    y=np.frombuffer(pcm.stdout,dtype='<f4').astype('float64')
    k=round(RATE*(.009 if stem=='voice' else .018))
    y[:k]*=np.sin(np.linspace(0,np.pi/2,k))**2
    y[-4*k:]*=np.sin(np.linspace(np.pi/2,0,4*k))**2
    rms=np.sqrt(np.mean(y*y))
    y*=min(10**(db/20)/max(.0001,rms),.861/np.max(np.abs(y)))
    file=ASSETS/(ident+'.ogg')
    subprocess.run(pipe('-c:a','libvorbis','-q:a','6',str(file)),input=y.astype('<f4').tobytes(),check=True)
    back, sr=sf.read(file)
    assert sr==RATE and back.ndim==1 and len(back)==len(y)
    assert .005<np.max(np.abs(back))<.995 and np.isfinite(back).all()
    print(ident,first,last,round(len(y)/RATE,3),'s', round(len(y)*20/RATE,2),'ticks')
    return [ident,stem,first,last,rate,len(y),round(len(y)/RATE,5),round(20*np.log10(max(abs(back))),3),zh]
def main():
    p=argparse.ArgumentParser()
    p.add_argument('report',type=Path)
    args=p.parse_args()
    stems={k:track(args.report/(k+'.wav')) for k in ('voice','bed')}
    script=[]
    with (args.report/'实战声音.csv').open('w',encoding='utf-8-sig',newline='') as fp:
        w=csv.writer(fp)
        w.writerow(['声效','来源','起帧','止帧含','保调变速','采样数','秒','峰值 dBFS','字幕','触发刻','压缩长音的原帧区间（左闭右开）'])
        for spec in CUTS:
            ident,stem=spec[:2]
            row=install(stems[stem],spec)
            tick=WHEN[ident]
            w.writerow(row+[tick,str(VOWELS) if ident=='live_dive' else ''])
            if stem=='voice':
                pcm=sf.read(ASSETS/(ident+'.ogg'))[0]
                values=lip(pcm)
                script.append(dict(tick=tick,id=ident,tiger=ident=='live_what',lip=values))
    script.sort(key=lambda x:x['tick'])
    assert all(a['tick']+len(a['lip'])/3<=b['tick']for a,b in zip(script,script[1:]))
    assert script[-1]['tick']+len(script[-1]['lip'])/3<=198
    target=ASSETS.parents[4]/'guoman/white_calls.json'
    target.write_text(json.dumps(script,separators=(',',':'))+'\n',encoding='utf8')
if __name__=='__main__':main()
