"""Cross-check every seven-arts film exposure with creative-mode client captures.
Usage: python src/tools/check_seven.py ../art_movie.log ../art_all.log run/screenshots ../audit
Input: NativeTest client runs with GUOMAN_ART=movie and all. No images in the JAR.
"""
import argparse,csv,json,math,struct
from collections import defaultdict
from pathlib import Path
tools=Path(__file__).resolve().parent
root=tools.parent.parent
doc=json.loads((root/'src/main/resources/guoman/seven_arts.json').read_text(encoding='utf-8'))
tracks={x['key']:x for x in doc['tracks']}
zh=dict(hongmao='虹猫',lantu='蓝兔',doudou='逗逗',shali='莎丽',daben='大奔',tiaotiao='跳跳',dada='达达',
        ma_sanniang='马三娘',lou_luo='魔教追兵')
mood=dict(F='交战',C='运功',T='发声',B='闭眼',A='警觉',G='防守')
names=dict(arc='双弧破风',orbit='旋身剑圈',aura='贴身辉光',edge='剑脊流光',ascend='冲霄火柱',sunrays='日轮放射',
           dash='疾冲尾迹',halo='环形屏障',impact='扩散冲击',ripple='落足涟漪',icefan='冰魄七棱扇',frost='冰晶碎光',
           palms='掌风',helix='螺旋气带',swords='五剑悬雨',pearl='凝气珠',windrays='风压射线',vortex='回旋气涡',
           icemist='冰雾',icewind='三束寒流',logs='卷木',lotus='八方剑莲',starfall='紫霞迫近',violet='紫电聚刃',
           debris='砂石扬尘',wildfire='刃焰',firewheel='翻身火轮',coil='剑身缠雷',lightning='引雷',orb='雷球',
           crossbolt='横向电叉',chains='铁索引电',arrows='红羽箭阵',flute='绿管道具',dust='踏尘')
notes={}
for line in (tools/'seven_keyframes.txt').read_text(encoding='utf-8-sig').splitlines():
    if line.startswith('@'):key=line[1:].strip()
    elif line[:1].isdigit():
        cells=line.split(maxsplit=11);notes[key,int(cells[0])]=cells[-1]
def primary(f):
    if 711<=f<786:return tracks['ice_stream']
    if 1125<=f<1131:return tracks['piper']
    return next(t for t in tracks.values()if t['poses'][0]['f']<=f<=t['poses'][-1]['f'])
def cast_keys(i, key, front=False):
    """Actors actually staged by SevenStage, in draw order. Do not include cutaways."""
    if key=='rain' and i<489:return ['guard','guard',key]
    if key=='ice_stream' and (i<715 or front and i<765):return ['rain',key]
    if key=='piper':return [key,'thunder']
    return [key]

def cue_keys(i, key, front=False):
    cel=doc['cels'][i]
    return [(k,cue_name(tracks[k],layer)) for k in dict.fromkeys(cast_keys(i,key,front))
            for layer in tracks[k]['layers'] if layer['on']<cel<layer['off']]

def sample(t,f):
    rows=t['poses'];i=0
    while i+2<len(rows)and rows[i+1]['f']<=f:i+=1
    a,b=rows[i:i+2];u=(doc['cels'][f]-a['f'])/(b['f']-a['f'])
    w=u*(.78+.22*u*(3-2*u))
    return a,b,[(1-w)*x+w*y for x,y in zip(a['root'],b['root'])],w
def readlog(p,mode):
    text=Path(p).read_text(encoding='utf-8',errors='replace')
    assert '[ArtQA] PASS mode='+mode+' frames=1478'in text and 'BUILD SUCCESSFUL'in text and 'FX19 rendered'in text
    if mode=='movie':assert 'Seven arts: tracking lens active'in text
    logs=defaultdict(list)
    for line in text.splitlines():
        if not line.startswith('[ArtQA] pose '):continue
        i,key,f,rehearsal,*coords=line.split()[2:]
        assert int(i)==float(f) and rehearsal=='true'
        logs[int(i)].append((key,*[tuple(map(float,v.split(','))) if v!='-'else None for v in coords]))
    return logs
def csvwrite(dest,name,heads,rows):
    with (dest/(name+'.csv')).open('w',encoding='utf-8-sig',newline='')as fd:
        w=csv.writer(fd);w.writerow(heads)
        for row in rows:w.writerow(row)
def cue_name(track,layer):
    n=0
    for item in track['layers']:
        if item['shape']==layer['shape']:n+=1
        if item is layer:return item['shape'] if n==1 else f"{item['shape']}.{n}"
    raise ValueError('Missing cue')
