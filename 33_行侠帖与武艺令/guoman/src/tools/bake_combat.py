"""Bake the hand-authored combat score onto Epic Fight 21.18's biped.
Run with Python 3.11+ and numpy. The mod reads the baked resources only.
Axes are right, up, back in metres, times are Minecraft ticks. No game animation is imported.
"""
import csv, json, math, zipfile, sys
from pathlib import Path
from dataclasses import dataclass
import numpy as np

BASE=Path(__file__).resolve().parents[2]
OUT=BASE/'src/main/resources/assets/guoman/animmodels/animations/qixia'
MANIFEST=BASE/'src/main/resources/guoman/combat.tsv'
def v(*a):return np.array(a,dtype=float)
def unit(a):return a/max(.00001,np.linalg.norm(a))
def deg(a):return np.radians(a)
def rx(a):
    c,s=math.cos(deg(a)),math.sin(deg(a))
    return np.array([[1,0,0],[0,c,-s],[0,s,c]])
def ry(a):
    c,s=math.cos(deg(a)),math.sin(deg(a))
    return np.array([[c,0,s],[0,1,0],[-s,0,c]])
def rz(a):
    c,s=math.cos(deg(a)),math.sin(deg(a))
    return np.array([[c,-s,0],[s,c,0],[0,0,1]])
def mat(rot,pos=(0,0,0)):
    m=np.eye(4);m[:3,:3]=rot;m[:3,3]=pos
    return m
def between(a,b):
    a,b=unit(a),unit(b)
    x,y,z=np.cross(a,b);k=np.array([[0,-z,y],[z,0,-x],[-y,x,0]])
    if np.dot(a,b)<-.99999:
        n=unit(np.cross(a,v(1,0,0) if abs(a[0])<.8 else v(0,1,0)))
        return 2*np.outer(n,n)-np.eye(3)
    return np.eye(3)+k+(k@k)/(1+np.dot(a,b))
def mix(a,b,t):return (1-t)*a+t*b
def pos(m):return m[:3,3]
def rot(m):return m[:3,:3]
def at(p,offset):return pos(p)+rot(p)@offset

# Read the bone lengths and local rest frames from the installed API.
parents={};bind={};rest={}
def visit(t,par=None):
    name=t['name'];parents[name]=par;bind[name]=np.array(t['transform']).reshape(4,4)
    rest[name]=(mat(rx(-90)) if not par else rest[par])@bind[name]
    for child in t.get('children',[]):visit(child,name)
with zipfile.ZipFile(next((BASE/'libs').glob('epic-fight-*.jar'))) as lib:
    visit(json.loads(lib.read('assets/epicfight/animmodels/entity/biped.json'))['armature']['hierarchy'][0])
# Keys are absolute hand paths relative to the chest, not rotations of a flat weapon.
# x,y,z in centimetres relative to a neutral shoulder centre. Azimuth, elevation and blade roll in degrees.
# A final pair sets torso wind and sink, independently of the weapon.
keys={}
def K(code,x,y,z,az,el,roll,turn,sink,pitch=0,bank=0):
    keys[code]=v(x,y,z,az,el,roll,turn,sink,pitch,bank)
