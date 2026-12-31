"""武艺令 | All artwork is drawn here, offline, using geometry and deterministic ink washes.
Run from the project root: python src/tools/wuyi_silk.py --proof DIR, then --write --proof DIR.
Pillow + NumPy, optional CJK font via WUYI_FONT for the external contact sheet only.
"""
from pathlib import Path as P
from PIL import Image as I, ImageDraw as D, ImageFilter, ImageColor, ImageFont
from math import *
import json,re,os,argparse,random,hashlib
import numpy as np

ROOT=P(__file__).resolve().parents[2]
SRC=ROOT/'src/main'
TEX=SRC/'resources/assets/guoman/textures'
GUI=TEX/'gui/wuyi'
META=json.loads((SRC/'resources/data/guoman/qixia/arts.json').read_text(encoding='utf-8-sig'))
ARTS=META['skills']
schools={'虹猫':('390f1b','b9301d','ff8022','ffda60'),'蓝兔':('091f41','1d65b7','2adcf5','dbffff'),
'莎丽':('2c113e','84308f','ed69d1','ffdbfc'),'大奔':('301923','b05615','ffaf1c','fffb6a'),
'跳跳':('0c2540','1b6388','36bcff','b8f7ff'),'逗逗':('0a3437','117960','41e59c','dcffa9'),
'达达':('062339','0e706d','22d4bb','ccffe5'),'黑心虎':('190f27','48205b','b742c3','f59bff'),
'黑小虎':('141038','4d2a9c','8660ff','ffa8ee'),'猪无戒':('272027','76711b','caca39','fff898'),
'牛旋风':('2e1919','8e392a','f58742','ffe199'),'马三娘':('24112b','751035','e73462','ffb8ec'),
'七侠':('152a47','466597','ed9b3c','fff3b7')}
techsrc=(SRC/'java/com/guoman/dimension/volumes/qixia/QixiaTechnique.java').read_text(encoding='utf-8')
names={'hongmao':'虹猫','lantu':'蓝兔','shali':'莎丽','daben':'大奔','tiaotiao':'跳跳','doudou':'逗逗','dada':'达达'}
for tag,name in re.findall(r'\(QixiaIdentity\.\w+, "(\w+_(?:adv|core|ult))", "([^"]+)"',techsrc):
    ARTS.append(dict(id=tag,name=name,owner=names[tag.split('_')[0]],category='SWORD'))
def rgb(k):return tuple(bytes.fromhex(k)) if isinstance(k,str) else k
def mix(a,b,t):return tuple(int(u+(v-u)*max(0,min(1,t))) for u,v in zip(rgb(a),rgb(b)))
def color(x,a):return (*rgb(x)[:3],int(a))
def poly(cx,cy,r,n=8,phase=0):
    return [(cx+cos(i*tau/n+phase)*r,cy+sin(i*tau/n+phase)*r) for i in range(n)]
def bez(*q):
    if len(q)==3:return [tuple((1-t)**2*a+2*t*(1-t)*b+t*t*c for a,b,c in zip(*q))for t in (i/30 for i in range(31))]
    return [tuple((1-t)**3*a+3*t*(1-t)**2*b+3*t*t*(1-t)*c+t**3*d for a,b,c,d in zip(*q))for t in (i/38 for i in range(39))]
