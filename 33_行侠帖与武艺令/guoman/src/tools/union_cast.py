"""Three cast revisions for the supplied 6da1 and dd7e performances.
Model and atlas sources: union_base (private project 28.3). No video textures.
Run from guoman: python src/tools/union_cast.py [--bench].
"""
from pathlib import Path
import math, json, sys, re
from PIL import Image,ImageDraw
from union_portrait import paths,MODELS,WORK,sheet,render
HERE=Path(__file__).resolve().parent
BASE=HERE/'union_base'
MOODS='idle talk friendly surprise alert fight hurt guard weak dead cast blink'.split()
DIRS='north east south west up down'.split()
def rgb(col,shade=1,offset=0):
    if isinstance(col,str): col=bytes.fromhex(col)
    return tuple(max(0,min(255,round(v*shade+offset))) for v in col[:3])+(255,)
def pixel(w,h,base):
    pic=Image.new('RGBA',(w,h),rgb(base))
    return pic,ImageDraw.Draw(pic)
def eye(k,m):
    d=k=='dada'; t=k=='tiaotiao'; s=k=='shali'
    w,h=(36,19) if d else (34,17)
    ground='f2f1e8' if d else '62594a' if t else 'd2538a'
    im,b=pixel(w,h,ground)
    def poly(points,col):b.polygon(points,fill=rgb(col))
    def box(coords,col):b.rectangle(coords,fill=rgb(col))
    def line(coords,col,width=1):b.line(coords,fill=rgb(col),width=width)
    def pt(x,y,c):b.point((x,y),fill=rgb(c))
    cx=w//2
    fierce=m in ('alert','fight','cast','guard')
    close=m in ('friendly','dead','blink','hurt')
    high=m=='surprise'
    dark='161725' if d else '2b191c' if t else '442039'
    iris='454162' if d else '834431' if t else '772d4a'
    for x in range(w):
        for y in range(h):
            im.putpixel((x,y),rgb(ground,1-.033*(x<2 or x>w-3)-.028*(y>h-3)+.03*(y<2)))
    if d:
        # Bamboo grove scholar: high outer corner, elongated ink patches.
        poly([(1,12),(4,8),(6,5),(10,5),(13,7),(16,12),(16,16),(8,17),(3,15)],'222138')
        poly([(1,12),(4,12),(9,15),(14,15),(14,17),(5,17),(2,15)],'393347')
        poly([(5,6),(5,4),(8,4),(13,7),(15,10),(9,7)],'393543')
        box((0,1,2,1),'e6e2da')
        line([(12,18),(15,16),(17,16)],'fdfaf3')
    elif t:
        poly([(0,3),(4,2),(7,3),(12,5),(15,7),(16,13),(14,16),(0,16)],'372321')
        poly([(0,5),(4,4),(10,5),(13,8),(15,12),(15,16),(0,16)],'cf691d')
        poly([(1,9),(4,6),(9,6),(13,9),(14,14),(3,15)],'ef942e')
        poly([(0,16),(0,13),(4,12),(9,14),(15,15),(16,16)],'ddae8b')
        line([(1,4),(2,3),(6,3),(11,5)],'482e21')
    else:
        # Tall ivory face stripe with a raspberry eyelid and two tapered lashes.
        poly([(0,16),(2,9),(4,3),(6,1),(8,2),(12,7),(15,16)],'fff1c8')
        poly([(2,13),(5,7),(7,6),(13,12),(14,16),(2,16)],'d4629a')
        line([(1,11),(3,5),(5,2)],'ee86a5')
        line([(9,4),(12,9),(14,14)],'ffe9bb')
        line([(1,14),(1,9),(4,3)],'9c325c')
    x=9 if d else 8
    y=11 if d else 10
    if not close:
        if high:
            pts=[(x-4,y-5),(x+1,y-5),(x+4,y-3),(x+4,y+3),(x+3,y+5),(x-2,y+5),(x-4,y+3)]
        elif fierce:
            a=1 if m=='guard' else 0
            pts=[(x-5,y-3-a),(x-2,y-3-a),(x+5,y+1-a),(x+5,y+4),(x-1,y+4),(x-4,y+2)]
        elif m=='weak':
            pts=[(x-4,y),(x+4,y-1),(x+4,y+3),(x-3,y+3)]
        else:
            pts=[(x-4,y-3),(x-1,y-5),(x+2,y-4),(x+4,y-1),(x+4,y+4),(x-2,y+4),(x-4,y+2)]
        b.polygon(pts,fill=rgb('fffaf1'),outline=rgb(dark))
        if fierce:
            line([(x-6,y-5),(x-3,y-5),(x+5,y)],dark,2)
            line([(x-5,y-4),(x-2,y-4),(x+4,y)],dark)
        elif m=='weak':line([(x-5,y-1),(x,y-2),(x+4,y-4)],dark,2)
        else:line([(x-5,y-5),(x-2,y-7),(x+2,y-7),(x+4,y-6)],dark,1)
        py=y+(1 if fierce else -1 if high else 1 if m=='weak' else 0)
        px=x+1
        dx,dy=(1,2) if high or m=='weak' else (2,2 if fierce else 3)
        b.ellipse((px-dx,py-dy,px+dx,py+dy+1),fill=rgb('170f1c'))
        line([(px-1,py+dy),(px+1,py+dy)],iris)
        if m not in ('weak',):pt(px-1,py-dy+1,'ffffff')
        if m in ('idle','talk','cast'):pt(px+1,py+1,'ffeaba' if t else 'bfc9ef')
        if s:
            line([(x-3,y-2),(x-6,y-4)],dark)
            line([(x-3,y-1),(x-6,y-2)],dark)
    else:
        line([(x-5,y+1),(x-2,y+(0 if m=='friendly' else 2)),(x+1,y+(0 if m=='friendly' else 2)),(x+4,y+1)],'473350' if d else dark,2)
        if m=='hurt':line([(x-5,y-4),(x-3,y-4),(x+4,y)],dark,2)
        if d and m!='dead':line([(x-3,y+2),(x,y+2),(x+3,y+1)],'c4bdd5')
        if m=='friendly':
            for k2 in range(3):line([(2+2*k2,y+4),(3+2*k2,y+3)],'db927f')
    im.paste(im.crop((0,0,cx,h)).transpose(Image.Transpose.FLIP_LEFT_RIGHT),(cx,0))
    return im