K('guard',23,-24,-37, -12,46,0, 5,4, 4)
K('ice',34,-14,-35, -30,22,-28, -16,6, 3,-7)
K('sleeve',-5,-15,-36, -50,65,10, 21,8, 3)
K('point',30,-23,-32, -14,1,0, -13,10, 7)
K('club',33,-30,-21,-53,44,33, -12,9, 6)
K('axe',51,-36,-20,30,42,54, -14,8, 7,4)
K('tiger',38,-25,-16, 9,13,8, 0,9, 6)
K('fold',0,-18,-32, 12,25,-42, 0,19,10)
K('wing',83,9,1, 102,36,8, -22,7, -7,4)
K('wingLow',76,-30,3, 110,-21,68,-38,12,10,-11)
K('tuck',32,-18,16, 4,6,13,-42,13,6,8)
K('low',50,-52,-11, 83,-51,26,-34,17,14,-9)
K('lowIn',-6,-49,-26,-39,-65,5,38,17,12,-6)
K('cross',-20,-13,-29,-105,15,-38,48,11,6,9)
K('wrap',-7,12,-21,-117,42,64,52,13,-3,11)
K('behind',63,19,34,147,29,72,-53,8,-8,-9)
K('ready',40,26,19,123,68,36,-25,9,-4,-4)
K('crest',20,47,0,132,84,-10,-8,5,-9,6)
K('lift',22,38,-24, 12,73,28,16,3,-4)
K('highL',-5,24,-40,-74,54,75,35,4,-5,14)
K('highR',53,30,-33,72,52,-42,-13,7,-4,-10)
K('rise',12,-25,-49,20,-35,-18,11,13,12)
K('up',13,-4,-55,-8,7,-5,31,6,8,4)
K('arc', 2,17,-51,-32,38,0,42,5,-2,12)
K('slashR',47,-3,-44,53,2,77,0,8,4,-6)
K('slashL',-14,-10,-46,-56,-2,95,53,11,11,10)
K('cutR',35,-14,-46,27,3,75,9,9,6,-4)
K('cutL',-7,-15,-55,-28,4,96,43,13,10,8)
K('cut',9,-13,-60,-3,0,90,28,11,8,2)
K('drive',11,-7,-61,-2,-4,2,38,14,13,-5)
K('driveLow',5,-30,-59,-3,3,33,47,20,16,-10)
K('high',14,19,-51,9,35,17,14,7,8)
K('drop',12,-32,-49,-6,-29,7,36,23,19,-5)
K('sweepR',38,-36,-41,34,-11,79,5,21,14,-7)
K('sweepL',-10,-31,-44,-36,0,100,46,22,16,12)
K('sweep',8,-34,-57,0,-5,90,31,21,18)
K('jab',24,-6,-53,5,0,0,24,8,4)
K('jabL',5,-9,-54,-9,2,-18,46,10,4,-9)
K('palm', 17,-6,-58,-5,0,-80,8,16,14)
K('palmL', 8,-3,-50,-24,-6,91,36,17,19,15)
K('spread',77,-12,-25,64,14,85,0,11,-7,-7)
K('orb',10,-9,-36,0,38,45,0,19,9)
K('strike',14,-3,-62,0,-12,-15,0,15,15)
K('down',36,-42,-37,12,-57,4,21,18,18)
K('hook',-4,-8,-39,-68,-21,-57,47,7,7,13)
K('back',62,-9,19,155,-29,92,-54,12,9,-4)
K('crane',47,12,-28,73,61,10,-20,2,-7,13)
K('fan',2,5,-36,-67,6,-78,22,9,-4,10)
K('wheel',32,35,-13,90,2,78,-6,7,-3,4)
K('brace',27,-22,-20,-62,34,43,-23,15,10)
K('staffUp',22,26,-12,-61,67,10,-19,10,-6)
K('staffR',26,-19,-32,24,8,65,-2,9,3)
K('staffL',-1,-22,-40,-37,1,88,40,15,13,7)
K('staffHit',10,-24,-48,-4,1,74,20,11,9)
K('staffLow',32,-38,-18,-60,-27,71,-22,20,14)
K('staffEnd',-8,-27,-36,-81,-15,111,57,17,15,12)
K('staffDraw',35,-31,7,-15,4,85,-47,14,6)
K('chain',53,1,-21,91,43,57,-21,9,-6)
K('sling',58,13,-9,83,-14,68,-31,13,7,-8)
K('snap',20,-8,-57,-8,-3,43,35,14,11,5)
K('reel',31,-24,-10,45,-55,63,-27,9,-9,-5)
K('parry',4,6,-39,-53,47,62,19,12,1,-8)
K('feint',42,-3,-26,40,31,-28,-27,6,-6,11)
K('draw',32,-37,-4,-4,4,0,-31,9,5,-8)
K('sickle',30,-28,-25,65,-28,-62,-28,10,9)
K('pin',7,7,-45,-1,3,-10,21,8,4)
K('tip',20,-19,-56,0,9,65,33,11,8)
K('crestL',-5,36,-11,-146,78,-50,39,6,-10,9)