class Board:
    def __init__(self,w,h,s=4):
        self.im=I.new('RGBA',(w*s,h*s)); self.g=D.Draw(self.im); self.s=s
    def pt(self,x):return tuple(round(i*self.s)for i in x)
    def line(self,path,k,w=1):
        self.g.line([self.pt(p)for p in path],rgb(k),max(1,round(w*self.s)),joint='curve')
    def shape(self,path,k,ink=None,w=.9):
        self.g.polygon([self.pt(p)for p in path],rgb(k))
        if ink:self.line(path+[path[0]],ink,w)
    def dot(self,x,y,r,k,r2=None):
        j=r if r2 is None else r2
        self.g.ellipse(self.pt((x-r,y-j,x+r,y+j)),rgb(k))
    def rect(self,x,y,r,b,k):
        self.g.rectangle(self.pt((x,y,r,b)),fill=rgb(k))
    def done(self):
        return self.im.resize((self.im.width//self.s,self.im.height//self.s),I.Resampling.LANCZOS)
def token():
    b=Board(64,64); f,l,c=b.shape,b.line,b.dot
    dk='341c20';ink='142733';gold='e89333';sun='ffde81';ivory='fff8c9';jade='108774';glint='6bffcd'
    for x,y in [(28,44),(36,44),(32,46)]:
        c(x,y,2.7,dk);c(x,y,1.7,gold)
        f([(x-2,y+1),(x+2,y+1),(x+3,y+13),(x+1,y+12),(x,y+15),(x-2,y+12),(x-3,y+14)],'ac1628',dk,1.5)
        l([(x-.6,y+3),(x-.9,y+11)],'ff5531',1.35);l([(x-2,y+4),(x+2,y+4)],sun,1.9)
    for r,k in [(7,dk),(5.5,gold),(4.2,ivory),(3,'92391b'),(2,(0,0,0,0))]:c(32,8,r,k)
    for w,y,k in [(19,20,dk),(17.6,18.5,gold),(16.6,17.5,sun),(15.1,16,dk),(13.8,15,jade),(12,13,glint),(11,12,'153948')]:
        f([(32,27-y),(32+w,27-y*.53),(32+w,27+y*.5),(32,27+y),(32-w,27+y*.5),(32-w,27-y*.53)],k)
    for s in [-1,1]:
        for j in [-1,1]:
            l([(32+s*9,27+j*13),(32+s*18,27+j*8),(32+s*18,27+j*3),(32+s*14,27+j*3),(32+s*14,27+j*6)],sun,2.6)
    f([(32,15),(35,21),(33,30),(31,30),(29,21)],ivory)
    f([(32,15),(35,21),(33,30),(32,30)],gold)
    l([(32,31),(32,37)],gold,3)
    l([(23,26),(25,30),(32,31),(39,30),(41,26)],sun,2.3)
    c(32,31,3.6,dk);c(32,31,2.5,'fa3225');c(31.4,30,1.25,ivory)
    return b.done()

def crest(a,kind):
    rng=random.Random(a['id'])
    name=a['owner'].split('/')[0]
    night,base,tone,hi=schools.get(name,schools['七侠'])
    gold='ecac4d'; milk='ffffe2'; shine='fff0aa'; dk='1a161f'
    b=Board(64,64); f,l,c=b.shape,b.line,b.dot
    heart='PASSIVE' in a['category']
    def border(r):
        if heart:return poly(32,32,r,52)
        cut=r*.29
        return [(32-r,32-r+cut),(32-r+cut,32-r),(32+r-cut,32-r),(32+r,32-r+cut),(32+r,32+r-cut),(32+r-cut,32+r),(32-r+cut,32+r),(32-r,32+r-cut)]
    for r,k in [(31.7,dk),(30.3,'a9652e'),(29.6,shine),(28.2,'654022'),(27,night)]:
        f(border(r),k)
    for j in range(46):
        r=26.4-j*.46;c(32,32,r,mix(night,base,.05+j/55))
    def star(x,y,r,k):
        f([(x,y-r),(x+.23*r,y-.18*r),(x+.86*r,y),(x+.2*r,y+.16*r),(x,y+r),(x-.23*r,y+.18*r),(x-.81*r,y),(x-.2*r,y-.2*r)],k)
    def unit(t):return np.array([cos(t),sin(t)])
    def arc(x,y,r,start,stop,w,k,twist=0):
        u=np.linspace(0,1,56);t=np.radians(start+(stop-start)*u);rr=r+twist*(u-.5)
        grow=np.sin(u*pi)**.8*w; p=np.array([x,y]); d=np.c_[np.cos(t),np.sin(t)]
        f(list(p+d*rr[:,None])+list((p+d*(rr-grow)[:,None])[::-1]),k)
    def leaf(x,y,w,h,angle,k=hi,under=None):
        p=np.array([x,y]);a=unit(radians(angle));n=unit(radians(angle-90))
        tip=p+a*h
        f(bez(p,p+a*h*.34+n*w,tip)+bez(tip,p+a*h*.55-n*w,p),k,under,.9)
        f(bez(p,p+a*h*.34+n*w,tip)+[p],mix(k,night,.32))
    def blade(x,y,size,theta):
        v=unit(radians(theta));n=unit(radians(theta+90));p=np.array([x,y])
        def points(*coords):return [p+size*(v*h+n*w) for w,h in coords]
        f(points((-2,-12),(2,-12),(1.4,2),(-1.4,2)),gold,dk,1.35)
        f(points((-3,2),(-2.4,27),(0,35),(2.4,27),(3,2)),milk,night,1.55)
        f(points((0,2),(0,34),(2.4,26),(3,2)),tone)
        l(points((0,4),(0,20)),hi,1)
        f(points((-9,4),(-7,-1),(0,-2),(7,-1),(9,4),(0,1)),shine,dk,1.2)
        c(x,y,3.2*size,'cc6627');c(x,y,1.8*size,milk)
    for i in range(9):
        a0=rng.randrange(360);arc(32,32,rng.uniform(18,25),a0,a0+rng.choice([-1,1])*rng.randrange(50,180),rng.uniform(.6,2.6),mix(base,tone,rng.uniform(.06,.47)),rng.uniform(-4,5))
    for _ in range(24):
        a0=rng.random()*tau;radius=rng.uniform(15,25)
        x,y=32+radius*cos(a0),32+radius*sin(a0)
        c(x,y,rng.uniform(.2,.85),mix(tone,hi,rng.random()))
    def whirl(flow=1):
        for j in range(3):
            r=22-j*6
            arc(32,32,r,128*flow+j*56,420*flow+j*56,8-j,tone,-7)
            arc(32,32,r,114*flow+j*56,323*flow+j*56,3,hi,-6)
            arc(32,32,r-3,132*flow+j*56,317*flow+j*56,1.4,milk,-6)
        star(32,32,6,milk)
    if kind=='soar':
        for i in range(3):
            arc(30+6*i,35,16-i,100,296,4,tone,6)
        blade(35,36,.7,-71);star(17,23,5,hi);star(36,28,4,milk)
    elif kind=='glacier':
        for i in range(5):
            x=13+9.4*i;y=20-2.5*(2-abs(i-2));h=22+6*(2-abs(i-2))
            f([(x,y),(x+4,y+7),(x+1,y+h),(x-4,y+8)],tone,hi,1.5)
            f([(x,y),(x+4,y+7),(x+1,y+h)],milk)
        for x,y in [(15,47),(47,42),(32,23)]: star(x,y,5,hi)
    elif kind=='icegate':
        for k in range(2):
            l([(13,40-k*2),(24,46-k*2),(38,46-k*2),(50,40-k*2)],tone,2.5)
        for j in range(3):
            x=20+12*j
            leaf(x,40,9,20+j%2*9,-90,hi)
            l([(x-2,29),(x,22),(x+2,29)],milk,1.5)
        star(16,19,4,milk);star(47,33,5,milk)
    elif kind=='thread':
        for i in range(2):
            arc(32,32,13+8*i,92+124*i,404+124*i,4,hi,-3)
        blade(24,39,.8,-43);star(18,22,6,milk)
    elif kind=='lantern':
        c(32,32,16,tone);c(32,32,13,night)
        f([(32,9),(48,32),(32,55),(16,32)],hi)
        f([(32,13),(45,32),(32,50),(19,32)],base)
        star(32,32,15,milk)
    elif kind=='lilac':
        l(bez((14,48),(22,38),(39,22)),hi,2)
        for x,y,k in [(36,23,12),(23,34,8),(44,40,7)]:
            for z in range(5):leaf(x,y,k*.76,k,z*72-26,hi)
            c(x,y,k*.22,milk)
        leaf(27,34,8,16,6,tone)
    elif kind=='shatter':
        for j in range(8):
            a=unit(j*pi/4);hub=np.array([32,32])
            f([hub+a*6,hub+a*15+np.roll(a,1)*2,hub+a*(22 if j%2 else 25),hub+a*15-np.roll(a,1)*2],hi)
        l([(11,44),(23,40),(28,48),(35,38),(45,47),(54,44)],milk,2)
        star(32,31,9,milk)
    elif kind=='flowerRain':
        for x,y,k in [(17,22,5),(32,16,6),(48,23,5),(35,36,6),(19,42,5)]:
            leaf(x,y-1,4,12,116,tone)
            star(x,y,k,hi)
        arc(32,34,20,9,174,4,hi,-3)
    elif kind=='breeze':
        for j in range(3):leaf(12+13*j,34+j*5,13,21,-52,hi)
        arc(30,28,21,45,163,4,tone)
        star(23,17,6,milk)
    elif kind=='thunder':
        for j in (0,1):
            x=14+18*j;y=16+7*j
            f([(x,y),(x+16,y),(x+7,y+12),(x+15,y+11),(x-3,y+30),(x+3,y+15),(x-3,y+15)],hi,night,1)
        star(38,16,6,milk)
    elif kind=='gust':
        for j in range(4):arc(31,20+j*8,22-j*4,10,188,4,hi if j%2 else tone,-4)
        star(20,18,6,milk)
    elif kind=='inferno':
        for h in range(3):
            arc(32,31+8*h,23-4*h,147,351,7-h,tone,12)
            arc(32,31+8*h,23-4*h,166,310,3,hi,12)
        for n,(x,y) in enumerate([(24,16),(34,9),(44,22)]):
            q=bez((x,y),(x+1,y+9),(x-10,y+11),(x-7,36))+bez((x-7,36),(x+6,43),(x+10,33),(x,y))
            f(q,mix(tone,hi,.16*n));leaf(x,38,6,31-y,-98,hi)
        arc(32,34,24,320,538,9,hi,13);arc(32,33,23,320,513,4,milk,13)
        arc(32,42,17,341,540,5,tone,10);arc(32,42,17,360,524,2.4,hi,10)
        star(36,28,9,milk)
    elif kind=='lotus':
        arc(32,38,23,0,177,4,tone,1);arc(32,41,21,-17,173,2,milk,-1)
        for j,t in enumerate([-159,-21,-129,-51,-90,-155,-25,-119,-61,-90]):
            leaf(32,45,11 if j<5 else 9,(27+(j==4)*8) if j<5 else 19,t,hi if j%3==0 else mix(tone,milk,.5),base)
        star(32,36,9,milk);star(19,16,4,hi);star(45,20,3,hi)
    elif kind=='voltage':
        for i in range(3):arc(32,33,19+2*i,175+i*113,326+i*113,3,tone,6)
        f([(34,10),(48,9),(33,28),(47,26),(19,56),(29,36),(16,37)],hi,night,1.8)
        f([(34,10),(39,10),(26,32),(44,27),(19,56),(29,36),(16,37)],milk)
        l([(11,25),(19,17),(17,24),(25,16)],hi,1.5);star(45,44,6,milk)
    elif kind=='lotuswerk':
        for j in range(7):
            ang=360*j/7-42;pp=np.array([32,32])+unit(radians(ang+55))*6
            leaf(*pp,11,19,ang,mix(hi,tone,j/8),base)
        star(32,32,12,milk);c(32,32,3,shine);star(42,12,4,milk)
    elif kind=='palm':
        for j in range(5):arc(32,33,25-j*1.5,j*72,j*72+122,4.5,tone,-6)
        palm=[(23,50),(24,44),(16,35),(14,27),(17,26),(23,32),(20,18),(22,16),(26,26),(26,13),(29,12),(31,25),(33,10),(36,11),(36,25),(41,14),(44,16),(41,31),(45,25),(48,27),(44,40),(39,44),(40,50)]
        f(palm,night,hi,2)
        l([(21,34),(29,33),(32,38),(41,29)],tone,1.4);star(32,34,8,milk)
    elif kind=='yin':
        c(32,32,21,hi);c(32,32,19,base)
        f([(32,32)]+[(32+cos(t)*19,32+sin(t)*19) for t in np.linspace(pi/2,pi*1.5,70)],milk)
        for j,k,fg in [(-1,milk,night),(1,base,milk)]:
            c(32,32+9*j,9.5,k);c(32,32+9*j,3,fg)
        for i in range(8):
            a=i*45+7;arc(32,32,25,a,a+33,2.8,tone)
    elif kind=='seal':
        arc(32,32,25,53,357,4,tone,2)
        f([(15,18),(34,9),(50,18),(45,41),(28,55),(15,39)],base,hi,2.4)
        f([(21,22),(33,15),(44,22),(38,37),(29,48),(28,34),(17,31),(28,26)],hi,night,1.5)
        star(32,29,12,milk)
    elif kind in ('snow','sun','pulse','flower','frost'):
        n=dict(snow=6,sun=12,pulse=5,flower=8,frost=9)[kind]
        for j in range(n):
            theta=-pi/2+tau*j/n;u=unit(theta);v=unit(theta+pi/2);p=np.array([32,32])
            if kind=='snow':
                l([p,p+u*23],milk,2)
                for offset in [8,14]:
                    l([p+u*(offset+5)+v*5,p+u*offset,p+u*(offset+5)-v*5],hi,1.8)
            elif kind=='frost':
                f([p+u*4-v*4,p+u*(17+j%2*7),p+u*4+v*4],hi,base)
                f([p+u*4,p+u*(17+j%2*7),p+u*4+v*4],tone)
            else:leaf(*(p+u*(8 if n==12 else 4)),(5 if n==12 else 11),16+j%2*3,degrees(theta),hi if j%2==0 else tone,base)
        c(32,32,9,hi);c(32,32,6,tone);star(32,32,10,milk)
    elif kind in ('fan','three','many','duo','rainbow'):
        count=dict(fan=5,three=3,many=7,duo=2,rainbow=7)[kind]
        for j in range(count):
            theta=-155+j*130/(count-1)
            rr=np.array([32,43])+unit(radians(theta))*2
            blade(*rr,.75+.18*sin(j*pi/(count-1)),theta)
        star(32,41,7,milk)
        if kind=='rainbow':
            for j,col in enumerate(['ff402a','ff9320','ffdf27','91e643','46ece0','2cbfff','bb59fd']):
                arc(32,34,22-j,186,353,1.6,col)
    elif kind in ('vortex','spiral','wind','crosswind','sweep'):
        whirl(-1 if kind in ('spiral','wind')else 1)
        if kind=='wind':leaf(32,38,11,25,-50,milk,night)
        elif kind=='crosswind':blade(22,41,.96,-47)
        elif kind=='sweep':
            arc(32,34,23,324,548,5,milk,7);l([(14,42),(46,25)],shine,2)
        elif kind=='spiral':c(32,32,6,night);c(32,32,3,hi)
    elif kind in ('tiger','talon'):
        for n in range(3 if kind=='talon' else 4):
            x=30+n*6;y=9+n*2
            f(bez((x,y),(x+1,y+13),(x-17,48),(x-24,47))+bez((x-24,47),(x-17,39),(x-3,20),(x,y)),hi,night,1.1)
            l(bez((x,y+6),(x-6,y+19),(x-17,42)),milk,1.9)
        if kind=='tiger':
            l([(15,18),(24,20),(25,26),(15,22)],tone,3);star(42,45,6,milk)
    elif kind in ('rain','needles','rainfall','arrows','stars','meteor'):
        flip=-1 if kind in ('stars','arrows') else 1
        n={'rain':4,'needles':3,'rainfall':7,'arrows':4,'stars':3,'meteor':1}[kind]
        for j in range(n):
            a=(j-(n-1)/2)*min(12,36/n)
            x=25+a;y=44+rng.uniform(-5,7)
            if n==1:x=21;y=42
            q=np.array([x,y]);w=8.5 if n==1 else 2.3
            f([q+(-w,-3),q+(18,-32),q+(w,-1),q+(-3,4)],tone,night,1.1)
            l([q+(13,-25),q],milk,2 if n<=3 else 1.3)
            if kind=='stars':star(x,y,6,hi)
            elif kind in ('rain','rainfall','meteor'):
                rad=3.2 if n!=1 else 8;c(x,y,rad,hi);c(x-1,y,rad*.5,milk)
        if flip==-1:b.im=b.im.transpose(I.Transpose.FLIP_TOP_BOTTOM)
    elif kind in ('arc','wave','flames','ocean','slash','blow'):
        n={'arc':1,'wave':2,'flames':4,'ocean':3,'slash':2,'blow':3}[kind]
        for i in range(n):
            j=i-(n-1)*.5;x=32+j*6;y=32+j*10
            p=bez((9,y+5),(22,y+14),(x,y-13),(53,y-5))
            f(p+bez((53,y-5),(42,y),(x,y+28),(9,y+5)),tone,base,1)
            l(p,milk if i==0 else hi,2.1)
        if kind in ('arc','slash','blow'):blade(21,42,1,-45 if kind!='slash' else -74)
        elif kind=='ocean':arc(30,25,15,20,319,6,hi,-6);star(44,13,6,milk)
        elif kind=='wave':leaf(32,29,9,19,-58,hi)
    elif kind in ('dragon','serpent','snake','phoenix'):
        if kind=='phoenix':
            for sign in (-1,1):
                for j in range(5):leaf(32,40-j*1.6,7,22+2*j,-90+sign*(89-14*j),mix(hi,tone,.15*j),night)
            leaf(32,49,8,29,-90,hi);star(32,32,7,milk)
        else:
            pts=bez((18,50),(58,49),(54,38),(30,33))+bez((30,33),(3,28),(22,12),(36,18))
            for col,w in [(night,10),(hi,8),(base,5)]:l(pts,col,w)
            if kind=='dragon':
                f([(34,16),(24,6),(37,12),(43,8),(42,17),(54,23),(39,26),(33,23)],hi,night,1.5)
                l(bez((48,22),(58,27),(52,37),(45,32)),tone,1.8)
            else:
                f([(31,19),(36,11),(47,15),(50,23),(37,24)],hi,night,1.5);l([(44,23),(49,31),(52,32)],tone,2)
            c(42,18,1.9,night)
            if kind=='snake':blade(18,44,.89,-58)
    elif kind in ('axe','hatchet','throwaxe','staff','whip','stick'):
        if kind in ('staff','stick'):
            if kind=='staff':
                for j in [1,2]:arc(32,32,14+j*4,14+75*j,290+75*j,4,hi)
            for tilt in ([-1,1]if kind=='stick' else [1]):
                v=np.array([.68,-.72*tilt]);p=np.array([32,32]);l([p-25*v,p+25*v],dk,8);l([p-25*v,p+25*v],gold,6);l([p-16*v,p+16*v],milk,3)
        elif kind=='whip':
            l(bez((13,49),(48,40),(3,31),(29,19))+bez((29,19),(43,10),(53,20),(45,34)),hi,3)
            for x,y in [(13,49),(45,34)]:
                f(poly(x,y,8),tone,hi,1.3);star(x,y,5,milk)
        else:
            arc(34,29,22,119,327,5,tone,8)
            if kind=='throwaxe':
                for i in range(3):l([(9+i*7,33+i*9),(30+i*7,24+i*6)],hi,2)
            l([(15,51),(44,15)],dk,6);l([(15,51),(44,15)],shine,3)
            f([(18,16),(28,8),(40,18),(48,17),(47,23),(54,35),(44,43),(41,32),(31,24),(20,20)],hi,night,1.6)
            f([(24,12),(39,20),(45,24),(49,38),(43,30),(31,21)],tone)
            if kind=='hatchet':arc(30,32,24,313,516,6,milk,3)
    elif kind in ('jar','poison','chest','heal'):
        if kind=='chest':
            f([(12,25),(19,16),(44,16),(52,25),(52,48),(12,48)],base,hi,2)
            l([(12,31),(52,31)],shine,2);l([(19,18),(19,46)],tone,2);l([(45,18),(45,46)],tone,2)
        else:
            f([(25,12),(39,12),(38,21),(48,35),(46,46),(37,52),(26,52),(18,44),(17,34),(26,22)],mix(night,base,.65),hi,1.7)
            l([(24,17),(40,17)],gold,4);c(32,38,11,tone)
        if kind=='poison':
            for i in [1,-1]:c(32+4*i,36,2,night)
            l([(25,44),(39,44)],night,3)
        else:
            l([(32,27),(32,44)],milk,5);l([(24,35),(40,35)],milk,5)
            if kind=='heal':star(20,16,6,hi)
    elif kind in ('qin','cloud','eye','frog','echo'):
        if kind=='qin':
            f([(10,34),(45,12),(53,30),(18,51)],base,hi,2)
            for j in range(4):l([(14+j*1.5,35+3*j),(45+j*1.5,16+3*j)],milk,1.3)
            star(22,18,6,milk);arc(41,40,10,250,426,4,tone)
        elif kind=='cloud':
            for x,y,r in [(19,33,8),(43,30,11),(30,26,13)]:
                c(x,y,r,tone);arc(x,y,r,137,351,3,hi)
            l([(12,36),(52,36)],milk,3)
            for i in range(3):l([(23+10*i,40),(19+10*i,50)],hi,2.4)
        elif kind=='frog':
            c(32,37,19,tone,13)
            for x in (21,43):
                c(x,24,9,hi);c(x,24,6,night);c(x-2,22,2,milk)
            l(bez((16,37),(32,33),(48,37)),night,2);arc(32,36,12,11,169,3,milk)
        elif kind=='echo':
            for j in range(3):arc(17+7*j,34,17+j*2,-66,58,5,hi)
            c(20,32,6,milk)
        else:
            f(bez((9,32),(30,9),(52,31))+bez((52,31),(30,57),(9,32)),hi)
            c(32,32,10,night);c(32,32,5,tone);star(34,31,5,milk)
    else:
        a0=rng.randrange(120,260)
        arc(32,32,21,a0,a0+246,5,tone,8)
        arc(32,32,23,a0-20,a0+157,2,hi,5)
        blade(22,43,1.1,-45+rng.uniform(-24,9));star(21,21,5,hi)
    return b.done()

# Per move art direction in the order of the original manual, followed by classical sword forms.
patterns = """
three rainbow sun pulse palm phoenix dragon slash eye seal sword sun inferno spiral duo
snow lotus stars wind needles arcs frost yin snowfall seal
lotuswerk flower frost crosswind arc cloud pulse
rainfall rain flower needles heal chest jar
voltage sun wave sweep echo sword duo staff
vortex leaf wind tornado wave ocean crosswind cloud sweep qin arrows spiral fan
dragon voltage slash phoenix meteor blade duo wind eye whip stars
rainbow sun
palm pulse vortex spiral meteor talon tiger duo eye cloud frog axe hatchet arc throwaxe snake many palm
cloud fan wave three needles lotus lotuswerk spiral ocean pulse voltage palm eye poison serpent
inferno snow blade heal staff wind leaf seal spiral frog axe snake
inferno blade flames snow blade frost lotuswerk wave three voltage slash sun crosswind arc sweep ocean rain heal vortex sweep wind
""".split()
def motif(i):
    variants={11:'phoenix',12:'lantern',15:'glacier',16:'phoenix',20:'thread',
              21:'icegate',23:'frost',24:'yin',25:'cloud',30:'pulse',33:'flowerRain',
              39:'thunder',40:'voltage',47:'gust',48:'breeze',49:'rain',50:'spiral',
              55:'blade',58:'echo',67:'breeze',91:'cloud',95:'stars',97:'lilac',99:'dragon',
              101:'sweep',106:'inferno',107:'lantern',109:'jar',110:'seal',111:'wing',
              114:'thread',115:'eye',116:'shatter',117:'lilac',123:'icegate',127:'meteor',
              129:'shatter',135:'lotus',138:'sweep'}
    variants.update({5:'soar',95:'flowerRain',109:'pulse',101:'gust',73:'shatter',106:'shatter',22:'pulse',31:'rainbow',107:'seal',111:'wind',123:'shatter',
                     124:'lotuswerk',137:'arc',20:'thread',96:'lotus'})
    return variants.get(i,patterns[i])
def font(px):
    for path in [os.getenv('WUYI_FONT',''),'C:/Windows/Fonts/msyh.ttc','/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc']:
        if P(path).is_file():return ImageFont.truetype(path,px)
    return ImageFont.load_default()
def render(proof,write):
    assert len(patterns)==len(ARTS),(len(patterns),len(ARTS))
    if write:GUI.mkdir(parents=True,exist_ok=True)
    order=sorted(range(len(ARTS)),key=lambda i:(list(schools).index(ARTS[i]['owner'].split('/')[0]) if ARTS[i]['owner'].split('/')[0]in schools else 12,i))
    w=12*121+48;h=120*((len(ARTS)+11)//12)+116
    out=I.new('RGB',(w,h),'#0d2329')
    d=D.Draw(out)
    d.text((36,18),'武 艺 令    /    招 式 与 心 法',font=font(32),fill='#efc881')
    d.text((w-36,41),'佩令七格    ·    方为招  圆为心法    /    合璧图记单列',font=font(18),fill='#bfd6c2',anchor='rm')
    d.line((36,82,w-36,82),fill='#af8545',width=1)
    face=font(17)
    for j,i in enumerate(order):
        a=ARTS[i];im=crest(a,motif(i))
        x,y=84+j%12*121,133+j//12*120
        out.paste(im,(x-32,y-32),im)
        if write:im.save(GUI/(a['id'].replace('.','_')+'.png'))
        title=a['name'].split('/')[0].split('（')[0].strip().split(' ')[-1]
        title={13:'火舞心法',10:'金光降魔',11:'凤凰涅槃',73:'黑心内劲',84:'三板斧',83:'蛤蟆神功'}.get(i,title)
        if i in (15,25,40,47,53,62):title+='·变'
        d.text((x,y+53),title[:6],font=face,fill='#dae6d8',anchor='mm')
    if write:token().save(TEX/'item/qixia_wuyi_ling.png')
    if proof:
        proof.mkdir(exist_ok=True,parents=True)
        out.save(proof/'武艺图谱.png',compress_level=6)
    print(len(ARTS),'marks,',len({motif(i) for i in order}),'motifs')
if __name__=='__main__':
    p=argparse.ArgumentParser()
    p.add_argument('--proof',type=P);p.add_argument('--write',action='store_true')
    args=p.parse_args()
    render(args.proof,args.write)
