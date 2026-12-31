"""Author the non-aerial token moves. No damage or displacement is encoded in these clips.
From the project directory run python src/tools/bake_wuyi.py --five before --write.
The two link ticks and the schedule in ground_forms.tsv are also used on the server.
"""
from pathlib import Path
import re,sys,json,hashlib
import numpy as np
from bake_combat import OUT, BASE, MANIFEST, Stroke, keys, skeleton, mat, rx, ry, rz, v

# code / impact / off-hand or movement / gather, draw, open, peak, sight, contact, continuation, recovery
# Every row is in character space. A left stroke is a backhand considering the player's weapon hand.
ROWS="""
yizhaosanshi 10 counter tuck ready highR slashR cutR slashL jabL sweepR
rizhaojiuzhou 15 seal fold lowIn lift arc spread strike palmL highL
foguangpuzhao 21 seal tuck fold orb lift crest spread highR wing
chichuloulong 17 pommel fold back low wingLow ready drive jab sweepL
qiguanchanghong 23 pommel sunGuard lowIn ready crest pin jab jabL driveLow
changhonghuanying 9 turn cross wrap wingLow tuck wing parry feint cross
changhongdafa 16 seal low fold orb lift highR high spread sunGuard
bingtianxuedi 25 sleeve sleeve cross highL lift crest drive drop sweepL
liuyunfeixiu 8 evade wingLow cross tuck crane sleeve highL wing slashR
xiunvshenzhen 9 sleeve fold sleeve tuck wrap pin jab cutR sleeve
shenzhensuomo 15 sleeve wingLow sweepL wrap arc pin jabL highL cross
hanqizhen 21 seal sleeve wing highR lift crest highL drop lowIn
jijihuozhuan 18 seal cross lowIn orb arc highR sweepR lift ice
taijifengyin 160 seal sleeve orb highL wrap lift drive strike fold
ziqidonglai 22 sleeve tuck wingLow rise wing highR slashL sweepL highL
zishuhuakai 23 counter fold cross wrap highL slashL cutR arc highR
zixuefeiyang 13 sleeve wingLow wrap highL lift arc sweepR wing highR
yangliufufeng 12 counter tuck slashL sweepR highR arc jabL slashR sweepL
bafangfengyu 19 turn rainGuard low ready highR crest sweepL wing wrap
luohuamantian 17 seal fold orb lift highL wing sweepR highR highL
yuguotianqing 20 heal fold lowIn orb lift high spread arc rainGuard
baibaoxiang 14 heal tuck fold lowIn fold orb palm spread fold
benleigungun 15 pommel low lowIn back ready crest highR strike brace
paishandaohai 19 pommel brace ready behind crest high drive cut sweepL
hengsaoqianjun 14 turn low behind ready wing wingLow sweepL slashL wrap
geshandaniou 13 pommel lowIn fold tuck back ready jab driveLow drop
shuangfengguaner 10 pommel brace low tuck highR wing slashL strike highL
taijibaguagun 20 shaft staffDraw staffLow staffR staffL staffUp staffHit staffEnd staffLow
fengpinglangjing 20 seal wingLow cross wrap fold orb spread sleeve crane
fengyujiaojia 17 counter lowIn cross highL wrap crest slashR arc sweepL
caoyanfengxing 13 counter fold lowIn tuck wing highR driveLow sweepL cross
xingfengzuolang 16 counter back wingLow low rise up arc highL crest
xuanfengwudi 22 turn cross lowIn wingLow ready wing sweepR slashL sweepL
tianqinshengong 25 harp qIn qR qL qHold qPick qPush qL qIn
feihuadawu 11 harp qIn qL qHold qPick qR qSnap qPush qIn
xifushengong 19 harp qIn qPush qR qPick qSnap qL qHold qIn
dianshanleiming 14 seal cross wing highR crest high drop sweepR pin
fengchidianche 8 lunge tuck lowIn wingLow back pin jab slashL sweepL
jinshiweikai 16 pommel tuck behind wing ready highR driveLow cut drop
tiyunzong 9 leap fold tuck wingLow crane wing lift spread crane
fuguanglveying 8 evade tuck feather wingLow wrap cross sweepL wingLow reedGuard
zichuangbianfa 14 lash chain reel sling wing behind snap sweepL reel
qingleiyin 24 lash chain reel sling highR crest snap drop chain
xixingdafa 20 mirror tiger fold spread strike palm orb fold tuck
kuafuzhuiri 12 lunge tiger fold tuck behind clawGuard palm highL tuck
heihutaoxin 8 claw clawGuard tuck fold back hook strike palmL tiger
heixineisha 17 mirror fold tiger wing clawGuard orb palm spread fold
heibaiwuchang 20 mirror tuck fold orb highL spread wing palmL spread
heiyingzhuangzhuang 12 turn tiger tuck cross fold orb spread hook tiger
anwutianri 26 mirror tiger fold orb wing lift spread palm down
hamagong 28 mirror tiger fold lowIn frogLow frogHold palm strike tiger
sanbanfu 19 axe axe behind crest cut highL sweepR highR drop
xuanfengzhan 17 axeSpin low behind wing ready crest sweepL slashR wingLow
qianlongchuhai 16 axe axe lowIn tuck low rise up highR crest
feifuzaitian 15 axe low behind ready crest highR drive strike lowIn
shexingjian 15 counter cross tuck slashR wingLow feint jabL slashR highL
qianshouguanyin 17 mirror fold orb wing spread highR palm strike palmL
fenjinchuogushou 11 claw tiger cross tuck hook clawGuard palmL hook fold
huoyunmantian 34 pommel fold lowIn back crest lift high drive drop
hongxia 15 counter lowIn wingLow rise slashR highR slashL highL wrap
jilang 18 pommel tuck low back wingLow up slashL sweepL highL
yunv 13 sleeve cross crane highL arc slashR cutL jab sweepR
xueshang 16 sleeve wingLow cross tuck wing highL arc jabL spread
polian 24 seal fold lowIn wingLow wing highR lift highL sweepL
zihua 21 sleeve sleeve wrap highL crest highR driveLow lowIn sweepR
ziyan 11 evade low tuck cross wrap highL spread wingLow tuck
haixiao 31 counter tuck low lowIn rise up arc lift highR
jiaojia 20 pommel low back behind lift crest cut sweepL lowIn
wanli 17 lunge brace low back ready highR jab driveLow sweepL
shazhang 28 claw clawGuard tiger fold orb highR strike palm fold
zhaohun 19 mirror cross fold wingLow highL orb hook palmL clawGuard
anran 17 sleeve sleeve fold wrap wingLow highR spread palmL wingLow
jinshe 17 counter sleeve lowIn wingLow wrap highR cutR jabL highL
hongmao_adv 16 pommel low tuck ready highR pin jabL cutL arc
lantu_adv 13 sleeve ice wingLow highL crane pin jabL arc cross
shali_adv 17 sleeve cross tuck wingLow highR arc slashL sweepL highL
daben_adv 20 pommel brace behind ready crest highR drive drop low
tiaotiao_adv 11 lunge tuck crane wingLow cross pin jab sweepL reedGuard
doudou_adv 18 seal fold orb lift highR wing sweepL arc highL
doudou_ult 50 heal fold orb wing highL lift spread palm rainGuard
dada_adv 18 turn sleeve low wrap wing ready sweepL cutR cross
"""