# School-specific guard, early commitment fraction, release fraction, follow-through
# settling point and trailing shoulder direction. Each character returns to the
# same silhouette between their own cuts. Grip transfers (left axe) swap separately.
K('sunGuard',28,-19,-38,-13,34,3,-4,6,5)
K('windGuard',37,-12,-31,52,10,69,-29,5,-1,6)
K('rainGuard',18,-14,-39,0,55,5,9,10,3,-2)
K('reedGuard',37,-30,-37,32,-17,-10,-19,5,1,-3)
K('oldGuard',22,-18,-42,-7,75,12,11,6,0,-2)
K('cloudGuard',8,-15,-37,-44,62,16,18,6,4,7)
K('tigerGuard',28,-12,-34,24,30,-34,-17,9,9)
K('clawGuard',42,-24,-22,55,20,50,7,9,-3,2)
K('hookGuard',47,-32,-33,64,-12,80,-33,16,13,12)
K('shieldGuard',3,-5,-39,-42,13,-60,29,10,9)
K('hillGuard',40,-35,-24,12,30,22,-12,17,13)
K('fanGuard',12,-16,-34,-52,35,-60,11,5,4,-6)
K('bladeGuard',35,-19,-31,8,60,17,-15,6,8)
K('soldierGuard',23,-24,-35,14,9,6,-11,13,13)
K('bladeLow',36,-35,-26,26,-20,14,-28,12,9)
K('waitGuard',31,-16,-29,-17,34,24,-8,5,4)
K('dartGuard',38,-26,-7,-15,-25,42,-45,17,12,8)
K('bombGuard',30,-28,-35,-20,13,58,-22,11,10)
K('archerGuard',36,-15,-40,-4,42,68,-12,4)
K('bambooGuard',38,-27,-34,14,22,24,-14,8,4,4)
style={
    'hongmao':('sunGuard',.52,.75,.49,1),  'lantu':('ice',.60,.84,.60,-1),
    'shali':('cloudGuard',.52,.77,.56,-1),'daben':('club',.46,.84,.68,1),
    'daben_staff':('staffLow',.54,.81,.63,-1),'tiaotiao':('reedGuard',.39,.68,.41,-1),
    'doudou':('rainGuard',.47,.76,.44,1),'dada':('windGuard',.61,.83,.58,-1),
    'bai_mao':('oldGuard',.48,.80,.62,1),'ma_sanniang':('sleeve',.34,.79,.50,1),
    'da_ben_ganniang':('brace',.43,.74,.56,-1),'zi_tu_shinv':('fanGuard',.43,.78,.49,-1),
    'hei_xinhu':('clawGuard',.44,.83,.69,1),'hei_xiaohu':('tigerGuard',.53,.79,.54,-1),
    'niu_xuanfeng':('axe',.48,.75,.66,-1),'zhu_wujie':('hookGuard',.61,.81,.59,1),
    'mo_jiao_xiaobing':('waitGuard',.54,.71,.57,1),'heihu_guard':('parry',.44,.81,.61,-1),
    'lou_luo':('soldierGuard',.57,.74,.64,1),'ying_wei':('bladeLow',.38,.72,.47,-1),
    'mo_jiao_jin':('shieldGuard',.51,.78,.63,-1),'mo_jiao_mu':('point',.55,.8,.53,1),
    'mo_jiao_shui':('fan',.61,.81,.52,-1),'mo_jiao_huo':('bladeGuard',.45,.72,.48,1),
    'mo_jiao_tu':('hillGuard',.47,.81,.6,-1),'zheng_pai_bing':('guard',.5,.79,.51,1),
    'gong_shou':('archerGuard',.6,.82,.48,-1),'lei_shou':('bombGuard',.54,.75,.56,1),
    'yi_shi':('fold',.53,.73,.51,1),'mo_jiao_nv':('feint',.42,.71,.57,-1),
    'chi_hou':('dartGuard',.38,.71,.49,1),'mo_dao':('bladeGuard',.50,.75,.54,-1),
    'zhu_jian':('bambooGuard',.47,.76,.47,1)
}
@dataclass(frozen=True)
class Stroke:
    owner:str
    label:str
    track:str
    ticks:tuple
    mode:str
    support:str
    step:float
    span:float
    lift:float
    roll:float
    @property
    def id(self):return self.owner+'/'+self.label
    def frames(self):
        g,a,b,c,d,e=self.track.split()
        before,during,after=self.ticks
        school=self.owner.removeprefix("player_")
        home,draw,snap,settle,side=style[school]
        if self.mode=='axe_left': home=g
        # Short jabs and long overheads do not share an anticipation curve.
        feint=self.label in ('hidden_needle','false_cloud','false_sun','green_shadow','leg_snare','vanish')
        loaded=keys[a].copy()
        anticipation=mix(loaded,keys[b],.06 if before>=15 else .15)
        if feint:
            anticipation=mix(keys[g],keys['feint'],.68)
            anticipation[6]-=side*15
            anticipation[7]+=5
        else:
            anticipation[6]-=side*(7 if self.mode in ('heavy','axe','pole') else 3)
            anticipation[7]+=3.6 if before>=15 else 1.4
        # Preserve the distinct final recoil, then ease back to the stance.
        recoil=mix(keys[e],keys[g],.42)
        recoil[6]+=side*(7 if self.mode in ('heavy','axe','chain','pole') else 3)
        poses=[keys[home],loaded,anticipation,keys[b],keys[c],keys[d],keys[e],recoil,keys[home]]
        # Positive pitch is an ascending tip. Keep the character's guard and
        # side of attack, but take low cuts around the knee, not below the floor.
        if self.mode in ('blade','left','short','heavy'):
            poses=[v.copy() for v in poses]
            for index,pose in enumerate(poses):
                if index in (0,8):
                    pose[4]=np.clip(pose[4],20,56)
                else:
                    pose[4]=max(pose[4],-22 if pose[1]<-36 else -31)
        release=.36 if self.mode in ('short','claw','palm') else .53 if self.mode in ('heavy','chain') else .46
        stamps=[0,before*draw,before*snap,before,before+during*release,before+during,
                before+during+after*.24,before+during+after*settle,before+during+after]
        return [(round(t/20,4),p) for t,p in zip(stamps,poses)]
book=[]
def move(owner,label,track,ticks=(10,3,10),mode='blade',support='counter',step=.27,span=.35,lift=0,roll=0):
    book.append(Stroke(owner,label,track,ticks,mode,support,step,span,lift,roll))

