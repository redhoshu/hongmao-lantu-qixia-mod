"""Bake only optical measurements, timecode and a seekable soundtrack from the supplied 47 s cut.
python src/tools/union_trace.py path/to/6da1beb717a8c3407b281fde009e14fb.mp4 [review-directory]
Requires numpy, opencv and ffmpeg. Frames/footage are deliberately NOT baked into the archive.
"""
import csv, hashlib, subprocess, sys
from pathlib import Path
import numpy as np, cv2 as cv

base=Path(__file__).resolve().parents[1]/'main/resources'
data=base/'guoman/union'
assets=base/'assets/guoman'
shots = {0:'定场',3:'尘中归阵',59:'黑心虎邀战',106:'甩袖',114:'转场掷剑',123:'长虹回掌',150:'虹猫起势',171:'逐人纵起',191:'落步成列',
         221:'黑心虎长笑',255:'翻身',271:'虎爪撼地',304:'长虹雨花',335:'冰魄旋风',353:'紫云青光奔雷',388:'提剑',419:'踏步',442:'踏尘',450:'环拍亮剑',
         501:'俯瞰震环',546:'仰视升阵',568:'空中收阵',599:'奔雷紫云',637:'青光旋风',671:'冰魄雨花',710:'七刃交点',728:'光柱贯空',777:'横光过曝',
         787:'破空',788:'虹光俯冲',821:'黑心虎运功',861:'凝气',894:'气球脱掌',914:'迎击',923:'相撞',951:'剑阵回旋',1009:'推向石壁',
         1041:'裂石',1079:'电贯绝峰',1122:'虹猫旋身',1177:'迎风挥剑',1209:'俯视旋涡',1232:'贯地',1246:'山腰迸光',1262:'崩山',1283:'余震飞岩',
         1321:'倒飞',1363:'落地',1380:'烟尘渐散'}
subs = [(31,114,'你们七剑都在　合璧吧'), (132,249,'七剑　合璧'),(249,304,'七剑合璧　来吧'),(304,335,'长虹剑　雨花剑'),
        (335,353,'冰魄剑　旋风剑'),(353,419,'紫云剑　青光剑　奔雷剑'),(448,546,'七剑合璧'),(832,914,'马三娘　你竟敢背叛我')]
cuts = {0,3,59,106,114,123,150,221,255,271,304,353,388,419,442,450,501,546,568,599,637,671,710,777,787,788,821,914,951,1009,1079,1122,1177,1209,1246,1321}
def centroid(mask):
    m=cv.moments(mask,False)
    if m['m00']<12:return -1.,-1.,0.,0.
    weight=m['m00']
    return (m['m10']/weight+.5)/mask.shape[1],(m['m01']/weight+.5)/mask.shape[0],np.sqrt((m['mu20']+m['mu02'])/weight)/mask.shape[0],weight/mask.size

def scan(src,out):
    data.mkdir(exist_ok=True,parents=True);out.mkdir(exist_ok=True,parents=True)
    assert hashlib.sha256(src.read_bytes()).hexdigest()=='382b747613dc1e3680e7ab13b77c2a6ec43b0327e67e3f148e26d40c3cbe5b64'
    capture=cv.VideoCapture(str(src)); assert capture.isOpened() and abs(capture.get(cv.CAP_PROP_FPS)-30)<.001
    prev=None; tracks=[];cel=-1
    for i in range(1410):
        ok,frame=capture.read();assert ok and frame.shape[:2]==(720,960)
        rgb=cv.resize(frame,(240,180),interpolation=cv.INTER_AREA)
        gray=cv.cvtColor(rgb,cv.COLOR_BGR2GRAY)
        if any(l<=i<r for l,r,_ in subs):
            # Do not measure the burnt-in subtitle strokes as a ground flash.
            gray[154:174,52:188]=gray[135:155,52:188].copy()
            rgb[154:174,52:188]=rgb[135:155,52:188].copy()
        start=i in cuts
        dx=dy=0.
        delta=cv.absdiff(rgb,prev) if prev is not None else np.zeros_like(rgb)
        if start or delta.mean()>.89 or (np.max(delta,axis=2)>19).mean()>.002:
            cel=i
            if not start:
                uv=cv.calcOpticalFlowFarneback(last,gray,None,.5,3,17,3,5,1.1,0)
                dx,dy=np.median(uv[6:152:2,4:-4:2],axis=(0,1))/(240,180)
        b,g,r=cv.split(rgb.astype(np.float32)/255)
        peak=np.clip((gray.astype(np.float32)-171)/64,0,1)**2
        gold=np.maximum(r-b-.16,0)*r
        pink=np.maximum(np.minimum(r,b)-g-.09,0)*b
        red=np.maximum(r-np.maximum(g,b)-.10,0)*r
        if i>=1321:red*=np.maximum(r-.17,0)
        mean=np.mean(rgb,axis=(0,1))[::-1]/255.
        tracks.append([i,cel,max(t for t in shots if t<=i),*mean,gray.std()/255,dx,dy,*centroid(peak),*centroid(gold),*centroid(pink),*centroid(red)])
        last=gray;prev=rgb
    assert not capture.read()[0];capture.release()
    with open(data/'rhythm.csv','w',encoding='utf8',newline='') as stream,open(out/'合璧逐帧测量.csv','w',encoding='utf-8-sig',newline='') as review:
        game=csv.writer(stream,lineterminator='\n');ref=csv.writer(review)
        ref.writerow(['帧号(从0起)','秒','分段','对应台词','取姿帧','分段起点','均红','均绿','均蓝','对比度','中位光流X','中位光流Y']+[p+k for p in ('高光','金','紫','朱') for k in ('X','Y','幅度','占比')])
        for row in tracks:
            i,cel,part=row[:3]
            cells=[*row[:3],*['%.5f'%v for v in row[3:]]]
            game.writerow(cells)
            ref.writerow([i,f'{i/30:.4f}',shots[part],next((t for a,b,t in subs if a<=i<b),''),*cells[1:]])
    track=assets/'sounds/union/meeting.ogg';track.parent.mkdir(exist_ok=True,parents=True)
    subprocess.run(['ffmpeg','-nostdin','-loglevel','error','-y','-i',str(src),'-vn','-af','apad,atrim=end_sample=2072700,afade=out:st=46.92:d=0.08','-map_metadata','-1','-ac','1','-ar','44100','-c:a','libvorbis','-q:a','5',str(track)],check=True)
    print('Frames',len(tracks),'exposures',len(set(x[1] for x in tracks)),'sections',len(shots),'track',track.stat().st_size)
if __name__=='__main__':scan(Path(sys.argv[1]),Path(sys.argv[2]) if len(sys.argv)>2 else Path('build/union'))
