"""Portrait overhaul. Start from a saved working rig, keep the joints and existing motions.
Run from project root: python src/tools/ensemble.py hongmao lantu shali tiaotiao dada
Or --all to rebuild the set. Requires Pillow, numpy. No reference artwork is embedded.
"""
from pathlib import Path
import csv, json, math, sys, re
from PIL import Image,ImageDraw,ImageOps
import numpy as np

BASE=Path(__file__).resolve().parent/'ensemble_base'
ASSETS=BASE.parents[1]/'main/resources/assets/guoman'
MOODS='idle talk friendly surprise alert fight hurt guard weak dead cast blink'.split()
FACES=('north','east','south','west','up','down')
PAIRS=((-1,'r'),(1,'l'))
def rgb(color,v=1,add=0):
    if isinstance(color,str):color=bytes.fromhex(color.lstrip('#'))
    return tuple(max(0,min(255,round(c*v+add))) for c in color[:3])+(255,)
def blend(x,y,k):
    return tuple(round(a*(1-k)+b*k) for a,b in zip(rgb(x),rgb(y)))
def rounded(x):return [round(float(v),4) for v in x]
def tile(w,h,col,axis,edge=1):
    im=Image.new('RGBA',(w,h));out=im.load()
    base=rgb(col,[1,.92,1.065,.811][axis])
    for y in range(h):
        for x in range(w):
            noise=(((x//2)*97+(y//2)*341+x*21+y*7)%43)/43-.5
            v=.995+(.055-(y+.5)/h*.124 if axis<2 else .0)+noise*.044
            if h>3 and w>2:
                if y==0:v+=.085*edge
                elif y==h-1:v-=.098*edge
                if x in (0,w-1):v-=.047*edge
            out[x,y]=rgb(base,v)
    return im
class Atelier:
    def __init__(self,k):
        self.k=k
        master='mo_jiao_bing' if k.startswith('mo_jiao_bing_') else k
        self.doc=json.loads((BASE/'rig'/f'{master}.json').read_text('utf-8-sig'))
        self.arr=self.doc['bones']
        self.bones={b['name']:b for b in self.arr}
        self.origin=-16 if k=='shali' else 16 if k=='tiaotiao' else 0
        img=Image.open(BASE/'textures/entity/qixia'/f'{k}.png').convert('RGBA')
        assert list(img.size)==self.doc['texture'],(k,img.size,self.doc['texture'])
        self.left=img.width+2;self.x=self.left;self.y=2;self.pool={}
        self.tex=Image.new("RGBA",(1024,max(512,img.height)),(0,0,0,0))
        self.tex.paste(img,(0,0));self.row=0;self.rim=0
        self.samples={}
    def bone(self,key):return self.arr[key] if isinstance(key,int) else self.bones[key]
    def cubes(self,key):return self.bone(key)['cubes']
    def empty(self,*idx):
        for j in idx:
            it=j if isinstance(j,range) else [j]
            for k in it:self.cubes(k).clear()
    def find(self,k,name):
        return next(c for c in self.cubes(k) if c.get('name','')==name)
    def remove(self,k,*names):
        cs=self.cubes(k);cs[:]=[c for c in cs if c.get('name')not in names]
    def slot(self,im):
        w,h=im.size
        if self.x+w+2>self.tex.width:
            self.x=self.left;self.y=self.row+3
        x,y=self.x,self.y
        if y+h+2>=self.tex.height:raise OverflowError((self.k,self.y))
        self.rim=max(self.rim,x+w);self.row=max(self.row,y+h);self.x+=w+3
        self.tex.paste(im,(x,y));self.tex.paste(im.crop((0,0,w,1)),(x,y-1));self.tex.paste(im.crop((0,h-1,w,h)),(x,y+h))
        self.tex.paste(im.crop((0,0,1,h)),(x-1,y));self.tex.paste(im.crop((w-1,0,w,h)),(x+w,y))
        return [x,y,x+w,y+h]
    def uv(self,col,axis,w,h):
        w=max(3,min(23,round(w*1.23)));h=max(3,min(26,round(h*1.23)))
        key=rgb(col),axis,w,h
        if key not in self.pool:self.pool[key]=self.slot(tile(w,h,col,axis))
        return self.pool[key]
    def dye(self,c,col,north=None,back=None):
        dims=[b-a for a,b in zip(c['min'],c['max'])]
        for face,(a,b),axis in zip(FACES,[(0,1),(2,1),(0,1),(2,1),(0,2),(0,2)],[0,1,0,1,2,3]):
            c['faces'][face]=self.uv(col,axis,dims[a],dims[b])
        if north:c['faces']['north']=self.slot(north)
        if back:c['faces']['south']=self.slot(back)
        return c
    def box(self,bone,tag,center,size,col,rot=(0,0,0),north=None,back=None):
        x,y,z=center;p=[x+self.origin,y,z]
        assert min(size)>0,(bone,tag,size)
        c={'name':tag,'min':rounded(v-l/2 for v,l in zip(p,size)),'max':rounded(v+l/2 for v,l in zip(p,size)),
           'pivot':rounded(p),'rot':rounded(rot),'faces':{}}
        self.cubes(bone).append(c)
        return self.dye(c,col,north,back)
    def overlay(self,c,faces):
        if isinstance(faces[0],Image.Image):
            faces=[self.slot(pic) for pic in faces]
        c['moods']=dict(zip(MOODS,faces));c['faces']['north']=faces[0]
        return c
    def shift(self,c,x=0,y=0,z=0):
        for k in ['min','max','pivot']:c[k]=rounded(t+d for t,d in zip(c[k],(x,y,z)))
        return c
    def stretch(self,c,sx=1,sy=1,sz=1,origin=None):
        if origin==None:origin=[(c['min'][j]+c['max'][j])/2 for j in range(3)]
        for k in ['min','max','pivot']:
            c[k]=rounded(o+(t-o)*d for t,d,o in zip(c[k],(sx,sy,sz),origin))
        return c
    def layers(self,head,tag,y,z,sections,col):
        out=[]
        for j,(w,b,t,d,*diff) in enumerate(sections):
            out.append(self.box(head,tag+str(j),(0,y+(b+t)/2,z+(diff[0] if diff else 0)),(w,t-b,d),col if len(diff)<2 else diff[1]))
        return out
    def costume(self,rules):
        for col,items in rules.items():
            for k in items:
                if isinstance(k,tuple):
                    b,*cs=k
                    for n in cs:self.dye(self.find(b,n) if isinstance(n,str) else self.cubes(b)[n],col)
                else:
                    for c in self.cubes(k):self.dye(c,col)
    def write(self):
        (ASSETS/'rig'/f'{self.k}.json').write_text(json.dumps(self.doc,ensure_ascii=False,separators=(',',':')),'utf8')
        self.tex.paste((255,255,255,255),(self.tex.width-3,self.tex.height-3,self.tex.width,self.tex.height))
        self.tex.save(ASSETS/'textures/entity/qixia'/f'{self.k}.png')
    def export(self):
        self.doc['texture']=list(self.tex.size)
        if self.rim<=510:
            self.tex=self.tex.crop((0,0,512,self.tex.height));self.doc['texture']=list(self.tex.size)
        self.write()
        return self

# A 48 by 40 face is mapped onto a stack of stepped solids, not a flat mask.
# Eye shapes are drawn once per expression, with distinct outlines, pupil placement and asymmetric marks.
def paint_face(kind,base,m):
    im=tile(48,40,base,0,.25)
    d=ImageDraw.Draw(im)
    def rect(box,c):d.rectangle(box,rgb(c))
    def dot(box,c):d.ellipse(box,rgb(c))
    def poly(pts,c):d.polygon(pts,rgb(c))
    def ln(pts,c,n=1):d.line(pts,rgb(c),n)
    ink='342136';shade='301824';white='fff7e4';eye='602c22'
    hard=m in ('cast','fight','guard','alert')
    soft=m in ('friendly','talk')
    pain=m in ('hurt','weak')
    shut=m in ('dead','blink','hurt')
    stunned=m=='surprise'
    for sign in (1,-1):
        # Left eye first, on the viewer's left. Positional marks mirror without mirrored highlights.
        def P(x):return x if sign==1 else 47-x
        def shape(points,c):poly([(P(x),y) for x,y in points],c)
        def oval(x,y,u,v,c):dot((min(P(x),P(u)),y,max(P(x),P(u)),v),c)
        def line(points,c,n=1):ln([(P(x),y) for x,y in points],c,n)
        def box(x,y,u,v,c):rect((min(P(x),P(u)),y,max(P(x),P(u)),v),c)
        if kind=='hongmao':
            shape([(0,21),(3,24),(6,25),(7,29),(1,32)],'ffac41')
            shape([(0,25),(6,28),(9,32),(1,33)],'ffcd68')
            shape([(21,0),(24,5),(21,10),(20,5),(18,2)],'d85a19')
            line([(21,2),(22,6),(21,7)],'ad461e')
        if kind in ('lantu','zi_tu_shi_nv'):
            mask='ffe4b6' if kind=='lantu' else 'fff2de'
            shape([(3,21),(4,15),(6,12),(10,10),(14,10),(17,12),(19,15),(21,20),(22,27),(23,32),(4,32),(4,27)],mask)
            shape([(4,20),(6,15),(9,12),(13,11),(16,13),(10,13)],'fff4d8')
            shape([(0,22),(4,25),(4,27),(1,29)],blend(mask,base,.67))
        if kind=='shali':
            shape([(0,22),(5,25),(12,27),(21,24),(24,24),(24,37),(1,37)],'fff1c9')
            shape([(5,25),(7,15),(11,12),(16,11),(20,15),(22,24)],'df5a98')
            shape([(2,11),(4,6),(7,5),(5,10)],'ffacd2')
        if kind=='tiaotiao':
            shape([(2,22),(3,16),(5,12),(10,10),(13,10),(17,14),(22,22),(24,30),(4,27)],'df7524')
            oval(5,12,17,23,'ed912d')
            shape([(2,24),(9,22),(23,21),(24,34),(3,34)],'dfb38c')
            shape([(0,14),(2,18),(1,25),(0,25)],'69412f')
        if kind=='dada':
            shape([(1,21),(3,16),(8,11),(13,11),(17,13),(20,17),(21,21),(17,24),(12,25),(3,23)],'2d2531')
            oval(5,13,15,21,'342838')
            shape([(3,16),(5,12),(10,11),(13,13),(6,14),(4,18)],'312938')
            line([(18,10),(20,12),(21,15)],'bf4b34',2)
            line([(19,10),(20,13)],'f7774a')
            shape([(0,20),(5,22),(9,25),(1,25)],'2b2130')
        paint_species(kind,base,m,sign,shape,oval,line,box)
        eye_detail(kind,m,sign,shape,oval,line,box)
    return im

def eye_detail(k,m,side,shape,oval,line,box):
    # outside, inside, upper lid, lower lid, iris, pupil, brow, emotion family
    a,b,t,h,ir,pup,col,mode=EYES[k]
    hard=m in ('cast','fight','guard','alert')
    soft=m in ('friendly','talk')
    pain=m in ('hurt','weak')
    shut=m in ('dead','blink','hurt')
    wide=m=='surprise'
    cat=mode in ('cat','girl','fox','squirrel')
    berry=k=='shali'
    lash=mode in ('girl','fox','squirrel')
    panda=mode=='panda'
    brow=mode not in ('masked','panda')
    fierce=mode in ('tiger','bull','hawk','masked','boar','fox','monkey')
    sl=0 if wide or soft else 5 if hard else 3 if fierce else 1 if cat else 0
    if m=='weak':sl=-4
    if m=='cast':sl=5
    # The upper lid moves, the pupil never slips past the sclera.
    t+=(-2 if wide else 3 if m=='weak' else -1 if hard else 0)
    t=max(8,t);h+=1 if wide else 0
    dark='301b23' if not lash else ('401f53'if k!='lantu'else '252250')
    mid=(a+b)//2
    if shut:
        y=h-4
        if pain:line([(a,y-4),(mid,y-1),(b,y+1),(mid,y+2),(a+1,y+4)],dark,2)
        else:line([(a,y-1),(mid-2,y+1),(mid+3,y+2),(b,y+1)],dark,2)
        if lash:line([(a-3,y-4),(a+3,y+1),(a,y-3)],dark,2)
        if panda:line([(a+2,y-2),(mid,y),(b,y)],'beb6c1')
    else:
        we=14
        def lid(x):
            s=(x-a)/(b-a)
            arch=1-math.sqrt(max(0,1-(s*2-1)**2))
            top=t+sl*s+(1.5 if fierce else 3.8)*arch
            bot=h-arch*(2.4 if fierce else 4)
            if m=='weak':top+=1
            if k=='shali':top+=1.2*s-.55
            if k=='lantu':top+=.85*s
            if k=='ma_sanniang':top-=2*(1-s)
            if mode=='panda':top+=.14+(1-s)*1.48
            if mode=='masked':top+=1
            if k=='zhu_wujie':top-=1.28*s
            if k=='niu_xuanfeng':top-=1.23*s
            return min(round(top),round(bot)-1),round(bot)
        # Eye corners and brows follow different lines in the close-up.
        x0=a+(b-a)*(.602 if hard else .64)
        if wide:x0-=1.4
        if k=='tiaotiao':x0=b-(5.66 if hard else 5.23)
        if k=='dada':x0=b-(4.19 if hard else 5.25)
        if berry:x0=b-(5.02 if hard else 4.88)
        if soft:x0-=.67
        if side<0:x0-=.23
        radius=3.83 if cat or k=='doudou'else 3.12
        if k in ('shali','dada','tiaotiao','hei_xinhu','zhu_wujie'):radius=3.05
        if k=='lantu':radius=4.27
        if k=='zhu_wujie':radius=2.48
        if k=='hei_xiaohu':radius=3.61;x0+=1.04
        if k=='shali':radius=3.38
        if k=='dada':radius=3.59
        if wide:radius*=.77
        ht=min((h-t)*.407,6.7)
        if hard:ht+=.4
        y0=h-ht-(1 if not hard else 0)
        if mode=='panda':y0=h-4.8;ht=4.6
        if hard or fierce:
            y0=max(y0,(h+lid(round(x0))[0])*.51)
        if m=='weak':y0+=2
        for x in range(a,b+1):
            top,bot=lid(x)
            line([(x,top),(x,bot)],'fffaf1')
            for y in range(top,bot+1):
                r=((x-x0)/radius)**2+((y-y0)/ht)**2
                color=None
                if y<=top+(2 if lash else 1):color='dfd3da' if lash else 'e3d9cb'
                if r<=1.05:color=dark if r>.72 else ir if y>=y0+ht*.2 else pup
                if r<=.46:color=pup
                if color:box(x,y,x,y,color)
            if hard or fierce or lash:
                line([(x,top-(1 if lash or fierce else 0)),(x,top)],dark)
            elif x!=b:box(x,top,x,top,dark)
            if x!=b or cat:box(x,bot,x,bot,dark)
        for x in [a,b]:
            lo,hi=lid(x);line([(x,lo),(x,hi)],dark)
        x1=round(x0-side*1.27);y1=max(round(y0-1.5),lid(x1)[0]+1)
        if y1<lid(x1)[1]-1:
            box(x1,y1,min(b-1,x1+1),y1+1,'fffffb')
        if not hard and cat and y0<h-3:box(round(x0+1),h-2,round(x0+1),h-2,'ffdac3')
        if lash:
            u=lid(a)[0]+(2 if k=='ma_sanniang' else 0)
            shape([(a+5,u-2),(a-1,u-3),(a-3,u-5),(a-2,u+1),(a+1,u+6),(a+3,u+1)],dark)
            shape([(a+1,u),(a+2,u-5),(a+4,u-1)],dark)
            if k in ('lantu','zi_tu_shi_nv'):shape([(a+4,u-2),(a+5,u-4),(a+6,u-2)],dark)
    if brow:
        y=t-2+int(sl*.26)
        if not brow or m=='dead':return
        width=1 if lash or mode in ('pup','monkey','hare') else 2 if mode=='cat' else 3
        if k in ('hei_xinhu','daben','niu_xuanfeng'):width=4
        if wide or pain:width=max(1,width-1)
        if wide or soft or m=='weak':
            line([(a+1,y+1),(mid-2,y-1),(mid+1,y-1),(b-1,y+1 if soft else y-1)],col,width)
        elif hard or fierce:
            rise=7 if hard else 5
            if k=='shali'and not hard:rise=4
            y=max(7,y-2)
            shape([(a-1,y-2),(a+4,y-1),(b,y+rise-width),(b+1,y+rise),(b-2,y+rise),(a+1,y+width-2)],col)
        else:
            line([(a+1,y),(mid-2,y-2),(mid+1,y-2),(b,y)],col,width)
    if berry and side<0:
        oval(8,24,9,25,'75203d')

EYES={
 'hongmao':(6,19,12,26,'854021','291a20','572522','cat'),
 'lantu':(5,20,15,26,'983637','450e24','2d2251','girl'),
 'shali':(5,20,12,24,'723058','361129','602046','squirrel'),
 'tiaotiao':(5,21,13,23,'752f13','311921','342027','monkey'),
 'dada':(5,19,11,22,'382831','190f1d','472d35','panda')
}
def paint_species(kind,base,m,s,shape,oval,line,box):
    if kind=='zhu_wujie':
        oval(1,18,13,29,'f8ab9a')
        line([(2,22),(7,26),(12,28)],'ba7066')
        line([(5,9),(7,7),(10,8)],'df927d')
    if kind=='niu_xuanfeng':
        shape([(1,19),(3,13),(5,7),(16,10),(21,17),(21,23),(17,26),(2,25)],'5f87c9')
        line([(4,20),(6,22),(14,24)],'31477d')
    if kind=='hei_xiaohu':
        shape([(0,11),(9,14),(0,15)],'ffda85')
        shape([(0,17),(7,19),(1,21)],'ffe694')
        shape([(0,23),(9,22),(20,24),(23,28),(24,36),(2,34)],'ffe59a')
    if kind=='ma_sanniang':
        shape([(17,0),(24,0),(24,28),(21,28),(19,16)],'774768')
        shape([(4,14),(11,8),(19,17),(20,22),(7,20)],'8e3c78')
        shape([(5,15),(10,10),(17,15),(11,14)],'b95188')
        line([(1,18),(5,20),(3,16)],'3c1633',1)
    if kind=='da_ben_ganniang':
        shape([(0,16),(4,14),(8,22),(6,30),(0,30)],'e4b18d')
        oval(4,22,11,24,'f5ac90')
        line([(4,14),(8,10),(14,9)],'89513c')
    extra_paint(kind,base,m,s,shape,oval,line,box)
def extra_paint(*unused):pass

def mouth(k,m,base,n=30,h=10):
    pic=tile(n,h,base,0,.12)
    d=ImageDraw.Draw(pic)
    ink=rgb('562435' if k!='dada' else '78312e')
    a=n//2;x=a+1 if k in ('shali','lantu') else a
    if m in ('talk','cast','surprise','hurt'):
        w={'cast':7,'surprise':3,'talk':4,'hurt':6}[m]
        d.ellipse((x-w,2,x+w,h-2),fill=rgb('8d221f'),outline=ink)
        if m!='surprise':d.arc((x-w+2,h//2,x+w-2,h-2),180,357,rgb('ff8786'),2)
        if m in ('cast','talk'):d.line((x-w+2,3,x+w-2,3),rgb('fff1cb'),1)
    elif m=='friendly':
        d.polygon([(a-9,2),(a-3,4),(a+3,4),(a+9,1),(a+5,6),(a,8),(a-6,6)],fill=rgb('9b2424'),outline=ink)
        d.line([(a-5,4),(a,5),(a+5,4)],rgb('fff3df'),2)
    elif m in ('guard','fight','weak'):
        if m=='fight' and k not in ('lantu','zi_tu_shi_nv','ma_sanniang'):
            d.polygon([(a-8,6),(a-3,3),(a+5,3),(a+8,6),(a+1,5)],fill=rgb('fff9ed'),outline=ink)
        else:d.line([(x-6,6),(x-3,4),(x+2,4),(x+5,5)],ink)
    elif m=='dead':d.line([(a-4,6),(a-1,5),(a+5,6)],ink)
    elif k=='zhu_wujie' and m=='idle':
        d.polygon([(6,4),(18,5),(26,2),(23,7),(14,8)],rgb('ffffe9'),ink)
    elif k in ('hei_xiaohu','ma_sanniang') and m=='idle':d.line([(x-7,3),(x-4,5),(x+5,5),(x+8,3)],ink)
    elif k=='hongmao' and m=='idle':d.line([(a-8,3),(a-6,5),(a,5),(a+6,3),(a+8,1)],ink)
    elif k in ('lantu','shali','zi_tu_shi_nv'):
        d.line([(x-4,3),(x-1,4),(x+2,4),(x+4,3)],ink)
        d.line([(x-1,5),(x+1,5)],rgb('d57070'))
    else:d.line([(x-6,5),(x-2,4),(x+2,4),(x+6,5)],ink)
    return pic

class Head:
    def __init__(self,work,head,y,w,h,z,base,lower,kind=None):
        self.a=work; self.j=head;self.y=y; self.w=w;self.h=h; self.z=z
        self.k=kind or work.k;self.main=base;self.lower=lower
        self.face=[work.slot(paint_face(self.k,base,m)) for m in MOODS]
    def plate(self,key,x0,y0,x1,y1,front,back,col=None,uv=True,part=None,rot=(0,0,0)):
        scale=self.w/48
        x=(24-(x1+x0)/2)*scale
        w=(x1-x0)*scale;h=(y1-y0)*self.h/40
        cy=self.y+self.h-(y1+y0)*self.h/80
        z=(front+back)/2
        c=self.a.box(part or self.j,key,(x,cy,z),(w,h,back-front),col or self.main,rot)
        if uv:self.a.overlay(c,[[u+x0,v+y0,u+x1,v+y1]for u,v,_,_ in self.face])
        return c
    def sculpt(self,chin=1,depth=1):
        z=self.z;back=abs(z)*.974*depth
        self.plate('temples',1,6,47,27,z,back*.91)
        self.plate('forehead',3,3,45,6,z+.68,back-.89)
        self.plate('crown',8,1,40,3,z+2.01,back-1.99)
        self.plate('whisker pads',2,27,46,33,z+.13,back*.873,blend(self.main,self.lower,.26))
        self.plate('jaw angles',5,33,43,37,z+.45,back*.644,self.lower,False)
        self.plate('chin',10,37,38,39,z+1.48,back*.41,self.lower,False)
        self.plate('occiput',5,10,43,28,back*.813,back+.42,self.main,False)
        for j in [0,45]:
            self.plate('side fur',j,11,j+3,25,z+1.22,back-1.29)
    def snout(self,span=15,t=27,thick=1.74,small=1,part=None,mouth_part=None):
        z=self.z-thick
        self.plate('cheek',24-span-3,t+1,27+span,35,z+.72,self.z+2.59,self.lower,False,part)
        self.plate('lip',24-span,t,24+span,36,z,self.z+1.42,self.lower,False,part)
        self.plate('chin line',25-span,36,23+span,38,z+.24,self.z+1.49,self.lower,False,part)
        self.plate('chin down',29-span,38,19+span,40,z+.83,self.z+1.82,self.lower,False,part)
        m=self.plate('expression',24-12*small,29,24+12*small,37,z-.121,z+.28,self.lower,False,mouth_part or part)
        self.a.overlay(m,[self.a.slot(mouth(self.k,k,self.lower))for k in MOODS])
        return self
    def nose(self,y=26,w=2.5,h=1.69,col='631e22',out=2.18,part=None,gleam=True):
        ny=self.y+self.h-y*self.h/40;z=self.z-out
        self.a.box(part or self.j,'nose bridge',(0,ny+.12*h,z+.34),(w,h*.72,1.32),col)
        self.a.box(part or self.j,'nose pad',(0,ny-h*.263,z+.12),(w*.712,h*.527,1.094),rgb(col,.84))
        if gleam:self.a.box(part or self.j,'nose shine',(.18*w,ny+h*.26,z-.343),(w*.305,h*.19,.161),blend(col,'ffe7bc',.59))
        return self
    def fluff(self,side,r,y,z,col,pitch=25):
        self.a.box(self.j,'cheek fringe',(side*r,y,z),(2.87,1.91,3.02),col,(8,-side*10,side*pitch))
        self.a.box(self.j,'cheek wisp',(side*(r+.85),y+(.81 if pitch>0 else -.81),z+.62),(2.45,1.046,2.682),rgb(col,.98),(9,-side*14,side*(pitch-7)))
    def roundear(self,part,x,y,z,w,h,d,col,inner=None,slant=0):
        j=part or self.j
        for u,v in ((.76,1.),(1.,.64)):
            self.a.box(j,'pinna',(x,y,z),(w*u,h*v,d*(1 if u==1 else .964)),col,(0,0,slant))
        if inner:
            self.a.box(j,'inner rim',(x,y-.11,z-d*.505),(w*.637,h*.49,.315),inner,(0,0,slant))
            self.a.box(j,'inner rim',(x,y+.01,z-d*.457),(w*.46,h*.737,.51),inner,(0,0,slant))
    def lock(self,key,x,y,z,size,angles,col):
        return self.a.box(self.j,key,(x,y,z),size,col,angles)
def ribbon(a,b,x,y,z,width,height,col,accent,angle):
    a.box(b,'sash twin',(x,y,z),(width,height,.7),col,(0,0,angle))
    a.box(b,'fine hem',(x,y,z-.39),(width*.77,height*.95,.26),accent,(0,0,angle))
def hong(a):
    a.empty(range(10,18),range(19,44),45,46,47,49,50,51)
    hd=Head(a,'head',39.25,20.83,17.41,-6.75,'f97714','ff9b28')
    hd.sculpt()
    hd.snout(14.45,26.94,1.54,1,'muzzle').nose(26.2,3.32,1.77,'562123',2.075,'muzzle')
    for s,j in PAIRS:
        b='ear_'+j
        # Pointed ears have a broad orange root and inset coral shell.
        for i,(dx,dy,w,h,depth) in enumerate(((6.54,54.62,6.17,3.97,4.94),(7.19,56.96,4.84,2.9,4.27),(7.81,58.5,3.19,1.82,3.54),(8.15,59.39,1.69,1.19,2.83))):
            a.box(b,'ear shell',(s*(dx+.45),dy,-.46+.12*i),(w,h,depth),'f48419',(0,0,6*s))
            if i in [1,2]:a.box(b,'coral inset',(s*(dx-.23),dy-.49,-.35+.12*i-depth/2),(w*.658,h+.45,.56),'cd4a29',(0,0,8*s))
        hd.fluff(s,9.19,43.2,-3.84,'f59021',-22)
        a.box('head','jaw flares',(9.09*s,43.19,-4.72),(2.62,.98,2.941),'ffbc42',(0,-s*9,-s*14))
        # Narrow bracer with piping and separated fabric cuff.
        arm="forearm_"+j
        for y in (24.64,26.88):a.box(arm,'copper piping',(s*7,y,0),(6.34,.45,6.994),'ffca64')
    a.box('head','main tuft',(1.44,55.56,-4.097),(4.94,4.105,4.785),'f37217',(-13,6,-31))
    a.box('head','swept tip',(-.345,57.46,-4.064),(3.066,1.718,3.661),'ff962b',(-14,3,22))
    a.box('head','lock',(-1.52,54.933,-4.821),(2.64,4.336,3.377),'f87618',(-19,0,-24))
    a.box('head','brow tuft',(-.362,54.177,-6.411),(2.49,4.342,1.861),'ee6814',(-9,0,26))
    a.box('head','brow tuft end',(-1.129,52.48,-6.64),(1.39,2.211,1.291),'f17813',(-8,0,23))
    # Match the white practice robe, umber piping, golden wrist bands and plain tail in the cut.
    a.costume({'fff6e1':[2,5,63,65,67,68,70,72,74,75,77,79],'b26d2f':[3,4,7,66,73,81],'f0ab42':[8]})
    a.stretch(a.cubes(3)[0],.42,1.,1.)
    a.shift(a.stretch(a.cubes(4)[0],.36,.691,1.),-.21,.89,.17)
    a.stretch(a.cubes(81)[0],.32,1.,1.)
    a.box(1,'sword sling' ,(0,32,4.2),(1.32,17.33,.55),'be803b',(0,0,-33))
    a.box(1,'inner fold',(1.09,32.28,-4.694),(.27,14.1,.206),'ffbd5c',(0,0,-30))
    a.box(1,'front binding',(3.7,28.609,-4.781),(.637,6.109,.303),'bc7c31')
    a.box(1,'silk knot',(1,25.599,-5.463),(2.081,1.913,.633),'88532e',(0,0,45))
    for i,b in enumerate(a.arr):
        if i>=96:
            for c in b['cubes']:a.dye(c,'ffa036' if i>=103 else 'f98819')
def rabbit_ears(hd,key,base,rim,pink,fold=False):
    a=hd.a
    if not fold:
        for s,suffix in PAIRS:
            j='ear_l' if s>0 else 'ear_r'
            a.empty(j)
            steps=[(4.419,43.968,.31,3.414,4.363,3.124,-21,4),(5.95,47.572,.588,4.63,4.998,3.587,-12,4),
                (6.522,51.093,.367,4.279,4.328,3.416,6,-6),(6.27,54.183,-.199,3.736,2.445,3.103,13,-17),
                (5.887,55.697,-.798,2.554,1.559,2.942,23,-21),(5.355,56.562,-1.433,1.427,.746,2.635,26,-24)]
            for i,(x,y,z,w,h,d,turn,tilt) in enumerate(steps):
                rot=(tilt,-s*5,turn*s)
                a.box(j,'ear sweep',(s*x,y,z),(w,h,d),base,rot)
                if i<5:
                    a.box(j,'ear flush',(s*(x-.141),y,z-d/2+.117),(w*.64,h-.11,.434),pink,rot)
                    a.box(j,'sunlit outline',(s*(x-w*.343),y+.089,z-d/2+.151),(.494,h*.914,.272),rim,rot)
    else:
        for s,j in PAIRS:
            x=s*4.17;y=38.56
            a.box(hd.j,'ear root',(x,y,.23),(2.871,5.679,3.563),base,(4,9*s,-27*s))
            for i,(dx,dy,r)in enumerate([(1.81,2.92,-49),(3.77,3.87,-81),(5.83,3.27,52),(6.98,1.47,13),(6.62,.077,-23),(5.21,-.693,-72),(4.094,.094,34)]):
                a.box(hd.j,'ear curl',(s*(4+dx),y+dy,-.35-.173*i),(2.3,2.676,2.351),base,(-7,0,r*s))
                a.box(hd.j,'ear curl pink',(s*(4+dx),y+dy,-1.54-.173*i),(1.18,2.716,.38),pink,(-7,0,r*s))
def lan(a):
    a.empty(3,range(4,17))
    hd=Head(a,'head',28.664,18.653,15.864,-6.02,'259abb','ffe5b6')
    hd.sculpt()
    hd.snout(14.5,26.9,1.48,.924).nose(26.34,2.78,1.636,'721e1e',1.84)
    for s,_ in PAIRS:hd.fluff(s,8.009,31.97,-3.792,'2899ba',-37)
    rabbit_ears(hd,a.k,'2297bb','6bdae2','ee958b')
    hd.lock('forelock',.839,43.086,-5.321,(5.396,4.319,4.848),(-17,-5,29),'32acd2')
    hd.lock('silk tip',-.934,44.82,-5.201,(3.428,1.919,2.89),(-12,0,38),'3cb7d4')
    hd.lock('forehead curl',.129,41.766,-6.13,(3.376,3.588,2.282),(-14,9,42),'29a4cc')
    hd.lock('crescent',2.338,44.11,-7.037,(1.977,.771,.712),(-5,3,27),'76d5dc')
    a.costume({'228165':[(1,0),(2,'tunic')],'1e3458':[(1,2,3)],'c3e5cd':[(2,2,3),(1,1)],
        '174442':[(2,4,6,8)],'f8eec9':[(2,5,7,9)]})
    a.box(1,'inner slit',(0,14.384,-3.996),(.56,3.952,.42),'edf1d5')
    for s,side in PAIRS:
        a.box(1,'split border',(s*.961,14.124,-3.947),(.54,4.33,.449),'bde6d7',(0,0,s*19))
        a.box('fore_'+side,'sleeve end',(s*7,17.847,0),(4.789,3.397,5.078),'192b4c')
        a.box('fore_'+side,'wrist band',(s*7,19.47,0),(4.842,.661,5.177),'6598a7')

def sha(a):
    a.empty(range(12,25))
    h=Head(a,11,28.626,17.918,14.77,-5.991,'db559c','ffe9bd')
    h.sculpt()
    h.snout(15.88,24.76,2.54,.91).nose(24.83,2.56,2.54,'32172d',3.65)
    # The beauty mark is on the anatomical left, below the outer lash and above the cheek ridge.
    a.box(11,'beauty mark',(-5.37,33.177,-8.603),(.673,.663,.386),'6a223d')
    for s,j in PAIRS:
        ear='ear' if s<0 else 'ear_2'
        for n,(w,h1,x,y) in enumerate([(4.05,3.313,5.93,41.27),(3.08,2.217,6.938,42.668),(1.821,1.398,7.33,43.627)]):
            a.box(ear,'squirrel ear',(s*x,y,-1.315+n*.32),(w,h1,3.021-n*.527),'df509c',(0,-s*13,-s*25))
        a.box(ear,'ear inset',(s*6.624,42.236,-2.837),(1.526,2.704,.528),'ffc0d4',(0,-s*8,-s*26))
        h.fluff(s,7.939,33.61,-3.739,'e764ae',29)
        h.lock('whisker',(s*8.811),34.418,-7.25,(2.87,.762,1.13),(0,0,24*s),'eb59a2')
        h.lock('whisker tip',s*10.26,34.64,-6.89,(1.541,.543,.864),(7,0,-19*s),'f576ae')
    h.lock('golden crest',-.348,42.019,-4.408,(7.248,3.505,5.077),(-2,8,-8),'ffd76a')
    h.lock('curled fringe',-1.115,40.913,-6.267,(4.437,2.606,3.052),(-10,-13,-24),'ffdf78')
    h.lock('widows peak',-2.676,40.161,-6.97,(1.977,1.778,1.49),(-9,0,-34),'ffcf55')
    h.lock('forelock highlight',.57,43.47,-5.025,(4.561,1.024,2.873),(-11,4,-4),'ffed94')
    a.costume({'4eabbc':[2,7],'8b5c9d':[3],'f6d18b':[10],'ffd671':[96],'e562a6':[97]})
    # Ascending S curve. Preserve hinges but increase the upper sweep, round over the square tip.
    for i in [90,92,93,95]:
        for c in a.cubes(i):
            a.dye(c,'ffda69' if c.get('name')=='stripe' else 'dd5095')
            if i==95:a.shift(c,0,1.12,0)
    a.box(93,'tail rear gold',(0,19,19.518),(4.928,13.261,.544),'ffdc71')
    a.box(95,'tail upper gold',(0,26.005,20.098),(4.277,6.736,.383),'ffdc71')
    a.box(95,'tail bend',(0,29.376,15.676),(9.276,4.227,7.282),'ea66ad',(18,0,0))
    a.box(95,'tail beam',(0,30.641,17.825),(4.662,4.163,4.513),'ffdc71',(21,0,0))
    a.box(97,'tail point',(0,32.054,12.574),(6.418,2.29,4.859),'e261a5',(-14,0,0))
    for s in (-1,1):
        a.box(93,'tail ridge',(s*6.491,20.211,14.722),(1.863,9.833,6.652),'dd519b')
        a.box(95,'tail ribbon',(s*5.416,25.671,16.241),(1.478,6.71,4.151),'f576b5')
    a.box(6,'apricot edge',(2.19,24.314,-4.312),(.88,9.22,.491),'f1d694',(0,0,31))
def hop(a):
    a.empty(range(14,29))
    h=Head(a,13,28.284,16.313,14.026,-5.729,'816046','d5a77f')
    h.sculpt()
    # The orange patches meet across a long raised snout.
    h.snout(16.451,23.25,3.146,1.07).nose(23.44,4.896,2.42,'962428',4.11)
    for s,j in PAIRS:
        e='ear' if s<0 else 'ear_2'
        h.roundear(e,s*8.363,34.831,-.819,5.278,5.704,3.534,'c59970','9d6749',s*8)
        h.fluff(s,7.791,32.989,-2.751,'71513f',-21)
        a.box(13,'ear tuft',(s*8.938,32.981,-2.906),(3.208,1.016,2.021),'846045',(0,0,13*s))
    h.lock('hat silk',0,41.342,-.29,(11.431,1.82,7.632),(0,0,0),'f0b73c')
    h.lock('Crown braid',0,41.157,-.193,(11.581,.392,7.733),(0,0,0),'ffdf6d')
    h.lock('hat body',0,43.41,-.15,(6.491,4.415,6.127),(0,0,0),'e88111')
    h.lock('arched crest',0,45.423,-.157,(5.471,1.303,5.368),(0,0,0),'ffa525')
    h.lock('hat pin',0,43.457,.17,(12.893,.52,.659),(0,0,0),'ecac23')
    for s in [-1,1]:
        h.lock('crown stripe',s*1.629,43.431,-3.283,(.57,4.613,.361),(0,0,0),'ffcc36')
        h.lock('tip bead',s*5.64,43.446,.01,(1.088,1.211,1.068),(0,0,0),'ffd958')
        a.box(13,'knot',(s*2.69,39.485,5.597),(1.208,3.589,1.293),('f3ba44'),(6,0,-s*10))
    a.box(7,'mantle back',(0,22.21,3.983),(6.735,10.855,.773),'eb8c25')
    a.box(7,'robe diamond',(0,22.132,4.489),(2.704,2.704,.38),'ffdf7e',(0,0,45))
    a.box(4,'gold ring plate',(0,21.568,-5.563),(3.63,3.63,.282),'ffac37')
    a.box(4,'bronze medallion',(0,21.568,-5.788),(2.571,2.571,.309),'c15b22',(0,0,45))
    a.costume({'87cede':[8,60,61,67,68],'f9a229':[6,10]})
def panda(a):
    a.empty(3,range(4,17))
    h=Head(a,3,25.796,18.875,15.414,-6.001,'fff1d8','ffebca')
    h.sculpt()
    h.snout(15.37,24.347,1.754,.971).nose(24.245,2.988,1.598,'b5361c',2.377)
    for s,j in PAIRS:
        j='ear_l' if s>0 else 'ear_r'
        h.roundear(j,s*8.203,37.066,-.247,5.288,6.937,4.585,'19182a','30314a',s*4)
        h.fluff(s,8.652,30.082,-3.019,'fff1d8',-31)
        a.box(3,'tuft tip',(s*9.299,29.56,-3.677),(1.839,.616,2.518),'ffeacb',(0,0,-s*26))
    h.lock('daoist cap',0,40.288,-.119,(9.198,2.06,10.935),(0,0,0),'61a7c5')
    h.lock('frontal fold',0,39.728,-5.008,(3.611,2.373,1.855),(-9,0,45),'75bcd1')
    h.lock('knot',0,42.917,.31,(5.722,4.272,5.48),(0,0,0),'63afcd')
    h.lock('knot top',0,44.84,.344,(4.08,1.264,4.255),(0,0,0),'95d4df')
    h.lock('knot base',0,41.444,.392,(5.493,1.886,5.74),(0,0,0),'385998')
    h.lock('knot sheen',.988,43.997,-2.601,(2.591,.69,.591),(0,0,9),'c0f0f2')
    for s in (-1,1):
        h.lock('wave edging',s*2.91,39.799,-5.214,(3.369,1.19,1.293),(0,0,-s*17),'599fc3')
        h.lock('blue braid',s*2.363,38.411,5.35,(1.36,5.957,1.69),(12,0,-s*13),'3382ab')
        h.lock('blue ties',s*1.871,34.41,6.19,(1.04,4.113,1.16),(11,0,s*13),'317798')
    a.costume({'ddd8f2':[(2,'coat'),(1,0,2),17,23], 'fcf1d8':[(2,'collar','bib'),(1,1,3)],'2a2638':[19,25]})
    for s,idx in [(1,18),(-1,24)]:
        a.box(idx,'sleeve border',(s*7.96,13.98,-.14),(5.716,.998,6.35),'c1bbe3')
        a.box(idx,'inner silk',(s*7.96,14.94,-.09),(5.649,.447,6.195),'ffe7bb')
    a.box(2,'fastener seal',(-3.429,19.666,-4.699),(1.09,1.36,.71),'8d89b6')
def make(key):
    a=Atelier(key);ART[key](a);a.export()
    print(key,a.doc['texture'],sum(len(b['cubes']) for b in a.arr))
    return a
def hong_voxel(a):
    from hong_voxel import construct
    construct(a)
ART={'hongmao':hong_voxel,'lantu':lan,'shali':sha,'tiaotiao':hop,'dada':panda}

EYES.update({
 'ma_sanniang':(5,19,15,25,'652245','281129','44233e','fox'),
 'da_ben_ganniang':(6,19,14,24,'863748','35191f','613035','pup')
})
def mare(a):
    a.empty(range(3,17))
    h=Head(a,3,29.77,14.03,16.21,-5.31,'f3b2af','edaaae')
    h.sculpt()
    h.snout(17,24,4.78,.92)
    for s in (-1,1):
        a.box(3,'nostril',(s*3.72,35.12,-10.18),(.97,.45,.43),'ae5b6c',(0,0,-s*25))
        a.box(3,'muzzle bridge',(s*3.49,34.24,-7.64),(2.36,1.95,5.03),'efa9ac',(0,0,-s*12))
        j=15 if s>0 else 16
        a.box(j,'pinna',(s*5.82,44,0),(3.48,6.89,4.13),'f5b3b2',(-8,0,-s*7))
        a.box(j,'ear',(s*6.1,46.84,-.24),(2.28,2.98,3.02),'f7b8b4',(-8,0,s*7))
        a.box(j,'ear fold',(s*5.57,45.36,-2.26),(1.47,3.73,.53),'c9788d',(-5,0,-s*15))
        a.box(3,'mane wave',(s*5.37,36.18,4.19),(3.98,10.73,4.62),'845875',(0,0,s*14))
        a.box(3,'mane flip',(s*5.83,31.97,4.37),(4.62,4.01,5.71),'946183',(0,s*12,s*32))
        a.box(3,'mane backlight',(s*6.69,33.72,5.99),(1.34,6.53,1.44),'aa7094',(0,0,s*12))
    a.layers(3,'swept mane',30,.31,[(6.24,.4,15,3.84,4.68),(4.79,12.11,16.3,10.21,-.15),(3.92,15.5,17.16,7.2)],'835573')
    a.box(3,'mane curl',(-1.11,45.54,-2.02),(4.12,3.41,5.48),'915f7f',(0,0,-22))
    a.layers(3,'blue agate',40.9,-5.38,[(1.11,0,1.68,2.93),(3.72,1.49,5.11,4.07,0,'158eb0'),(4.86,2.31,4.32,3.1,0,'2cb6d5'),
            (2.84,4.19,5.8,3.44,0,'3accda'),(4.24,2.26,2.76,4.28,0,'216e9d')],'195d91')
    a.box(3,'agate glint',(.72,45.04,-7.14),(1.23,.73,.87),'a1f9ed')
    a.costume({'4a1849':[(2,0),19,24,(1,0),(20,0),(25,0)],'8c244a':[(1,2)],'bd3750':[(1,3)],'3c2949':[(20,1),(25,1)],'424679':[22,27],'f3acb1':[21,26],'946084':[17,18],'0b94b1':[(17,0),(18,0)]})
    a.box(2,'gold cord',(0,24.15,-4.64),(.62,4.92,.43),'f1a527')
    for i in [0,1]:a.box(1,'wrap',(.22,18.07+i*1.07,-4.89),(9.81,.89,.78),('8d193a','b92344')[i],(0,0,-7 if i==1 else 5))

def matron(a):
    # Keep the user-supplied kerchief, silver hairpins and underlying head shape.
    a.empty(58,61,64,67,70)
    a.overlay(a.cubes(27)[0],[paint_face(a.k,'ffdaab',m).crop((0,2,48,40))for m in MOODS])
    a.overlay(a.cubes(33)[0],[mouth(a.k,m,'fff0c8')for m in MOODS])
    for s,i in ((1,28),(-1,29)):
        c=a.cubes(i)[0]
        c.pop('moods',None);a.dye(c,'ffdead')
        a.box(i,'blush',(s*3.88,29.27,-4.58),(1.55,.69,.34),'ed9876')
        a.box(i,'curl',(s*5.29,29.41,-2.75),(1.86,2.27,1.86),'af6253',(0,0,-s*18))
        a.box(i,'pearl',(s*5.24,28.09,-2.86),(.92,1.63,.83),'f2b344')
        a.box(i,'bead',(s*5.24,27.25,-3.03),(1.34,1.37,.97),'7cbeaa',(0,0,45))
        a.box(46,'piping',(s*3.03,33.45,-4.72),(5.71,.47,.48),'ffd983',(0,0,s*6))
    a.costume({'643039':[34],'ffdfb0':[27,32,35,36,44,45],'ce3958':[6,7,73,79],'f2a331':[74,80,15],'cf3826':[46,48],'f0772a':[49,47]})
    a.box(46,'forehead knot',(-4.5,34.24,-5.05),(2.4,1.99,1.74),'e73130',(0,0,41))
    a.box(46,'coral',(-4.59,34.22,-6.17),(1.07,1.08,.73),'ffe88e',(0,0,28))
    

ART.update({'ma_sanniang':mare,'da_ben_ganniang':matron})

EYES.update({
 'zhu_wujie':(6,19,13,23,'674235','291420','44242c','boar'),
 'niu_xuanfeng':(6,20,14,24,'392130','1b1723','1d2641','bull'),
 'hei_xiaohu':(6,20,13,25,'542318','20131c','2c1617','tiger'),
 'heihu_guard':(4,21,14,23,'a03c22','2a1022','231428','masked')
})
def pig(a):
    a.empty(range(3,17),22,28)
    h=Head(a,3,22.12,20.11,15.89,-6.11,'f2b395','febc9d')
    h.sculpt()
    h.snout(14,26,1.97,1.)
    for s in [-1,1]:
        # The ears turn in towards the forehead. Raised cheeks and a tilted flat snout.
        j=15 if s>0 else 16
        a.box(j,'ear shell',(8.09*s,35.24,-.83),(4.67,5.66,4.04),'f7b69c',(-11,0,-s*13))
        a.box(j,'ear peak',(8.68*s,37.41,-1.74),(3.38,3.68,2.84),'ffb7a3',(1,0,-s*18))
        a.box(j,'ear cup',(8.26*s,36.69,-3.13),(2.72,2.5,1.27),'b65b5c',(-17,0,-s*24))
        a.box(j,'rolled tip',(7.66*s,38.48,-3.74),(3.67,1.71,1.52),'ffc3aa',(0,0,s*21))
        h.roundear(3,s*8.53,26.61,-4.79,5.44,6.27,6.16,'ffc0a2',None,s*23)
        a.box(3,'smile crease',(s*6.09,26.69,-7.91),(.27,2.71,.31),'c67963',(0,0,s*24))
        a.box(3,'blush',(s*7.61,28.12,-7.92),(2.12,.54,.41),'f59880',(0,0,s*11))
    a.layers(3,'round snout',26.46,-7.91,[(5.65,0,4.17,4.47),(7.48,.58,3.65,4.31),(8.21,1.38,2.97,3.84)],'e89379')
    for s in [-1,1]:
        a.box(3,'nostril',(s*1.65,28.54,-10.24),(1.16,1.91,.5),'883e38',(0,0,s*6))
    a.box(3,'snout gleam',(.67,30.35,-10.22),(3.81,.44,.34),'ffcfb5')
    a.box(2,'belly',(0,15.49,.81),(15.72,6.17,8.35),'94539b')
    a.box(2,'wrestler sash',(0,16.84,-4.68),(1.06,16,.74),'f4a1cb',(0,0,53))
    a.costume({'f2af93':[(2,0,1,2,3),17,19,25,(24,0),(18,0)],'8c4793':[23]+[(2,i)for i in range(5,20,2)],'b11e30':[(18,1),(24,1),(1,0)],'d17eb6':[(2,i) for i in range(4,19,2)],'4d3467':[20,26]})
    for i in range(3):
        a.box(1,'curled tail',(1.18+1.28*math.cos(i*1.65),11.69+1.37*math.sin(i*1.65),5.17),(.94,2.56,1.25),'e89482',(0,0,math.degrees(i*1.65)))

def ox(a):
    # Blue hide, low angular eyes and a broad almost cylindrical nose. Keep both animated horn chains.
    a.empty(range(90,96),97,98,100,101,103,104,106,107)
    h=Head(a,89,39.06,18.61,15.99,-7.5,'6389c6','83a8d1')
    h.sculpt()
    h.snout(17,23.75,3.68,1.23,96,96).nose(24.49,4.5,2.84,'782632',4.07)
    for s in [-1,1]:
        j=102 if s>0 else 105
        a.box(j,'ox ear',(s*9.57,50.23,-.36),(6.43,3.58,4.08),'577fc0',(-10,-s*17,s*15))
        a.box(j,'ear rim',(s*11.5,50.94,-.27),(3.58,3.1,3.76),'789ed1',(-17,-s*17,s*16))
        a.box(j,'ear hollow',(s*11.21,50.41,-1.94),(3.4,1.68,.76),'3f5589',(-12,-s*17,s*13))
        a.box(96,'cheek roll',(s*6.28,42.71,-7.49),(5.68,6.31,6.45),'82a8d6',(0,0,s*22))
        a.box(96,'lower fang',(s*5.1,42.29,-11.43),(1.08,1.77,.91),'fff6cd',(0,0,s*27))
        for i,col in enumerate(('272947','33456c','50658a','c49c4d','ffdf90')):
            j=109+i if s>0 else 115+i
            a.dye(a.cubes(j)[0],col)
            a.stretch(a.cubes(j)[0],1.17,1,1.21)
        a.box(89,'golden forelock',(s*2.37,54.03,-4.73),(5.31,3.47,4.97),'dfaa37',(-18,0,-s*23))
        a.box(89,'tuft',(s*4.35,54.47,-5.74),(4.64,2.07,3.97),'ffd14a',(-10,0,s*16))
        a.box(89,'forelock tip',(s*5.93,53.65,-5.74),(3.69,1.31,3.22),'ffce44',(0,0,-s*33))
    a.box(89,'topknot band',(0,55.01,.15),(5.66,2.18,5.66),'5b3973')
    a.box(89,'topknot',(0,56.61,.79),(3.78,3.43,4.35),'557fb1',(17,0,0))
    a.costume({'b8472e':[24,25,51,52,53],'ffbf48':[26,27,68,79],'628ecb':[21,22,23,65,66,76,77,87,88],'25396c':[1,3,12],'d8a444':[28]})
    for s in [-1,1]:
        a.box(20,'robe edge',(s*6.19,31.22,-7.69),(2.12,14.6,1.23),'8e2f2a',(0,0,-s*9))
        a.box(64 if s>0 else 75,'armlet',(s*14.11,35.48,0),(9.57,2.68,11.42),'f2bd55',(0,0,-s*11))
        a.box(64 if s>0 else 75,'bronze cabochon',(s*14.11,35.48,-5.97),(1.52,1.52,.72),'b14e2e',(0,0,34))

ART.update({'zhu_wujie':pig,'niu_xuanfeng':ox})

def surcoat(a,base,rim,veil):
    # Cape hangs in three parts, each driven independently by the existing walk and dash clips.
    a.costume({base:[2,4,44,56,76,85],rim:[5,9,45,57,79,88],veil:[8,68,70,72,73,74]})
    for j,x,y,w in [(68,3.99,19.09,5.11),(70,4.53,13.69,5.85),(72,5.03,8.57,5.53)]:
        for s in [-1,1]:
            a.box(j,'cape overlap',(s*x,y,2.69),(1.48,w,1.09),veil,(0,s*19,-s*6))
            a.box(j,'cape reverse',(s*(x+.09),y,3.15),(.33,w,.34),blend(veil,'ffb34d',.33),(0,s*19,-s*6))
def little_tiger(a):
    a.empty(range(12,43))
    h=Head(a,11,22.34,10.91,8.93,-3.41,'e98827','ffe296')
    h.sculpt()
    h.snout(14,25,1.47,.91,None,40).nose(25,1.88,1.07,'321928',1.89)
    for s in (-1,1):
        h.roundear(11,s*4.69,30.05,-.55,2.56,3.02,2.12,'ffab43','7e3417',-s*9)
        a.box(11,'flared cheek',(s*4.81,24.9,-.56),(2.42,3.18,5.18),'e9962b',(0,0,s*16))
        a.box(11,'pointed ruff',(s*5.27,23.81,-.41),(2.56,1.91,4.12),'ffad3c',(0,0,s*26))
        for y in [26.73,28.17]:
            a.box(11,'striped temple',(s*5.34,y,-.31),(.79,.58,5.73),'ffdd94',(-7,0,s*5))
        a.box(11,'helmet rim',(s*1.55,30.66,-2.17),(.42,1.94,2.55),'85a6ce',(-11,0,-s*40))
        a.box(1,'swept scarf',(s*1.77,21.33,-2.66),(1.28,4.73,.95),'d6392d',(0,0,-s*56))
        a.box(1,'coat braid',(s*1.97,14.37,-2.57),(.36,4.7,.65),'ca9fa5',(0,0,-s*64))
        j=49 if s>0 else 61
        a.box(j,'gold bracer',(s*4.96,17.29,0),(3.53,2.87,3.64),'efaa28')
        a.box(j,'bracer rim',(s*4.96,16.03,0),(3.65,.52,3.79),'ffd469')
    a.layers(11,'steel headpiece',29.77,-.28,[(2.99,0,1.68,6.72),(4.76,.99,1.63,5.08,0,'7da1c5'),(2.89,1.08,2.11,3.57,0,'374475')],'466198')
    a.box(11,'high crest',(0,34.11,.47),(1.98,6.95,2.64),'374c80',(8,0,0))
    a.box(11,'silver ridge',(.17,34.15,-.85),(.51,7.11,.34),'b2dbde',(8,0,0))
    a.box(11,'crest top',(0,37.24,.87),(1.38,1.41,2.32),'628aba',(8,0,0))
    a.box(11,'steel v',(0,30.55,-3.27),(1.91,1.91,.61),'6185b9',(0,0,45))
    surcoat(a,'3d4685','8bb5d6','aa2531')
    a.costume({'403264':[46,48,58,60,50,62],'263861':[79,88],'a34674':[3],'ffad2d':[53,54,65,66],'295a93':[6,10]})
    a.box(1,'jade clasp',(.91,14.74,-2.99),(2.23,2.23,.53),'95d6e3',(0,0,45))
    a.box(1,'jade bevel',(.89,14.71,-3.21),(1.73,1.73,.49),'2565a1',(0,0,45))
    a.box(1,'scarf tail',(1.16,20.32,-2.92),(1.31,4.26,.62),'a21e24',(0,0,29))

def guard(a):
    a.empty(range(12,43))
    h=Head(a,11,22.64,10.66,8.56,-3.42,'322e47','332336')
    h.sculpt()
    a.layers(11,'lamellar helm',27.87,.09,[(10.99,.14,.93,7.86,0,'cc8f50'),(11.53,.91,1.59,8.59,0,'2b2334'),(9.74,1.26,2.62,7.84),(7.04,2.58,3.55,6.38,0,'494362'),(4.16,3.48,4.36,4.56,0,'644457'),(2.06,4.1,4.98,2.72,0,'c79448')],'403851')
    a.box(11,'veil',(0,24.11,-3.48),(9.71,2.64,1.89),'622438')
    for s in (-1,1):
        a.box(11,'wrap',(s*2.19,24.46,-4.43),(5.23,.56,.55),'b53c3b',(0,0,-s*12))
        for k in range(3):
            a.box(11,'cheek plate',(s*(5.07+.23*k),27.32-1.7*k,.73),(1.17,2.28,6.71),('352c46','433951','493552')[k],(0,0,s*6))
        a.box(11,'tiger wing',(s*4.62,30.45,.34),(1.44,4.09,1.43),'b46c33',(-12,0,-s*35))
        a.box(1,'plate edge',(s*1.89,18.75,-2.47),(3.42,4.98,.84),'5b384e',(0,0,-s*9))
        for y in [17.3,18.84,20.38]:a.box(1,'cord',(s*2.06,y,-2.93),(2.97,.36,.33),'281e34',(0,0,-s*9))
    a.box(11,'helm seal',(0,29.39,-4.12),(2.23,2.23,.59),'d59641',(0,0,45))
    a.box(11,'seal lacquer',(0,29.39,-4.39),(1.32,1.32,.76),'a41628',(0,0,45))
    a.box(11,'plume',(0,34.89,1.23),(1.72,5.8,2.02),'ad1e32',(23,0,-7))
    a.box(11,'plume tail',(-1.14,36.43,3.21),(1.46,3.42,1.69),'e53b33',(62,0,36))
    surcoat(a,'38253a','bc8455','731828')
    a.costume({'333143':[44,46,48,50,53,54,56,58,60,62,65,66],
               'b4703b':[3,6,45,57,51,63,80,89],'4c3d51':[79,88]})

def lord(a):
    # The new video model has separate hinged eyes and a speaking jaw.
    # Only the outer pelt, court robe, diadem and theatrical collar are recut.
    a.costume({'c56124':[(39,0,1,2,14,17,26,29)],'f5bc87':[(39,3,4,5,22,23,34,35),69,70,71,72,76,88,89,90,91,95,67,86],
               '5d271e':[(39,15,27)],'ec9963':[(39,16,28)],
               '75301b':[(39,18,19,20,21,30,31,32,33)],
               '3c171d':[(39,6,7),102,103],'efa63c':[(39,9,24,25,36,37),28],
               'a82839':[(39,10,11,12)],'e3493d':[(39,13)],
               '82287b':[24,25,63,64,66,82,83,85],
               '412051':[30,36,20,(23,0,1,9,10)],
               '9e263e':[26,27],
               'b858a6':[(23,2,11)],'ffd461':[(23,*range(3,9),*range(12,18))]})
    for s in [-1,1]:
        j=65 if s>0 else 84
        a.box(j,'court bracer',(s*12,20.94,-.17),(9.39,4.23,10.44),'f7ae19')
        a.box(j,'edge',(s*12,22.71,-.18),(9.57,.73,10.59),'ffda52')
        a.box(23,'high collar',(s*11.81,42.71,4.36),(12.77,6.19,3.09),'482158',(-14,0,s*23))
        a.box(23,'collar peak',(s*17.17,45.1,4.36),(6.12,2.67,3.71),'542263',(-7,0,s*15))
        a.box(23,'collar welt',(s*13.68,46.03,3.26),(13.34,.72,1.22),'6e306e',(-9,0,s*13))
        a.box(39,'flared cheek',(s*7.63,43.53,-6.98),(5.04,3.38,5.81),'ffc58e',(0,0,s*9))
        a.box(39,'ear rim',(s*8.91,53.16,-.94),(4.14,4.62,4.87),'da7124',(0,0,-s*18))
        a.box(39,'gilded rim',(s*1.26,53.26,-7.41),(.76,3.76,1.54),'f7ba52',(0,0,-s*33))
        a.box(39,'temple shadow',(s*8.32,48.8,-5.81),(2.31,6.61,3.26),'b1521b',(0,0,-s*12))
        a.box(39,'ear inner',(s*9.01,53.76,-3.42),(2.18,2.83,1.21),'913b18',(0,0,-s*15))
    a.box(39,'crest bevel',(.2,60.1,-3.34),(.8,8.06,.44),'e04a45',(-6,0,0))
    a.box(39,'nose glint',(.65,46.05,-11.02),(.87,.27,.21),'e88864')
    # A real opening under the raised muzzle. Keep WhiteSpeech in front when speaking.
    m=a.box(104,'mouth line',(0,41.53,-9.536),(7.11,2.78,.86),'f5bb84')
    a.overlay(m,[mouth(a.k,k,'f5bb84')for k in MOODS])
    for c in a.cubes(104)[:2]:a.shift(c,0,.09,.44)

ART.update({'hei_xiaohu':little_tiger,'heihu_guard':guard,'hei_xinhu':lord})

# Three restrained revisions. Start with the original mesh, hard face and motion joints intact.
def ben_original(a):
    # Keep the slimmer neck, shoulder width and short ears of the submitted bear.
    a.costume({'81232a':[19,20],'352127':[32,33]})
    a.stretch(a.cubes(19)[0],1,.82,1.06)
    a.stretch(a.cubes(20)[0],1,.78,1)
    a.box(19,'nose sheen',(.69,47.68,-10.71),(1.07,.28,.18),'e39272')
    for s,j,e,pidx,b in [(1,13,25,28,32),(-1,14,26,30,33)]:
        ear=a.cubes(j)[0]
        a.shift(ear,0,.2,-.74)
        a.stretch(ear,.93,.91,1.)
        a.box(j,'ear hollow',(s*8.02,53.12,-2.62),(1.8,1.86,.61),'ddaa73',(0,0,-s*12))
        # A small wedge of daylight between the two brows at rest.
        brow=a.cubes(b)[0]
        a.shift(a.stretch(brow,.597,.37,.95),s*.04,.33,-.13);brow['rot'][2]=s*5
        a.box(b,'outer brow',(s*5.23,51.89,-7.06),(1.42,.57,1.86),'352127',(0,0,-s*26))
        a.shift(a.stretch(a.cubes(e)[0],.93,1.17,1),s*.11,.12,0)
        a.shift(a.stretch(a.cubes(pidx)[0],.84,.92,1),s*.06,-.21,0)
        whites=[];irises=[]
        for m in MOODS:
            body='f6e5c7';ink='2e1c22'
            im=tile(18,20,body,0,.08);d=ImageDraw.Draw(im)
            pupil=Image.new('RGBA',(9,13),(0,0,0,0));p=ImageDraw.Draw(pupil)
            if m in ('blink','hurt','dead'):
                d.line([(1,8),(7,12),(16,9)],rgb(ink),7 if m in ('blink','dead')else 3)
            else:
                mad=m in ('fight','guard','cast','alert')
                t=2 if m!='weak' else 5
                d.ellipse((1,t,16,19),rgb('fffef2'),rgb('503430'))
                if mad:
                    d.polygon([(0,0),(17,0),(17,8),(0,2)],rgb(body))
                    d.line([(1,2),(16,8)],rgb(ink),2)
                p.ellipse((0,3 if mad else 2,8,12),rgb('251a1d'))
                p.rectangle((2 if s>0 else 5,5,3 if s>0 else 6,6),rgb('fffbec'))
            whites.append(im if s>0 else ImageOps.mirror(im));irises.append(pupil)
        a.overlay(a.cubes(e)[0],whites)
        a.overlay(a.cubes(pidx)[0],irises)
        for f in ('east','west','south','up','down'):
            a.cubes(pidx)[0]['faces'][f]=a.slot(Image.new('RGBA',(3,3),(0,0,0,0)))
    a.empty(34) # a permanent horizontal bar joined the hinged brows through the entire animation

def old_medic_face(m):
    im=tile(72,36,'d29959',0,.13);d=ImageDraw.Draw(im)
    mad=m in ('fight','cast','guard','alert');rest=m in ('hurt','weak','dead','blink')
    for s in [1,-1]:
        def P(x,y):return (x if s>0 else 71-x,y)
        def line(points,c,n=1):d.line([P(x,y) for x,y in points],rgb(c),n)
        def oval(u,v,w,h,c):
            x,y=P(u,v);x1,y1=P(w,h);d.ellipse((min(x,x1),y,max(x,x1),y1),rgb(c))
        if mad:line([(10,4),(18,4),(23,6),(28,9)],'4f2b22',2)
        elif m!='dead':line([(10,7),(14,4),(19,3),(23,4),(25,5)] if not rest else [(11,7),(17,6),(22,4),(25,2)],'694024',1)
        if rest and m!='weak':
            line([(10,20),(15,23),(22,23),(28,21)],'5b2b20',2)
            if m=='hurt':line([(12,17),(21,22),(14,25)],'673325')
            continue
        x0=19.9 if m not in ('talk','surprise') else 20.4
        t=8 if m=='surprise' else 11
        d0=(10,29)
        for x in range(d0[0],d0[1]+1):
            u=(x-19.5)/9.75
            arch=1-math.sqrt(max(0,1-u*u))
            top=round(t+arch*10)
            if mad:top=max(top,int(9+(x-10)*.50))
            if m=='weak':top=max(top,19)
            bot=round(28.42-arch*2.36-(x-17)*.233)
            if bot<=top:continue
            line([(x,top),(x,bot)],'fffef5')
            line([(x,top),(x,top)],'573122')
            if x==10 or x==29:line([(x,top),(x,bot)],'643925')
            cx=x0+(3.17 if not mad else 2.61)
            cy=22.5 if m!='surprise' else 20
            for y in range(top+1,bot):
                if ((x-cx)/(3.13 if m=='surprise'else 3.81))**2+((y-cy)/6.36)**2<1:
                    d.point(P(x,y),rgb('20141a'))
        oval(21 if s>0 else 23,20 if m!='surprise'else 17,22 if s>0 else 24,21 if m!='surprise'else 18,'fffbf2')
        line([(7,30),(14,29),(20,28),(26,26),(32,25)],'623726',1)
    return im
def medic_original(a):
    a.overlay(a.cubes(4)[0],[old_medic_face(m)for m in MOODS])
    lips=[]
    for m in MOODS:
        im=tile(38,15,'ffda93',0,.11);d=ImageDraw.Draw(im)
        if m in ('cast','hurt'):
            d.polygon([(13,9),(14,6),(18,5),(21,5),(24,6),(25,9),(24,11),(13,11)],rgb('721b20'),rgb('48221c'))
            d.line([(15,7),(18,6),(21,6),(23,7)],rgb('fff7df'),1)
            if m=='cast':d.line([(16,10),(19,9),(22,10)],rgb('dd6253'),1)
        elif m in ('friendly','talk','surprise'):
            wide=m=='friendly' 
            w=8 if wide else 4
            d.polygon([(19-w,3),(19,4),(19+w,3),(21+w//2,9),(20,14),(17,13),(16-w//3,9)],rgb('981c1a'),rgb('542222'))
            d.ellipse((16,10,21,13),fill=rgb('f36a62'))
        elif m in ('alert','fight','guard','weak','dead'):d.line([(14,8),(18,6),(22,6),(25,8)],rgb('583521'),1)
        else:d.line([(13,7),(16,8),(21,8),(24,7)],rgb('743f22'),1)
        lips.append(im)
    a.overlay(a.cubes(4)[1],lips)
    for i in (5,7):
        s=1 if i==5 else -1
        a.cubes(3)[i]['rot'][2]=-s*8
        a.stretch(a.cubes(3)[i],1.026,.93,1)
        a.shift(a.cubes(3)[i],-.19*s,-.11,-.16)
        a.box(3,'folded hat edge',(s*5.51,39.6,-.18),(.53,2.12,8.99),'abb7c2',(0,0,s*18))
        ear=15 if s>0 else 16
        a.cubes(ear)[0]['rot'][2]=s*15
        a.cubes(ear)[1]['rot'][2]=s*22
        a.shift(a.cubes(ear)[1],-.15*s,.13,-.12)
    a.stretch(a.cubes(3)[4],1.08,.94,1)
    a.box(3,'nose gleam',(.69,27.65,-9.624),(.76,.22,.091),'593736')
    a.box(3,'nose taper',(0,26.64,-9.26),(2.45,.76,.84),'2c1616')
    a.box(3,'cap seam',(0,37.73,-4.11),(10.83,.29,.37),'495671')
    a.box(3,'cap piping',(0,39.07,-4.58),(10.91,.19,.22),'c7d0d8')
    # Leave the actual embroidered taiji, shoe hems, sleeve bones and ribbons untouched.
    a.costume({'c1cad3':[(2,9,10),(20,2),(25,2)],'4f335e':[(23,2),(28,2)]})

ART.update({'daben':ben_original,'doudou':medic_original})

def elder_eyes(m):
    # Corresponds to the inset eyes under the long white eyebrows in the outstretched-arm shot.
    im=tile(72,40,'dedeea',0,.095);d=ImageDraw.Draw(im)
    quiet=m in ('blink','dead','hurt','weak')
    mad=m in ('fight','guard','alert','cast')
    for s in [1,-1]:
        def P(x,y):return(x if s>0 else 71-x,y)
        def line(points,c,n=1):d.line([P(x,y) for x,y in points],rgb(c),n)
        if m!='dead':
            line([(4,23),(10,24),(15,28),(18,31)],'b4aaba',1)
            line([(9,31),(14,32),(24,31)],'a99eaf')
        if quiet or m=='friendly':
            line([(10,23),(15,25),(24,26),(30,24)],'4d404e',1 if m!='hurt'else 2)
            if m=='hurt':line([(13,19),(19,22),(28,23)],'756777')
            continue
        for x in range(11,31):
            t=(x-11)/19
            if m=='surprise':top=round(14+(t-.5)**2*9)
            elif mad:top=round(16+8*t)
            else:top=round(19-t*1.75)
            bot=round(27.75+1.86*math.sin(t*math.pi)-.74*t)
            line([(x,top),(x,bot)],'fbfafa')
            line([(x,top),(x,top+1)],'604c5c')
            if x in (11,30):line([(x,top),(x,bot)],'8f7987')
            if x<29:line([(x,bot),(x,bot)],'837081')
            px=22 if m in ('idle','friendly','talk') else 23
            py=21 if m=='surprise' else 24
            for y in range(top+1,bot+1):
                if ((x-px)/(3.21 if m!='surprise' else 2.61))**2+((y-py)/3.84)**2<=1:
                    d.point(P(x,y),rgb('241c30'))
        d.point(P(px-s,py-1),rgb('ffeef1'))
        line([(6,24),(8,25),(10,25)],'8f7685')
        line([(24,15),(28,16),(31,19)] if not mad else [(22,13),(28,16),(31,20)],'b4aabc')
    return im
def elder_original(a):
    a.overlay(a.cubes(4)[0],[elder_eyes(m) for m in MOODS])
    # Keep the dialogue anchor and the beard hinge; a little forward sweep at the tips only.
    a.box(3,'dark nose sheen',(.72,34.05,-8.62),(.76,.22,.11),'928199',(0,0,-7))
    a.box(3,'nose point',(0,32.79,-8.15),(1.88,.39,.77),'282033')
    for n,c in enumerate(a.cubes(29)):
        a.shift(c,0,0,-.051*n*n)
        c['rot'][0]+=2.5*n
    for i in (13,17):
        s=1 if i==13 else -1
        for k in range(3):
            c=a.cubes(3)[i+k]
            a.stretch(c,1.15,1.28,1.1)
            a.shift(c,-s*.24,(-.52,.15,-.12)[k],-.31)
            c['rot'][2]=s*(29,9,-26)[k]
            a.dye(c,'fffefe')
        a.box(3,'swept white tip',(s*6.75,38.68,-6.19),(1.91,.79,.92),'f7f6ff',(0,0,-s*52))
        for n in range(2):
            a.box(3,'silver eyebrow',(s*(5.11+n*.91),40.11-n*.34,-6.03),(1.27,.78,.99),'fffaff',(0,0,-s*41))
        j=15 if s>0 else 16
        a.stretch(a.cubes(j)[5],1.34,.72,1.21)
        a.shift(a.cubes(j)[5],-.29*s,-.39,-.11)
        a.cubes(j)[5]['rot'][2]=-s*23
        a.stretch(a.cubes(j)[4],1.14,1,1.08)
        for c in a.cubes(j):a.dye(c,'c8b6ca' if c['name'] in ('pink_ear','inner') else 'efedf6')
        w=33 if s<0 else 35
        a.shift(a.cubes(w)[2],0,.26,0)
        a.cubes(w)[2]['rot'][2]=s*19
        a.box(w,'whisker flick',(s*7.68,31.56,-7.09),(2.36,.8,1.32),'fffaff',(0,0,s*25))
    for j in [8,9,10,11,12]:
        c=a.cubes(3)[j];a.dye(c,'f5f4ff');a.shift(c,0,0,-.29)
        c['rot'][2]=23
    a.costume({'f7f6ff':[29,32,33,35],'c7b997':[(2,*range(8,16))]})

ART.update({'bai_mao':elder_original})

# Cutouts are individually patterned. Leave the shadows beneath the real helmet brims in 3D.
def slit(m,cloth,accent='936c95',style='scout'):
    im=tile(72,30,cloth,0,.13);d=ImageDraw.Draw(im)
    wired=m in ('guard','fight','alert','cast')
    priest=style in ('medic','white')
    femme=style=='violet'
    black=style in ('archer','guard','scout','violet')
    for s in [-1,1]:
        def P(x,y):return (x if s==1 else 71-x,y)
        def shape(coords,col):d.polygon([P(x,y)for x,y in coords],rgb(col))
        def ln(coords,col,n=1):d.line([P(x,y)for x,y in coords],rgb(col),n)
        def el(x,y,x1,y1,col):
            a,b=P(x,y);c,v=P(x1,y1);d.ellipse((min(a,c),b,max(a,c),v),rgb(col))
        edge=9 if style=='archer' else 6 if style not in ('guard','scout') else 7
        if m=='surprise':edge-=2
        if style=='gold':edge=2
        nose=34 if style in ('gold','guard')else 32
        outer=4 if style=='gold' else 8 if black else 10
        slope=10 if wired else 3 if m in ('surprise','friendly','weak','talk') else (6 if priest else 8)
        if m=='weak':slope=-1;edge=12
        y=24 if style in ('archer','white') else 22
        shade='f6d0a5' if style in ('gold','archer','white')else 'c5b4ce'
        if style=='gold':
            shape([(0,0),(11,1),(36,16),(36,24),(0,25)],'3d1822')
        shape([(outer-2,edge+1),(outer+5,edge-3),(17,edge-2),(nose,edge+slope),(36,y),(outer+6,y+2),(outer,y-1)],shade)
        shape([(outer,edge+4),(outer+2,edge),(outer+9,edge+1),(nose,edge+slope+2),(nose-4,y+1),(outer+6,y)],accent)
        if m in ('blink','dead','hurt'):
            ln([(outer+3,y-6),(20,y-3),(nose,y-5)],'331823',2)
            if m=='hurt':ln([(outer+7,y-3),(20,y-6),(nose-4,y-7)],'ffe5d8',2)
            continue
        a=outer+3;b=nose-1
        t=edge+2
        for x in range(a,b+1):
            u=(x-a)/(b-a)
            roof=round(t+slope*u+1-(3.7 if femme else 2.1)*math.sin(math.pi*u))
            floor=round(y-(u-.46)**2*8)
            if style=='archer':floor-=2
            if roof>=floor:floor=roof+1
            ln([(x,roof),(x,floor)],'fffaf1',1)
            ln([(x,roof-1),(x,roof)],'21162a',1)
            ln([(x,floor),(x,floor)],'5d3544',1)
            X=(a+b)*.5+(2.02 if wired else 1.0)
            cy=(roof+floor)*.5
            for yy in range(roof+1,floor):
                if ((x-X)/(4.12 if femme else 2.13 if style=='gold' else 2.76))**2+((yy-cy)/(7.4 if femme else 5.85))**2<1:
                    d.point(P(x,yy),rgb('28172d'if m!='cast' else accent))
        if m not in ('weak','hurt','dead'):
            el(int(X)-s,round((y+edge)*.5)+1,int(X)-s+1,round((y+edge)*.5)+2,'fffdf1')
        if femme:
            shape([(outer+5,t),(outer-1,t-4),(outer+1,t+4),(outer+6,t+6)],'311825')
            ln([(outer+2,t-3),(outer+5,t+3)],'301222',2)
        if style=='gold':ln([(outer,edge-1),(nose,edge+slope+1)],'321c21',3)
        if style=='white':ln([(outer+4,edge+2),(nose,edge+slope)],'372128',2)
    return im
def mask_strip(a,j,w,y,z,h,cloth,accent,style):
    c=a.box(j,'mask inlay',(0,y,z+.131),(w,h,.33),cloth)
    a.overlay(c,[slit(m,cloth,accent,style)for m in MOODS])
def cone(a,j,w,z,y,h,low,hi,steps=6):
    # A stepped octagon; a different radius for the front and sides.
    for i in range(steps):
        t=i/steps
        dx=w*(1-.899*t)
        dz=z*(1-.871*t)
        fit=h/steps+.108
        Y=y+h*(i+.5)/steps
        shade=blend(low,hi,t**.77)
        a.box(j,'brim centre',(0,Y,.1),(dx*.73,fit,dz),shade)
        a.box(j,'brim wings',(0,Y+.008,.1),(dx,fit-.02,dz*.696),shade)
        a.box(j,'brim step',(0,Y+.026,.1),(dx*.91,fit-.04,dz*.872),shade)
def wrap(a,j,y,z,w,c,tilt=7):
    for s in [-1,1]:
        a.box(j,'scarf fold',(s*w*.248,y,z),(w*.523,.52,.61),c,(0,0,-s*tilt))
def white_guard(a):
    # The original white-tunic follower has a red diagonal strap and a tied black balaclava.
    a.costume({'262335':[(17,0,1,2,3,4,5)],'363246':[(17,6,8)],'191526':[(17,7)],
            '962332':[(5,2,5,6)],'f3efe8':[(5,0),18,21,(19,0),(22,0)],'6e5661':[(19,1),(22,1)]})
    a.cubes(17)[0].pop('moods',None)
    mask_strip(a,17,14.8,28.77,-6.04,6.36,'262335','87584c','white')
    a.box(17,'padded hood',(0,31.06,.12),(15.41,6.49,11.49),'292738')
    a.box(17,'folded mask',(0,24.16,-6.14),(12.72,3.89,5.75),'343043')
    a.box(17,'muzzle front',(0,24.46,-9.59),(8.34,3.09,.59),'302b3e')
    wrap(a,17,24.7,-9.87,7.96,'514455',10)
    for s in (-1,1):
        a.box(17,'temple panel',(s*7.35,27.61,-1.11),(2.87,9.34,9.36),'242333',(0,0,s*11))
        a.box(5,'jacket edge',(s*2.73,14.19,-4.19),(.51,6.22,.54),'c7b8a8',(0,0,s*16))
        a.box(5,'arm piping',(s*4.84,19.76,-3.99),(.47,3.26,.36),'dbc7a7')
    for y in [13.85,16.02,18.08]:a.box(5,'button',(-1.49,y,-4.36),(1.92,.41,.47),'7c6b62')
    a.box(5,'sash piping',(.68,16.24,-4.53),(.43,12.68,.45),'c54a39',(0,0,-32))
def violet_hare(a):
    # Keep the curled ears, pleated skirt and palms together. The gaps in the ears are real.
    a.empty(17)
    h=Head(a,17,23.53,16.72,16.49,-5.19,'d99ce0','fff0e6')
    h.sculpt()
    h.snout(15,25.5,1.46,.78).nose(25.21,1.92,1.41,'9d2d62',1.74)
    for s,j in [(1,18),(-1,19)]:
        for c in a.cubes(j):a.dye(c,'e49bdb')
        a.box(j,'ear inner',(s*2.04,42.58,-1.51),(.96,4.12,.52),'ffdedc',(0,0,-s*13))
        a.box(j,'ear inner curl',(s*4.77,46.17,-1.55),(3.74,.97,.41),'ffdccb')
        a.box(j,'ear fold',(s*7.37,44.43,-1.58),(.89,2.87,.32),'ffd5db',(0,0,s*19))
        a.box(17,'cheek tuft',(s*7.73,27.81,-2.98),(2.8,1.21,2.46),'dea0e0',(0,0,-s*18))
        a.box(8,'jade sleeve edge',(s*2.57,21.34,-2.83),(.72,4.11,.85),'ace8cf',(0,0,-s*40))
        a.box(7,'front pleat',(s*2.45,6.24,-3.54),(.67,5.47,.69),'81ddbb',(0,0,s*19))
    a.box(17,'coiled forelock',(-1.24,38.15,-4.78),(4.39,3.82,2.45),'efade9',(0,0,-27))
    a.box(17,'forelock curl',(-2.09,36.81,-5.23),(1.2,2.62,1.71),'e6a2e3',(0,0,14))
    a.box(17,'golden coronet',(0,39.93,.09),(6.14,1.57,4.89),'fec64a')
    a.box(17,'knot',(0,40.25,-2.27),(2.1,1.91,1.22),'ffe184',(0,0,45))
    a.costume({'45bba4':[(8,0,1),(7,1,2,3),22,25],'ffe19d':[(8,2),(7,4)],'428dae':[(7,0,7,8,10,12,14)],'ffccef':[24,27]})
def shadow_guard(a):
    # The slanted eye slit stays below the opening used by the hand-animated recoil pass.
    a.empty(29,30,31)
    mask_strip(a,24,10.5,33,-5.22,4.99,'242030','815579','scout')
    a.costume({'242030':[25,26,27,28,20,37,45],'41334b':[33,1,21],'63354d':[32,7,8,9],'a35847':[35,23]})
    for s in (-1,1):
        a.box(24,'veiled cheek',(s*5.32,29.86,-1.21),(3.53,4.74,6.97),'292336',(0,0,s*15))
        a.box(24,'tall cap fold',(s*4.87,40.96,-4.99),(.43,4.28,.72),'735969')
        a.box(19,'front seam',(s*3.24,21.89,-4.81),(.54,10.38,.43),'80604e')
    wrap(a,24,29.85,-5.25,11.51,'443346')
    a.box(24,'hat seal',(0,40.86,-5.38),(3.27,3.27,.7),'a85a38',(0,0,45))
    a.box(24,'hat seal centre',(0,40.86,-5.81),(1.84,1.84,.65),'ebb653',(0,0,45))
    a.box(24,'veil tie',(1.13,31.12,4.94),(3.8,2.21,2.15),'4a3c54',(0,0,-19))
    a.box(24,'veil tail',(3.19,28.94,5.42),(1.54,5.16,1.37),'392f45',(16,0,21))
EYES['zi_tu_shi_nv']=(5,20,14,26,'63285a','2b1527','47203e','girl')

ART.update({'mo_jiao_xiaobing':white_guard,'zi_tu_shi_nv':violet_hare,'fan_pai_base':shadow_guard})

def gold(a):
    a.empty(range(3,17))
    # Refer to the wide, unbroken gold gorget of the Jin unit.
    a.layers(3,'armoured neck',25.92,.02,[(15.94,0,2.67,10.16),(17.16,2.5,6.18,11.52),(15.55,5.9,11.21,10.71,0,'db891e')],'de8614')
    mask_strip(a,3,16.36,33.53,-5.61,5.95,'eea424','b46124','gold')
    cone(a,3,15.88,12.56,35.24,9.73,'e99020','ffda56',8)
    a.layers(3,'helm point',44.47,.28,[(2.66,0,1.14,3.42),(1.45,1.04,2.93,2.15,0,'ffdb66')],'bd6412')
    a.box(3,'mask foundation',(0,29.47,-5.62),(16.73,5.02,2.95),'f6ad24')
    a.box(3,'chin',(0,26.96,-4.65),(13.76,1.74,4.77),'de8b1f')
    a.box(3,'lip of visor',(0,31.94,-5.96),(16.86,.67,2.53),'ffcd46')
    for s in (-1,1):
        a.box(3,'faceguard',(s*7.99,29.56,-1.77),(2.27,5.97,8.86),'ffad1b',(0,0,-s*12))
        a.box(3,'bevel',(s*6.54,37.42,-4.27),(1.27,6.5,3.33),'ffbc31',(0,0,s*36))
        a.box(3,'side mask',(s*7.77,34.49,-.61),(1.2,4.61,8.87),'e99b1d',(0,0,s*15))
        a.box(2,'chest diagonals',(s*2.09,21.04,-5.29),(1.98,9.17,1.12),'a6561b',(0,0,-s*30))
        a.box(1,'tasset',(s*3.85,11.36,-4.29),(4.92,6.14,1.23),'ffa31f',(0,0,s*22))
        a.box(1,'seam',(s*4.55,10.65,-4.97),(1.11,5.31,.42),'ffca34',(0,0,s*22))
        a.box(17 if s>0 else 23,'pauldron',(s*8.02,24.27,0),(5.41,3.17,7.15),'ffbf2d',(0,0,-s*17))
        a.box(21 if s>0 else 27,'toe cap',(s*2.81,2.61,-4.21),(4.95,2.52,3.55),'ffbd38',(-17,0,0))
    a.costume({'ea8717':[(2,1),17,23,18,24,21,27],'ffd051':[(2,16),(1,6),(18,2),(24,2)],'884128':[20,26]})
    a.box(2,'chest seal',(0,19.15,-5.99),(4.19,4.19,1.07),'ffc837',(0,0,45))
    a.box(2,'seal halo',(0,19.15,-6.51),(2.57,2.57,.45),'ffed84',(0,0,45))
def archer(a):
    a.empty(range(3,17))
    a.layers(3,'head wrap',25.73,.04,[(14.28,.01,10.55,10.51),(15.85,1.11,6.04,9.97,-1.02,'272238'),(13.52,0,1.72,8.11)],'282238')
    mask_strip(a,3,14.19,33.77,-5.68,4.98,'262035','765145','archer')
    cone(a,3,24.32,18.21,35.43,7.87,'18172a','40344f',8)
    a.box(3,'brim highlight',(0,35.63,-8.93),(17.68,.31,.52),'584565')
    a.layers(3,'hat button',43.13,.06,[(2.6,0,1.12,2.7),(1.85,1.03,2.07,1.91,0,'c33c29')],'841d26')
    a.box(3,'cloth veil',(0,29.28,-4.99),(14.54,5.73,3.34),'29243a')
    wrap(a,3,30.62,-6.68,14.2,'3e344c',9)
    for s in (-1,1):
        a.box(3,'hood side',(s*6.88,30.03,-.03),(1.97,8.36,9.7),'252136',(0,0,s*10))
        a.box(3,'tie',(s*6.72,30.39,-5.77),(.49,10.06,.52),'985b47',(0,0,-s*10))
    a.costume({'29243b':[17,23,(2,1),(18,0),(24,0)],'7d3434':[(1,0),(18,1),(24,1)]})
    a.box(2,'sling',(-.19,20.46,-5.67),(1.27,14.43,1.22),'83412d',(0,0,-40))
    # Arrow feathers and stitched leather quiver only; the bow stays a real equipped item.
    for n,(x,y,z) in enumerate([(-3.84,23.58,5.46),(-4.7,26,5.75),(-5.32,28.87,5.62)]):
        a.box(2,'quiver',(x,y,z),(3.93,4.07,3.94),'784132',(0,0,15))
    for t in range(4):
        a.box(2,'quiver band',(-2.88-t*.91,19.76+t*3.28,5.41),(4.36,.79,4.31),'cd8a49',(0,0,15))
    a.box(2,'quiver bottom',(-3.11,20.53,5.43),(3.92,3.44,3.94),'5c3330',(0,0,15))
    for i in range(3):
        x=-5.95-i*1.18;y=31.04+i*.23
        a.box(2,'shaft',(x,y,5.95+i*.56),(.37,5.94,.39),'d3ac71',(0,0,14+6*i))
        a.box(2,'fletching',(x-.68,32.91+i*.33,6+i*.56),(.91,2.32,1.13),'ede7d5',(0,0,14+6*i))
def hooded(a):
    a.empty(range(3,17))
    a.layers(3,'veil',26.86,.04,[(11.93,0,1.56,9.59),(14.62,1.32,4.91,11.66),(14.82,4.74,11.92,10.73),(12.95,11.79,14.56,10.12,0,'742c60')],'702956')
    mask_strip(a,3,13.75,34.65,-5.66,6.7,'702956','a54374','violet')
    a.box(3,'fold over face',(0,29.67,-4.95),(12.49,4.55,2.85),'823466')
    wrap(a,3,30.02,-6.36,12.16,'a14c77')
    for s in (-1,1):
        a.box(3,'cheek wrap',(s*6.49,31.95,-2.13),(3.02,8.08,7.58),'752759',(0,0,-s*13))
        a.box(3,'arched cowl',(s*4.79,39.63,-3.84),(4.02,5.61,4.25),'793064',(0,0,s*23))
        a.box(3,'cowl seam',(s*2.29,36.19,-5.36),(1.11,5.81,1.19),'863266',(0,0,-s*39))
        a.box(3,'edge piping',(s*2.72,35.85,-5.89),(.43,5.15,.43),'c65f97',(0,0,-s*39))
        a.box(2,'folded shawl',(s*2.47,24.38,-4.33),(5.86,3.43,2.42),'772356',(0,0,-s*25))
        a.box(1,'silk hem',(s*2.22,13.08,-4.72),(1.17,6.14,.85),'f1e1d1',(0,0,s*42))
    a.box(3,'hood',(0,41.4,.87),(10.72,5.87,9.37),'793460',(21,0,0))
    a.box(3,'folded tip',(0,43.39,3.27),(7.73,4.07,6.84),'87356a',(25,0,0))
    a.box(3,'kerchief back',(0,38.11,5.22),(8.93,8.33,3.48),'562246',(-13,0,0))
    a.costume({'8d376c':[17,23,(2,1),(18,0),(24,0)],'472046':[20,26,21,27],'dbb6b0':[(1,4),(1,5)],'ecbda9':[19,25]})
    a.box(2,'neck inset',(0,24.66,-5.33),(1.99,2.47,.63),'ffdbbc',(0,0,45))

ART.update({'mo_jiao_jin':gold,'gong_shou':archer,'mo_jiao_nv':hooded})

# The soldiers share the NPC behaviour and rig profile. Their true meshes differ at the pack,
# collar, shoulder and hood. No virtual weapon, banner, leash or item is baked into either hand.
troops={
 'mo_jiao_bing':('regular','26243a','323149','76658b','3e5878','a5693d'),
 'mo_jiao_bing_mu':('wood','172e31','224139','52935b','81bb55','cbb879'),
 'mo_jiao_bing_shui':('water','192740','1c365d','357fba','64cadd','a8e4f3'),
 'mo_jiao_bing_huo':('fire','382032','562638','b42e2b','f25324','ffbe50'),
 'mo_jiao_bing_tu':('earth','372837','5e4030','a66937','cb9141','f0bd63'),
 'mo_jiao_bing_bai':('white','372b39','f7f2e4','d5c9b2','b03841','ebb15e'),
 'mo_jiao_bing_lei':('thunder','262244','302343','664396','aa6aee','ffc847'),
 'mo_jiao_bing_yi':('medic','3d293e','674052','972e46','fce9cf','b3dfc5'),
 'mo_jiao_bing_chi':('scout','1d283b','283148','434965','7ebcc1','7694a2')
}
def device(kind,cloth,ink):
    # A miniature embroidered badge on the backpack and a matching smaller badge on the breast.
    p=tile(25,25,cloth,0,.65);d=ImageDraw.Draw(p)
    d.polygon([(12,0),(24,12),(12,24),(0,12)],fill=rgb(cloth,.64),outline=rgb(ink))
    def line(x,w=2):d.line(x,fill=rgb(ink),width=w)
    if kind=='wood':
        line([(5,9),(19,9)]);line([(12,4),(12,20)]);line([(12,9),(6,16)]);line([(12,9),(18,16)])
    elif kind=='water':
        for z in [10,14]:line([(5,z+1),(9,z-1),(13,z+1),(17,z-1),(20,z)])
        line([(12,5),(12,7)])
    elif kind=='fire':
        d.polygon([(6,14),(7,9),(10,12),(12,4),(16,12),(17,9),(18,14),(14,18),(12,12),(10,18)],rgb(ink))
    elif kind=='earth':
        line([(6,15),(9,10),(11,12),(14,7),(18,15),(6,15)])
        line([(10,18),(15,18)])
    elif kind=='thunder':
        d.polygon([(12,4),(16,5),(12,11),(18,10),(9,21),(12,13),(7,14)],rgb(ink))
    elif kind=='medic':
        line([(6,12),(18,12)],4);line([(12,6),(12,18)],4)
    elif kind=='scout':
        line([(5,11),(13,15),(19,9),(12,12),(5,11)])
    elif kind=='white':
        line([(7,13),(12,8),(17,13),(12,17),(7,13)])
        line([(12,4),(12,9)])
    else:line([(6,10),(12,14),(18,10),(12,17),(6,10)])
    return p
def ranks(a):
    kind,hood,dress,deep,cloth,light=troops[a.k]
    a.cubes(18)[0].pop('moods',None)
    a.costume({hood:[18,19,20,21,22,23,24,25,26],dress:[2,3,28,30,34,36,41,48],
               cloth:[4,5,7,8,31,37],deep:[6,10,11,12,13,44,51],light:[14,15,16]})
    style=kind if kind in ('scout','medic','white') else 'soldier'
    mask_strip(a,17,14.86,29.31,-5.977,6.85,hood,'895879'if style=='scout'else '845348',style)
    a.stretch(a.cubes(25)[0],1.32,1.2,.8)
    a.shift(a.cubes(25)[0],0,0,.45)
    wrap(a,17,24.77,-9.03,10.28,blend(hood,deep,.37),11)
    # The base model's jaw flick and hand anchors are also used by the white duel stage.
    for s in [-1,1]:
        a.box(17,'hood drape',(s*7.27,25.94,-.71),(2.66,7.19,9.96),hood,(0,0,s*13))
        a.box(17,'fold',(s*7.7,27.34,-3.81),(.91,6.14,4.31),rgb(hood,1.21),(0,0,s*13))
        b=27 if s>0 else 33
        a.box(b,'binding',(s*6.67,19.65,-.01),(4.38,.81,5.15),cloth)
        a.box(b,'border',(s*6.67,19.07,-.01),(4.28,.34,5.17),rgb(light,.81))
    a.box(1,'trim',(.99,16.18,-4.52),(.38,12.11,.37),light,(0,0,-32))
    a.box(1,'insignia',(2.19,17.55,-4.68),(3.22,3.22,.61),deep,north=device(kind,deep,light))
    a.box(9,'back sign',(0,16.03,8.93),(5.21,5.21,.71),deep,back=device(kind,deep,light))
    if kind=='regular':
        a.box(17,'hood tie',(2.63,32.58,9.12),(3.77,4.8,2.06),'3d3755',(-7,-12,37))
        a.box(17,'skullcap edge',(0,32.87,-5.28),(15.72,.56,1.62),'39324e',(0,0,2))
    if kind in ['fire','wood','earth','water']:
        a.box(17,'flag colour',(0,33.49,-.16),(16.42,1.56,12.39),deep)
        a.box(17,'rim',(0,34.24,-.16),(16.62,.38,12.58),cloth)
        a.box(17,'tie',(-6.19,33.86,5.29),(3.71,2.99,3.2),cloth,(0,0,26))
        a.box(17,'button',(-6.27,33.48,-6.47),(1.51,1.51,.55),light,(0,0,45))
    if kind=='wood':
        for s,j in [(1,27),(-1,33)]:
            for i in range(3):a.box(j,'woven shoulder',(s*(6.37+i*.48),20.04-i*.82,.04),(4.46,1.24,5.73),('305035','618648','8ba34d')[i],(0,0,-s*17))
        for i in (-1,0,1):
            a.box(17,'leaf knots',(-6.37+i*.9,33.06,7.68),(1.52,4.88,2.92),rgb(cloth,1-.12*i),(23,0,i*27))
        for i in [-1,1]:
            a.box(9,'reed tube',(i*5.48,16.79,6.22),(2.14,9.47,2.75),'819452',(0,0,-i*7))
            a.box(9,'reed tie',(i*5.3,16.41,6.31),(2.56,1.36,3.12),'b99a4e',(0,0,-i*7))
    if kind=='water':
        for i in (-1,1):
            a.box(17,'flowing headband',(i*6.97,29.81,6.59),(2.37,10.23,1.55),cloth,(16,0,-i*14))
            a.box(17,'headband ends',(i*7.83,24.46,6.12),(1.93,4.17,1.18),deep,(-12,0,i*17))
            for j in [27 if i>0 else 33]:
                a.box(j,'wave',(i*6.61,19.94,-2.71),(3.73,1.43,.55),light,(0,0,-i*12))
        a.box(17,'headband piping',(0,32.72,-6.37),(12.26,.47,.52),light,(0,0,4))
        for j,y in enumerate([13.47,15.41,16.9]):
            a.box(9,'water skin',(4.45,y,7.62),((2.72,3.84,1.63)[j],2.08,(2.16,3.39,1.52)[j]),(cloth,deep,light)[j])
    if kind=='fire':
        for s in [-1,1]:
            a.box(17,'lappet',(s*6.71,31.92,-5.83),(2.52,3.66,1.56),deep,(0,0,s*28))
            a.box(17,'flame stitch',(s*6.84,33.81,-6.57),(1.85,.56,.29),light,(0,0,s*30))
            a.box(17,'side knot',(s*7.26,33.05,5.44),(2.66,5.54,2.41),cloth,(50,-s*18,s*45))
            a.box(9,'oil flask',(s*4.84,14.01,7.93),(2.8,4.51,2.55),deep)
            a.box(9,'cap',(s*4.84,16.66,7.93),(2.06,.96,2.12),light)
        a.box(1,'scarf',(0,20.67,-4.15),(9.11,2.22,2.55),'a11e1b',(0,0,7))
    if kind=='earth':
        a.box(17,'brass brow',(0,33.51,-6.31),(13.9,1.86,.76),light)
        for s,j in [(1,27),(-1,33)]:
            a.box(17,'temple plate',(s*7.89,30.24,-2.44),(1.84,6.19,6.44),deep,(0,0,-s*4))
            a.box(17,'stud',(s*5.71,33.57,-6.88),(.94,.82,.45),deep)
            for n in range(3):
                a.box(j,'lamellar',(s*(6.54+n*.36),20.1-n*1.03,0),(5.1,.96,6.15),(cloth,deep,cloth)[n],(0,0,-s*8))
            a.box(9,'leather guard',(s*4.03,16.07,8.25),(1.51,5.97,1.44),light)
    if kind=='white':
        a.box(17,'ivory headband',(0,33.72,0),(16.29,2.57,12.69),dress)
        a.box(17,'vermillion trim',(0,33.04,-.19),(16.48,.51,12.65),cloth)
        a.box(17,'red seal',(0,34.04,-6.49),(1.87,1.87,.54),cloth,(0,0,45))
        for s in [-1,1]:
            a.box(17,'ribbon tie',(s*6.93,28.62,7.25),(2.16,10.3,1.51),dress,(12,0,s*16))
            a.box(1,'lapel',(s*3.21,18.47,-3.94),(1.08,5.22,.54),deep,(0,0,-s*22))
        a.costume({'a44034':[6,31,37],'ada6a3':[43,50],'514552':[45,52]})
    if kind=='thunder':
        a.box(17,'forehead plate',(0,33.48,-5.95),(12.43,2.21,.66),deep)
        a.box(17,'bolt',(0,33.61,-6.32),(2.02,2.02,.57),light,(0,0,46))
        for s in [-1,1]:
            a.box(17,'ear guard',(8.09*s,29.9,-.72),(2.16,6.51,6.51),deep,(0,0,-s*3))
            a.box(17,'ear rivet',(9.22*s,29.9,-.72),(.54,3.49,3.49),light,(45,0,0))
            a.box(9,'powder case',(5.62*s,16.27,6.76),(3.22,7.72,4.05),'554471')
            for y in [13.46,18.97]:a.box(9,'iron hoop',(5.62*s,y,6.76),(3.42,.7,4.27),'b3924d')
        for n in range(3):a.box(1,'fuse packet',(-2.96+n*2.62,13.32,-4.52),(1.97,2.95,1.17),'9873b9',(0,0,-6))
    if kind=='medic':
        a.box(17,'folded turban',(0,33.66,0),(16.45,2.67,12.3),'f7e6c7')
        a.box(17,'turban detail',(0,33.65,-6.21),(4.25,3.8,.43),deep,north=device(kind,deep,'ffe7c3'))
        a.box(1,'silk crossing',(0,16.8,-4.59),(1.87,13.4,.62),'ccac8a',(0,0,36))
        a.box(9,'chest',(0,16.35,8.23),(11.11,7.32,2.81),'6a372c')
        a.box(9,'chest seal',(0,16.44,9.73),(5.59,5.79,.5),deep,back=device(kind,deep,cloth))
        for s in [-1,1]:
            a.box(9,'metal binding',(s*4.58,16.41,9.51),(.74,7.54,.88),'deb268')
            a.box(1,'pouch',(s*4.76,10.05,-3.61),(3.03,3.46,3.22),'884737')
    if kind=='scout':
        for j in range(10,17):a.stretch(a.cubes(j)[0],.81,.86,.67,(0,18,4))
        a.empty(19,20,21,22)
        a.box(17,'light hood',(0,33.51,.16),(13.86,3.07,10.78),'233147')
        a.box(17,'head cord',(0,32.14,-.06),(16.36,.72,12.44),cloth)
        a.box(17,'plume base',(6.37,32.31,2.51),(3.37,1.74,2.77),deep)
        for n in range(3):
            a.box(17,'feather',(7.69+n*.9,32.46+.92*n,2.71+n*.47),(2.18,1.14,1.09),('45798a','86afb9','d1daba')[n],(7,0,29))
        a.box(1,'mantle',(0,20.43,0),(13.8,2.11,9.2),'374861')
        a.box(17,'scarf tail',(-4.68,27.72,5.45),(2.48,10.21,1.49),'538a92',(12,0,35))
        # Pin badge to the thinner pack.
        for c in a.cubes(9):
            if c['name']=='back sign':a.shift(c,0,.34,-1.56)

ART.update({key:ranks for key in troops})

def predator_eye(m,spider,side):
    # Pointed lime spider eyes vs. amber outer iris with a green vertical slit.
    pic=tile(26,24,'613b68' if spider else '572b58',0,.2)
    d=ImageDraw.Draw(pic)
    angry=m in ('fight','cast','guard','alert')
    wide=m=='surprise'
    t=3 if wide else 7 if angry else 5
    if m in ('blink','dead','hurt'):
        d.line([(3,10),(10,14),(21,15)],fill=rgb('311633'),width=2)
    else:
        d.polygon([(3,t-2),(11,t),(16,t+3),(23,19),(13,20),(7,18),(4,15)],fill=rgb('331332'))
        d.polygon([(5,t),(10,t+1),(16,t+6),(20,17),(11,18),(6,15)],fill=rgb('84c537' if spider else 'ed7628'))
        d.polygon([(6,11),(11,12),(17,17),(10,17),(6,15)],fill=rgb('cbf643' if spider else 'ffb842'))
        d.polygon([(11,t+2),(13,t+4),(14,13),(12,18),(10,14)],fill=rgb('f3ffe3' if spider else '86de32'))
        d.line((12,t+5,12,16),rgb('ffffff' if spider else '2d2131'))
        d.rectangle((8,t+3,9,t+4),rgb('ffffbc'))
    return pic if side==1 else ImageOps.mirror(pic)
def scutes(upper):
    if upper:
        im=tile(36,36,'65385e',0,.41);d=ImageDraw.Draw(im)
        for row in range(5):
            for i in range(-1,5):
                x=9*i+(row%2)*5;y=8*row
                d.line([(x,y),(x+4,y+4),(x+9,y)],rgb('804568'))
                d.line([(x+2,y),(x+4,y+1),(x+6,y)],rgb('502451'))
        return im
    im=tile(36,36,'f0c7da',0,.37);d=ImageDraw.Draw(im)
    for y in [0,12,24,36]:
        d.line([(0,y-3),(7,y),(19,y+2),(28,y),(36,y-3)],rgb('a86793'),1)
        d.line([(1,y-1),(9,y+2),(21,y+3),(32,y)],rgb('ffe4ee'),1)
    return im
def cobra(a):
    # The hood moves independently. Paired solid ribs replace the original paper-thin membrane.
    a.empty(13)
    for s in [-1,1]:
        profile=[(4,28.9,37.67),(6.21,26.1,39.97),(8.42,26.3,42.27),(10.63,27.49,44.31),(12.84,28.68,46.21),(15.05,30.76,46.77),(17.26,33.31,44.97),(18.77,36.28,42.19)]
        for i,(x,b,t) in enumerate(profile):
            mid=(b+t)/2;dep=-23.99+(i-3)**2*.194
            col=blend('bc77a1','fce2f2',i/7)
            img=tile(8,52,col,0,.23);d=ImageDraw.Draw(img)
            for f,k in [(0.19,.31),(0.44,.16),(.7,.11)]:
                y=round((t-(29.66+f*7.1+k*x*2.11))/(t-b)*52)
                d.line([(0,y-3),(7,y+2)],rgb('a45b90'),2)
                d.line([(0,y),(7,y+5)],rgb('ffe6eb'))
            if s<0:img=ImageOps.mirror(img)
            a.box(13,'hood pleat',(s*x,mid,dep),(2.41 if i<7 else 1.39,t-b,2.32),col,(0,0,0),north=img)
            a.box(13,'hood rim',(s*x,t-.31,dep),(2.76 if i<7 else 1.31,1.49,2.49),'813e71',(0,0,s*(34 if i<5 else -14 if i==5 else -48)))
            a.box(13,'hood spine',(s*x,mid,dep+1.34),(2.26 if i<7 else 1.35,t-b-.44,1.07),'823d73')
    a.costume({'642f60':[15,16,17,27],'3e1d3d':[18,19],'f5efd7':[22,23,24,25],'cc3366':[30,31,32]})
    up=a.slot(scutes(True));low=a.slot(scutes(False))
    for j in [2,5,7,9,11,*range(34,51,2),51]:
        c=a.cubes(j)[0]
        a.dye(c,'61315e')
        c['faces']['down']=low;c['faces']['up']=up
        for side in ['east','west']:
            panel=scutes(True)
            panel.paste(scutes(False).crop((0,0,36,9)),(0,27))
            c['faces'][side]=a.slot(panel)
        if j in [7,9,11]:c['faces']['north']=low
    for idx,s in [(20,1),(21,-1)]:
        c=a.cubes(idx)[0]
        a.dye(c,'572b58')
        a.overlay(c,[predator_eye(m,False,s)for m in MOODS])
        a.stretch(c,1.33,1.33,1.01)
        a.shift(c,-s*.17,.11,-.44);c['rot'][2]=s*5;c['rot'][1]=-s*25
        a.box(14,'trapezoid snout',(s*3.99,31.03,-38.26),(3.71,4.51,5.66),'67315e',(0,s*16,0))
        a.box(14,'nostril',(s*2.74,31.58,-41.85),(1.11,.74,.56),'321535',(0,0,s*21))
        a.box(14,'temple',(s*5.41,35.24,-29.46),(6.11,3.77,9.16),'6a3663',(10,s*14,s*13))
        a.box(14,'frontal ridge',(s*2.94,35.33,-35.06),(4.91,1.64,6.77),'713865',(-23,0,s*31))
        a.box(26,'jaw bevel',(s*5.07,26.89,-32.99),(2.02,2.47,8.41),'bc7daa',(0,-s*9,0))
        fang=a.cubes(22 if s==1 else 23)[0];a.shift(fang,0,-.27,-2.18)
        a.stretch(fang,1.39,1.19,.72)
        a.shift(a.cubes(24 if s==1 else 25)[0],0,-.56,-2.17)
    a.box(14,'scales',(0,36.85,-30.16),(6.86,1.84,7.97),'854174',(-9,0,0))
    a.box(14,'nose',(0,32.71,-39.61),(5.41,1.89,4.16),'743763',(-11,0,0))
    a.box(26,'throat',(0,25.48,-32.58),(9.62,1.88,9.27),'efc4d8',(-7,0,0))
def rainbow(a):
    colors=['e13a26','fc821a','f7d733','8fc635','168dba','2451b1','9a3d98']
    for j,tone in enumerate(colors):
        keep=5+j*3;c=a.cubes(keep)[0];l,r=c['min'],c['max']
        for u,b in enumerate([1,1.13,.74]):a.dye(a.cubes(keep+u)[0],rgb(tone,b))
        # Half-steps from the flank to the crown soften the old stack of square bricks.
        for s in (-1,1):
            a.box(keep,'abdomen bevel',(s*(r[0]-1.37),r[1]-.29,(l[2]+r[2])*.5),(3.14,3.97,r[2]-l[2]-.04),rgb(tone,1.05),(0,0,s*38))
            a.box(keep,'lower bevel',(s*(r[0]-1.14),l[1]+.41,(l[2]+r[2])*.5),(2.4,2.47,r[2]-l[2]-.02),rgb(tone,.89),(0,0,-s*35))
        c=a.cubes(keep+1)[0]
        width=c['max'][0]*2
        a.box(keep+1,'band edge',(0,c['max'][1]-.019,l[2]+.17),(width+.16,.22,.28),rgb(tone,.73))
        a.box(keep+1,'gloss',(width*.272,c['max'][1]+.021,(l[2]+r[2])*.5),(.14*width,.11,r[2]-l[2]-.56),blend(tone,'fff3de',.43))
    a.costume({'6e396a':[2,28,29,38,42],'451936':[30,34,36],'fff7dd':[39,40,43,44]})
    a.stretch(a.cubes(28)[0],1.06,1.11,1.04)
    a.stretch(a.cubes(32)[0],1.026,1.43,1.05)
    def eyes(m):
        pair=Image.new('RGBA',(52,24));pair.paste(predator_eye(m,True,1),(0,0));pair.paste(predator_eye(m,True,-1),(26,0));return pair
    a.shift(a.cubes(32)[0],0,.42,-.47);a.overlay(a.cubes(32)[0],[eyes(m) for m in MOODS])
    a.box(27,'beak',(0,5.72,-12.4),(4.35,4.35,3.57),'673765',(0,0,45))
    a.box(27,'brow ridge',(0,12.87,-8.61),(8.98,2.45,7.61),'81407a')
    for s in [-1,1]:
        a.box(27,'eye facets',(s*4.57,8.8,-11.08),(2.41,4.88,3.85),'733767',(0,s*20,-s*12))
        a.box(27,'hidden fang',(s*1.36,2.91,-13.34),(.61,2.34,1.13),'f2e9d1',(0,0,-s*6))
        for m in [39,40]if s>0 else [43,44]:a.stretch(a.cubes(m)[0],.71,1.,.85)
    for j in range(8):
        for i,b,col,d in [(46,1,'773972',1),(47,1,'663360',.89),(49,1,'d85a8c',1.1),(50,1,'8e4179',.81),(52,1,'5c2159',.73),(53,1,'40163b',.67)]:
            bone=i+9*j
            c=a.cubes(bone)[0]
            a.dye(c,col)
            if d!=1:
                size=np.subtract(c['max'],c['min'])
                vals=[d,d,d];vals[int(np.argmax(size))]=1.04
                a.stretch(c,*vals)
            if i==49:
                x,y,z=a.bone(bone)['pivot']
                a.box(bone,'rose stud',(x,y,z-1.47),(1.84,1.65,.81),'f0a7bd',(0,0,45))

ART.update({'ju_mang':cobra,'qi_cai_zhu':rainbow})

def qilin_eye(m,side):
    im=tile(25,28,'ec7825',0,.04);d=ImageDraw.Draw(im)
    ink=rgb('582b20');shut=m in ('hurt','dead','blink')
    if shut:
        d.line([(2,15),(10,19),(17,19),(23,16)],ink,2)
        return im if side>0 else ImageOps.mirror(im)
    active=m in ('cast','guard','fight','alert')
    t=1 if m=='surprise'else 3
    d.ellipse([1,t,23,30],rgb('fffaee'),ink)
    d.rectangle((5,21,21,27),rgb('fffbe9'))
    x=16 if side==1 else 16; y=19 if m!='weak' else 21
    iris=5 if m=='surprise' else 6
    d.ellipse((x-iris,y-8,x+iris,y+8),rgb('23506e'),rgb('412629'))
    d.ellipse((x-iris+2,y-6,x+iris-1,y+4),rgb('122235'))
    d.rectangle((x-1,y+5,x+2,y+6),rgb('66a7c1'))
    d.ellipse((x-3*side-1,y-4,x-3*side+1,y-1),rgb('ffffff'))
    if m=='weak' or active:
        y0,y1=(3,14) if active else(16,10)
        d.polygon([(0,0),(0,y0),(24,y1),(24,0)],rgb('ea721f'))
        d.line([(0,y0),(24,y1)],ink,2)
    if side<0:im=ImageOps.mirror(im)
    return im
def guardian(a):
    # Book image 61. Keep brow rotations, blink and the original articulated horns, frill and muzzle.
    a.costume({'ef721f':[3,4,5,6,7,22,23,24,25,91,93,94,100,102,103,110,115,121,126,132,134],
               'ffb622':[8,9,10,11,12,13,71,78,81,88,61,66],
               'ffda3e':[26,27,28,29,30,36,37,38,62,63,64,67,68,69],
               'e56419':[56,57,58,59],'9b3719':[50,51,53,54],
               '9c4321':[96,97,105,106,118,119,129,130]})
    for j in (36,38):a.cubes(j)[0].pop('moods',None)
    for s,x in [(1,40),(-1,43)]:
        a.dye(a.cubes(x)[0],'ef721f')
        a.cubes(x)[0].pop('moods',None)
        a.overlay(a.cubes(x+1)[0],[qilin_eye(m,s) for m in MOODS])
        a.stretch(a.cubes(x+1)[0],1.16,1.09,1.)
        a.shift(a.cubes(x+1)[0],0,-.12,-.13)
        j=70 if s>0 else 80
        a.box(j,'flaming cheek',(s*9.21,29.91,-8.57),(3.32,7.29,6.76),'f3a01d',(23,0,-s*19))
        a.box(j,'golden cheek tip',(s*10.56,32.76,-8.71),(1.94,4.98,4.35),'ffca21',(19,0,-s*23))
        a.box(j,'cheek tuft',(s*10.9,29.62,-8.43),(1.91,4.53,4.84),'ffbe1d',(24,0,-s*34))
        j=60 if s>0 else 65
        a.box(j,'horn fork',(s*5.39,37.55,-10.71),(1.43,3.11,2.24),'ffda38',(9,0,s*11))
        a.box(j,'horn tip',(s*5.22,38.9,-10.46),(1.19,1.17,1.9),'ffec72',(9,0,s*9))
        a.box(21,'muzzle roll',(s*6.01,25.12,-14.93),(3.84,3.16,4.59),'ffce22',(0,0,s*21))
        a.box(21,'nose dot',(s*3.56,27.21,-17.48),(.64,.98,.73),'c77e17',(-4,s*14,s*36))
        a.box(21,'temple',(s*7.71,33.55,-8.28),(1.83,4.43,7.59),'ef7a1d',(0,0,s*15))
        for j in range(3):
            a.box(2,'flank scales',(s*5.36,17.77-j%2*.8,2.43+2.53*j),(.71,2.96,2.32),('f89c21','ffb01d','ff9c16')[j],(45,0,0))
    a.box(21,'snout highlight',(0,27.16,-15.48),(8.11,1.74,4.19),'ffe247')
    a.box(55,'forelock',(1.16,36.1,-12.71),(4.28,5.83,4.24),'f37819',(-22,0,30))
    a.box(55,'eel tip',(-.46,38.53,-11.2),(4.94,1.65,3.99),'ff9126',(-17,0,16))
    a.box(55,'brow point',(1.76,33.85,-13.94),(2.83,2.24,2.27),'df6915',(-3,0,35))
    a.box(135,'tail flame',(0,25.88,26.1),(2.42,3.06,4.79),'ffad15',(-36,0,0))
    a.box(135,'tail tip',(0,26.75,27.14),(1.61,1.73,4.04),'ffda34',(-43,0,0))
    lip=a.box(35,'smile',(0,23.99,-17.38),(10.11,2.55,1.15),'ffcc24')
    def smile(m):
        pic=tile(40,13,'ffd632',0,.07);d=ImageDraw.Draw(pic)
        if m in ('idle','friendly','talk'):
            h=11 if m=='friendly'else 7 if m=='talk'else 5
            d.polygon([(2,2),(9,4),(22,5),(33,4),(38,2),(29,h),(18,h+1),(11,h)],rgb('992626'),rgb('773226'))
            if m!='idle':d.line([(14,h-2),(21,h-1),(25,h-2)],rgb('ff8974'),2)
        elif m in ('surprise','cast','hurt'):d.ellipse((12,2,28,11),rgb('961b1e'),rgb('713321'))
        else:d.line([(9,7),(18,5),(25,5),(30,7)],rgb('812a18'),2)
        return pic
    a.overlay(lip,[smile(m) for m in MOODS])

ART.update({'qi_lin':guardian})
if __name__=='__main__':
    for k in (list(ART) if sys.argv[1:]==['--all'] else sys.argv[1:]):make(k)
