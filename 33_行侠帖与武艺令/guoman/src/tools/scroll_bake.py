"""Bake timing, light probes, camera motion and the user's own sound.
Usage: python src/tools/scroll_bake.py 94f...mp4 6da...mp4 [analysis directory]
Only small numeric tracks, UTF-8 cut labels and a 44.1 kHz mono Vorbis stream go to resources.
No image or video stream is included in these tracks. Requires numpy, cv2, ffmpeg.
"""
import csv,hashlib,sys,struct,shutil,subprocess
from pathlib import Path
import cv2 as cv
import numpy as np
src=Path(__file__).resolve().parents[1]
art=src/'main/resources/guoman/union'
assets=src/'main/resources/assets/guoman'
N=7250
SEVEN=6249
CH=(0,95,1318,2504,4290,5726,6249,N)
H=['序章','双剑','三剑','四剑','五剑','六剑','七剑']
CUTS={int(i):name for i,name in csv.reader((src/'tools/scroll_cuts.csv').read_text('utf-8-sig').splitlines())}
def small(p,w,h,n):
    c=cv.VideoCapture(str(p))
    assert c.isOpened() and abs(c.get(cv.CAP_PROP_FPS)-30)<.01
    a=[]
    for i in range(n):
        ok,q=c.read()
        assert ok and q.shape[:2]==((544,960) if n==N else (720,960))
        a.append(cv.resize(q,(w,h),interpolation=cv.INTER_AREA))
    assert not c.read()[0];c.release()
    return np.array(a)
# Two distinct reframings and retimes of the 47s seven-sword reel. Match by appearance,
# then find a minimum-error non-reversing path inside each shot (incl. repeated drawings).
PAIR=[(6249,454),(6307,501),(6347,546),(6374,568),(6405,599),(6443,637),(6478,671),
      (6516,710),(6583,777),(6603,788),(6640,821),(6752,914),(6797,951),(6867,1009),
      (6951,1079),(7002,1122),(7152,1246),(7242,1321),(7250,1329)]
def match(new,old):
    frame=np.full(N,-1,'i');conf=np.zeros(N,'f')
    def feature(x):
        x=cv.resize(x,(44,25),interpolation=cv.INTER_AREA).astype('f')
        y=(x-x.mean(axis=(0,1)))/(x.std(axis=(0,1))+8.)
        return np.concatenate((y,np.gradient(y,axis=1)*.51,np.gradient(y,axis=0)*.51,x*.0055),axis=2).ravel()
    for (a,l),(b,r) in zip(PAIR,PAIR[1:]):
        dest=np.stack([feature(x) for x in new[a:b]])
        opts=[(3,15,76),(4,16,74),(2,14,78)] if a<6603 else [(10,18,72),(9,17,74),(8,16,76)]
        # Subpixel shake during the very last blast.
        if a==7152:opts.extend(((12,16,72),(8,18,72),(6,19,72)))
        test=[]
        for x,y,w in opts:
            orig=np.stack([feature(i[y:y+round(w*544/960),x:x+w]) for i in old[l:r]])
            test.append((np.square(dest).sum(1)[:,None]+np.square(orig).sum(1)[None,:]-2*dest@orig.T)/dest.shape[1])
        delta=np.maximum(0,np.min(test,axis=0))
        span=(r-l)/(b-a)
        dp=np.zeros_like(delta)+1.e7;prev=np.zeros_like(dp,'i')
        dp[0,:]=delta[0,:]+np.arange(r-l)**2*.025
        for t in range(1,b-a):
            for k in range(r-l):
                z=max(0,k-4)
                v=dp[t-1,z:k+1]+.003*(np.arange(k-z,-1,-1)-span)**2
                m=int(np.argmin(v))
                prev[t,k]=z+m
                dp[t,k]=v[m]+delta[t,k]+.00063*(k-t*span)**2
        j=int(np.argmin(dp[-1]+.024*(np.arange(r-l)-(r-l-1))**2))
        for t in range(b-a-1,-1,-1):
            frame[a+t]=j+l;conf[a+t]=delta[t,j];j=int(prev[t,j])
    assert np.min(np.diff(frame[SEVEN:]))>=0
    return frame,conf
def spot(w):
    s=cv.moments(w)
    m=s['m00']
    if m<1.8:return (.5,.5,0,0)
    return (s['m10']/m+.5)/w.shape[1],(s['m01']/m+.5)/w.shape[0],((s['mu20']+s['mu02'])/m)**.5/w.shape[0],m/w.size
