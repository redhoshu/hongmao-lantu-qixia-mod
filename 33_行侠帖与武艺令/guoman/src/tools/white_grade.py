"""Bake a small per-exposure three-channel correction from an UNGRADED game render.
python src/tools/white_grade.py --take master --report ../vfx28/colour.csv
The input to the shader is three scalars per cel. No reference image is used in the renderer.
An absent white_grade.json selects the ungraded pass for new calibrations.
"""
from pathlib import Path
import argparse,csv,json
from concurrent.futures import ThreadPoolExecutor
import cv2 as cv
import numpy as np

BASE=Path(__file__).resolve().parents[1]/'main/resources/guoman'
N=2584
def hist(frame):
    im=cv.imdecode(np.fromfile(frame,dtype=np.uint8),cv.IMREAD_COLOR)
    if im is None or im.shape!=(720,1280,3): raise ValueError(frame)
    return np.array([cv.calcHist([im[:,192:1088]], [i], None, [256], [0,256]).ravel() for i in (2,1,0)])/(896*720.)
def bake(shots,take,report,output):
    cv.setNumThreads(1)
    data=json.loads((BASE/'white_light.json').read_text(encoding='utf8'))
    cel=np.asarray(data['cel'])
    ref=np.asarray(data['light'])[:,:3]
    assert len(ref)==N and len(cel)==N
    with ThreadPoolExecutor(4) as workers:
        h=np.array(list(workers.map(hist,(shots/f'white28_{take}_{i:04d}.png' for i in range(N)))))
    rgb=np.arange(256)/255.
    # Bounded monotone toe and shoulder. Dark line work and near-white sparks
    # retain their contrast. The same expression is used in huowu_stage.fsh.
    mask=.083+3.668*rgb*(1-rgb)
    source=h@rgb
    slope=np.maximum(.25,h@mask)
    grade=(ref-source)/slope
    for _ in range(2):
        guess=np.sum(h*np.clip(rgb+grade[:,:,None]*mask,0,1),axis=2)
        grade+=(ref-guess)/slope
    # Cels that share an exposure share a correction. No temporal smoothing across edits.
    cuts=json.loads((BASE/'white_arts.json').read_text('utf8'))
    cutpoints=set([c['first']for c in cuts])
    starts=np.unique(cel)
    assert starts[0]==0
    grad=np.clip(grade,-.162,.162)
    fitted=np.zeros((N,3))
    for j,k in enumerate(starts):
        weights=1.
        base=grad[k].copy()
        for n,w in ((-2,.075),(-1,.234),(1,.234),(2,.075)):
            if not 0<=j+n<len(starts): continue
            m=starts[j+n]
            if any(min(k,m)<v<=max(k,m) for v in cutpoints): continue
            diff=max(np.max(np.abs(ref[k]-ref[m])), np.max(np.abs(source[k]-source[m])))
            weight=w*np.exp(-((diff/.09)**2))
            weights+=weight
            base+=weight*grad[m]
        fitted[k]=base/weights
    fitted=np.round(fitted[cel],5)
    corrected=np.sum(h*np.clip(rgb+fitted[:,:,None]*mask,0,1),axis=2)
    error_before=np.abs(ref-source).mean(axis=1)*255
    error_after=np.abs(ref-corrected).mean(axis=1)*255
    assert np.isfinite(fitted).all() and np.max(np.abs(fitted))<=.162
    print('mean abs. RGB error before / fitted, in 8-bit values',round(error_before.mean(),3),round(error_after.mean(),3))
    for c in cuts:
        a=slice(c['first'],c['last']+1)
        print(c['key'],round(error_before[a].mean(),1),round(error_after[a].mean(),1),'peak at',int(c['first']+np.argmax(error_after[a])))
    if report:
        report.parent.mkdir(parents=True,exist_ok=True)
        with report.open('w',encoding='utf-8-sig',newline='')as f:
            wr=csv.writer(f)
            wr.writerow(['原片帧','曝光','原始偏差','拟合偏差','红通道','绿通道','蓝通道'])
            for k in range(N):wr.writerow([k,cel[k],round(error_before[k],4),round(error_after[k],4),*fitted[k]])
    output.write_text(json.dumps(fitted.tolist(),separators=(',',':')),encoding='utf8')
if __name__=='__main__':
    p=argparse.ArgumentParser()
    p.add_argument('--shots',type=Path,default=Path('run/screenshots'))
    p.add_argument('--take',default='master')
    p.add_argument('--report',type=Path)
    p.add_argument('--output',type=Path,default=BASE/'white_grade.json')
    bake(**vars(p.parse_args()))
