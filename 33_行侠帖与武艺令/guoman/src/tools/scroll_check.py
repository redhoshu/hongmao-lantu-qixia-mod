"""Check the exported comparison against its two input tracks. Requires OpenCV + NumPy.
python src/tools/scroll_check.py <reference.mp4> <folder containing both MP4s> <report.csv>
The glyph cells assume the Consolas font and positions defined in scroll_review.py.
Scores refer to encoding and resampling differences ONLY.
"""
from pathlib import Path
import csv,sys
import cv2 as cv
import numpy as np

N=7250

def check(src,out,report):
    cv.setNumThreads(1)
    files=[src, out/'合璧全卷_实机演出.mp4', out/'合璧全卷_逐帧对照.mp4']
    caps=[cv.VideoCapture(str(p)) for p in files]
    score=np.zeros((N,2),'f')
    digits=np.zeros((N,4,22,12),'f')
    try:
        for p,v in zip(files,caps):
            if not v.isOpened() or abs(v.get(cv.CAP_PROP_FPS)-30)>.001:
                raise ValueError(f'Expected a readable 30 fps video: {p}')
        for i in range(N):
            a,b,c=[v.read()[1] for v in caps]
            if a is None or b is None or c is None:
                raise ValueError(f'Cannot decode all three tracks at {i}')
            if a.shape!=(544,960,3) or b.shape!=(720,1280,3) or c.shape!=(640,1920,3):
                raise ValueError('Unexpected frame size')
            for k,(left,right) in enumerate([(a,c[48:592,:960]),(b[:,5:-5,:],c[48:592,960:])]):
                one=cv.resize(left,(120,68),interpolation=cv.INTER_AREA)
                two=cv.resize(right,(120,68),interpolation=cv.INTER_AREA)
                score[i,k]=cv.absdiff(one[:,1:-1],two[:,1:-1]).mean()
            digits[i]=np.array([c[603:625,1584+j*12:1596+j*12,1] for j in range(4)])
        if any(v.read()[0] for v in caps):
            raise ValueError('Unexpected trailing frame')
    finally:
        for v in caps:v.release()
    r=np.arange(N)
    labels=np.stack([r//(10**k)%10 for k in (3,2,1,0)],1)
    pred=np.zeros_like(labels)
    for j in range(4):
        part=digits[:,j].reshape(N,-1)
        # A robust median over hundreds of occurrences gives a template per position.
        proto=np.stack([np.median(part[labels[:,j]==k],0) for k in sorted(set(labels[:,j]))])
        pred[:,j]=np.argmin(((part[:,None,:]-proto[None,:,:])**2).mean(axis=2),axis=1)
    num=pred@np.array([1000,100,10,1])
    bad=np.flatnonzero(num!=r)
    print('mismatched counters',len(bad),bad[:20],num[bad[:20]])
    print('mean errors',score.mean(0),'max',score.max(0),score.argmax(0))
    report.parent.mkdir(parents=True,exist_ok=True)
    with report.open('w',encoding='utf-8-sig',newline='') as f:
        w=csv.writer(f)
        w.writerow(['画面帧号','对照片印字读数','左侧与输入片平均色差_0到255','右侧与实机版平均色差_0到255'])
        w.writerows((i,int(num[i]),f'{score[i,0]:.6f}',f'{score[i,1]:.6f}') for i in range(N))
    if len(bad) or score.max()>=8:
        raise ValueError('Inspect the output CSV for inconsistent frames or counter labels')

if __name__=='__main__':
    if len(sys.argv)!=4:sys.exit(__doc__)
    check(*map(Path,sys.argv[1:]))
