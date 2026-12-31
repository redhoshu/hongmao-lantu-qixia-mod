"""Measure a deterministic native pass. No video, picture, scene or sound is stored here.
Usage: python src/tools/scroll_grade.py reference.mp4 run/screenshots/reelcleanbase02.mkv --bake
       python src/tools/scroll_grade.py reference.mp4 run/screenshots/reelcleanfinal.mkv --report check.csv
The ungraded run must exclude scroll_grade.bin. Rerun the full pass to verify the actual correction.
"""
from pathlib import Path
import csv,struct,argparse
import cv2 as cv
import numpy as np

ART=Path(__file__).resolve().parents[1]/'main/resources/guoman/union'
N=7250
LEVELS=np.arange(0,1.001,.25)
LUMA=np.array((.299,.587,.114),dtype=np.float32)
def load(path):
    with (ART/'scroll.csv').open(encoding='utf-8-sig') as f:
        cuts={int(i):key for i,key in csv.reader(f)}
    start=np.array(sorted(cuts))
    cue=start[np.searchsorted(start,np.arange(N),side='right')-1]
    with path.with_suffix('.csv').open(encoding='utf-8-sig') as f:
        pos=np.array([list(map(int,vals)) for vals in list(csv.reader(f))[1:]],dtype=np.int32)
    assert pos.shape[0]==N
    for k in [0,1,5]:np.testing.assert_array_equal(pos[:,k],np.arange(N))
    np.testing.assert_array_equal(pos[:,3],cue)
    assert np.all(pos[:6249,4]==-1) and np.all(np.diff(pos[6249:,4])>=0)
    assert np.all(pos[:,6:8]==pos[0,6:8])
    return cuts,cue,pos
def rgb(mat,gate=False):
    h,w=mat.shape[:2]
    if gate:
        x=max(0,round((w-h*30/17)*.5))
        y=max(0,round((h-w*17/30)*.5))
        mat=mat[y:h-y,x:w-x]
    return cv.resize(mat,(120,68),interpolation=cv.INTER_AREA)[:,:,::-1].astype(np.float32)/255.
def inspect(im,last):
    y=(im*LUMA).sum(2)
    mean=im.mean((0,1))
    return y,[y.mean(),y.std(),*mean,(im.min(2)>.9).mean(),(im.max(2)<.047).mean(),
              abs(im-last).mean() if last is not None else 0.]
def fit(art,game,a,b):
    """One strictly monotone mapping with four stops, channel bias and saturation. Global, no UVs."""
    left=np.sort(a,axis=None)[::9]
    right=np.sort(b,axis=None)[::9]
    spans=np.maximum(0.,1.-4*np.abs(right[:,None]-LEVELS[None,1:]))
    regularizer=np.diag((61.,42.,49.,76.))
    delta=np.linalg.solve(spans.T@spans+regularizer,spans.T@(left-right))
    y=LEVELS[1:]+np.clip(.9*delta,[-.126,-.181,-.191,-.187],[.132,.152,.168,.017])
    for j in range(1,4):y[j]=np.clip(y[j],y[j-1]+.104,y[j-1]+.396)
    def chroma(rgb,lum):
        diff=rgb-lum[:,:,None]
        return np.sqrt((diff*diff).mean()),diff.mean((0,1))
    ca,ha=chroma(art,a); cb,hb=chroma(game,b)
    sat=np.clip(.442+.558*ca/max(.047,cb),.718,1.332)
    hue=np.clip(1.147*(ha-sat*hb),-.162,.169)
    return np.r_[y,hue,sat]
def bake(data,cue,stats):
    result=np.empty_like(data)
    for i,n in enumerate(data):
        t=np.arange(max(0,i-4),min(N,i+5))
        t=t[cue[t]==cue[i]]
        # Smooth tiny fluctuations inside a shot; preserve individual flare / cut frames.
        weight=np.exp(-.20*(t-i)**2-12.*np.abs(stats[t,0]-stats[i,0]))
        result[i]=.39*n+.61*np.average(data[t,:],axis=0,weights=weight)
    assert result.shape==(N,8) and np.all(np.isfinite(result))
    assert np.all(np.diff(result[:,:4],axis=1)>.1)
    path=ART/'scroll_grade.bin'
    path.write_bytes(struct.pack('>i',N)+np.asarray(result,dtype='>f4').tobytes())
    print('saved',path,path.stat().st_size)
def run(src,take,report,calibrate):
    cv.setNumThreads(1)
    cuts,cue,pos=load(take)
    if calibrate and 'cleanbase' not in take.stem:raise ValueError('use a base capture without scroll_grade.bin')
    movie=cv.VideoCapture(str(take)); clip=cv.VideoCapture(str(src))
    for video in (movie,clip):
        assert video.isOpened() and abs(video.get(cv.CAP_PROP_FPS)-30)<.01
    lasta=lastb=None;rows=[];notes=[]
    for i in range(N):
        oka,a=clip.read();okb,b=movie.read()
        assert oka and okb,i
        art=rgb(a);game=rgb(b,True)
        ay,sa=inspect(art,lasta);by,sb=inspect(game,lastb)
        lasta=art;lastb=game
        if calibrate:notes.append(fit(art,game,ay,by))
        rows.append([*sa,*sb,abs(sa[0]-sb[0]),np.abs(np.array(sa[2:5])-np.array(sb[2:5])).mean()])
    for v in (clip,movie):
        assert not v.read()[0]
        v.release()
    m=np.array(rows)
    if calibrate:bake(np.asarray(notes),cue,m)
    if report:
        report.parent.mkdir(exist_ok=True,parents=True)
        with report.open('w',encoding='utf-8-sig',newline='') as f:
            w=csv.writer(f)
            w.writerow(['原帧','游戏回读帧','段内取姿的原帧','七剑母版对齐帧','分镜起帧','分镜']+
                       [a+b for a in ('参考','实机') for b in ('亮度','对比度','平均红','平均绿','平均蓝','高光占比','暗部占比','画面变化')]+
                       ['平均亮度差绝对值','RGB通道均值差绝对值'])
            for i,x in enumerate(rows):
                w.writerow([i,pos[i,5],pos[i,2],pos[i,4] if i>=6249 else '',cue[i],cuts[cue[i]],*('%.6f'%v for v in x)])
    print(take.name,'frames',N,'mismatches',int((pos[:,5]!=np.arange(N)).sum()),'shots',len(cuts))
    ch=[0,95,1318,2504,4290,5726,6249,N]
    for a,b in list(zip(ch,ch[1:]))+[(0,N)]:
        r=m[a:b];print(a,b-1,'luma+rgb',np.round(r[:,-2:].mean(0),4),
          'highlights src/game',np.round(r[:,[5,13]].mean(0),4),'near blank',int((r[:,14]>.997).sum()))
    print('check flashes',np.argsort(m[:,13]-m[:,5])[-10:])
    print('darkest',np.argsort(m[:,8])[:10])
    print('largest RGB bias',np.argsort(m[:,17])[-10:])
if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('clip',type=Path);p.add_argument('capture',type=Path)
    p.add_argument('--bake',action='store_true');p.add_argument('--report',type=Path)
    args=p.parse_args()
    run(args.clip,args.capture,args.report,args.bake)
