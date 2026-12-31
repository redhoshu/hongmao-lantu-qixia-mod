"""Build the desk's chapter and shot icons from a verified *in-engine* take.
Usage: python src/tools/scroll_poster.py run/screenshots/reelcleanfinal01.mkv
"""
from pathlib import Path
import csv, sys
import cv2 as cv
import numpy as np
from scroll_grade import load, N, ART

TILES=(12,18)
W,H=160,64
COVERS=(50,951,1599,3865,4620,5985,6530)
def make(path):
    cuts,_,pos=load(path)
    start=list(cuts)+[N]
    assert len(cuts)+len(COVERS)<=TILES[0]*TILES[1]
    dest=ART.parents[1]/'assets/guoman/textures/gui/desk/anthology.png'
    sheet=np.zeros((H*TILES[1],W*TILES[0],3),np.uint8)
    def add(k,screen):
        y,x=divmod(k,TILES[0])
        sheet[y*H:y*H+H,x*W:x*W+W]=screen
    cap=cv.VideoCapture(str(path))
    assert cap.isOpened()
    cv.setNumThreads(1)
    for j,(a,b) in enumerate(zip(start,start[1:])):
        best=-1e7
        for i in range(a,b):
            if i not in COVERS and b-a>12 and i not in np.linspace(a+1,b-2,10,dtype=int):
                assert cap.grab()
                continue
            ok,im=cap.read()
            assert ok and (im.shape[1],im.shape[0])==tuple(pos[i,6:8])
            h,w=im.shape[:2]
            x=max(0,round((w-h*30/17)/2))
            if x:im=im[:,x:w-x]
            # Look for the liveliest horizontal slice that still covers the vertical centre.
            small=cv.resize(im,(W,round(W*17/30)),interpolation=cv.INTER_AREA)
            grey=cv.cvtColor(small,cv.COLOR_BGR2GRAY)
            colour=cv.cvtColor(small,cv.COLOR_BGR2HSV)[:,:,1]
            edge=np.abs(cv.Laplacian(grey,cv.CV_32F))
            signal=np.cumsum(np.r_[0,edge.mean(1)+.010*colour.mean(1)])
            top=np.argmax(signal[H:]-signal[:-H]-.115*(np.arange(len(small)-H+1)-(len(small)-H)/2)**2)
            crop=small[top:top+H].copy()
            if i in COVERS:
                if i==50:crop=cv.resize(im,(W,H),interpolation=cv.INTER_AREA)
                add(COVERS.index(i),crop)
            value=grey[top:top+H]; sat=colour[top:top+H]
            score=.68*value.std()+.41*edge[top:top+H].mean()+.1*sat.mean()-.21*abs(122-value.mean())-17*abs((i-a+.5)/(b-a)-.5)
            if score>best:
                best=score
                add(j+len(COVERS),crop)
    cap.release()
    dest.parent.mkdir(parents=True,exist_ok=True)
    dest.write_bytes(cv.imencode('.png',sheet,[cv.IMWRITE_PNG_COMPRESSION,9])[1].tobytes())
    print('chapter/shot images:',len(COVERS),len(cuts),dest)
if __name__=='__main__':make(Path(sys.argv[1]))
