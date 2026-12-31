"""Build the private review desk, stems, shot lists, and FX handbook.
From the guoman directory after white_screening.py, white_duel_review.py, white_review.py:
python src/tools/white_desk.py OUTPUT --take steel28 --seven PATH_TO_PREVIOUS_HTML
Python 3.11+, Pillow, soundfile. No external references or network requests in the player.
"""
import argparse,base64,csv,io,json,re,shutil,hashlib
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageOps
import soundfile as sf
from white_screening import TIMES,chapter_name,captions,COUNT,RATE,STEP,RES

HOME=Path(__file__).resolve().parent
HERO=[87,215,310,618,693,967,1110,1283,1522,1766,1934,2030,2286,2388]
NAME="白猫演武与通用特效库.html"
SOUNDS=RES/'assets/guoman/sounds/qixia/huowu'
def readrows(file):
    with file.open(encoding='utf-8-sig',newline='') as f:
        return list(csv.reader(f))
def write(file,rows):
    with file.open("w",encoding="utf-8-sig",newline="") as f:
        csv.writer(f).writerows(rows)
def fmt(i):
    s,frame=divmod(i,30)
    return f'{s//60:02}:{s%60:02}.{frame:02}'
def arg():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('out',type=Path)
    p.add_argument('--shots',type=Path,default=Path('run/screenshots'))
    p.add_argument('--work',type=Path,default=Path('../vfx28'))
    p.add_argument('--base',type=Path,default=Path('../白猫黑心虎'))
    p.add_argument('--take',default='steel28')
    p.add_argument('--live',default='livefull5')
    p.add_argument('--front',default='solo7')
    p.add_argument('--side',default='soloside7')
    p.add_argument('--groups',default='library6')
    p.add_argument('--guest',default='borrow5')
    p.add_argument('--seven',type=Path)
    p.add_argument('--data-only',action='store_true')
    a=p.parse_args()
    if a.seven is None:
        a.seven=a.out.with_name('虹猫蓝兔七侠传_七侠演武')/'七侠演武与特效库.html'
    return a
def path(a,mode,i):
    return a.shots/f'white28_{mode}_{i:04d}.png'
def shot(a,mode,i,dim):
    with Image.open(path(a,mode,i))as img:
        assert img.size==(1280,720)
        return ImageOps.fit(img.convert('RGB'),dim,method=Image.Resampling.LANCZOS)