# Five calibration strikes: forward, sidelong, mirrored, long weapon, and empty hand.
move('hongmao','sunrise','guard low rise up arc highL',(9,4,9),step=.43,span=.43,lift=.08)
move('lantu','ice_needle','ice tuck point drive jabL parry',(10,3,10),support='sleeve',step=.51,span=.51)
move('shali','violet_return','sleeve wrap cutL cut cutR wingLow',(10,4,9),'left','wound',.29,.41)
move('daben_staff','bank_sweep','club staffDraw staffR staffHit staffL staffEnd',(14,5,14),'pole','shaft',.31,.58)
move('hei_xinhu','eclipse','tiger spread orb strike palm fold',(20,5,17),'palm','mirror',.32,.66)

# Players can read the loaded side before the active window. The last attack in each named
# school's list is a separate deliberate punish, not the next move in every combo.
move('hongmao','red_thread','highL behind slashR cut cutL lowIn',(11,3,10),step=.39,span=.42)
move('hongmao','dawn_thrust','point draw jab drive pin sleeve',(8,3,12),support='seal',step=.58,span=.47)
move('hongmao','fire_wheel','guard back high drive drop lowIn',(17,5,15),support='sleeve',step=.52,span=.54,lift=.32,roll=360)
move('lantu','frost_reel','parry highL slashL cut cutR crane',(9,4,11),support='sleeve',step=.13,span=.51,lift=.12)
move('lantu','moon_cross','ice crane high jabL sweepL fold',(10,4,12),support='seal',step=.29,span=.48,lift=.23)
move('lantu','cold_fall','ice behind crest drive drop sleeve',(16,5,15),support='sleeve',step=.48,span=.49,lift=.41,roll=-360)
move('shali','lotus_prick','wingLow draw point jabL up lift',(9,3,8),'left','wound',.38,.35)
move('shali','cloud_hook','sleeve lowIn sweepL sweep cutR highR',(12,5,13),'left','wound',.26,.51)
move('shali','purple_spiral','sleeve wingLow rise tip arc crestL',(16,4,14),'left','wound',.38,.35,.21,-360)
move('daben','thunder_gate','club ready high drive drop down',(14,5,13),'heavy','pommel',.4,.67)
move('daben','earth_split','down wingLow sweepR sweep sweepL cross',(12,5,12),'heavy','pommel',.31,.55)
move('daben','cloud_hammer','club crest high jab drop low',(15,5,15),'heavy','pommel',.52,.68,.29)
move('daben','storm_break','club behind highR cut sweepL lowIn',(18,6,17),'heavy','pommel',.42,.76,.10)
move('daben_staff','butt_end','staffEnd brace staffDraw tip jabL club',(10,3,11),'pole','shaft',.46,.44)
move('daben_staff','raise_bar','club staffLow sweepR up lift staffUp',(12,4,13),'pole','shaft',.25,.52)
move('daben_staff','pillar','club staffUp high drive drop staffLow',(18,5,15),'pole','shaft',.44,.71,.32)
move('tiaotiao','green_shadow','point feint cross jabL up wing',(8,3,9),support='seal',step=.38,span=.41)
move('tiaotiao','flash_return','wing back cutR cut cutL wrap',(8,3,9),support='empty',step=.32,span=.41,lift=.1)
move('tiaotiao','swallow_dive','point wingLow pin driveLow sweepR behind',(12,3,11),support='sleeve',step=.64,span=.56,lift=.27)
move('tiaotiao','blue_lightning','point lift crest drive tip lowIn',(17,4,14),support='seal',step=.54,span=.45,lift=.44)
move('doudou','needle','fold draw point tip jabL brace',(8,3,10),'short','seal',.31,.36)
move('doudou','rain_lift','brace lowIn sweepL up cutR parry',(9,4,10),'short','seal',.17,.43)
move('doudou','rain_drop','fold crestL high driveLow drop sleeve',(13,3,11),'blade','mirror',.38,.38,.24)
move('doudou','rain_canopy','fold spread lift pin sweepL lowIn',(19,5,16),'blade','mirror',.25,.5,.26)
move('dada','silk_note','sleeve fan point jabL arc parry',(10,3,9),support='harp',step=.23,span=.45)
move('dada','string_draw','parry wrap cutL cut slashR wheel',(11,4,12),support='harp',step=.22,span=.51)
move('dada','bamboo_bend','sleeve crane arc tip sweepR wingLow',(12,4,11),support='sleeve',step=.38,span=.4,lift=.16)
move('dada','wind_eye','sleeve wheel slashR cut slashL fan',(16,6,15),support='harp',step=.34,span=.45,lift=.21,roll=360)
# Veteran and household guards.
move('bai_mao','old_sun','guard draw rise tip lift crest',(12,4,12),support='seal',step=.19,span=.52)
move('bai_mao','falling_sun','crest ready high drive sweepL sleeve',(12,4,13),support='pommel',step=.34,span=.62)
move('bai_mao','gate','guard parry cutL jab cutR point',(10,3,13),support='guard',step=.22,span=.58)
move('bai_mao','burning_sky','guard low highR cut arc lift',(18,6,16),support='seal',step=.43,span=.57,lift=.19,roll=360)
move('ma_sanniang','false_cloud','sleeve feint slashL cut cutR ready',(11,4,10),support='guard',step=.28,span=.5)
move('ma_sanniang','hidden_needle','ready tuck point driveLow jabL hook',(8,3,11),'short','empty',.54,.46)
move('ma_sanniang','snake_turn','sleeve wrap arc pin slashR back',(13,4,12),support='seal',step=.39,span=.42,lift=.08)
move('ma_sanniang','cold_silk','sleeve draw sweepR sweep slashL highL',(15,5,14),support='guard',step=.44,span=.53,roll=-360)
move('da_ben_ganniang','cross_guard','brace wrap cutL cut slashR club',(12,4,15),'heavy','pommel',.24,.57)
move('da_ben_ganniang','low_bar','club staffLow sweepL sweep sweepR axe',(13,5,15),'heavy','pommel',.29,.62)
move('da_ben_ganniang','hilt','brace fold parry tip sweepL down',(10,3,12),'short','guard',.32,.4)
move('zi_tu_shinv','lotus_block','ice fold parry jabL tip ice',(9,3,12),'short','guard',.29,.39)
move('zi_tu_shinv','ribbon','ice highL slashL cut jab parry',(11,4,14),'short','sleeve',.17,.49,.06)
move('zi_tu_shinv','shield_gate','ice wingLow jab tip slashL sleeve',(13,3,14),'short','guard',.46,.54)
# The tiger strikes, the younger tiger feints, the bull switches axes and the flail snaps back.
move('hei_xinhu','tiger_claw','tiger wing slashR palm palmL hook',(12,4,14),'claw','empty',.41,.62)
move('hei_xinhu','breaking_fang','hook wrap palmL strike jab down',(14,4,15),'claw','guard',.4,.56)
move('hei_xinhu','black_sun','tiger crest lift strike drop fold',(22,6,19),'palm','mirror',.43,.71,.28)
move('hei_xiaohu','swift_palm','tiger tuck point jab palmL hook',(10,3,10),'palm','guard',.47,.44)
move('hei_xiaohu','cape_cut','hook behind slashR cut slashL cross',(12,4,12),'claw','sleeve',.28,.47,.14,360)
move('hei_xiaohu','false_sun','tiger draw jab drive arc ready',(12,3,11),'palm','seal',.53,.48)
move('hei_xiaohu','demon_palm','tiger fold orb strike palmL wingLow',(18,5,16),'palm','mirror',.54,.52,.18)
move('niu_xuanfeng','ox_right','axe behind slashR cut cutL lowIn',(15,5,14),'axe','axe',.36,.72)
move('niu_xuanfeng','ox_left','axe ready high drive drop low',(13,5,16),'axe_left','axe',.42,.61)
move('niu_xuanfeng','broadside','axe wingLow sweepR sweep sweepL cross',(15,5,14),'axe','axe',.41,.75,.04,-360)
move('niu_xuanfeng','both_axes','axe crest high strike drop down',(21,6,19),'axe','mirror',.49,.76,.32)
move('zhu_wujie','cast_chain','chain sling slashR snap jabL reel',(14,5,14),'chain','lash',.24,.58)
move('zhu_wujie','leg_snare','reel low sweepR sweep sweepL hook',(13,5,12),'chain','lash',.21,.57)
move('zhu_wujie','counterweight','chain wrap cutL cut cutR behind',(11,5,14),'chain','lash',.11,.49)
move('zhu_wujie','orbit','chain wheel high snap drop reel',(19,6,16),'chain','lash',.28,.61,.1,360)
# Distinct drills for each rank. Specialists keep their ranged goals outside melee spacing.
move('mo_jiao_xiaobing','sentry','guard highR jab cutL sweepL point',(12,4,15),support='guard',step=.26)
move('mo_jiao_xiaobing','turn_back','point lowIn sweepL tip up guard',(13,3,16),step=.21)
move('heihu_guard','wall','brace parry slashL jab cutR ready',(13,4,14),'heavy','guard',.27,.6)
move('heihu_guard','chop','guard staffUp high cut drop club',(16,5,16),'heavy','guard',.32,.56)
move('lou_luo','chop','point ready cutR cut sweepL lowIn',(13,4,17),support='empty',step=.32)
move('lou_luo','rush','point back jab driveLow drop guard',(15,3,18),support='empty',step=.44)
move('ying_wei','shadow','sleeve draw point jabL hook back',(8,3,12),'short','empty',.4,.39)
move('ying_wei','vanish','point low cross cut arc parry',(10,4,12),'short','guard',.21,.4,.1,-360)
move('mo_jiao_jin','shield','brace sleeve parry tip cutR guard',(13,3,16),'heavy','guard',.18,.48)
move('mo_jiao_jin','golden_gate','guard crest high jabL lowIn brace',(17,4,17),'heavy','pommel',.31,.54)
move('mo_jiao_mu','stake','point draw jab pin arc point',(12,3,14),support='seal',step=.4,span=.48)
move('mo_jiao_mu','branch','point highL slashL cut cutR guard',(13,4,15),step=.22,span=.43)
move('mo_jiao_shui','ebb','ice wrap sweepL sweep cutR parry',(12,5,13),support='sleeve',step=.16,span=.5)
move('mo_jiao_shui','flow','ice lowIn sweepL up arc sleeve',(12,4,14),support='guard',step=.35,span=.45)
move('mo_jiao_huo','spark','guard wing highR drive slashL down',(10,4,14),step=.41,span=.42,lift=.13)
move('mo_jiao_huo','flare','guard back rise cut arc wing',(12,4,15),step=.42,span=.46)
move('mo_jiao_tu','ground','club low sweepR driveLow sweepL brace',(15,5,17),'heavy','guard',.26,.69)
move('mo_jiao_tu','stone','club ready high jab drop club',(16,4,18),'heavy','pommel',.23,.63)
move('zheng_pai_bing','post','guard parry point tip jab guard',(11,3,13),support='guard',step=.34)
move('zheng_pai_bing','escort','guard highL cutL cut slashR ice',(13,4,15),support='guard',step=.28,span=.57)
move('gong_shou','push','ice brace point palm jab ice',(11,4,17),'palm','bow',.18,.44)
move('gong_shou','bow_limb','ice highR cutR cut palmL guard',(13,4,18),'short','bow',.22,.41)
move('lei_shou','shove','brace fold jab strike palm brace',(14,4,19),'palm','mirror',.24,.53)
move('lei_shou','knuckle','brace feint cutR jabL sweepL fold',(13,3,19),'palm','empty',.18,.49)
move('yi_shi','pressure','fold sleeve point jabL hook fold',(10,3,20),'palm','seal',.18,.38)
move('yi_shi','ward','fold wingLow rise palm cutL parry',(12,4,19),'palm','guard',.14,.49)
move('mo_jiao_nv','willow','ice feint sweepR tip arc fan',(10,4,14),support='seal',step=.37,span=.43)
move('mo_jiao_nv','scissor','ice cross slashL cut jab highR',(11,4,14),support='guard',step=.34,span=.39)
move('chi_hou','knife','point sickle rise jab hook tuck',(8,3,12),'short','empty',.48,.43)
move('chi_hou','retreat','point wrap slashL pin cutR draw',(10,3,13),'short','guard',.1,.51)

