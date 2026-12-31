"""Render inspection media from the two real NativeTest clients (no source audio).
python src/tools/preview_seven.py --shots run/screenshots --out ../audit --video path/to/reference.mp4
Requires Python 3.11+, Pillow, numpy, opencv-python, ffmpeg, and a Chinese text font.
No QA footage or Python libraries are loaded by Minecraft.
"""
import argparse, csv, hashlib, math, re, os, json
from pathlib import Path as P
from PIL import Image,ImageDraw,ImageFont
from functools import lru_cache
import subprocess as sp
import numpy as np
import cv2 as cv
import check_seven as audit
from check_seven import primary,zh,tracks,notes
paper='#0D1B1D'
panel='#14292B'
warm='#EAC68A'
text='#F6EACF'
soft='#ADBBB0'
mint='#83DDC6'
faced=P(os.environ.get('WINDIR','C:/Windows'))/'Fonts'
@lru_cache(96)
def font(size,bold=False):
    name='msyhbd.ttc' if bold else 'msyh.ttc'
    return ImageFont.truetype(os.environ.get('QIXIA_FONT',str(faced/name)),size)
def label(d,x,y,s,size,ink=text,b=False,anc='lm'):
    d.text((x,y),s,font=font(size,b),fill=ink,anchor=anc)
def upload(mode,i):
    p=shots/('arts27_%s_%04d.png'%(mode,i))
    arr=cv.imdecode(np.fromfile(p,np.uint8),1)
    if arr is None or arr.shape!=(720,1280,3):raise OSError(p)
    return arr
def pil(a):return Image.fromarray(cv.cvtColor(a,cv.COLOR_BGR2RGB))
def bgr(im):return cv.cvtColor(np.asarray(im),cv.COLOR_RGB2BGR)
def jpg(im,fp):im.save(fp,quality=96,subsampling=0)
def encoder(w,h,dest,fps=30):
    return sp.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','bgr24','-s',f'{w}x{h}','-r',str(fps),'-i','-',
        '-an','-vf','scale=out_color_matrix=bt709:out_range=tv,format=yuv420p','-c:v','libx264','-preset','fast','-threads','4',
        '-crf','16','-pix_fmt','yuv420p','-colorspace','bt709','-color_primaries','bt709','-color_trc','bt709','-movflags','+faststart',str(dest)],stdin=sp.PIPE)
def end(proc):
    proc.stdin.close()
    if proc.wait()!=0:raise OSError('ffmpeg failed')
def color(t):
    n=t['palette'][0]
    return tuple(min(255,int(69+((n>>k)&255)*.74))for k in [16,8,0])
def mark(d,x,y,r,col):
    d.polygon([(x-r,y),(x,y-r),(x+r,y),(x,y+r)],fill=col)
    d.line((x-r+3,y,x+r-3,y),fill=paper,width=1)
def heading(im,title,rubric,suffix):
    d=ImageDraw.Draw(im);w=im.width
    d.line((33,29,33,75),fill=warm,width=4)
    label(d,51,48,title,36,text,True)
    label(d,50+int(d.textlength(title,font=font(36,True)))+37,52,rubric,21,soft)
    label(d,w-36,50,suffix,19,warm,True,'rm')
    d.line((32,92,w-32,92),fill='#365052',width=1)
def poster(out,mode='movie'):
    ids=[216,431,572,729,891,1047,1172,1286,1456]
    captions=['直举长虹，金焰贯日','反腕回扫，七棱成扇','开掌聚气，五剑倒悬','寒流卷木，凌空回锋','旋身开阵，八剑外展','凌空折返，俯冲破阵','抱膝翻身，剑火成轮','剑尖引雷，电球合拢','扬袖回旋，箭阵反折']
    im=Image.new('RGB',(1696,1298),paper)
    heading(im,'七侠演武','虹猫蓝兔七侠传  /  九段招式','实机跟拍    ·    30 帧 / 秒')
    d=ImageDraw.Draw(im)
    for j,i in enumerate(ids):
        col,row=j%3,j//3;x=32+552*col;y=114+386*row
        t=primary(i);ink=color(t)
        d.rectangle((x,y,x+527,y+366),fill=panel)
        pic=pil(upload(mode,i)).resize((528,297),Image.Resampling.LANCZOS)
        im.paste(pic,(x,y))
        d.line((x,y+297,x+54,y+297),fill=ink,width=3)
        label(d,x+16,y+320,zh[t['owner']],20,ink,True)
        label(d,x+103,y+320,t['title'],21,text,True)
        label(d,x+510,y+320,'F %04d'%i,18,warm,False,'rm')
        label(d,x+16,y+349,captions[j],16,soft)
    jpg(im,out/'七侠演武_九招预览.jpg')