def jaw(key,m):
    t=key=='tiaotiao'
    skin='e3b393' if t else 'f9f7e9' if key=='dada' else 'fff0c7'
    im,b=pixel(24,8,skin)
    b.line([(0,7),(23,7)],rgb(skin,.87))
    b.line([(0,6),(2,6)],rgb(skin,.92));b.line([(21,6),(23,6)],rgb(skin,.92))
    lip=rgb('562c31' if t else '582a43')
    if m in ('talk','surprise','cast','hurt'):
        dx=2 if m=='surprise' else 4 if m=='cast' else 3
        b.rounded_rectangle((12-dx,1,12+dx,6 if m!='talk' else 5),radius=2,fill=rgb('36192a'))
        b.line((11-dx//2,5,13+dx//2,5),fill=rgb('ee8076'))
        if m=='cast':b.line((10,1,14,1),fill=rgb('fff5e2'))
    elif m=='friendly':
        b.line([(7,2),(10,4),(14,4),(17,2)],fill=lip)
    elif m in ('guard','fight','alert'):
        b.line([(8,4),(10,3),(14,3),(16,4)],fill=lip)
        if m=='fight' and t:b.line([(9,4),(15,4)],fill=rgb('fbebce'))
    elif m=='weak':
        b.line([(8,3),(10,4),(14,3),(16,4)],fill=lip)
    else:b.line((9,3,15,3),fill=lip)
    return im

class Paint:
    def __init__(self,k):
        self.k=k
        self.data=json.loads((BASE/(k+'.json')).read_text(encoding='utf-8-sig'))
        self.bones={b['name']:b for b in self.data['bones']}
        self.origin=self.data['bones'][0]['pivot'][0]
        self.atlas=Image.new('RGBA',(512,512),(0,0,0,0))
        old=Image.open(BASE/(k+'.png')).convert('RGBA')
        self.atlas.paste(old,(0,0));self.data['texture']=[512,512]
        self.pool={};self.x=self.left=259;self.y=2;self.next=2
        # Legacy helpers only served to push the alternate eyes through the face.
        # Keep animated transform names, use a single front UV per expression.
        for b in self.bones.values():
            name=b['name']
            if name.startswith(('eyes_', 'mouth_')) or (name.startswith('face_') and name!='face_normal'):
                b['cubes'].clear()
    def slot(self,im):
        w,h=im.size
        if self.x+w>=511:self.x=self.left;self.y=self.next
        x=self.x;y=self.y;assert y+h<511,(self.k,w,h,y)
        self.atlas.paste(im,(x,y));self.x+=w+2;self.next=max(self.next,self.y+h+2)
        for i in [0,w-1]:
            self.atlas.paste(im.crop((i,0,i+1,h)),(x+(-1 if i==0 else w),y))
        for i in [0,h-1]:
            self.atlas.paste(im.crop((0,i,w,i+1)),(x,y+(-1 if i==0 else h)))
        return [x,y,x+w,y+h]
    def material(self,c,color,trim=None,mark=None):
        for side in DIRS:
            a,b={'north':(0,1),'south':(0,1),'east':(2,1),'west':(2,1),'up':(0,2),'down':(0,2)}[side]
            wid,ht=[max(3,round(c['max'][i]-c['min'][i])) for i in (a,b)]
            axis=0 if side in ('north','south') else 1 if side in ('east','west')else 2 if side=='up' else 3
            distinct=mark if side=='north' else None
            ident=(color,trim if axis<2 else None,distinct,axis,wid,ht)
            if ident not in self.pool:
                tint=(1,.92,1.08,.8)[axis]
                pic,b0=pixel(wid,ht,color)
                for y in range(ht):
                    for x in range(wid):
                        fac=tint*(1+.055*(1-y/ht)+.012*((x+3*y+x*y)%5-2))
                        if y==0:fac*=1.08
                        if y==ht-1:fac*=.875
                        if x in (0,wid-1):fac*=.951
                        pic.putpixel((x,y),rgb(color,fac))
                if trim and axis<2:
                    b0.line((0,ht-1,wid-1,ht-1),fill=rgb(trim,tint*.88))
                    if ht>4:b0.line((0,ht-2,wid-1,ht-2),fill=rgb(trim,tint*1.04))
                if distinct:
                    pic=pic.resize((wid*2,ht*2),Image.Resampling.NEAREST)
                    self.emblem(pic,distinct)
                self.pool[ident]=self.slot(pic)
            c['faces'][side]=self.pool[ident]
        return c
    def emblem(self,pic,mark):
        w,h=pic.size;x=w//2;y=h//2;b=ImageDraw.Draw(pic)
        if mark=='clasp':
            b.ellipse((0,0,w-1,h-1),fill=rgb('c27738'),outline=rgb('ffe694'))
            b.line([(x,y-2),(x-2,y),(x,y+2),(x+2,y),(x,y-2)],fill=rgb('efb44f'))
        elif mark=='cloud':
            b.line([(0,h-4),(4,h-4),(6,h-6),(8,h-6),(10,h-4),(w-1,h-4)],fill=rgb('ffd275'))
            b.line([(2,3),(x,6),(w-3,3)],fill=rgb('faac38'))
        elif mark=='reed':
            b.line([(1,h-1),(w-1,2)],fill=rgb('849cbc'))
            for xx,yy in [(2,h-4),(w-4,h-7)]:
                b.line([(xx,yy),(xx+3,yy-1)],fill=rgb('9ab5cb'))
        elif mark=='fold':
            b.line([(1,1),(x,3),(w-2,1)],fill=rgb('f8e7b0'))
        elif mark=='petal':
            b.line([(x-2,y),(x,y-2),(x+2,y),(x,y+2),(x-2,y)],fill=rgb('ffeac8'))
            b.point((x,y),fill=rgb('d983a9'))
        elif mark=='fur':
            for a0,b1 in [(2,2),(w-4,3),(x,h-4)]:
                b.line([(a0,b1),(a0+2,b1),(a0+2,b1-1)],fill=rgb('ef78a2'))
        elif mark=='knot':
            for row in [5,10,15]:
                b.line((x-3,row,x+3,row),fill=rgb('d3eff0'))
                b.point((x,row-1),fill=rgb('4c808e'))
        elif mark=='shine':
            b.line((1,0,x,0),fill=rgb('ffc076'))
    def add(self,bone,name,pos,size,color,trim=None,mark=None,angle=(0,0,0)):
        x,y,z=pos;pos=(self.origin+x,y,z)
        pt=lambda sign:[round(a+sign*w*.5,4)for a,w in zip(pos,size)]
        cube={'name':name,'pivot':pos,'min':pt(-1),'max':pt(1),'rot':list(angle),'faces':{}}
        self.bones[bone]['cubes'].append(cube)
        return self.material(cube,color,trim,mark)
    def wipe(self,*names):
        for n in names:self.bones[n]['cubes'].clear()
    def face(self,eyes,lip):
        for c,fn in [(eyes,eye),(lip,jaw)]:
            c['moods']={m:self.slot(fn(self.k,m))for m in MOODS}
            c['faces']['north']=c['moods']['idle']
    def icon(self):
        # Use the same expression atlas as the in-world actor. Retain the crest frame.
        im=render(self.k,0,'alert',h=500,width=400,pitch=0,background=(0,0,0,0))
        y={'shali':27,'dada':31,'tiaotiao':30}[self.k]
        h={'shali':155,'tiaotiao':168,'dada':188}[self.k]
        pic=im.crop((81,y,319,y+h)).resize((25,19),Image.Resampling.NEAREST)
        file='qixia_egg_hero_'+self.k+'.png'
        medal=Image.open(BASE/file).convert('RGBA')
        source=medal.copy()
        jade={'shali':'5b334f','dada':'27516b','tiaotiao':'2f535e'}[self.k]
        for v in range(5,26):
            for u in range(4,29):
                radius=math.hypot(u-15.5,v-15)
                if radius<=10.8 or (7<=u<=24 and v>=10) or 6<=v<=22 and 5<=u<=26:
                    medal.putpixel((u,v),rgb(jade,.85+v*.011))
        medal.paste(pic,(4,6),pic)
        for y in range(32):
            for x in range(32):
                dist=math.hypot(x-15.5,y-15)
                if y<27 and 10.82<dist<13.9:
                    rim='ffdc88' if dist<11.83 else ('f4ab4e' if y<17 else 'bd7035') if dist<13.12 else '773d23'
                    medal.putpixel((x,y),rgb(rim))
                if 3<=y<=25 and 13.9<=dist and (x==4 or x==28 or 6<=x<=25 and 6<=y<=25):
                    medal.putpixel((x,y),source.getpixel((x,y)))
        b=ImageDraw.Draw(medal)
        for x in [3,28]:
            b.line((x-1,15,x+1,15),fill=rgb('ffe0a3'))
            b.line((x,14,x,16),fill=rgb('fff7da'))
        medal.save(paths(self.k,False)[1].parents[2]/'item'/file)
    def write(self):
        model,texture=paths(self.k,False)
        self.atlas.save(texture)
        model.write_text(json.dumps(self.data,ensure_ascii=False,separators=(',',':'))+'\n',encoding='utf-8')
        print(self.k,'cubes',sum(len(b['cubes'])for b in self.bones.values()),'atlas last row',self.next)

def twin(k):
    a=Paint(k);t=k=='tiaotiao';root=('Tiaotiao' if t else 'Shali')+'_'
    head=root+'head';chest=root+'chest';hips=root+'hips';box=a.add
    fur='62594a' if t else 'd2538a'
    skin='e1b192' if t else 'fbe9b9'
    cloth,lining,trim=('4fa3c4','437698','9ad3e2') if t else ('3294a5','24516c','8cdbd4')
    silk,bright,dark=('dd7a1c','ffca42','8e3f23') if t else ('644274','ea96b8','38233f')
    gold='efac25';light='ffe887'
    for bn,b in a.bones.items():
        name=bn.removesuffix('_2')
        fill={'cranium':fur,'crown':fur,'cheeks':skin,'lower_muzzle':skin,'snout':skin,
              'nose':('632620' if t else '291524'),'silk_jacket':cloth,'coat_skirt':(cloth,trim),
              'collar':(lining,trim),'upper_sleeve':cloth,'shoulder_seam':trim,
              'sleeve':(cloth,lining),'cuff':(trim,'eaf5e9'),'paw':skin,
              'trousers':'3a5885' if t else 'e2d0e2','leggings':'35557c' if t else '977bad',
              'boot_cuff':('213554' if t else '5e416b','628caf' if t else 'af83c7'),
              'boot':'213451' if t else '473251','toe':'324c6a' if t else '674679',
              'girdle':(silk,dark),'sash_end':(silk,bright),'clasp':(bright,dark),
              'lapel':trim,'nape_scarf':silk,'bound_hair':fur,'ribbon':bright,
              'hair_tie':gold,'bow_loop':silk,'ear':fur,'cheek_tuft':fur,'brush_root':fur,
              'plume_lower':'b83c72','plume_body':('d34c86',None,'fur'),'plume_crest':'e86c99',
              'golden_crest':'f7c443','curled_tip':'ffdc63'}.get(name)
        if fill:
            for cube in b['cubes']:a.material(cube,*((fill,) if type(fill)==str else fill))
    a.wipe('eye_mask','nose','lower_muzzle','snout','cheeks','lapel','girdle','clasp','sash_end')
    eyes=box('eye_mask','brow',(0,36.735,-5.717),(15.97,8.57,.655),fur)
    box('cheeks','cheeks',(0,31.835,-4.665),(14.78,4.49,4.32),skin)
    box('snout','snout',(0,32.361,-6.265),(11.05 if t else 9.483,3.676,3.486),skin)
    lip=box('lower_muzzle','lower_muzzle',(0,30.739,-6.487),(10.66,3.438,3.33),skin)
    a.face(eyes,lip)
    box('nose','nose',(0,34.112,-8.342),(3.058 if t else 2.24,1.65 if t else 2.338,1.792),'792e24' if t else '211020')
    box('nose','nose_tip',(.12,33.438,-8.342),(1.803,.756,1.53),'591c21' if t else '281424')
    box('nose','nose_light',(.51,34.632,-9.274),(.916,.393,.17),'bf6c42' if t else '703951')
    for side in [-1,1]:
        suf='_2' if side==1 else ''
        box('paw'+suf,'thumb',(side*5.095,15.315,-2.013),(1.49,1.708,1.717),skin)
        box('sleeve'+suf,'lining',(side*6.65,18.97,1.62),(5.062,4.765,3.88),lining,trim,angle=(-8,0,0))
        box('sleeve'+suf,'silk_seam',(side*8.663,19.81,-2.75),(.824,3.646,.365),trim)
        box('boot'+suf,'sole',(side*3,.52,-1.292),(4.966,.819,7.52),dark if not t else '14233c')
        box('boot'+suf,'slipper',(side*3,2.483,-4.176),(4.623,.825,1.688),lining if t else '83618c')
    if t:
        a.wipe('long_tabard','outer_tabard','cap_band','official_cap','hat_pin','cheek_tuft','cheek_tuft_2')
        # A flared official's hat with a single transverse pin.
        box('cap_band','base',(0,41.9,0),(6.13,.789,6.54),'c26d18',gold)
        box('official_cap','sides',(0,43.220,0),(6.322,2.763,5.811),gold)
        box('official_cap','eaves',(0,45.067,0),(7.421,1.905,6.437),'f3ad22','c37620')
        box('official_cap','top',(0,45.863,0),(6.628,.451,5.439),'fbd85d')
        box('hat_pin','pin',(0,42.846,-.237),(11.386,.59,.88),'f1bc42')
        for sign in [-1,1]:
            box('hat_pin','pin_end',(sign*5.603,42.873,-.236),(1.188,1.19,1.242),light)
            box('official_cap','fold',(sign*2.22,43.54,-3.03),(.527,2.53,.353),'f8c95b')
            ear='ear'+('_2' if sign==1 else '')
            a.wipe(ear)
            box(ear,'ear',(sign*8.379,34.98,-.731),(4.68,4.701,3.514),'94644c')
            box(ear,'rim',(sign*8.699,34.99,-1.47),(3.41,5.46,2.487),skin)
            box(ear,'lobe',(sign*8.841,34.943,-2.05),(4.894,3.391,2.174),skin)
            box(ear,'inside',(sign*8.89,34.933,-3.16),(2.58,2.327,.362),'b8745e')
            box(ear,'curl',(sign*8.493,34.57,-3.373),(1.473,.991,.27),'e4a782')
            box('cheeks','whisker',(sign*6.835,32.035,-6.657),(1.294,2.726,1.533),'866354',angle=(0,0,sign*14))
            box('cheeks','ruff',(sign*7.9,33.248,-4.566),(1.501,3.079,2.995),'74614e',angle=(0,0,-sign*9))
            box('lapel','collar',(sign*2.182,24.713,-3.823),(3.405,8.175,.937),silk,angle=(0,0,-sign*31))
            box('lapel','binding',(sign*3.41,24.592,-4.024),(.552,8.307,.831),bright,angle=(0,0,-sign*31))
        box('outer_tabard','surcoat',(0,19.476,-3.941),(6.295,6.689,1.053),silk)
        box('girdle','belt',(0,17.51,.092),(11.255,1.575,8.317),'ad541c',gold)
        box('clasp','mirror',(0,21.61,-4.798),(4.941,4.758,1.225),'ea941c',None,'clasp')
        box('clasp','gem',(0,21.61,-5.418),(1.87,1.755,.381),'a54d24',angle=(0,0,45))
        box('long_tabard','golden_tail',(.032,12.656,-4.153),(5.524,8.743,1.174),silk,'f8b33d','cloud',angle=(6,0,-4))
        box('sash_end','back_ribbon',(.549,13.402,4.535),(4.13,7.34,.628),'d7741d','ffc654',angle=(-14,0,10))
        box('sash_end','knot',(.1,17.17,4.196),(3.557,2.133,1.667),'f69e2e')
        box('nape_scarf','nape',(0,25.604,3.649),(7.6,4.844,1.03),silk,'ffb02f')
    else:
        a.wipe('swept_fringe','fringe_tip','ribbon','ribbon_2')
        # Forelock, tied head scarf and plum dimple on the screen-right cheek.
        box('swept_fringe','scarf',(0,40.555,-.05),(16.616,2.719,11.753),'ed7569','dd4b67')
        box('swept_fringe','crown',(0,41.478,-3.24),(6.048,2.603,6.335),'ffce42')
        box('swept_fringe','lock',(-.722,40.189,-6.23),(4.536,3.91,1.727),'ffdb52',angle=(0,0,14))
        box('fringe_tip','curl',(-.763,38.61,-6.36),(2.244,2.509,1.403),'f2b239',angle=(0,0,-19))
        box('fringe_tip','sparkle',(.434,41.201,-7.161),(1.966,.807,.43),'fff18a',angle=(0,0,14))
        box('cheeks','mole',(-5.764,32.939,-6.985),(.72,.72,.52),'82264f')
        for s in (-1,1):
            suf='_2' if s==1 else ''
            ear='ear'+suf
            box(ear,'inner',(s*5.739,42.375,-2.04),(2.423,2.908,.354),'fe95a5',angle=(0,0,-s*18))
            box(ear,'tip',(s*6.317,43.787,-.321),(2.356,1.118,2.94),'c34881',angle=(0,0,-s*18))
            box('cheek_tuft'+suf,'dimple',(s*8.44,33.635,-5.192),(2.725,1.356,1.307),'ed6991',angle=(0,0,-s*27))
            box('ribbon'+suf,'bow',(s*2.563,37.604,5.765),(2.383,6.255,1.519),'e96375','ffbd75',angle=(-12,0,-s*16))
            box('boot'+suf,'shoe_flower',(s*3,4.806,-2.856),(2.008,1.783,.686),'956398',None,'petal')
        box('lapel','silk',(1.84,24.406,-3.743),(1.532,7.59,.491),trim,angle=(0,0,-29))
        box('lapel','swallow',(-.949,22.618,-3.901),(1.667,12.94,.893),'77d4ce',angle=(0,0,39))
        box('lapel','jade_edge',(-1.48,22.173,-4.327),(.524,11.327,.314),'bbe3c7',angle=(0,0,39))
        box('girdle','sash',(0,17.477,.091),(11.624,2.942,8.091),silk,'452655')
        box('clasp','flower',(.351,17.606,-4.783),(3.405,2.767,1.795),'af76ab',None,'petal')
        box('sash_end','scarf_a',(-.48,13.536,-4.146),(2.216,7.563,1.103),'794776','efa8ba',angle=(5,0,-17))
        box('sash_end','scarf_b',(1.056,14.142,-4.297),(1.711,5.337,.679),'a86098','f0a9cb',angle=(4,0,19))
        # Continuous yellow sweep around the outer edge of the curled tail.
        box('plume_body','stripe',(0,18.954,19.447),(4.143,11.482,1.526),'fbd153',angle=(-18,0,0))
        box('plume_lower','stripe',(0,14.751,16.807),(3.893,4.347,1.58),'f4ae34',angle=(-29,0,0))
        box('plume_crest','stripe',(0,24.113,20.037),(4.424,6.555,1.62),'ffda5a',angle=(12,0,0))
        for s in (-1,1):
            for bone,y,z,slope,dx in [('plume_lower',14.4,11,-16,4.94),('plume_body',19.22,15.026,-18,6.488),('plume_crest',25.326,16.459,15,5.497)]:
                box(bone,'tail_braid',(s*dx,y,z),(.754,3.057,8.458 if bone!='plume_crest' else 7.089),'f6af36',angle=(slope,0,0))
    return a

def scholar():
    a=Paint('dada');box=a.add
    a.wipe('ear_l','ear_r')
    ink='222437';white='f4f2e8'
    robe='e1e4f3';piping='a2a7cd';sky='59aacd'
    for name,bone in a.bones.items():
        for c in bone['cubes']:
            fill={'head':white,'cheek':white,'brow_plane':'efeee8','tuft':'eeeae4','muzzle':'f9f6ea',
                  'nose':'9c3437','cap':('428ab9','3372a6'),'cap_top':'55adca','orb':'51adce',
                  'orb_sheen':'85d3de','cap_fold':'4199c8','mark':'8ad4ea','neck':'cccde5',
                  'coat':(robe,'b1b4d8'),'bib':'cbc9e2','collar':'a8b3cf','lapel':'b1badd',
                  'fastener':'547497','woven_sash':'657898','upper_sleeve':robe,'shoulder':'c0c8e3',
                  'paw':'171c30','thumb':'2d2c44','forearm':robe,'cuff':('eff1fb',piping,'reed'),
                  'hem':piping,'split_robe':'aeafd3','belt':('757698','565b81'),'braid':'abb6d6',
                  'jade':'71b1c9','buckle':'e6d2ad','trousers':'6a7299','boot':'394064',
                  'boot_band':'62668b','sock_band':'61698f','shoe':'313457','sole':'20223b',
                  'toe':'414967','heel_stitch':'748697','sash':'868aae'}.get(c.get('name'))
            if fill:a.material(c,*((fill,)if type(fill)==str else fill))
    # Panda head, black rounded ears and low folded crest.
    ears=a.bones['head']['cubes']
    ears[:]=[c for c in ears if c['name'] not in ('mark','cap_fold','orb','orb_sheen')]
    for c in ears:
        if c['name']=='nose':
            c['min']=[-1.508,29.827,-8.71];c['max']=[1.508,31.476,-7.22]
        if c['name']=='cap':c['min']=[-4.163,39.295,-5.069];c['max']=[4.163,41.166,2.78]
    box('head','nose_tip',(0,29.842,-8.15),(1.925,.819,1.084),'70272e')
    box('head','nose_glint',(.659,31.08,-8.731),(.989,.37,.135),'ec876d')
    box('head','blue_knot',(0,42.207,-.81),(5.718,4.145,5.36),'4198c4')
    box('head','silk_curve',(0,42.316,-.85),(6.317,2.578,5.431),'58add2')
    box('head','knot_top',(0,44.22,-.62),(4.058,1.603,4.36),'69bbdc')
    box('head','crest_shadow',(0,41.025,-3.682),(6.184,1.479,2.316),'2b76af')
    box('head','fold',(-.279,39.777,-5.006),(3.426,1.884,1.891),'4aa1ce',angle=(0,0,-14))
    box('head','crown_glint',(1.742,43.678,-3.347),(1.377,1.047,.569),'91d9ef')
    box('head','cap_ribbon',(-1.77,40.326,4.218),(3.13,1.782,4.547),sky,angle=(-9,9,0))
    box('head','cap_ribbon_tail',(-3.369,37.197,6.215),(2.717,6.083,1.466),'509bca','8dc7db',angle=(-14,0,-22))
    face=a.bones['face_normal']['cubes']
    face[0]['min']=[-8.467,29.625,-5.727]
    face[0]['max']=[8.467,39.389,-5.372]
    a.material(face[0],white);a.material(face[1],'f9f7e9')
    a.face(face[0],face[1])
    for sign in [-1,1]:
        suffix='_r' if sign<0 else '_l'
        ear='ear'+suffix
        box(ear,'ear',(sign*8.147,37.11,-.513),(5.245,5.484,5.401),ink,angle=(0,0,sign*8))
        box(ear,'round',(sign*8.332,37.553,-.42),(4.032,6.46,5.316),'252637')
        box(ear,'side',(sign*8.721,37.286,-.721),(5.164,3.862,4.791),'242335')
        box(ear,'ear_pad',(sign*8.298,37.15,-3.089),(3.624,4.112,1.067),'1a172b')
        box(ear,'ear_glint',(sign*8.781,38.763,-3.692),(1.916,.637,.21),'43405a')
        box('head','cheek_fluff',(sign*8.619,29.091,-3.256),(2.899,2.428,4.919),'e4e0db',angle=(0,0,sign*25))
        box('fore'+suffix,'wide_cuff',(sign*8.19,14.592,1.975),(5.4,3.46,4.167),'d9d9e8','a2add3',angle=(-9,0,0))
        box('fore'+suffix,'lining',(sign*8.12,13.997,2.34),(5.916,1.263,4.164),'a2afcf',angle=(-9,0,0))
        box('hips','lower_hem',(sign*2.82,9.78,.116),(5.842,1.076,8.447),'dce1ec')
    box('chest','collar_edge',(.01,20.018,-4.662),(.562,14.47,.497),'eef2fc',angle=(0,0,46))
    box('chest','piping',(-2.648,22.562,-4.25),(1.322,7.219,.653),'b4b8d6',angle=(0,0,-46))
    box('chest','closure',(2.6,18.474,-5.216),(3.343,.474,.413),'779bad')
    return a

if __name__=='__main__':
    for k in MODELS:
        a=scholar() if k=='dada' else twin(k)
        a.write()
        a.icon()
    if '--bench' in sys.argv:
        WORK.mkdir(exist_ok=True)
        sheet()
