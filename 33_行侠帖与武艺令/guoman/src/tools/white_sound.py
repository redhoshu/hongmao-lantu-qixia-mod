"""Rebuild the private White Cat stems. No video files are copied to resources.
python white_sound.py full_mono.wav separated_dialogue.wav [--report DIR]
Requires ffmpeg with libvorbis, numpy, soundfile. The input clock is 44.1kHz mono.
"""
from pathlib import Path
import argparse, csv, json, subprocess
import numpy as np
import soundfile as sf

SAMPLES, RATE, COUNT = 1470, 44100, 2584
ASSETS = Path(__file__).resolve().parents[1] / 'main/resources/assets/guoman/sounds/qixia/huowu'

def track(path):
    a, rate = sf.read(path,dtype='float32')
    assert a.ndim == 1 and rate == RATE and len(a) >= SAMPLES * COUNT, path
    return a[:SAMPLES * COUNT]

def encode(name, pcm, report):
    # No time scaling, noise gates or loudness pumping. Each voice+bed pair reconstructs
    # the full mix before encoding, including the spaces between lines and held frames.
    x = pcm.copy()
    edge = np.sin(np.linspace(0, np.pi/2, 441)) ** 2
    x[:441] *= edge
    x[-441:] *= edge[::-1]
    target = ASSETS / ('film_' + name + '.ogg')
    subprocess.run(['ffmpeg','-nostdin','-loglevel','error','-y','-f','f32le','-ar',str(RATE),
        '-ac','1','-i','pipe:0','-vn','-map_metadata','-1','-c:a','libvorbis','-q:a','6',
        str(target)],input=x.astype('<f4').tobytes(),check=True)
    back = track(target)
    assert sf.info(target).frames == len(x) and abs(back).max() < .985
    assert np.corrcoef(x,back)[0,1] > .99
    print(name,len(x), round(20*np.log10(abs(back).max()),1),'dBFS',
          round(np.corrcoef(x,back)[0,1],6),target.stat().st_size)
    if report:
        np.save(report / (name+'.npy'), back, allow_pickle=False)
        sf.write(report / (name+'.wav'),back,RATE,subtype='PCM_16')
    return np.sqrt(np.mean(back.reshape(-1,SAMPLES) ** 2,axis=1))

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('mix',type=Path)
    ap.add_argument('voice',type=Path)
    ap.add_argument('--report',type=Path)
    args = ap.parse_args()
    mix, voice=map(track,(args.mix,args.voice))
    # Reject a stem with a sample delay before trying to subtract it.
    for start,stop in ((37,44),(69,76)):
        a=mix[start*RATE:stop*RATE]; b=voice[start*RATE:stop*RATE]
        assert np.argmax(np.correlate(a,b[200:-200],'valid'))==200, 'misaligned stem'
    ASSETS.mkdir(exist_ok=True,parents=True)
    if args.report: args.report.mkdir(exist_ok=True,parents=True)
    tracks={k:encode(k,v,args.report) for k,v in (('mix',mix),('voice',voice),('bed',mix-voice))}
    if args.report:
        with (args.report/'逐帧声音.csv').open('w',encoding='utf-8-sig',newline='') as fp:
            out=csv.writer(fp)
            out.writerow(['帧号','起始采样点','结束采样点含','原混音 dBFS','分离人声 dBFS','伴奏及音效 dBFS'])
            for i in range(COUNT):
                out.writerow([i,i*SAMPLES,(i+1)*SAMPLES-1]+[round(20*np.log10(max(v[i],1e-6)),2) for v in tracks.values()])
if __name__ == '__main__':
    main()
