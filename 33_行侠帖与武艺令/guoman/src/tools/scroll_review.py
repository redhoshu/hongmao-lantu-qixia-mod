"""Produce optional reference material OUTSIDE the mod from a verified native test take.
python src/tools/scroll_review.py input.mp4 run/screenshots/reelcleanfinal03.mkv output_dir [native|compare|sample]
"""
import csv, json, subprocess, sys, tempfile
from pathlib import Path
from PIL import Image,ImageFont,ImageDraw
from scroll_grade import load,ART,N

AUDIO=ART.parents[1]/'assets/guoman/sounds/union/scroll.ogg'
PART=[0,95,1318,2504,4290,5726,6249,7250]
ACT=['序幕','双剑','三剑','四剑','五剑','六剑','七剑']
W,H=1920,640
DARK='#091e25'; INK='#a9bfb9'; GOLD='#f1cb82'; PALE='#ece5d0'
def metadata(work):
    body=';FFMETADATA1\n'
    for a,b,s in zip(PART,PART[1:],ACT):
        body+=f'[CHAPTER]\nTIMEBASE=1/30\nSTART={a}\nEND={b}\ntitle={s}\n'
    (work/'timeline.txt').write_text(body,encoding='utf-8')
def label(work,cuts):
    im=Image.new('RGBA',(W,H),DARK)
    g=ImageDraw.Draw(im)
    g.rectangle((0,48,W-1,591),fill=(0,0,0,0))
    g.rectangle((959,48,960,591),fill=DARK)
    f=ImageFont.truetype('C:/Windows/Fonts/msyhbd.ttc',22)
    h=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',18)
    en=ImageFont.truetype('C:/Windows/Fonts/consolab.ttf',21)
    for i,t0,t1 in [(21,'原片','参考视频'),(982,'实机','Minecraft 1.21.1   /   NeoForge   ·   体素演出')]:
        g.rectangle([i,14,i+3,34],GOLD)
        g.text((i+17,23),t0,font=f,anchor='lm',fill=GOLD)
        g.text((i+79,23),t1,font=h,anchor='lm',fill=PALE)
    g.text((934,24),'960 × 544',font=en,anchor='rm',fill=INK)
    g.text((1896,24),'1280 × 720',font=en,anchor='rm',fill=INK)
    g.text((1896,614),'/ 7249    ·    30 FPS',font=en,anchor='rm',fill=INK)
    g.line((739,616,1528,616),fill='#335959',width=2)
    for x in PART:
        pos=739+round(789*x/N)
        g.line((pos,611,pos,621),fill=INK,width=2)
    im.save(work/'mount.png')
    def ts(frame):
        # Display exactly at the selected 30 Hz exposure with ASS's 1/100 s clock.
        # Place transitions between exposures. FFmpeg can truncate boundary PTS by 1 ms.
        tick=max(0,frame*100//30-1)
        return f'0:{tick//6000:02d}:{tick//100%60:02d}.{tick%100:02d}'
    text="""[Script Info]
ScriptType: v4.00+
PlayResX: 1920
PlayResY: 640
YCbCr Matrix: TV.709

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: Shot,Microsoft YaHei,24,&H00CFE5EC,&H00000000,&H00000000,&H00000000,0,0,0,0,100,100,0,0,1,0,0,4,23,0,0,1
Style: Clock,Consolas,26,&H0082CBF1,&H00000000,&H00000000,&H00000000,-1,0,0,0,100,100,0,0,1,0,0,6,0,276,0,1

[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
"""
    place='\\pos'
    for j,(a,b) in enumerate(zip(cuts,list(cuts)[1:]+[N])):
        chapter=ACT[sum(a>=i for i in PART)-1]
        text+=f'Dialogue: 0,{ts(a)},{ts(b)},Shot,,0,0,0,,{{{place}(23,615)}}{chapter}      /      {j+1:03d}      {cuts[a]}   ·   {a}–{b-1}\n'
    for i in range(N):
        text+=f'Dialogue: 1,{ts(i)},{ts(i+1)},Clock,,0,0,0,,{{{place}(1633,615)}}{i:04d}\n'
    text+=f'Dialogue: 2,{ts(0)},{ts(N)},Clock,,0,0,0,,{{\\an5\\move(739,614,1528,614)\\p1}}m 0 0 l 5 5 0 10 -5 5{{\\p0}}\n'
    (work/'shots.ass').write_text(text,encoding='utf-8-sig')
def render(src,take,dest,mode):
    cuts,_,pos=load(take)
    dest.mkdir(parents=True,exist_ok=True)
    pair=mode in ('compare','sample')
    output=dest/('合璧全卷_逐帧对照.mp4' if mode=='compare' else '对照抽样.mp4' if pair else '合璧全卷_实机演出.mp4')
    frames=160 if mode=='sample' else N
    with tempfile.TemporaryDirectory(dir=dest) as tmp:
        work=Path(tmp)
        metadata(work)
        args=['ffmpeg','-v','warning','-nostdin','-y','-i',str(take),'-i',str(AUDIO),'-f','ffmetadata','-i','timeline.txt']
        if pair:
            label(work,cuts)
            filters=('[0:v]settb=expr=1/30,setpts=N,crop=1270:720:5:0,scale=960:544:flags=lanczos,setsar=1[v0];'
                     '[3:v]settb=expr=1/30,setpts=N,setsar=1[v1];'
                     '[v1][v0]hstack=inputs=2:shortest=1,pad=1920:640:0:48:color=0x091e25[raw];'
                     '[raw][4:v]overlay=0:0:eof_action=repeat,ass=shots.ass[v]')
            args+=['-i',str(src),'-i','mount.png','-filter_complex',filters,'-map','[v]']
        else:args+=['-map','0:v:0','-vf','settb=expr=1/30,setpts=N']
        args+=['-map','1:a:0','-map_metadata','2','-map_chapters','2','-t',str(frames/30),'-c:v','libx264','-threads','8',
            '-preset','fast','-crf','16','-g','30','-r','30','-vsync','1','-pix_fmt','yuv420p',
            '-c:a','aac','-b:a','192k','-movflags','+faststart','-metadata','title='+output.stem,str(output)]
        subprocess.run(args,cwd=work,check=True)
    info=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_streams','-show_chapters','-of','json',str(output)]))
    v,a=info['streams'][:2]
    print(output.name,output.stat().st_size,v['width'],v['height'],v['nb_frames'],v['duration'],a['duration'],len(info['chapters']))
    assert int(v['nb_frames'])==frames and v['avg_frame_rate']=='30/1' and abs(float(a['duration'])-frames/30)<.005
    if frames==N:
        assert [c['tags']['title'] for c in info['chapters']]==ACT
        assert all(abs(float(row['start_time'])*30-f)<.05 for f,row in zip(PART,info['chapters']))
if __name__=='__main__':render(*[Path(v).resolve() for v in sys.argv[1:4]],sys.argv[4] if len(sys.argv)>4 else 'native')