def extract(video,old,folder):
    assert hashlib.sha256(video.read_bytes()).hexdigest()=='17cbaff881e59f976f477166ed924b93c5bb440e4f74bf5ac2aaec6d6b7044b9'
    assert hashlib.sha256(old.read_bytes()).hexdigest()=='382b747613dc1e3680e7ab13b77c2a6ec43b0327e67e3f148e26d40c3cbe5b64'
    art.mkdir(exist_ok=True,parents=True);folder.mkdir(exist_ok=True,parents=True)
    tiny=small(video,120,68,N)
    original=small(old,96,72,1410)
    ix,conf=match(tiny,original)
    curve=[];last=0;g=0
    for i,im in enumerate(tiny):
        image=im.copy()
        # Ignore the editing labels on the corners and the lower subtitle band for photometry.
        image[:9,:31]=image[9:18,:31]
        if i<314:image[54:,-29:]=image[40:54,-29:]
        image[57:63,33:87]=image[51:57,33:87]
        if 4290<=i<5726:image[:1]=image[1]
        gray=cv.cvtColor(image,cv.COLOR_BGR2GRAY)
        rgb=image[:,:,::-1].astype('f')/255.
        r,g,b=np.moveaxis(rgb,-1,0)
        dx=dy=zoom=change=0.
        if i in CUTS:cut=i;last=i
        else:
            diff=cv.absdiff(image,prior);change=diff.mean()
            if change>1.8 or (diff.max(axis=2)>22).mean()>.003:
                last=i
                if change<40.:
                    flow=cv.calcOpticalFlowFarneback(prev,gray,None,.5,3,13,3,5,1.1,0)[5:-5:3,6:-6:3,:]
                    dx,dy=np.median(flow,axis=(0,1))/(120.,68.)
                    zoom=(np.median(flow[:,-6:,0])-np.median(flow[:,:6,0]))/90.
        prior=image;prev=gray
        hot=(np.clip((gray.astype('f')-176)/66.,0,1))**2
        # Nine diffuse probes measure only key / rim / fill colour in each third.
        rgb9=cv.resize(rgb,(3,3),interpolation=cv.INTER_AREA).ravel()
        color=[*rgb.mean((0,1)),gray.std()/255.,dx,dy,zoom,change/255.,
               *spot(hot),*spot(np.maximum(0,r-b-.20)*r),
               *spot(np.maximum(0,np.minimum(r,b)-g-.12)*b),*spot(np.maximum(0,np.minimum(g,b)-r-.18)*b),
               *rgb9]
        assert len(color)==51 and np.isfinite(color).all()
        curve.append((last,cut,int(ix[i]),*color))
    return curve,conf
def encode(video,old,folder):
    curve,error=extract(video,old,folder)
    shutil.copyfile(src/'tools/scroll_cuts.csv',art/'scroll.csv')
    with (art/'scroll.bin').open('wb') as stream:
        stream.write(struct.pack('>4sIII',b'QXS1',N,30,len(CUTS)))
        for i,row in enumerate(curve):
            stream.write(struct.pack('>4h51f',i,*row))
    def ch(i):return np.searchsorted(CH,i,side='right')-1
    with (folder/'合璧全卷_逐帧测量.csv').open('w',encoding='utf-8-sig',newline='') as stream:
        w=csv.writer(stream)
        w.writerow(['原帧序号','时间秒','段落','段内帧号','镜头','取姿帧','镜头起点','对齐七剑旧帧','对齐代价',
             '平均红','平均绿','平均蓝','对比度','平移X','平移Y','变焦','画面变化']+
             [p+k for p in ('高光','橙','紫','青') for k in ('X','Y','半径','强度')]+[f'环境采样{j}{k}' for j in range(1,10) for k in 'RGB'])
        for i,row in enumerate(curve):
            w.writerow([i,'%.5f'%(i/30),H[ch(i)],i-CH[ch(i)],CUTS[row[1]],row[0],row[1],
                        row[2] if i>=SEVEN else '','%.5f'%error[i] if i>=SEVEN else '',*['%.5f'%x for x in row[3:]]])
    with (folder/'合璧全卷_分镜索引.csv').open('w',encoding='utf-8-sig',newline='') as stream:
        w=csv.writer(stream);w.writerow(['段落','分镜','首帧','末帧','时长秒','创造模式指令'])
        for a,b in zip(CUTS,list(CUTS)[1:]+[N]):
            w.writerow([H[ch(a)],CUTS[a],a,b-1,'%.3f'%((b-a)/30),'/qijian scroll frame '+str(a)])
    path=assets/'sounds/union/scroll.ogg'
    from scroll_dialogue import pcm,write
    write(path,pcm(video))
    print('samples',N*1470,'frames',N,'shots',len(CUTS),'exposures',len(set(t[0] for t in curve)),'7 match',np.percentile(error[SEVEN:],[10,50,90,99]),'bytes',path.stat().st_size)
if __name__=='__main__':
    encode(Path(sys.argv[1]),Path(sys.argv[2]),Path(sys.argv[3]) if len(sys.argv)>3 else Path('build/scroll'))
