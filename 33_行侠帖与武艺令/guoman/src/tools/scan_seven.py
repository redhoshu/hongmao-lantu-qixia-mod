"""Extract non-image timing measures from the supplied 30 Hz seven-arts reference.
Optional rebuild: python scan_seven.py FILE (numpy and opencv-python; no network).
No audio, appearance data, masks or source frames are saved.
"""
import argparse, csv, hashlib
from pathlib import Path
import cv2 as cv
import numpy as np

def scan(path):
    digest=hashlib.sha256(path.read_bytes()).hexdigest()
    if digest.lower()!='4ccf441b65a3ba74b8794ba547f0403135de36dc70cf55c03a2d3d78de1791f3':
        raise ValueError("Timing measurements require the source edit, not another cut")
    stream=cv.VideoCapture(str(path))
    assert abs(stream.get(cv.CAP_PROP_FPS)-30)<.01
    data=[]
    prev=gray0=None
    while True:
        ok,frame=stream.read()
        if not ok:break
        i=len(data)
        image=cv.resize(frame[17:545,216:936],(240,176),interpolation=cv.INTER_AREA)
        roi=image[8:152,17:-17]  # omit the black bars & lower subtitle strip
        gray=cv.cvtColor(roi,cv.COLOR_BGR2GRAY)
        change=move=spread=0
        if i:
            delta=cv.absdiff(prev,roi)
            change=float(delta.mean())
            spread=float((delta.max(axis=2)>25).mean())
            if change>.23:
                flow=cv.calcOpticalFlowFarneback(gray0,gray,None,.5,3,13,2,5,1.1,0)
                active=(delta.max(axis=2)>12)
                if active.sum()>40:
                    mag=np.hypot(flow[:,:,0],flow[:,:,1])
                    move=float(np.percentile(mag[active],65))
        prev=roi;gray0=gray
        b,g,r=cv.split(roi.astype(np.float32))
        luminance=(.299*r+.587*g+.114*b)/255
        hot=np.clip((luminance-.75)*4,0,1)
        hue=(np.clip((r-.71*g-.24*b)/117,0,1) if i<335 or 1125<=i<1199 else
             np.clip((np.minimum(r,b)-.82*g)/125,0,1) if 806<=i<1125 or i>=1377 else
             np.clip((b-.6*r-.21*g)/132,0,1))
        light=float(np.mean(.67*hot+.33*hue))
        duplicate=int(i>0 and change<.65 and spread<.00061)
        data.append([i,round(i*1000/30,3),round(change,4),round(spread,5),round(move,4),
                     round(float(luminance.mean()),4),round(light,5),duplicate])
    stream.release()
    assert len(data)==1478
    return data

if __name__=='__main__':
    ap=argparse.ArgumentParser();ap.add_argument('file',type=Path)
    ap.add_argument('--out',type=Path,default=Path(__file__).with_name('seven_exposure.csv'))
    opt=ap.parse_args()
    data=scan(opt.file)
    with opt.out.open('w',encoding='ascii',newline='') as f:
        w=csv.writer(f,lineterminator='\n')
        w.writerow(['frame','ms','change','changed_area','flow_px','luma','energy','held'])
        w.writerows(data)
    print(len(data),'frames',sum(x[-1] for x in data),'hold candidates')
