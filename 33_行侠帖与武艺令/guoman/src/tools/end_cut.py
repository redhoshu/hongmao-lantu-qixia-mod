"""Edit a local UnionEndReel client capture into two inspection cuts. No game or web assets downloaded.
Run in the Gradle project: python src/tools/end_cut.py <endstoryfilm... tag> <destination>
Requires FFmpeg on PATH, numpy, Pillow, opencv-python, scipy, soundfile. Never accesses the user's desktop.
"""
from pathlib import Path
import sys,csv,os,subprocess as sub
from functools import lru_cache
from PIL import Image,ImageFont,ImageDraw
import numpy as np
import cv2 as cv
from scipy import signal
import soundfile as sf
import tempfile

base=Path(__file__).resolve().parents[2]
rs=base/'src/main/resources/assets/guoman'
shots=base/'run/screenshots'
tag=sys.argv[1]
dest=Path(sys.argv[2]);qa=dest/'验收'
qa.mkdir(parents=True,exist_ok=True)
assert tag.isascii() and tag.isalnum() and tag.startswith('endstoryfilm')
raw=np.memmap(shots/(tag+'.rgba'),mode='r',dtype='uint8').reshape(-1,720,1280,4)
f=np.loadtxt(shots/(tag+'.csv'),delimiter=',',skiprows=1)
assert len(f)==len(raw) and np.all(f[:,0]==np.arange(len(f)))
groups={b:f[f[:,1]==b] for b in dict.fromkeys(f[:,1])}
intro=groups[9]
# Capture takes at most one sample for each integer frame. The floating time in the CSV is rounded to 4dp.
assert len(intro)==2584 and np.all((intro[:,2]>=np.arange(2584))&(intro[:,2]<=np.arange(2584)+1))
assert all(b in groups for b in (0,1,2,3,4,5,6,7,8,63,10,11,12,13))
def snap(n):return cv.imdecode(np.fromfile(shots/f'union29_{tag}_{n:04d}.png',np.uint8),1)
def take(i):return cv.cvtColor(raw[i,::-1],cv.COLOR_RGBA2BGR)
def index(b,t):
    a=groups[b]
    return int(a[np.argmin(abs(a[:,2]-t)),0])
def grab(b,t):return take(index(b,t))
def save(p,im):cv.imencode(p.suffix,im,[int(cv.IMWRITE_JPEG_QUALITY),95])[1].tofile(p)
def font(name,px):return ImageFont.truetype('C:/Windows/Fonts/'+name,px)
sans='msyh.ttc'; bold='msyhbd.ttc';kai='simkai.ttf'
def label_box(title,desc):
    im=Image.new('RGBA',(545,78));d=ImageDraw.Draw(im)
    left,right=19,23
    a=font(bold,23);b=font(sans,17)
    w=int(max(a.getlength(title),b.getlength(desc)))+left+right
    d.rounded_rectangle((0,0,w,74),4,(12,24,32,218))
    d.rectangle((0,0,4,74),'#daaf60')
    d.text((left,6),title,'#ffe0a4',font=a)
    d.text((left,41),desc,'#d4e7de',font=b)
    return np.asarray(im.crop((0,0,w+1,75)))
def overlay(im,plate,x,y,amount):
    h,w=plate.shape[:2];t=im[y:y+h,x:x+w];a=plate[:,:,3:]*float(amount/255)
    t[:]=(t*(1-a)+plate[:,:,2::-1]*a).astype('uint8')
def title():
    im=Image.new('RGBA',(840,265));d=ImageDraw.Draw(im)
    d.text((420,36),'末 影 龙 已 败',font=font(sans,24),fill='#bcddd9',anchor='mm')
    d.line((264,77,576,77),fill='#906c46',width=2)
    d.polygon([(420,70),(427,77),(420,84),(413,77)],'#f5d58e')
    d.text((420,146),'末 地 剑 鸣',font=font(kai,75),fill='#fee5ae',anchor='mm')
    d.text((420,226),'白猫演武   ·   一果相救   ·   家书归来',font=font(sans,24),fill='#d7e5e2',anchor='mm')
    return np.asarray(im)
# Each part points to real client frames. The house section is sped up; letter screens, shown in pause, are held.
pieces=[]
def piece(k,b,a,e,seconds=None,caption=None):
    if b==9: ids=intro[:,0].astype(int)
    elif b<0:ids=np.full(round(seconds*30),b)
    else:
        count=round(((e-a)/20 if seconds is None else seconds)*30)
        ts=np.linspace(a,e,count,endpoint=False);ids=np.array([index(b,t)for t in ts])
    pieces.append((k,b,a,e,ids,caption))