def thumb(a,mode,i,width=512):
    im=shot(a,mode,i,(width,width*9//16))
    blob=io.BytesIO()
    im.save(blob,format='JPEG',optimize=True,quality=91,subsampling=0)
    return base64.b64encode(blob.getvalue()).decode('ascii')
def segment_stems(folder,label):
    # Slice the decoded game soundtrack on PCM sample boundaries. No encoder
    # delay or per-cut fades, so joining all 14 pieces reconstructs it exactly.
    import wave
    names=[]
    with wave.open(str(folder/(label+'.wav')),'rb') as inp:
        assert (inp.getframerate(),inp.getnchannels(),inp.getsampwidth())==(RATE,1,2)
        dest=folder/'分段'/label
        dest.mkdir(parents=True,exist_ok=True)
        for i,c in enumerate(TIMES):
            assert inp.tell()==c['first']*STEP
            n=(1+c['last']-c['first'])*STEP
            raw=inp.readframes(n)
            assert len(raw)==n*2
            path=dest/(chapter_name(i+1,c)+'_'+label+'.wav')
            with wave.open(str(path),'wb') as piece:
                piece.setparams((1,2,RATE,n,'NONE','not compressed'))
                piece.writeframes(raw)
            with wave.open(str(path),'rb') as piece:
                assert piece.getnframes()==n and raw==piece.readframes(n)
            names.append(path.relative_to(folder.parent).as_posix())
        assert inp.tell()==COUNT*STEP
    return names

def tracks(a):
    folder=a.out/'音频';short=folder/'实战短音'
    short.mkdir(exist_ok=True,parents=True)
    for k,label in (('mix','原片混音'),('voice','分离人声'),('bed','伴奏与音效')):
        src=a.work/'sound'/(k+'.wav')
        meta=sf.info(src)
        assert meta.channels==1 and meta.samplerate==RATE and meta.frames==COUNT*STEP
        shutil.copyfile(src,folder/(label+'.wav'))
        a.stems[k]=segment_stems(folder,label)
    for f in [a.base/'听辨校对.csv',a.work/'sound'/'逐帧声音.csv',a.work/'sound'/'实战声音.csv']:
        shutil.copyfile(f,folder/f.name)
    labels={}
    for row in readrows(folder/'实战声音.csv')[1:]:
        sound=SOUNDS/(row[0]+'.ogg')
        assert sf.info(sound).frames==int(row[5])
        labels[row[0]]=row[8]
        shutil.copyfile(sound,short/sound.name)
    assert len(labels)==9
    labels.update(spiral="剑风旋起",ward="护体起势",split="裂响")
    for k in ['spiral','ward','split']:
        shutil.copyfile(SOUNDS/(k+'.ogg'),short/(k+'.ogg'))
    return [[int(t),labels[k],k] for k,t,*_ in readrows(a.out/'验收'/'实战触发.csv')[1:]]
def shots(a):
    beats=[[int(v),name,note] for v,name,note in
           [s.split('|',2)for s in (HOME/'huowu_beats.txt').read_text('utf-8-sig').splitlines() if s.strip()]]
    assert len(beats)==166 and sorted(set(k[0] for k in beats))==[k[0] for k in beats]
    rows=[['原帧','秒','段号','分段','关键点','动作与画面','特效提示','对白','游戏跳帧命令']]
    index=[['段号','段名','起帧','末帧含','时长秒','起始采样','末采样含','关键点数','层数','配方','跟拍','场景演示','特效排演','分段文件','混音WAV','人声WAV','伴奏与音效WAV']]
    cuts=[]
    for i,t in enumerate(TIMES):
        first,last=t['first'],t['last'];name=t['title'];key=t['key']
        filename='分段/'+chapter_name(i+1,t)+'.mp4'
        assert (a.out/filename).is_file() and first<=HERO[i]<=last
        bs=[g for g in beats if first<=g[0]<=last]
        assert bs[0][0]==first
        index.append([i+1,name,first,last,round((last+1-first)/30,6),first*STEP,(last+1)*STEP-1,len(bs),
                      len(t['layers']),key,f'/huowu play {i+1}',f'/huowu show {i+1}',f'/qixiafx play {key}',filename,*(a.stems[k][i] for k in ('mix','voice','bed'))])
        for frame,label,desc in bs:
            fx=' / '.join(l['caption'] for l in t['layers'] if l['on']<frame<l['off'])
            line=' / '.join(actor+' · '+words for on,off,actor,words in captions() if on<=frame<off)
            rows.append([frame,round(frame/30,6),i+1,name,label,desc,fx,line,f'/huowu frame {frame}'])
        cuts.append(dict(key=key,name=name,first=first,last=last,hero=HERO[i],file=filename,tracks={k:paths[i] for k,paths in a.stems.items()},thumb=thumb(a,a.take,HERO[i],192)))
    write(a.out/'分段索引.csv',index);write(a.out/'动作关键帧.csv',rows)
    return cuts,beats
def defender(layer):
    return layer['shape'] in ('violet_core','mist_dome') or (layer['shape'] in ('drag_rings','gravel','gust_streak') and 984<=layer['on']<1262)
def library(a):
    cards=[]
    for k,t in enumerate(TIMES):
        seen={}
        for l in t['layers']:
            code=l['shape'];n=seen.get(code,0)+1;seen[code]=n
            cue=code+(f'.{n}'if n>1 else '')
            i=len(cards);peak=215 if code=='kick_impact' else (l['rise']+l['fall'])//2
            cards.append(dict(id=i,key=t['key'],kind=code,cue=cue,f=peak,label=l['caption'],
               name='黑心虎' if defender(l) else '白猫',art=t['title'],on=l['on'],rise=l['rise'],fall=l['fall'],
               off=l['off'],rgb=f"#{l['color']:06X}",power=l['power'],thumb=thumb(a,a.front,i),side=thumb(a,a.side,i),cut=k))
    assert len(cards)==85
    if a.seven.suffix=='.json':
        old=json.loads(a.seven.read_text('utf8'))
    else:
        text=a.seven.read_text('utf8')
        old=json.loads(re.search(r'id="database" type="application/json">(.+?)</script>',text,re.S)[1])['cards']
    tracks=json.loads((RES/'guoman/seven_arts.json').read_text('utf8'))['tracks']
    earlier=[(v['key'],l) for v in tracks for l in v['layers']]
    assert len(old)==len(earlier)==61
    for card,(key,l) in zip(old,earlier):
        assert (card['key'],card['kind'],card['on'],card['off'])==(key,l['shape'],l['on'],l['off'])
    (a.work/'seven_cards.json').write_text(json.dumps(old,ensure_ascii=False,separators=(',',':')),'utf8')
    cards.extend([dict(c,id=85+i,cut=-1) for i,c in enumerate(old)])
    assert len({(c['key'],c['cue'])for c in cards})==146
    rows=[['编号','来源','角色锚点','分段或招式','配方','展示名','层名','图形','起点','升满','开始淡出','结束不含','取样帧','颜色','强度','单层排演','整招排演','跟拍','单层取样后续命令']]
    for c in cards:
        key=c['key']
        rows.append([c['id']+1,'白猫演武'if c['cut']>=0 else '七侠演武',c['name'],c['art'],key,c['label'],
            c['cue'],c['kind'],c['on'],c['rise'],c['fall'],c['off'],c['f'],c['rgb'],c['power'],
            '/qixiafx solo '+key+' '+c['cue'],'/qixiafx play '+key,'/qixiafx film '+key,'/qixiafx frame '+str(c['f'])])
    write(a.out/'特效库.csv',rows)
    return cards
def evidence(a,cards):
    qc=a.out/'验收'
    # 140 <= x < 1140, 0 <= y < 690. Pairs are captured with identical camera and simulation time.
    experiments=[('单层正面',a.front,85),('单层侧面',a.side,85),('整招',a.groups,len(TIMES)),('借用',a.guest,9)]
    labels=['十成飞剑整招','青色火钩','冰天雪地整招','绯色双弧','old_sun','falling_sun','gate','burning_sky','脉冲 + 火钩 + 冰纹']
    rows=[['组别','序号从零起','配方或动作','像素差大于25','像素差大于60','最大差','左','上','右','下','启用截图','关闭截图']]
    for label,mode,total in experiments:
        for i in range(total):
            c=cards[i]
            note=c['key']+' '+c['cue'] if total==85 else TIMES[i]['key'] if total==14 else labels[i]
            pair=[path(a,mode,i+k) for k in (0,1000)]
            import numpy as np
            def arr(p):
                with Image.open(p)as im:
                    return np.asarray(im.convert('RGB').crop((140,0,1140,690)),dtype=np.int16)
            delta=np.abs(arr(pair[0])-arr(pair[1])).max(axis=-1)
            y,x=np.where(delta>40)
            assert len(y)>0,(mode,i)
            rows.append([label,i,note,int((delta>25).sum()),int((delta>60).sum()),int(delta.max()),x.min()+140,y.min(),x.max()+140,y.max(),pair[0].name,pair[1].name])
    write(qc/'特效开关对比.csv',rows)
    print('Image pairs',len(rows)-1,'min area >25',min(i[3]for i in rows[1:]))
def main():
    a=arg()
    a.stems={}
    events=tracks(a)
    cuts,beats=shots(a)
    cards=library(a)
    items=readrows(a.out/'验收'/'逐帧清单.csv')[1:]
    sound=readrows(a.out/'音频'/'逐帧声音.csv')[1:]
    frame=[]
    for i,(row,levels) in enumerate(zip(items,sound)):
        assert i==int(row[0])==int(levels[0])
        hot=[c['id']for c in cards[:85] if c['on']<i<c['off']]
        assert row[9]==' / '.join(cards[k]['label'] for k in hot)
        frame.append([int(row[7]),float(row[8]),hot,*[round(float(v),1)for v in levels[3:6]]])
    assert len(frame)==COUNT and {k for c in frame for k in c[2]}==set(range(85))
    if not a.data_only:evidence(a,cards)
    moves=readrows(a.out/'验收'/'白猫四式.csv')[1:]
    assert len(moves)==4 and (a.out/'白猫四式_正侧面对照.mp4').is_file()
    db={'moves':[[int(x[2]),x[1],'swing_'+x[0],int(x[7]),x[6]]for x in moves],'events':events,'cuts':cuts,'beats':beats,'cards':cards,'captions':captions(),'frames':frame}
    tpl=(HOME/'white_desk.html').read_text('utf8')
    assert tpl.count('/*QIXIA_DATA*/')==1
    raw=json.dumps(db,ensure_ascii=False,separators=(',',':')).replace('</',r'<\/')
    (a.out/NAME).write_text(tpl.replace('/*QIXIA_DATA*/',raw),'utf8')
    print('chapters',len(cuts),'events',len(events),'frames',len(frame),'beat points',len(beats),'FX',len(cards),'HTML',len(raw))
if __name__=='__main__':main()