def audit(film,front,shots,out):
    out.mkdir(exist_ok=True,parents=True)
    logs=[readlog(p,k)for p,k in zip([film,front],['movie','all'])]
    errors=[];swings=[];palms=[];match=[];ties=0
    calc=list(csv.DictReader((tools/'seven_exposure.csv').open(encoding='ascii')))
    report=[];sockets=[];fx=[];anchors=[];comparisons=[]
    for i in range(doc['count']):
        t=primary(i);key=t['key'];a,b,r,u=sample(t,i);cel=doc['cels'][i]
        target=cast_keys(i,key,True)
        for mode,l in zip(('movie','all'),logs):
            file=shots/('arts27_%s_%04d.png'%(mode,i))
            with file.open('rb')as fd:
                h=fd.read(24)
                assert h[:4]==b'\x89PNG'and struct.unpack('!II',h[16:])==(1280,720)
            visible=cast_keys(i,key,mode=='all')
            if [s[0]for s in l[i]]!=visible:errors.append((mode,i,'actor count',[x[0]for x in l[i]]))
            for track,m,o,x,y in l[i]:
                if m is None or o is None or any(not math.isfinite(v) for v in (*m,*o)):
                    errors.append((mode,i,track,'no palm'));continue
                palms.append(math.dist(m,o))
                expect=track not in ['guard','piper','wind']and not (track=='rain'and 537<=i<804)
                if expect!=(x is not None and y is not None):errors.append((mode,i,track,'blade'))
                grip=height=reach=''
                if x is not None:
                    _,_,v,_=sample(tracks[track],i)
                    grip=math.dist(x,m);height=y[1]+tracks[track]['peak']*v[6]/100;reach=math.dist(x,y)
                    swings.append((grip,height,reach,i))
                    if not(grip<.08 and height>-.01 and .4<reach<2.3):errors.append((mode,i,track,grip,height,reach))
                xyz=lambda p:tuple(p) if p is not None else ('','','')
                sockets.append([mode,i,track,*xyz(m),*xyz(o),*xyz(x),*xyz(y),grip,height,reach])
        # The high-angle cut only retains the swordsman in the fixed camera at 715..764.
        side=logs[1][i][len(target)-len(cast_keys(i,key)):]
        for v,z in zip(logs[0][i],side,strict=True):
            assert v[0]==z[0],(i,v[0],z[0])
            # In SevenStage the inspection shot turns the supporting character
            # -47° toward the attack. Undo that stage rotation, never fit the points.
            turn=47 if v[0]=='rain' and 711<=i<715 else 0
            cosine,sine=math.cos(math.radians(turn)),math.sin(math.radians(turn))
            for bone,p,q in zip(['主掌','副掌','剑柄','剑尖'],v[1:],z[1:],strict=True):
                assert (p is None)==(q is None),(i,v[0],bone)
                if p is None:continue
                x,y,depth=q
                aligned=(x*cosine-depth*sine,y,x*sine+depth*cosine)
                delta=math.dist(p,aligned)
                comparisons.append([i,v[0],bone,turn,round(math.dist(p,q),7),round(delta,7)])
                match.append((delta,i))
        layers=[names[x['shape']] for x in t['layers'] if x['on']<cel<x['off']]
        if i and cel==doc['cels'][i-1]:ties+=1
        report.append([i,calc[i]['ms'],zh[t['owner']],t['title'],key,' / '.join(zh[tracks[t2]['owner']] for t2 in target if t2!=key),
                       cel,'定格' if i and cel==doc['cels'][i-1] else '换帧',calc[i]['change'],calc[i]['flow_px'],doc['gain'][i],
                       a['f'],b['f'],notes[key,a['f']],notes[key,b['f']],round(u,4),mood[(a if u<.98 else b)['mood']],
                       *[round(x,3) for x in r[:6]],round(r[6]*t['peak']/100,4),' / '.join(layers),len(logs[0][i]),len(logs[1][i]),
                       ' / '.join(zh[tracks[k]['owner']] for k in cast_keys(i,key) if k!=key),
                       *[' / '.join(' '.join(pair) for pair in cue_keys(i,key,v)) for v in [False,True]]])
    for track,t in tracks.items():
        for p in t['poses']:
            anchors.append([track,zh[t['owner']],t['title'],p['f'],notes[track,p['f']],p['a'],p['b'],*p['root'],mood[p['mood']]])
        for e in t['layers']:
            cue=cue_name(t,e)
            fx.append([track,zh[t['owner']],t['title'],e['shape'],names[e['shape']],e['on'],e['rise'],e['fall'],e['off'],'#%06X'%e['color'],e['power'],
                       '/qixiafx solo '+track+' '+cue,cue])
    csvwrite(out,'原片与实机逐帧', ['帧号_零起','原片毫秒','主角','招式或段落','键','正面同镜配角','动作采样帧','节奏','平均帧差','光流像素_240宽','光层增益','起关键帧','终关键帧','起势','终势','插值权重','神情','转身度','翻滚度','侧倾度','俯身度','主腿度','副腿度','排演脚底高度_格','主角生效特效','跟拍取样角色数','正面取样角色数','跟拍同镜配角','跟拍特效键','正面特效键'],report)
    csvwrite(out,'双视角手位', ['视角','帧号','段落']+[bone+'_'+c for bone in ['主掌','副掌','剑柄','剑尖']for c in 'XYZ']+['握点距主掌_格','剑尖离台面_格','剑长_格'],sockets)
    csvwrite(out,'机位朝向复核',['帧号','段落','挂点','正面还原角度','修正前距离_格','同向距离_格'],comparisons)
    csvwrite(out.parent,'动作关键帧',['段落','角色','招式或段落','帧号','观察及动作设计','主手','副手','转身度','翻滚度','侧倾度','俯身度','主腿度','副腿度','离地百分比','神情'],anchors)
    csvwrite(out.parent,'特效库',['段落','角色','招式或段落','形态','名称','起','亮','退','止','色值','强度','预览命令','单层键'],fx)
    print('frames',len(report),'exposures',ties,'poses',len(anchors),'layers',len(fx),'palm pairs',len(palms),'blades',len(swings))
    print('worst grip',max(swings),'min height',min(swings,key=lambda p:p[1]),'largest difference',max(match))
    print('failures',len(errors),errors[:7])
    assert len(match)==5538 and sum(r[3]!=0 for r in comparisons)==8
    assert not errors and len(report)==1478 and len(anchors)==307 and len(fx)==61 and max(match)[0]<.004
if __name__=='__main__':
    parser=argparse.ArgumentParser()
    for p in ['film','front','shots','out']:parser.add_argument(p,type=Path)
    audit(**vars(parser.parse_args()))