WINDUP=BASE/'src/main/java/com/guoman/dimension/volumes/qixia/epic/PlayerAscents.java'
ARTS=BASE/'src/main/resources/data/guoman/qixia/arts.json'
keys.update({
    # Wrist planes for stopping strings, changing register and plucking outwards.
    'qIn':v(24,-25,-36, -85,8,15, -3,8, 7,0),
    'qR':v(42,-20,-44, -96,6,14, -17,9, 10,-4),
    'qL':v(-12,-19,-47,-88,4,18, 29,9, 9,8),
    'qHold':v(6,-13,-40,-92,4,7, 14,12, 6,-3),
    'qPick':v(36,-9,-35,-80,15,30, -14,13,8,-5),
    'qPush':v(24,-26,-52,-94,7,10,25,11,12,3),
    'qSnap':v(55,10,-31,-94,26,8,-16,6,-6,-9),
    'frogLow':v(32,-37,-14,22,3,5,-14,32,29,4),
    'frogHold':v(31,-20,-31,22,7,0,-4,29,23,0),
    'feather':v(43,-21,-32,-20,25,35,-32,7,7,-16)
})
def scripts():
    for row in ROWS.strip().splitlines():
        short,t,style,*pose=row.split()
        assert len(pose)==8 and all(k in keys for k in pose), row
        yield short,int(t),style,pose

def aerial():
    script=WINDUP.read_text('utf8').split('String move(String art)')[1].split('default ->')[0]
    return {a:key for ids,key in re.findall(r'case ([^;]+?) -> "(\w+)";',script)
            for a in re.findall(r'"([a-z_.]+)"',ids)}

def skills():
    data=json.loads(ARTS.read_text('utf8'))['skills']
    res={d['id']:d['weapon'].split(':')[0] for d in data if d['cast']!='passive' and not d['id'].startswith('combo.')}
    for school,role in zip('changhong bingpo ziyun benlei qingguang yuhua xuanfeng'.split(),
                           'hongmao lantu shali daben tiaotiao doudou dada'.split()):
        for lvl in ('core','adv','ult'):res[school+'.'+role+'_'+lvl]='sword'
    return res
