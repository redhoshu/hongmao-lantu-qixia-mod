"""Make private review reels from the mod's full-resolution client captures.
Run from guoman, after white_sound.py. Requires ffmpeg, ffprobe, Python 3.11+, numpy,
soundfile. No recorded video is ever copied to the project resources.
python src/tools/white_screening.py REFERENCE.mp4 ../vfx28/sound OUTPUT --take grade
"""
import argparse,csv,json,shutil,subprocess,re,base64
from pathlib import Path
import numpy as np
import soundfile as sf

COUNT=2584
RATE=44100
STEP=1470
RES=Path('src/main/resources')
TIMES=json.loads((RES/'guoman/white_arts.json').read_text('utf8'))
JAVA=Path('src/main/java/com/guoman/dimension/client/rig/FireTheatre.java')
def captions():
    return [[int(a),int(b),'黑心虎' if c=='true' else '白猫',d] for a,b,c,d in
        re.findall(r'new Caption\((\d+),(\d+),(true|false),"([^"]+)"\)',JAVA.read_text('utf8'))]
def srt(f,decimal=','):
    t=round(f*1000/30);m,r=divmod(t,60000);s,ms=divmod(r,1000)
    return f'00:{m:02}:{s:02}{decimal}{ms:03}'
def subs(folder,first,end):
    entries=[]
    for a,b,actor,line in captions():
        if a>=end or b<=first:continue
        f=max(first,a)-first;g=min(b,end)-first
        entries.append(f'{len(entries)+1}\n{srt(f)} --> {srt(g)}\n{actor}　{line}\n\n')
    if entries:folder.write_text(''.join(entries),'utf-8-sig')
def chapter_name(i,c):
    return f"{i:02}_{c['title']}_F{c['first']:04}–{c['last']:04}"
def run(args):
    subprocess.run(['ffmpeg','-hide_banner','-nostdin','-loglevel','error','-y',*map(str,args)],check=True)
def render(target,args,lo=0,end=COUNT,compare=False):
    count=end-lo
    assert 0<=lo<end<=COUNT
    photo=f'white28_{args.take}_%04d.png'
    sound=args.audio/'mix.wav'
    inputs=['-threads','4','-framerate','30','-start_number',lo,'-i',args.shots/photo,'-i',sound]
    if compare:inputs.extend(['-threads','3','-i',args.source])
    video=f'[0:v]trim=end_frame={count},settb=1/30,setpts=N,setsar=1,format=yuv444p'
    if compare:
        # 896x720 on both sides. Labels live in the allocated top band, never over a subject.
        cap="drawtext=fontfile='C\\:/Windows/Fonts/msyhbd.ttc':fontsize=20:fontcolor="
        video+=',crop=896:720:192:0[r];'
        video+=f'[2:v]trim=end_frame={count},settb=1/30,setpts=N,setsar=1,format=yuv444p[l];'
        video+='[l][r]hstack=inputs=2:shortest=1,pad=1792:772:0:52:0x10181b,'
        video+='drawbox=x=0:y=50:w=896:h=2:color=0x90c9c7:t=fill,drawbox=x=896:y=50:w=896:h=2:color=0xffb771:t=fill,'
        video+=cap+"0xb3ded9:x=24:y=14:text='原片    /    白猫',"
        video+=cap+"0xffc788:x=920:y=14:text='实机    /    中央同幅裁切',"
        video+=cap+r"0xe9e5d6:x=1570:y=14:text='F %{eif\:n\:d\:4}   /   2583'"
    video+='[v];'
    video+=f'[1:a]atrim=start_sample={lo*STEP}:end_sample={end*STEP},asetpts=PTS-STARTPTS'
    if count<COUNT:
        video+=f',afade=t=in:ss=0:ns=176,afade=t=out:ss={count*STEP-176}:ns=176'
    video+='[a]'
    target.parent.mkdir(exist_ok=True,parents=True)
    desc='左右同帧对照，右侧是游戏画面中间的 896 × 720 像素' if compare else '由游戏实机逐帧截图合成，音轨取自提供的片段'
    run([*inputs,'-filter_complex_threads','4','-filter_complex',video,'-map','[v]','-map','[a]',
        '-map_metadata','-1','-metadata','title='+target.stem,'-metadata','comment='+desc,
        '-r','30','-vsync','cfr','-c:v','libx264','-crf','17','-g','15','-threads','8',
        '-preset','veryfast','-pix_fmt','yuv420p','-video_track_timescale','90000','-movflags','+faststart',
        '-c:a','aac','-ar',RATE,'-b:a','192k',target])
    subs(target.with_suffix('.srt'),lo,end)