def framebar(i):
    t=primary(i);ink=color(t)
    block=Image.new('RGB',(1816,87),paper)
    d=ImageDraw.Draw(block)
    label(d,28,28,zh[t['owner']],24,ink,True)
    label(d,125,28,t['title'],24,text,True)
    a,b,_,u=audit.sample(t,i)
    line=notes[t['key'],a['f']if u<.96 else b['f']]
    label(d,366,29,line,20,soft)
    label(d,1464,29,'00:%02d.%03d'%(i//30,(i%30)*1000//30),21,soft,False,'rm')
    label(d,1788,29,'F %04d   /   1477'%i,24,warm,True,'rm')
    x=int(28+1760*i/1477)
    d.line((28,64,1788,64),fill='#355153',width=3)
    d.line((28,64,x,64),fill=ink,width=3)
    for n in [335,441,711,786,806,983,1125,1131,1199,1377]:
        k=int(28+1760*n/1477);d.line((k,58,k,70),fill=paper,width=3)
    mark(d,x,64,8,warm)
    return bgr(block)
def compare_template():
    im=Image.new('RGB',(1816,744),paper)
    d=ImageDraw.Draw(im)
    label(d,28,40,'原片',30,text,True)
    label(d,120,42,'上传视频   /   同帧取样',18,soft)
    label(d,764,40,'七侠演武',30,text,True)
    label(d,922,42,'Minecraft   /   实机跟拍',18,soft)
    label(d,1788,42,'逐帧对照      30 FPS',19,warm,True,'rm')
    d.rectangle((27,77,748,654),outline='#476465',width=1)
    d.rectangle((763,77,1788,654),outline='#476465',width=1)
    return bgr(im)
def movies(out,path):
    if hashlib.sha256(path.read_bytes()).hexdigest()!='4ccf441b65a3ba74b8794ba547f0403135de36dc70cf55c03a2d3d78de1791f3':
        raise ValueError('Expected original 1478 frame reference')
    stream=cv.VideoCapture(str(path))
    assert stream.isOpened()and abs(stream.get(cv.CAP_PROP_FPS)-30)<.01
    main=encoder(1280,720,out/'七侠演武_实机跟拍.mp4')
    cmp=encoder(1816,744,out/'原片与实机_逐帧对照.mp4')
    sheet=compare_template()
    original=[]
    try:
        for i in range(1478):
            ok,im=stream.read()
            assert ok and im.shape==(576,1152,3)
            img=upload('movie',i)
            main.stdin.write(img.tobytes())
            sheet[78:654,28:748]=im[:,216:936]
            sheet[78:654,764:1788]=cv.resize(img,(1024,576),interpolation=cv.INTER_AREA)
            sheet[657:744]=framebar(i)
            cmp.stdin.write(sheet.tobytes())
            if i in (91,431,697,798,891,1128,1193,1286,1456):
                jpg(pil(sheet),out/'验收'/('同帧_%04d.jpg'%i))
            if i%300==0:print('movie',i,flush=True)
        assert not stream.read()[0]
    finally:
        stream.release();end(main);end(cmp)
def front(out):
    p=encoder(1280,720,out/'七侠演武_固定正面.mp4')
    try:
        for i in range(1478):
            p.stdin.write(upload('all',i).tobytes())
    finally:end(p)
def testlog(base,key):
    fp=base/('art_'+key+'.log')
    s=fp.read_text(encoding='utf-8-sig',errors='ignore')
    assert '[ArtQA] PASS'in s and '[ArtQA] FAIL'not in s and '[ArtQA] MISS'not in s and 'BUILD SUCCESSFUL'in s,key
    return s
def gallery(out,base):
    import base64
    info=testlog(base,'solo')
    all_takes=re.findall(r'\[ArtQA\] layer (\d+) (\w+) ([\w.]+) (\d+) accepted=true',info)
    assert len(all_takes)==62
    paths=[]
    for t in tracks.values():
        for l in t['layers']:paths.append((t,l))
    crops={0:('b',.83),1:('c',.72),2:('t',.63),3:('t',.68),4:('t',.84),5:('t',.93),6:('c',.75),7:('b',.76),8:('b',1),9:('b',.58),
        10:('c',.68),11:('t',.57),12:('c',.68),13:('c',.72),14:('c',.70),15:('b',.53),16:('b',.65),17:('b',.6),
        18:('t',.78),19:('c',.77),20:('c',.85),21:('b',.57),22:('b',.54),23:('b',.64),24:('b',.84),25:('c',.89),26:('b',.71),
        27:('t',.76),28:('t',.65),29:('t',.67),30:('b',.72),31:('t',.95),32:('c',.7),33:('t',.87),34:('t',.8),35:('t',.58),
        36:('b',.94),37:('b',.65),38:('t',.83),39:('c',.65),40:('b',.74),41:('b',.72),42:('b',.72),43:('b',.8),44:('c',.58),
        45:('b',.62),46:('t',.91),47:('c',.7),48:('t',.69),49:('t',.65),50:('t',.81),51:('t',.96),52:('t',.86),53:('t',.92),
        54:('c',.9),55:('c',.8),56:('c',.69),57:('c',.77),58:('c',.94),59:('b',.49),60:('b',.46),61:('c',.66)}
    by_kind={};data=[]
    for item in all_takes:
        ix,key,kind,frame=item;i=int(ix);f=int(frame)
        if i<61:
            t,l=paths[i]
            assert (key,kind)==(t['key'],audit.cue_name(t,l))
            kind=l['shape']
        else:t=tracks[key];l=next(k for k in t['layers']if k['shape']==kind)
        a=upload('solo',i)
        anchor,scale=crops[i];h=round(scale*720);w=round(h*16/10);x=(1280-w)//2
        y=0 if anchor=='t'else (720-h)//2 if anchor=='c'else 720-h
        if i in [30,31]:x=max(0,x-78)
        im=pil(a[y:y+h,x:x+w]).resize((480,300),Image.Resampling.LANCZOS)
        im_bytes=cv.imencode('.jpg',bgr(im),[cv.IMWRITE_JPEG_QUALITY,91])[1]
        if i==61:
            jpg(im,out/'验收'/'单层改色.jpg')
            continue
        elem=dict(id=i,key=key,kind=kind,cue=audit.cue_name(t,l),f=f,label=audit.names[kind],name=zh[t['owner']],art=t['title'],on=l['on'],rise=l['rise'],
                  fall=l['fall'],off=l['off'],rgb='#%06X'%l['color'],power=l['power'],thumb=base64.b64encode(im_bytes).decode('ascii'))
        data.append(elem)
        if kind not in by_kind or i in (43,22,26,11,14,40,37,54):by_kind[kind]=(elem,im)
    assert len(by_kind)==35
    size=(1784,7*258+135);grid=Image.new('RGB',size,paper);d=ImageDraw.Draw(grid)
    heading(grid,'七侠特效库','单层效果  /  来自游戏内逐层预览','35 种形态    ·    61 个出场时段')
    for j,(e,im)in enumerate(by_kind.values()):
        y=116+(j//5)*258;x=32+(j%5)*346
        grid.paste(im.resize((336,210),Image.Resampling.LANCZOS),(x,y))
        d.rectangle((x,y+210,x+335,y+245),fill=panel)
        d.rectangle((x,y+210,x+3,y+245),fill=e['rgb'])
        label(d,x+15,y+226,e['label'],17,text,True)
        label(d,x+322,y+226,e['kind'],15,soft,False,'rm')
    jpg(grid,out/'通用特效库_单层预览.jpg')
    spread=Image.new('RGB',(1612,520),paper);heading(spread,'跨角色复用','同一名虹猫  /  手掌与剑尖共用挂点','真实客户端    ·    逐层叠加')
    d=ImageDraw.Draw(spread)
    for n,(i,s) in enumerate([(6,'借用冰棱，改为橙色'),(12,'叠加紫云剑阵'),(19,'加入红羽箭阵')]):
        x=32+520*n
        a=upload('library',i)
        spread.paste(pil(a[148:713,238:1042]).resize((508,357),Image.Resampling.LANCZOS),(x,116))
        label(d,x,494,'0'+str(n+1),17,warm,True);label(d,x+50,494,s,19,text)
    jpg(spread,out/'验收'/'跨角色复用.jpg')
    return data
def combatdata(base,mode):
    s=testlog(base,mode)
    events={}
    for t in tracks.values():
        if not t['clip']:continue
        key=t['key']
        screen=[(int(f),float(y),int(time)) for f,y,time in re.findall(r'\[ArtQA\] clock '+key+r' (\d+) y=(.+?) at=(\d+)',s)]
        assert len(screen)>=6
        start,delay,load,active=map(int,re.search(r'\[ArtQA\] cast '+key+r' at=(\d+) startup=(\d+) load=(\d+) active=(\d+)',s).groups())
        beat=re.findall(r'\[ArtQA\] hit '+key+r' t=(\d+) count=(\d+) damage=(\S+) type=(\w+)',s)
        assert len(beat)==1 and beat[0][1]=='1' and beat[0][3]=='EpicFightDamageSource'
        moment=int(beat[0][0])-delay
        peak=float(re.search(r'\[ArtQA\] OK '+key+r' height=([.\d]+) hits=1',s)[1])
        assert (load,active)==(t['load'],t['active'])and load<=moment<=load+active
        events[key]=dict(start=start,damage=float(beat[0][2]),load=load,active=active,contact=moment,peak=peak,screen=screen)
    return events
def battles(out,base):
    front=combatdata(base,'live')
    side=combatdata(base,'live_pair')
    gt=(base/'artGT3.log').read_text(encoding='utf8',errors='ignore')
    assert 'All 3 required tests passed'in gt and 'BUILD SUCCESSFUL'in gt
    rows=[];images=[]
    target=[212,417,593,743,896,1046,1173,1288,1433]
    for index,(key,e) in enumerate(side.items()):
        t=tracks[key]
        p=re.search(r'\[StrikeTest\] PASS qixia/'+t['owner']+'/'+t['clip']+r' count=1 time=(\d+) load=(\d+) source=EpicFightDamageSource peak=([.\d]+)',gt)
        assert p and int(p[2])==e['load']
        assert e['load']<=int(p[1])<=e['load']+e['active']
        proj=[front[key],e]
        at=e['contact']+e['start']
        # The victim's red flash begins when the server sends the damage packet.
        # Use the first available client capture on the far side of the hit.
        hit=min(e['screen'],key=lambda q:abs(q[2]-at-2))[0]
        near=min(front[key]['screen'],key=lambda q:abs(q[0]-target[index]))[0]
        pair=min(e['screen'],key=lambda q:abs(q[0]-target[index]))[0]
        rows.append([zh[t['owner']],t['title'],t['clip'],e['load'],e['active'],t['tail'],int(p[1]),front[key]['contact'],e['contact'],1,'EpicFightDamageSource',
                     round(float(p[3]),3),round(front[key]['peak'],3),round(e['peak'],3),round(e['damage'],3),near,pair,hit])
        images.append((t,near,pair,hit))
    audit.csvwrite(out/'验收','实战命中',['角色','招式','战斗动作','前摇_tick','生效长度_tick','收势_tick','服务端测试命中_tick','客户端正面命中_tick','侧面命中_tick','每次命中数','伤害源','服务端测试腾空_格','正面腾空_格','侧面腾空_格','测试目标受伤','正面截图近似帧','侧面截图近似帧','命中后取样近似帧'],rows)
    im=Image.new('RGB',(1680,2995),paper)
    heading(im,'九招实战','史诗战斗  /  同一目标距离，逐招独立触发','正面起势    ·    侧面腾空    ·    命中附近')
    d=ImageDraw.Draw(im)
    for j,(t,front_i,side_i,hit_i)in enumerate(images):
        y=118+319*j;e=side[t['key']]
        label(d,32,y+10,zh[t['owner']]+'    '+t['title'],21,color(t),True)
        label(d,1645,y+10,'前摇 %d 刻      命中第 %d 刻      最高 %.2f 格      1 次伤害'%(e['load'],e['contact'],e['peak']),18,soft,False,'rm')
        for n,(mode,i)in enumerate([('live',front_i),('live_pair',side_i),('live_pair',hit_i)]):
            a=upload(mode,i);left=32+542*n
            upper=0 if n!=2 else 153;hh=704 if n!=2 else 550
            crop=a[upper:upper+hh,140:1140] if n!=2 else a[upper:upper+hh,170:1110]
            w=crop.shape[1]
            if w>0:
                win=pil(crop)
                # Keep perspective. Crop the less informative edges at a 2:1 panel.
                h=min(hh,w//2)
                top=(hh-h)//2 if n==2 else max(0,hh-h-154)
                if n<2:top=0 if t['key']not in ('rain','ice_stream','purple_dive')else (hh-h)//2
                win=win.crop((0,top,w,top+h)).resize((532,266),Image.Resampling.LANCZOS)
                im.paste(win,(left,y+33))
    jpg(im,out/'验收'/'实战命中.jpg')
    return rows
def index(out,base):
    cards=gallery(out,base)
    cue_id={(c['key'],c['cue']):c['id'] for c in cards}
    assert len(cue_id)==len(cards)
    t=[]
    for i in range(1478):
        r=primary(i)
        a,b,_,u=audit.sample(r,i)
        desc=notes[r['key'],a['f']if u<.96 else b['f']]
        # The two views use different actors on a cut. Use a stable card order.
        layers=[sorted(cue_id[pair] for pair in audit.cue_keys(i,r['key'],v)) for v in [False,True]]
        t.append([zh[r['owner']],r['title'],desc,*layers,r['key']])
    assert {k for row in t for ix in [3,4] for k in row[ix]}=={c['id'] for c in cards}
    chapters=[[zh[a['owner']],k,1131 if k=='thunder' else a['poses'][0]['f'],'#%06x'%a['palette'][0]]
                  for k,a in tracks.items()if k in ['changhong','ice','rain','purple','thunder','lightning','wind']]
    content=json.dumps(dict(cards=cards,timeline=t,chapters=chapters),ensure_ascii=False,separators=(',',':')).replace('<',r'\u003c')
    tmpl=P(__file__).with_name('seven_library.html').read_text(encoding='utf8')
    assert tmpl.count('DATA_HERE')==1 and len(chapters)==7
    (out/'七侠演武与特效库.html').write_text(tmpl.replace('DATA_HERE',content),encoding='utf8')
def main():
    global shots
    parser=argparse.ArgumentParser()
    parser.add_argument('--out',type=P,required=True)
    parser.add_argument('--shots',type=P,default=P('run/screenshots'))
    parser.add_argument('--logs',type=P,default=P('..'))
    parser.add_argument('--video',type=P)
    parser.add_argument('--only',choices=('all','front','movie','gallery','battle'),default='all')
    args=parser.parse_args();shots=args.shots
    out=args.out
    (out/'验收').mkdir(exist_ok=True,parents=True)
    if args.only=='all':audit.audit(args.logs/'art_movie.log',args.logs/'art_all.log',shots,out/'验收')
    if args.only in ('all','gallery'):
        poster(out);index(out,args.logs)
    if args.only in ('all','movie'):
        if args.video:movies(out,args.video)
        else:
            p=encoder(1280,720,out/'七侠演武_实机跟拍.mp4')
            try:
                for i in range(1478):p.stdin.write(upload('movie',i).tobytes())
            finally:end(p)
    if args.only in ('all','front'):front(out)
    if args.only in ('all','battle'):battles(out,args.logs)
if __name__=='__main__':main()