# Main-hand sequences for the player. Each set ends with dash, then aerial.
# Names keep player and AI files separate: their anticipation budgets differ.
def players():
    library={m.id:m for m in book}
    for school,ids,tempo,grip in [
        ('hongmao','sunrise red_thread dawn_thrust fire_wheel','quick','pommel'),
        ('lantu','ice_needle frost_reel moon_cross cold_fall','quick','sleeve'),
        ('shali','violet_return lotus_prick cloud_hook purple_spiral','light','counter'),
        ('daben','thunder_gate earth_split cloud_hammer storm_break','heavy','pommel'),
        ('tiaotiao','green_shadow flash_return swallow_dive blue_lightning','light','seal'),
        ('doudou','needle rain_lift rain_drop rain_canopy','light','seal'),
        ('dada','silk_note string_draw bamboo_bend wind_eye','quick','harp'),
        ('daben_staff','bank_sweep butt_end raise_bar pillar','staff','shaft'),
        ('niu_xuanfeng','ox_right ox_left broadside both_axes','heavy','counter'),
        ('zhu_wujie','cast_chain leg_snare counterweight orbit','chain','lash'),
        ('ma_sanniang','false_cloud hidden_needle snake_turn cold_silk','quick','guard'),
        ('mo_dao','mo_jiao_huo/spark ying_wei/shadow heihu_guard/chop mo_jiao_huo/flare','quick','guard'),
        ('zhu_jian','zheng_pai_bing/post hongmao/dawn_thrust mo_jiao_shui/flow lantu/moon_cross','light','counter'),
    ]:
        moves=[library[x if '/' in x else school+'/'+x] for x in ids.split()]
        base={'quick':(6,3,6),'light':(5,3,5),'heavy':(9,4,8),'staff':(8,4,8),'chain':(9,4,7)}[tempo]
        for j,src in enumerate([*moves[:3],moves[3],moves[2]]):
            track=src.track
            # Different take-off, travel and finishing poses for air and pursuit attacks.
            if j==3:
                landing={'staff':'staffL','chain':'reel','heavy':'lowIn'}.get(tempo,'sleeve')
                track=track.split()[0]+' '+track.split()[1]+' '+' '.join(track.split()[2:5])+' '+landing
            if j==4:
                track={'hongmao':'guard crest high drive drop lowIn','lantu':'ice highL arc pin slashR sleeve',
                       'shali':'sleeve wing high jabL sweepR fan','daben':'club crest high driveLow drop down',
                       'tiaotiao':'point highR pin drive sweepL hook','doudou':'fold lift high tip sweepR brace',
                       'dada':'parry wheel slashR cut slashL fan','daben_staff':'club staffUp high drive drop staffLow',
                       'niu_xuanfeng':'axe behind highR cut sweepL low','zhu_wujie':'chain wheel high snap drop reel',
                       'ma_sanniang':'sleeve ready slashR cutL hook draw','mo_dao':'guard ready high drive drop point',
                       'zhu_jian':'point wing pin jabL cutL sleeve'}[school]
            mode={'left':'blade','axe_left':'axe'}.get(src.mode,src.mode)
            if j==1 and school=='niu_xuanfeng':track='lowIn wrap cutL cut slashR behind'
            step= .64 if j==3 else .25 if j==4 else min(.36,src.step*.8)
            ticks=(base[0]+(j in [2,3])-(2 if j==4 else 0),base[1],base[2]+(2 if j>=2 else 0))
            move('player_'+school,['first','second','third','dash','air'][j],track,ticks,mode,grip,step,src.span,
                 min(src.lift,.16) if j!=4 else 0, src.roll if j!=4 else 0)