piece('龙息渐散',0,136,199,2.4)
piece('白猫演武',9,0,2584)
piece('天裂',1,0,112)
piece('伏地候援',2,6,51,2.6,('一果相救','手持金苹果，靠近白猫后右键'))
piece('接果调息',3,0,185)
piece('铸镜星位',4,3,54,2.7,('循星铸镜','在末地星位，持金锭或同心镜坯右键'))
piece('同心铸镜',5,0,104)
piece('圆形镜门',7,1,52,3.05,('镜中山河','同心镜开门，站入圆心'))
piece('火枫林',8,43,78,1.85)
piece('猫家庄',63,8,24,1.15)
piece('白猫的家书',-841,0,1,4.1)
piece('父字抵达',63,24,65,2.25,('见字如面','亲手把家书交给虹猫'))
piece('虹儿的回信',-842,0,1,4.1)
piece('父子平安',10,8,48,2.5,('父子平安','回到末地主岛，持回信换取竹剑'))
piece('邀他同住',10,49,78,1.65,('青竹之约','空手潜行右键白猫，领取青竹帖'))
piece('选址',11,47,71,1.64,('竹舍朝南','主世界选址，再点同一格确认'))
piece('筑屋',12,5,174,4.23,('白猫搭建竹舍','建造片段加速至两倍'))
piece('落成',13,1,32,1.88)
piece('疗伤',13,38,74,2.38,('运功疗伤','空手右键白猫，疗伤解毒'))
piece('竹舍',13,80,100,1.4)
begins=np.cumsum([0]+[len(k[4]) for k in pieces])
sr=44100
def render_audio(shortidx):
    """Foley for the preview; in-game actions use world sounds. The film mix comes from the bundled user material."""
    rng=np.random.default_rng(8013)
    sound=np.zeros((begins[-1]*1470,2),'float32')
    def clip(t,x,am=.7,pan=0):
        a=round(t*sr);z=min(len(sound),a+len(x));idx=max(a,0)
        if z<=idx:return
        sound[idx:z]+=x[idx-a:z-a,None]*am*np.sqrt(np.array([1-pan,1+pan]))
    def times(d):return np.arange(round(d*sr))/sr
    def gust(t,d,l,h,v,pan=0,front=.18,decay=2):
        x=times(d);air=rng.normal(size=len(x));y=signal.sosfilt(signal.butter(3,[l,h],btype='bandpass',fs=sr,output='sos'),air)
        y/=np.std(y)+1e-8
        env=np.minimum(x/front,1)*np.exp(-x*decay/d)*np.minimum((d-x)/.08,1)
        clip(t,y*env,v,pan)
    def thump(t,h,v,d=.45):
        x=times(d);env=(1-np.exp(-x*250))*np.exp(-7*x/d)
        z=env*np.sin(2*np.pi*(h*x+h*.094*(1-np.exp(-x*17))))
        clip(t,z,v)
        gust(t,d*.6,115,2450,v*.32,front=.002,decay=6)
    def glint(t,h,vol=.12,d=1.2,pan=0):
        x=times(d)
        wave=sum(np.sin(2*np.pi*x*h*s)*np.exp(-x*(4+s)/d)/s for s in (1,1.71,2.892,4.31))
        clip(t,wave*np.minimum(x/.004,1),vol,pan)
    def wind(t,d,v):
        for k in (-1,1):gust(t,d,75,650,v,k,.32,0)
    points={row[0]:begins[i]/30 for i,row in enumerate(pieces)}
    wind(0,2.4,.02);thump(.1,69,.37,1.3);gust(.09,2.27,33,229,.067,front=.56)
    a,rate=sf.read(rs/'sounds/qixia/huowu/film_mix.ogg',dtype='float32')
    assert rate==sr and len(a)==len(intro)*1470
    clip(points['白猫演武'],a,.98)
    t=points['天裂'];wind(t,points['火枫林']-t,.0082)
    gust(t,2.4,44,387,.068,front=.53)
    for i in (0,.12,.28,.62,.69,1.24,1.71):gust(t+i,.218,2100,9300,.041,rng.uniform(-.8,.8),.008,6)
    thump(t+.69,58,.41,.94)
    gust(t+1.2,2.45,160,1400,.048,.33,1.72,.23)
    gust(t+2.6,1.6,541,3980,.04,-.2,.72,1.38)
    thump(t+3.45,49,.53,1)
    for _ in range(21):
        dt=rng.random()
        thump(t+3.46+dt**2,225+360*rng.random(),.082*(1-dt),.09)
    glint(t+3.62,919,.088,.71,-.35)
    t=points['接果调息'];gust(t,.73,241,2500,.026,-.19,.24)
    for k in (28,37,47):
        for _ in range(7):gust(t+k/20+rng.uniform(-.047,.086),rng.uniform(.05,.18),720,7800,.027,0,.004,5)
    gust(t+2.78,3.87,115,590,.046,.27,1.16,1.1);glint(t+3.61,879,.068,2.53)
    gust(t+4.1,2.65,350,2300,.019,-.34,1.16,1.1)
    gust(t+6.11,1.1,250,900,.035,-.2,.49);glint(t+6.62,1533,.056,.67)
    t=points['同心铸镜'];gust(t,4.87,147,710,.029,.2,2.6,.76)
    for k in (16,35,52):
        thump(t+k/20,147,.24,.29);glint(t+k/20,821+k,.113,.64)
    gust(t+2.8,2.32,540,3160,.038,.2,1.33,1)
    thump(t+4.4,102,.32);glint(t+4.41,1260,.094)
    t=points['圆形镜门'];gust(t,3.02,41,910,.045,-.14,.53);glint(t+.48,1508,.058,.87)
    gust(t+1.71,1.35,192,3456,.044,.5,1.05,.24)
    wind(points['火枫林'],len(sound)/sr-points['火枫林'],.0064)
    for title in ['白猫的家书','父字抵达','虹儿的回信','父子平安','邀他同住','选址']:
        t=points[title]; gust(t,.52,470,4910,.021,.04,.23)
        for j in range(5):gust(t+.28+rng.uniform(-.15,.13),.185,580,3200,.016,.1,.007)
    t=points['筑屋']
    for i in range(26):
        thump(t+i*.153,rng.uniform(145,321),.181,.124)
        gust(t+i*.153,.18,700,3100,.017,rng.uniform(-.38,.38),.009)
    glint(points['落成'],1074,.085,1.37)
    glint(points['疗伤']+.12,876,.096,1.83);gust(points['疗伤'],2.6,155,1025,.032,0,1.02)
    sound[-sr:]*=np.linspace(1,0,sr)[:,None]
    sound[:441]*=np.linspace(0,1,441)[:,None]
    return np.clip(sound*(.8/max(abs(sound).max(),.68)),-.8,.8)

