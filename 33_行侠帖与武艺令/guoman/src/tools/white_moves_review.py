"""Build a split front/side viewer of the four combat moves. No game assets in the overlay."""
import argparse, csv, json, re, shutil, subprocess
from pathlib import Path
import numpy as np, soundfile as sf
from PIL import Image,ImageFont,ImageDraw
from white_duel_review import ROOT,RATE
ROWS=[
('old_sun','翻身回斩','回腕蓄势，抬刃横斩后再收剑。',108),
('falling_sun','连踢下劈','点剑腾起，左右连踢开路，落剑时结算。',174),
('gate','架斧回锋','双手架住来势，借力横拨。',87),
('burning_sky','火舞旋风','翻腕走出两道钩焰，起落之间打出剑光。',1296)]
N=192
BG='#0a1517';GOLD='#f1ca85';WARM='#efe9d8';MINT='#8ed3c1'
def events(name):
    raw=Path('../white_'+name+'.log').read_text('utf8',errors='replace')
    assert 'PASS '+name+' ordinary combat hits=4 armed=4 events=4' in raw
    stats=re.findall(r'\[WhiteQA\] blow (\w+) damage=([\d.]+) height=([\d.]+)',raw)
    cues=re.findall(r'\[WhiteQA\] mixer huowu\.swing_(\w+) tick=(\d+) gain=([\d.]+) pitch=([\d.]+)',raw)
    assert len(stats)==len(cues)==len(ROWS)
    out=[]
    for i,((key,label,note,source),(move,power,lift),(sound,t,gain,pitch)) in enumerate(zip(ROWS,stats,cues)):
        assert sound==move==key and float(power)>0 and float(pitch)==1 and int(t)//48==i
        out.append((key,label,int(t),float(gain),round(float(power),3),round(float(lift),3),source))
    return out
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('out',type=Path);p.add_argument('--font',type=Path,default=Path('C:/Windows/Fonts/msyh.ttc'))
    p.add_argument('--shots',type=Path,default=Path("run/screenshots"))
    p.add_argument('--work',type=Path,default=Path('../vfx28'));p.add_argument('--front',default='blows4')
    p.add_argument('--side',default='blowsside4')
    a=p.parse_args()
    ev=events(a.front);side=events(a.side)
    report=a.out/'验收';report.mkdir(exist_ok=True,parents=True)
    audio=a.out/'音频'
    short=audio/'实战短音'
    short.mkdir(exist_ok=True,parents=True)
    shutil.copy2("build/white_melee.csv",report/'四式动作采样.csv')
    shutil.copy2(a.work/'sound'/'普通招式声音.csv',audio/'普通招式声音.csv')
    y=np.zeros(int(N*RATE/20))
    with (report/'白猫四式.csv').open('w',encoding='utf-8-sig',newline='')as fd:
        w=csv.writer(fd);w.writerow(['动作','预览名','正面音效刻','侧面音效刻','正面伤害','侧面伤害','离地高度','对应原帧','音效'])
        for (k,n,t,gain,dmg,h,src),b in zip(ev,side):
            assert abs(t-b[2])<=1 and k==b[0] and abs(b[5]-h)<.01
            sound=ROOT/('swing_'+k+'.ogg')
            shutil.copy2(sound,short/sound.name)
            x,s=sf.read(sound)
            assert s==RATE
            offset=(t*RATE)//20
            y[offset:offset+len(x)]+=gain*x
            w.writerow([k,n,t,b[2],dmg,b[4],h,src,sound.name])
    wav=a.work/'ordinary_mix.wav'
    sf.write(wav,y,RATE,subtype='PCM_24')
    dest=a.out/'白猫四式_正侧面对照.mp4'
    fonts={sz:ImageFont.truetype(str(a.font),sz)for sz in [18,22,25,31,40]}
    cmd=['ffmpeg','-v','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','1600x900','-framerate','20','-i','-',
         '-i',str(wav),'-map','0:v','-map','1:a','-map_metadata','-1','-metadata','title=白猫四式 · 正侧面对照',
         '-metadata','comment=客户端分两次测试采集。仅按正面 OpenAL 触发时序混合四次挥击。',
         '-c:v','libx264','-threads','6','-crf','16','-g','12','-preset','fast','-pix_fmt','yuv420p',
         '-movflags','+faststart','-c:a','aac','-b:a','192k',str(dest)]
    proc=subprocess.Popen(cmd,stdin=subprocess.PIPE)
    try:
        for i in range(N):
            j,beat=divmod(i,48)
            img=Image.new('RGB',(1600,900),BG)
            d=ImageDraw.Draw(img)
            k,label,note,_=ROWS[j]
            def text(x,y,s,sz=22,color=WARM,anchor='lm'):
                d.text((x,y),s,font=fonts[sz],fill=color,anchor=anchor)
            d.rectangle((28,23,34,71),fill=GOLD)
            text(56,47,'白猫四式',31)
            text(244,48,'0%d  /  04'%(j+1),22,MINT)
            text(420,44,label,40,GOLD)
            text(654,48,note,22)
            text(1569,46,'T %03d   /   191'%i,22,MINT,'rm')
            for idx,take in enumerate([a.front,a.side]):
                with Image.open(a.shots/f'white28_{take}_{i:04}.png')as f:
                    assert f.size==(1280,720)
                    img.paste(f.crop((241,0,1039,720)),(802*idx,94))
            for p,txt in [(0,'正面   /   隐去目标'),(1,'侧面   /   保留目标')]:
                left=p*802+22
                d.rounded_rectangle((left,114,left+208,157),radius=5,fill='#102225')
                text(left+18,134,txt,22,MINT)
            for h,(_,s,t,_,_,_,_)in enumerate(ev):
                left=32+h*391
                active=h==j
                right=left+361
                y0=876
                text(left,844,s,22,GOLD if active else '#819493')
                d.rectangle((left,y0,right,y0+3),fill='#284344')
                if i>=h*48:d.rectangle((left,y0,left+int(361*min(1,(i-h*48+1)/48)),y0+3),fill=GOLD if active else MINT)
                x=left+int(361*((t%48)+.5)/48)
                d.ellipse((x-5,y0-3,x+5,y0+7),fill=WARM)
                if active and 0<=i-t<=5:text(right,844,'挥击',18,MINT,'rm')
            proc.stdin.write(img.tobytes())
    finally:
        proc.stdin.close()
        assert proc.wait()==0
    v,aud=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_streams','-of','json',str(dest)]))['streams']
    assert int(v['nb_frames'])==N and v['avg_frame_rate']=='20/1' and abs(float(aud['duration'])-9.6)<.002
    back=np.frombuffer(subprocess.check_output(['ffmpeg','-v','error','-i',str(dest),'-vn','-f','f32le','-']),np.float32)
    assert np.corrcoef(y,back[:len(y)])[0,1]>.995
    print('Verified',dest,N,'frames',len(y),'audio samples')
if __name__=='__main__':main()