def bake(folder,art,gear,lead,mode,seq):
    group,id=art.split('.')
    spin={'turn':360,'evade':-360,'axeSpin':360}.get(mode,0)
    bare=gear=='bare'
    kind={'axe':'axe','bare':'palm','staff':'pole','whip':'chain','lute':'short'}.get(gear,'blade')
    support={'turn':'counter','evade':'sleeve','axeSpin':'axe','lunge':'counter','leap':'counter',
             'claw':'guard','heal':'seal'}.get(mode,mode)
    relax={'changhong':'sunGuard','bingpo':'ice','ziyun':'sleeve','yuhua':'rainGuard',
           'benlei':'club','xuanfeng':'windGuard','qingguang':'reedGuard','mojiao':'bladeGuard'}[group]
    guard={'axe':'axe','bare':'tiger','whip':'chain','staff':'staffLow','lute':'qIn'}.get(gear,relax)
    src=Stroke('player_'+group,id,'',(),kind,support,0,.405,0,0)
    # Contact lies at key six. Long channels breathe instead of freezing at the crest.
    release=lead-2
    times=[round(q*release/20,5) for q in (0,.159,.32,.50,.682,.86,1)]
    back=14 if gear in ('staff','axe') or lead>=20 else 11 if lead>=13 else 8
    times += [round((release+q*back)/20,5) for q in (.27,.62,1)]
    curve=[0,.026,.134,.325,.56,.79,.95,1.026,1.02,1]
    pose=[guard,*seq,guard]
    body=[0,1,1,2,2,3,4,5,7,8]
    out=[]
    for i,tag in enumerate(pose):
        key=keys[tag].copy()
        bell=np.sin(i*np.pi/9)
        if kind=='blade':
            key[4]=max(key[4],18 if i in (0,9) else -19 if key[1]<-29 else -29)
        if mode=='lunge':key[8]+=bell*12
        if mode=='evade':key[9]-=bell*16
        if mode in ('axe','axeSpin'):key[7]+=bell*7
        if bare and mode=='mirror':key[0]=max(key[0],10)
        if i==4 and lead>=21:key[7]+=5
        if i==6:key[8]+=4
        frame,world=skeleton(src,key,body[i])
        pivot=mat(rx(90)@ry(spin*curve[i])@rx(-90))
        root=pivot@np.array(frame['Root']).reshape(4,4)
        frame['Root']=np.round(root,6).flatten().tolist()
        if mode=='leap' and i not in (0,9):
            for side in ['_R','_L']:
                for joint in ['Thigh','Leg']:
                    k=joint+side
                    r=(61 if side=='_L' else -11) if joint=='Thigh' else (-72 if side=='_L' else -35)
                    frame[k]=np.round(np.array(frame[k]).reshape(4,4)@mat(rx(bell*r)),6).flatten().tolist()
        assert all(np.isfinite(v).all() for v in world.values())
        out.append(frame)
    assert len(set(times))==len(times) and times==sorted(times) and abs(times[6]*20+2-lead)<1e-6
    data={'animation':[dict(name=k,time=times,transform=[a[k] for a in out]) for k in out[0]]}
    target=folder/(id+'.json')
    target.write_text(json.dumps(data,separators=(',',':')),encoding='ascii')
    return f'{art}\t{id}\t{lead}\t{back}',hashlib.sha256(target.read_bytes()).hexdigest()

def main(five=False,folder=None):
    air=aerial()
    table=skills()
    plan=list(scripts())
    ids={a.split('.')[1]:a for a in table if a not in air}
    assert len(ids)==len(plan)==len(set(row[0] for row in plan)),(len(ids),len(plan),set(ids)^set(x[0] for x in plan))
    assert not set(air).difference(table)
    if five:plan=[next(row for row in plan if row[0]==k) for k in ('yizhaosanshi','taijibaguagun','tianqinshengong','hamagong','sanbanfu')]
    if folder is None:folder=BASE/'build'/'wuyi-proof' if five else OUT/'form'
    folder.mkdir(parents=True,exist_ok=True)
    rows=[];hashes=set()
    for id,lead,mode,pose in plan:
        art=ids[id]
        row,digest=bake(folder,art,table[art],lead,mode,pose)
        assert digest not in hashes
        rows.append(row);hashes.add(digest)
        if five:print(row,digest[:12])
    if not five:(MANIFEST.parent/'ground_forms.tsv').write_text('\n'.join(rows)+'\n',encoding='ascii')
    print('New clips:',len(rows),' Existing moves:',len(air),' Active entries:',len(table))
if __name__=='__main__':
    if '--write' in sys.argv:main()
    elif '--five' in sys.argv:main(True)
    else:raise SystemExit('Use --five or --write')
