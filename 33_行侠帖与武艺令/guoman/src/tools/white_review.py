"""Compare each real Minecraft capture against the supplied reel. No frame interpolation or image matching substitutions.
python src/tools/white_review.py --source path/to/49....mp4 --output checks [--take steel28]
Requires Python 3.11+, numpy, opencv-python. Start from the project's root.
"""
import argparse,csv,json,hashlib
from pathlib import Path
import numpy as np
import cv2 as cv
from concurrent.futures import ThreadPoolExecutor

def inspect(source,shots,take,folder):
    cuts=json.loads(Path('src/main/resources/guoman/white_arts.json').read_text('utf8'))
    lights=json.loads(Path('src/main/resources/guoman/white_light.json').read_text('utf8'))
    video=cv.VideoCapture(str(source))
    if not video.isOpened() or abs(video.get(cv.CAP_PROP_FPS)-30)>.001: raise ValueError(source)
    def thumb(img):
        return cv.resize(img,(112,90),interpolation=cv.INTER_AREA)
    capture_info=[None]*2584
    def capture(i):
        ref=shots/f'white28_{take}_{i:04d}.png'
        png=np.fromfile(ref,dtype=np.uint8)
        im=cv.imdecode(png,cv.IMREAD_COLOR)
        capture_info[i]=[i,take,ref.name,png.nbytes,hashlib.sha256(png).hexdigest()]
        if im is None or im.shape!=(720,1280,3):raise ValueError(ref)
        return thumb(im[:,192:1088])
    def stats(im,pre):
        l=cv.cvtColor(im,cv.COLOR_BGR2GRAY)
        motion=0 if pre is None else cv.absdiff(im,pre).mean()
        return [l.mean(),l.std(),motion,(l<6).mean(),(l>246).mean()]
    values=[];previous=earlier=None;chapter=0
    with ThreadPoolExecutor(4) as pool:
        for i,client in enumerate(pool.map(capture,range(2584))):
            ok,f=video.read()
            if not ok:raise ValueError(f'Unexpected end {i}')
            ref=thumb(f)
            while i>cuts[chapter]['last']:chapter+=1
            ch=cuts[chapter]
            cues=[t['caption'] for t in ch['layers'] if t['on']<i<t['off']]
            values.append([i,i*1470,(i+1)*1470-1,round(i/30,6),chapter+1,ch['title'],ch['key'],lights['cel'][i],
                round(lights['mouth'][i],4),' / '.join(cues),
                *[round(x,5) for x in stats(ref,previous)+stats(client,earlier)]])
            previous,earlier=ref,client
    if video.read()[0]:raise ValueError('Trailing frames')
    video.release()
    folder.mkdir(parents=True,exist_ok=True)
    with (folder/'采集记录.csv').open('w',encoding='utf-8-sig',newline='') as dest:
        w=csv.writer(dest)
        w.writerow(['帧','客户端批次','原截图','字节','SHA-256'])
        w.writerows(capture_info)
    with (folder/'逐帧清单.csv').open('w',encoding='utf-8-sig',newline='') as dest:
        w=csv.writer(dest)
        w.writerow(['原帧号','音频起始采样','音频末采样','秒','段号','分段','资源键','动作曝光','口型强度','场景特效层']+
            [m+v for m in ('原片','实机') for v in ('平均明度','明度标准差','帧差','暗部比例','白场比例')])
        w.writerows(values)
    def report(a):
        return ' '.join(str(round(float(x),1)) for x in a)
    totals=np.asarray([row[-10:] for row in values])
    for j,cut in enumerate(cuts):
        s=totals[cut['first']:cut['last']+1]
        print(j+1,cut['title'],report(s[:,[0,5,2,7]].mean(0)), 'worst luma', int(cut['first']+np.abs(s[:,5]-s[:,0]).argmax()))
    print('blank black',np.where(totals[:,8]>.995)[0].tolist(),'white',np.where(totals[:,9]>.995)[0].tolist()[:20])
    print('holds >7 frames except source holds',[(int(g[0]),int(g[-1])) for g in spans((totals[:,7]<.2)&(totals[:,2]>1)) if len(g)>7])
    print('largest real cuts',np.sort(np.argsort(-totals[:,7])[:20]).tolist())
    print('PASS',len(values),'frames, 1280 x 720')
def spans(indicator):
    ids=np.where(indicator)[0]
    return np.split(ids,np.where(np.diff(ids)>1)[0]+1)
if __name__=='__main__':
    p=argparse.ArgumentParser()
    p.add_argument('--source',required=True,type=Path)
    p.add_argument('--output',type=Path,required=True)
    p.add_argument('--shots',type=Path,default=Path('run/screenshots'))
    p.add_argument('--take',default='steel28')
    args=p.parse_args()
    inspect(args.source,args.shots,args.take,args.output)