players()

def hinge(start,target,pole,a,b):
    delta=target-start;dist=np.clip(np.linalg.norm(delta),abs(a-b)+1e-4,a+b-.0001)
    forward=unit(delta)
    side=unit(pole-forward*np.dot(forward,pole))
    along=(a*a-b*b+dist*dist)/(2*dist)
    return start+forward*along+side*math.sqrt(max(0,a*a-along*along)),start+forward*dist

def orient(bone,local,target):
    base=rot(rest[bone])
    return between(base@local,target)@base

def skeleton(motion,p,index):
    t=index/8
    amt=(0,.43,.66,.87,1,.98,.79,.39,0)[index]
    charge=(0,1,.87,.47,.12,0,0,0,0)[index]
    # High sweeps are driven by hips, while the gaze continues to track the opponent.
    x,y,z,az,el,roll,yaw,dip,pitch,bank=p
    stab=motion.support
    hop=motion.lift*(0,.02,.3,.84,1,.75,.23,0,0)[index]
    advance=motion.step*(0,.02,.08,.52,.88,1,1,1,1)[index]
    twist=motion.roll*(0,.12,.44,.90,1,1.04,1.06,1.02,1)[index]
    # A full whirl must pass through the back view. Avoid a >180 degree interpolation.
    if motion.roll and index==2:twist=motion.roll*.54
    yaww=yaw+twist
    skew=motion.span*(.15*math.sin(deg(yaw))-.08*charge)
    origin=v(skew,.764-dip*.01+hop,-advance)
    body=mat(ry(yaw*.41+twist)@rz(bank*.3),origin)
    mats={'Root':body}
    mats['Torso']=mat(ry(twist+yaw*.72)@rz(bank*.5)@rx(-pitch*.52),at(body,pos(bind['Torso'])))
    mats['Chest']=mat(ry(yaww)@rz(bank)@rx(-pitch),at(mats['Torso'],pos(bind['Chest'])))
    mats['Head']=mat(ry(twist+yaw*.18)@rz(bank*.21)@rx(-pitch*.16),at(mats['Chest'],pos(bind['Head'])))
    # A pole slides through the guiding hand. The second axe has its own travel phase.
    spin=ry(twist)
    hand=spin@v(x,y,z)*.01
    tip=spin@ry(-az)@rx(el)@rz(roll)
    axis=-tip[:,2]
    off=v(-.39-.25*amt,-.31+.13*charge,-.27+.38*amt)
    if stab=='shaft':off=spin.T@(hand+axis*.415)
    elif stab=='sleeve':off=v(-.37-.39*amt,.06-.23*amt,-.34+.47*amt)
    elif stab=='wound':off=v(-.16,-.31,-.23)
    elif stab=='seal':off=v(-.08-.28*amt,.04-.18*amt,-.38)
    elif stab=='mirror':off=spin.T@hand*v(-1,1,1)
    elif stab=='harp':off=v(-.34+.22*amt,-.08-.08*charge,-.44)
    elif stab=='guard':off=v(-.18-.14*amt,-.08,-.39+.1*charge)
    elif stab=='lash':off=v(-.29,-.24,-.3+.13*amt)
    elif stab=='pommel':off=spin.T@(hand-axis*.14)+v(-.055,-.02,.02)
    elif stab=='empty':off=v(-.38+.19*amt,-.12-.31*amt,-.14)
    elif stab=='bow':off=v(-.30,-.08-.11*charge,-.44+.22*amt)
    elif stab=='axe':off=v(-.44-.12*charge,.25-.54*amt,-.04+.23*amt)
    off=spin@off
    left_tip=spin@ry(32+50*amt)@rx(54-67*amt)@rz(-38)
    if stab=='mirror':
        mirror=np.diag([-1,1,1]);left_tip=mirror@tip@mirror
    elif stab=='shaft' or stab=='pommel':left_tip=tip
    if motion.mode in ('left','axe_left'):
        reflect=np.diag([-1,1,1])
        for n in ('Root','Torso','Chest','Head'):
            mats[n]=mat(reflect@rot(mats[n])@reflect,reflect@pos(mats[n]))
        hand,off=reflect@off,reflect@hand
        tip,left_tip=reflect@left_tip@reflect,reflect@tip@reflect
        origin=pos(mats['Root'])
    for suffix,side,target,blade in [('_R',1,hand,tip),('_L',-1,off,left_tip)]:
        shoulder,arm,fore,tool=['Shoulder'+suffix,'Arm'+suffix,'Hand'+suffix,'Tool'+suffix]
        mats[shoulder]=mats['Chest']@bind[shoulder]
        sh=at(mats[shoulder],pos(bind[arm]))
        # Per-arm two bone IK. Both forearms retain their real rest lengths.
        goal=origin+v(0,.63,0)+target
        elbow,wrist=hinge(sh,goal,spin@v(side*.66,-.92,.74),np.linalg.norm(pos(bind[fore])),np.linalg.norm(pos(bind[tool])))
        mats[arm]=mat(orient(arm,pos(bind[fore]),elbow-sh),sh)
        mats[fore]=mat(orient(fore,pos(bind[tool]),wrist-elbow),elbow)
        mats[tool]=mat(blade,wrist)
        thigh,shin='Thigh'+suffix,'Leg'+suffix
        hip=at(mats['Root'],pos(bind[thigh]))
        lead=side*(-1 if motion.mode in ('left','axe_left') else 1)
        # The back heel stays planted through the load and follows the drive.
        step=advance*(.22 if lead<0 and index<6 else 1)
        foot=spin@v(side*(.12+motion.span*.26*(amt+charge*.46)),0,-lead*(.045+motion.span*.35*amt))
        foot+=v(0,.011+max(0,hop)*(.95 if lead>0 else .44),-step)
        if motion.lift and lead>0:foot[1]+=hop*.64
        knee,foot=hinge(hip,foot,spin@v(side*.29,0,-1),np.linalg.norm(pos(bind[shin])),.375)
        mats[thigh]=mat(orient(thigh,pos(bind[shin]),knee-hip),hip)
        mats[shin]=mat(orient(shin,v(0,.375,0),foot-knee),knee)
    local={}
    for n in parents:
        if n not in mats:continue
        parent=parents[n]
        xform=(np.linalg.inv(mats[parent]) if parent else mat(rx(90)))@mats[n]
        if abs(np.linalg.det(rot(xform))-1)>.002:raise ValueError((motion.id,n,index))
        local[n]=[float(k) if k!=0 else 0 for k in np.round(xform,6).flatten()]
    return local,mats