def output():
    poster=title()
    srcut=begins[2]
    mix=render_audio(srcut)
    names=['末地剑鸣_完整演武与后续.mp4','一果一信_穿越后实机.mp4']
    with tempfile.TemporaryDirectory(dir=qa) as tmp:
        start=[0,srcut]
        wavs=[Path(tmp)/'whole.wav',Path(tmp)/'ending.wav']
        for path,n in zip(wavs,start):sf.write(path,mix[n*1470:],sr)
        procs=[]
        for name,wav in zip(names,wavs):
            procs.append(sub.Popen(['ffmpeg','-y','-loglevel','error','-f','rawvideo','-pixel_format','bgr24','-video_size','1280x720','-framerate','30','-i','pipe:0',
                        '-i',str(wav),'-map','0:v:0','-map','1:a:0','-pix_fmt','yuv420p','-preset','veryfast','-threads','5','-crf','16',
                        '-c:v','libx264','-c:a','aac','-b:a','192k','-movflags','+faststart',str(dest/name)],stdin=sub.PIPE))
        for z,(k,b,u,v,ids,caption) in enumerate(pieces):
            sticker=label_box(*caption)if caption else None
            still=snap(-b)if b<0 else None
            for j,i in enumerate(ids):
                im=take(i)if b>=0 else still
                if z==0:overlay(im,poster,220,215,min(1,j/9,(len(ids)-j)/12))
                if caption:
                    t=min(1,(j+1)/5,(len(ids)-j)/6)
                    overlay(im,sticker,30,88,t)
                if z==len(pieces)-1 and len(ids)-j<20:im=cv.convertScaleAbs(im,alpha=(len(ids)-j)/20)
                buf=im.tobytes()
                procs[0].stdin.write(buf)
                if z>=2:procs[1].stdin.write(buf)
        for proc in procs:proc.stdin.close()
        for proc in procs:
            if proc.wait()!=0:raise RuntimeError('video encoding failed')
        for wav,pos,name in zip(wavs,start,names):
            rc=cv.VideoCapture(str(dest/name));frames=int(rc.get(cv.CAP_PROP_FRAME_COUNT));rc.release()
            print(name,frames,'target',begins[-1]-pos,flush=True)
            if abs(frames-(begins[-1]-pos))>1:raise RuntimeError('duration mismatch')
    def stamp(n):
        s=n/30;return f'{int(s//60):02d}:{s%60:06.3f}'
    with (qa/'实机剪辑索引.csv').open('w',encoding='utf-8-sig',newline='')as h:
        w=csv.writer(h);w.writerow(['镜头','长片起点','短片起点','成片帧数','实机首帧','实机尾帧'])
        for i,(k,b,a,e,ids,c)in enumerate(pieces):
            w.writerow([k,stamp(begins[i]),stamp(begins[i]-srcut)if i>=2 else '—',len(ids),ids[0],ids[-1]])
    with (qa/'白猫演武逐帧记录.csv').open('w',encoding='utf-8-sig',newline='')as h:
        w=csv.writer(h);w.writerow(['演武帧序号','游戏画面顺序','演武时间秒','客户端帧钟_保留四位','总片帧序号'])
        for i,row in enumerate(intro):w.writerow([i,int(row[0]),f'{i/30:.5f}',str(row[2]),begins[1]+i])
if __name__=='__main__':output()
