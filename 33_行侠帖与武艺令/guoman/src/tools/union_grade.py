"""Measure an ungraded 4:3 render pass, derive four luminance stops + chroma, no image data.
python src/tools/union_grade.py <source.mp4> run/screenshots <take> [--report review.csv] [--bake]
To recalibrate set GUOMAN_UNION to a cleanbase... take in the native QA client. Never bake a graded pass.
"""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import argparse,csv,cv2 as cv,numpy as np

data=Path(__file__).resolve().parents[1]/"main/resources/guoman/union"
luma=np.array([.299,.587,.114],np.float32)
grid=np.linspace(0,1,5)
def im(a):
    return cv.resize(a,(160,120),interpolation=cv.INTER_AREA)[:,:,::-1].reshape(-1,3).astype(np.float32)/255.
def read(args,i):
    path=args.directory/("union29_%s_%04d.png"%(args.take,i))
    a=cv.imdecode(np.fromfile(path,np.uint8),cv.IMREAD_COLOR)
    if a is None:raise ValueError(str(path))
    h,w=a.shape[:2]
    r=round(h*2/3)
    if 2*r>w:raise ValueError(f"Unexpected image aspect ratio {w}/{h}")
    return im(a[:,w//2-r:w//2+r])
def y(rgb):
    return (rgb*luma).sum(1)
def apply(rgb,k):
    lum=y(rgb)[:,None]
    yi=np.interp(lum,grid,np.r_[0,k[:4]])
    mid=np.minimum(1,.24+3*yi*(1-yi)*1.23)
    return np.clip(yi+(rgb-lum)*k[-1]+mid*k[4:7],0,1)
def correction(src,game):
    # Regularised quantiles. No spatial correspondence or pixel transfer.
    a,b=np.sort(y(src))[::24],np.sort(y(game))[::24]
    weight=np.maximum(0,1-np.abs(b[:,None]-grid[None,1:])*4)
    delta=np.linalg.solve(weight.T@weight+62*np.eye(4),weight.T@(a-b))
    delta=np.clip(.854*delta,[-.127,-.19,-.196,-.201],[.126,.162,.143,.032])
    g=grid[1:]+delta
    for j in range(1,4):g[j]=np.clip(g[j],g[j-1]+.151,g[j-1]+.376)
    def chroma(x):
        d=x-y(x)[:,None]
        return np.sqrt(np.mean(d*d)),d.mean(0)
    cs,ts=chroma(src);cg,tg=chroma(game)
    sat=np.clip(.58+.42*cs/max(.04,cg),.792,1.21)
    hue=np.clip((ts-tg*sat)*1.058,-.115,.119)
    return np.r_[g,hue,sat]
def measure(ref,g):
    a,b=y(ref),y(g)
    return (abs(a.mean()-b.mean()),np.abs(ref.mean(0)-g.mean(0)).mean(),
            np.mean(ref.min(1)>.896),np.mean(g.min(1)>.896))
def main():
    args=argparse.ArgumentParser(description=__doc__)
    args.add_argument("clip",type=Path);args.add_argument("directory",type=Path);args.add_argument("take")
    args.add_argument("--bake",action='store_true');args.add_argument("--report",type=Path)
    o=args.parse_args()
    cv.setNumThreads(1)
    with (data/'rhythm.csv').open(encoding="utf-8-sig") as f: phase=np.array([int(c[2]) for c in csv.reader(f)])
    capture=cv.VideoCapture(str(o.clip))
    if not capture.isOpened() or abs(capture.get(cv.CAP_PROP_FPS)-30)>.01:raise ValueError(o.clip)
    notes=[];row=[]
    with ThreadPoolExecutor(max_workers=4) as pool:
        for i,g in enumerate(pool.map(lambda i:read(o,i),range(len(phase)))):
            ok,bgr=capture.read()
            if not ok:raise ValueError("short reference")
            ref=im(bgr)
            if o.bake:notes.append(correction(ref,g))
            row.append([i,phase[i],*measure(ref,g)])
    capture.release()
    if o.bake:
        raw=np.array(notes)
        filtered=[]
        for i,k in enumerate(raw):
            ids=[j for j in range(max(0,i-3),min(len(notes),i+4)) if phase[j]==phase[i]]
            weights=np.exp(-.25*(np.array(ids)-i)**2)
            filtered.append(.44*k+.56*np.average(raw[ids],axis=0,weights=weights))
        assert len(filtered)==1410 and np.isfinite(filtered).all()
        with (data/'grade.csv').open('w',encoding='utf-8',newline='') as f:
            for i,values in enumerate(filtered):f.write(str(i)+','+','.join(f"{v:.6f}" for v in values)+'\n')
    if o.report:
        with o.report.open("w",encoding="utf-8-sig",newline="") as f:
            w=csv.writer(f);w.writerow(["原片帧","镜头起帧","平均亮度差绝对值_0到1","RGB均值差绝对值_0到1","原片高光比例","客户端高光比例"])
            for r in row:w.writerow([*r[:2],*(f"{v:.6f}" for v in r[2:])])
    print(o.take,len(row),"mean luma/color error, white coverage ref/game:",np.around(np.mean(row,axis=0)[2:],4))
if __name__=="__main__":main()
