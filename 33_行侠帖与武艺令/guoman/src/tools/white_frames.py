"""Scan the supplied 49c5c950 footage. Per-frame numbers only, no images in the mod."""
from pathlib import Path
import argparse, subprocess, hashlib, csv, cv2 as cv, numpy as np
here=Path(__file__).parent
N=2584
def analyze(src,stem):
    fps=30;sr=44100;step=sr//fps
    assert hashlib.sha256(src.read_bytes()).hexdigest()=='53cec9ef3f0ddc1f87c63af49d6b28ae244d1e8c76b66d499d3ad47e1d777881', 'Expected the uncut 896 x 720 master'
    def samples(path):
        return np.frombuffer(subprocess.check_output(['ffmpeg','-v','error','-i',str(path),'-vn','-ac','1','-ar','44100','-f','f32le','-']),'<f4')[:N*step].reshape(N,step)
    src_pcm=samples(src)
    if stem:
        vocals=samples(stem)
    else:
        vocals=src_pcm
    pts=np.array([float(s.strip().split(',')[0]) for s in subprocess.check_output(['ffprobe','-v','error','-select_streams','v:0','-show_frames','-show_entries','frame=best_effort_timestamp_time','-of','csv=p=0',str(src)],text=True).splitlines() if s and s[0].isdigit()])
    assert len(pts)==N and np.max(np.abs(pts-np.arange(N)/fps))<.0001
    rms=lambda a:20*np.log10(1e-5+np.sqrt(np.mean(a*a,axis=1)))
    vdb,db=rms(vocals),rms(src_pcm)
    voice=np.clip((vdb+35)/20,0,1)**1.25
    # The dialog stem drives the jaw inside the hand-labelled speaking spans.
    voice=np.convolve(voice,[.19,.60,.21],'same')
    frames=cv.VideoCapture(str(src));prev=None;rows=[]
    marks={int(s.split('|')[0]) for s in (here/'huowu_beats.txt').read_text(encoding='utf-8-sig').splitlines() if '|'in s}
    marks.update([43,52,58,62,68,69,72,73,75,79,110,132,155,159,184,200,220,234,255,266,293,310,325,354,372,392,408,430,448,468,492,495,548,578,668,689,722,733,750,782,818,925,950,985,1005,1053,1082,1142,1172,1205,1262,1327,1342,1370,1442,1520,1556,1604,1653,1685,1736,1798,1822,1848,1872,1902,1962,2008,2025,2047,2096,2135,2162,2182,2209,2232,2252,2278,2304,2323,2352,2447,2488,2524,2562,2583])
    slash=[950,952,955,956,958,960,962,964,967,969,970,973,975,976,978,980,982,984]
    for i in range(N):
        ok,img=frames.read()
        assert ok and img.shape==(720,896,3)
        sm=cv.resize(img,(224,180),interpolation=cv.INTER_AREA)
        gray=cv.cvtColor(sm,cv.COLOR_BGR2GRAY)
        if prev is None:prev=gray
        delta=cv.absdiff(prev,gray)
        flow=cv.calcOpticalFlowFarneback(prev,gray,None,.5,3,13,3,5,1.15,0)
        u,v=flow[:,:,0],flow[:,:,1]
        move=np.hypot(u,v)
        y,x=np.ogrid[-90:90,-112:112];rad=np.hypot(x,y);valid=(rad>25)&(rad<91)
        swirl=np.mean(((x*v-y*u)/(rad+.1))[valid])
        push=np.mean(((x*u+y*v)/(rad+.1))[valid])
        same=delta.mean()<.68 and np.quantile(delta,.99)<9 and i not in marks
        if not same:cel=i
        if 950<=i<985:cel=max(j for j in slash if j<=i)
        y0=int(round(gray.mean()))
        b,g,r=[int(round(c)) for c in cv.mean(sm)[:3]]
        bright=(gray>217).mean()
        rows.append([i,round(float(pts[i]),6),cel,r,g,b,y0,float(bright),float(delta.mean()),float(np.median(u)),float(np.median(v)),float(np.quantile(move,.9)),float(swirl),float(push),float(db[i]),float(vdb[i]),float(voice[i])])
        prev=gray
    assert not frames.read()[0]
    frames.release()
    with (here/'white_exposure.csv').open('w',newline='',encoding='ascii') as fp:
        w=csv.writer(fp);w.writerow('frame,pts,cel,r,g,b,luma,white,change,u,v,flow90,spin,radial,db,voice_db,mouth'.split(','))
        for row in rows:w.writerow([round(s,6)for s in row])
    print('scanned',len(rows),'held',sum(a[0]!=a[2] for a in rows))
def bake():
    import json
    rows=list(csv.DictReader((here/'white_exposure.csv').open(encoding='ascii')))
    assert len(rows)==N
    table={'cel':[int(r['cel'])for r in rows],'mouth':[round(float(r['mouth']),3)for r in rows],
            'light':[[round(float(r[i])/255,4)for i in ('r','g','b')]+[round(float(r['white']),4)] for r in rows]}
    (here.parent/'main/resources/guoman/white_light.json').write_text(json.dumps(table,separators=(',',':')),encoding='utf8')
if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--video',type=Path)
    parser.add_argument('--voice',type=Path)
    args=parser.parse_args()
    if args.video:analyze(args.video,args.voice)
    bake()