def validate(path,a,b,mix):
    out=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_streams','-of','json',str(path)]))
    v,s=out['streams']
    assert v['codec_name']=='h264' and v['avg_frame_rate']=='30/1' and int(v['nb_frames'])==b-a,(path,v)
    assert s['codec_name']=='aac' and int(s['sample_rate'])==RATE and s['channels']==1
    assert float(v['start_time'])==float(s['start_time'])==0.
    assert abs(float(s['duration'])-(b-a)/30)<.002,(path,s['duration'],b-a)
    reference=mix[a*STEP:b*STEP]
    pcm=np.frombuffer(subprocess.check_output(['ffmpeg','-v','error','-i',str(path),'-vn','-f','f32le','-']),np.float32)
    n=min(len(pcm),len(reference))
    assert n>=len(reference)-32
    # Test zero-lag correlation over the interior of every trimmed file. Ignore its 4 ms ramps.
    c=float(np.corrcoef(reference[200:n-200],pcm[200:n-200])[0,1])
    assert c>.985,(path,c)
    print(path.name,int(v['nb_frames']),v['duration'],s['duration'],round(c,5),flush=True)
    return [path.name,a,b-1,int(v['nb_frames']),v['width'],v['height'],v['duration'],s['duration'],a*STEP,b*STEP-1,round(c,6)]
def make(args):
    files=[(args.out/'白猫演武_实机全片.mp4',0,COUNT,False),(args.out/'原片与实机_逐帧对照.mp4',0,COUNT,True)]
    for i,c in enumerate(TIMES,1):
        files.append((args.out/'分段'/(chapter_name(i,c)+'.mp4'),c['first'],c['last']+1,False))
    if args.test:
        render(args.out/'trial.mp4',args,0,70,True)
        return
    assert len(files)==16
    mix,rate=sf.read(args.audio/'mix.wav')
    assert rate==RATE and len(mix)==COUNT*STEP and mix.ndim==1
    assert all((args.shots/f'white28_{args.take}_{i:04}.png').is_file() for i in range(COUNT))
    checks=[]
    for k,(file,lo,end,compare) in enumerate(files):
        if not args.verify and (not args.keep or not file.exists()):render(file,args,lo,end,compare)
        checks.append(validate(file,lo,end,mix))
    assert sum(v[3]for v in checks[2:])==COUNT
    folder=args.out/'验收';folder.mkdir(exist_ok=True)
    with (folder/'视频与声音复核.csv').open('w',newline='',encoding='utf-8-sig') as f:
        w=csv.writer(f)
        w.writerow(['文件','原起帧','原末帧含','帧数','宽','高','画面秒','声音秒','起始采样','末采样含','AAC与源混音零延迟相关系数'])
        w.writerows(checks)
if __name__=='__main__':
    p=argparse.ArgumentParser()
    p.add_argument('source',type=Path);p.add_argument('audio',type=Path);p.add_argument('out',type=Path)
    p.add_argument('--shots',type=Path,default=Path('run/screenshots'))
    p.add_argument('--take',default='steel28')
    p.add_argument('--test',action='store_true');p.add_argument('--keep',action='store_true')
    p.add_argument('--verify',action='store_true')
    make(p.parse_args())