def bake(motion):
    frames=motion.frames()
    path=OUT/(motion.id+'.json')
    cache=[skeleton(motion,p,i) for i,(_,p) in enumerate(frames)]
    times=[s for s,p in frames]
    assert all(a<b for a,b in zip(times,times[1:]))
    clip={'animation':[dict(name=bone,time=times,transform=[f[0][bone] for f in cache]) for bone in cache[0][0]]}
    path.parent.mkdir(exist_ok=True,parents=True)
    path.write_text(json.dumps(clip,separators=(',',':')),encoding='utf8')
    joint='Tool_L' if motion.mode in ('left','axe_left') else 'Tool_R'
    m=cache[4][1][joint]
    wrist=pos(m)-pos(cache[4][1]['Root'])
    assert -m[2,2]<-.65 and wrist[2]<-.19,(motion.id,wrist,-m[:,2])
    return [motion.owner,motion.label,*motion.ticks,motion.mode,motion.support]

def build():
    samples=book[:5] if '--five' in sys.argv else book
    assert len(set(m.id for m in samples))==len(samples)
    rows=[bake(m) for m in samples]
    MANIFEST.parent.mkdir(exist_ok=True,parents=True)
    with MANIFEST.open('w',encoding='ascii',newline='') as f:
        csv.writer(f,delimiter='\t',lineterminator='\n').writerows(rows)
    print('Baked',len(rows),'attacks across',len(set(r[0] for r in rows)),'schools')
if __name__=='__main__':
    build()
    if '--five' not in sys.argv:
        import bake_seven
        bake_seven.build()
        import white_blows
        white_blows.build()
