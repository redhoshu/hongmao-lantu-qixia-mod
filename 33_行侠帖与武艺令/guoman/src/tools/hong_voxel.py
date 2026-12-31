"""Hongmao | pure box rig fitted to the submitted mesh (Blockbench 5.0).
Coordinates in the game rig are 66 units high. It retains the mod's shoulder chains, sword grip
positions, boot contacts and action names. See hong_reference.py for art-reference measurements.
"""
import json, math
from PIL import Image,ImageDraw,ImageOps
from ensemble import MOODS,rgb,tile
BASE='ff8829';BASE2='fb7f22';WHITE='fff9f6';EDGE='e9e2e3'
CLOTH='fffafa';SOLE='ede6e0';BOOT='42315c';BAND='8c5035'

def eyes(m,s):
    # Upper and lower lids share the same outline in 3/4 view. A white vertical catchlight
    # sits above the pupil centre, never floats free of a closing lid.
    im=tile(23,46,BASE,0,.11)
    d=ImageDraw.Draw(im)
    def line(x,c,w=1):d.line(x,rgb(c),w)
    def shape(x,c):d.polygon(x,rgb(c))
    def block(x,c):d.rectangle(x,rgb(c))
    hard=m in ('fight','guard','cast','alert')
    closed=m in ('dead','blink','hurt')
    spent=m in ('hurt','dead','weak')
    surprised=m=='surprise'
    if hard:
        shape([(1,3),(5,4),(12,7),(20,9),(21,12),(15,11),(9,8),(1,6)],'4d2121')
        line([(3,3),(9,5),(15,8)],'773320')
    elif spent:
        line([(3,10),(12,8),(19,4)],'572021',3)
    else:
        o=-2 if surprised else 0
        shape([(2,5+o),(8,5+o),(13,6+o),(17,8+o),(19,10+o),
               (13,9+o),(8,8+o),(2,8+o)],'552124')
        line([(2,5+o),(8,5+o),(13,6+o)],'783028')
    if closed:
        if m=='hurt':
            line([(2,28),(9,32),(18,34),(10,35),(4,38)],'542229',2)
        else:
            line([(1,32),(4,34),(9,35),(14,35),(19,33)],'6d2e24',2)
        return im if s>0 else ImageOps.mirror(im)
    top=11 if surprised else 13
    # Eyelid, warm bounce light on the sclera, the inward gaze and the glint.
    if hard:
        edge=[(1,13),(6,15),(19,22),(20,28),(20,44),(2,44),(1,37)]
        white=[(2,16),(18,24),(19,30),(19,44),(3,44),(2,35)]
    else:
        edge=[(1,44),(1,top+10),(2,top+5),(5,top+1),(8,top),(13,top),
              (17,top+2),(20,top+8),(21,top+14),(21,44)]
        white=[(2,44),(2,top+10),(3,top+6),(6,top+2),(9,top+1),(13,top+1),
               (16,top+3),(19,top+9),(20,top+15),(20,44)]
    shape(edge,'893e20');shape(white,'fffdf8')
    if m=='weak':
        block((0,12,22,24),BASE)
        line([(1,25),(9,23),(19,21)],'5b2526',2)
    px=14 if hard else 12
    py=27 if m=='weak' else 22 if surprised else 25 if hard else 24
    dx=3 if surprised else 5
    foot=41 if surprised else 47
    shape([(px-dx,foot),(px-dx,py+6),(px-dx+1,py+3),(px-1,py),
           (px+1,py),(px+dx-1,py+3),(px+dx,py+6),(px+dx,foot)],'31181c')
    line([(px-dx+1,py+4),(px-1,py+1),(px+1,py+1),(px+dx-1,py+4)],'462124')
    block((px-dx+1,py+7,px+dx-1,foot),'241317')
    k=px+(0 if s==1 else -1)
    block((k,py+3,k+2,py+8),'fffdfa')
    if not surprised:line([(px-dx+1,42),(px-1,43),(px+dx-1,41)],'54262a')
    if m=='friendly':shape([(0,45),(4,43),(10,42),(16,43),(22,45),(22,46),(0,46)],BASE)
    return im if s>0 else ImageOps.mirror(im)

def lips(m):
    im=tile(27,14,'f77e21',0,.2);d=ImageDraw.Draw(im)
    def line(p,t='7c2b13',k=1):d.line(p,rgb(t),k)
    def poly(p,c):d.polygon(p,rgb(c))
    if m in ('friendly','idle','talk','cast','hurt','surprise'):
        if m in ('cast','hurt'):
            poly([(5,6),(9,3),(18,3),(22,6),(23,11),(4,11)],'61181a')
            line([(7,6),(11,5),(15,5),(20,6)],'fff3d7',2)
            line([(9,10),(14,9),(19,10)],'bc3334',2)
        elif m=='surprise':
            d.ellipse((9,2,18,11),fill=rgb('681b1b'),outline=rgb('af4417'))
        else:
            f=m=='friendly';b=12 if f else 11 if m=='idle' else 8
            x=1 if f else 3 if m=='idle' else 6
            poly([(x,0),(11,2),(15,2),(26-x,0),(22-x//2,7),(16,b),(11,b),(6+x//2,7)],'74201b')
            poly([(x+2,2),(13,3),(24-x,2),(18,7),(8,7)],'540f14')
            poly([(7+x//2,b-2),(10,b-4),(17,b-4),(20-x//2,b-2),(16,b-1),(12,b-1)],'ed5749')
            line([(11,b-4),(15,b-4)],'ff8872')
    elif m=='guard':
        poly([(5,7),(8,4),(18,4),(21,6),(21,8),(5,8)],'8c3320')
        line([(7,7),(10,6),(16,6),(19,7)],'ffefd1')
    elif m in ('alert','fight','weak'):
        line([(5,7),(10,5),(17,5),(21,7)],'713020',2 if m=='fight' else 1)
        if m=='fight':line([(8,6),(15,6),(19,7)],'fee3b3')
    elif m=='dead':line([(8,6),(19,6)])
    else:line([(5,3),(10,5),(17,5),(22,3)])
    return im

def construct(a):
    # Keep the named sockets and keyed bones, empty the old costume and facial geometry.
    for bone in a.arr:
        bone['cubes'].clear()
        if bone.get('polys'):bone['polys'].clear()
        bone['rotation']=[0,0,0]
    # No remnants of the old character in the new, editable texture.
    a.tex=Image.new('RGBA',(1024,512));a.left=a.x=2;a.y=2;a.rim=a.row=0;a.pool={}
    a.doc.update(height=66.0,foot=0.,bounds=[-18.,0.,-12.,18.,66.,15.])
    a.doc['original_texture']=[1024,512]
    build_sheath(a)
    def joint(b,p,r=(0,0,0)):
        a.bone(b)['pivot']=list(p);a.bone(b)['rotation']=list(r)
    def box(b,n,p,whd,col,north=None):
        return a.box(b,n,p,whd,col,north=north)
    def slab(b,n,x,bottom,top,front,back,w,col,north=None):
        return box(b,n,(x,(bottom+top)*.5,(front+back)*.5),(w,top-bottom,back-front),col,north)
    def layer(n,b,t,w,z,z1,col,edge):
        # Offset front and back courses keep the corners square with stepped bevels.
        slab(9,n,0,b,t,z,z1,w-2*edge,col)
        if edge:
            for s in (-1,1):
                slab(9,n+' · 侧',s*(w-edge)*.5,b,t,z+edge*1.2,z1-edge*1.2,edge,col)
    joint(9,(0,39.75,0));joint(18,(0,44,-9.5))
    layer('下颌',39.5,40.5,16,-8.25,8.0,'e76b18',1.25)
    layer('下缘',40.5,41.75,20,-9.75,9,'f3781e',1.5)
    layer('两腮',41.75,44.75,23,-10.5,9.75,'fc8221',1.75)
    layer('头部',44.75,59,24,-10,10,BASE,2)
    layer('额顶',59,61.25,21.5,-9,9.5,'ff932a',1.25)
    layer('发根',61.25,62,18,-8,8.25,'ffa12f',1.25)
    # Warm peach inner ears, two little tufts on either cheek.
    for s,j in [(1,44),(-1,48)]:
        joint(j,(s*9,56.25,0))
        for k,(x,y0,y1,w,z,d) in enumerate([(10.25,55,57.5,6.5,-6.5,11.5),
              (9.75,57.5,60,7.5,-6.25,11.5),(10,60,62,7,-6,10.5),(10.75,62,63.5,5.5,-5.5,9.25),
              (11.25,63.5,65,4,-5,7.25),(11.75,65,66,2.5,-4,5.25)]):
            slab(j,'外耳',s*x,y0,y1,z,z+d,w,['e97721','f07f23','fa8523','ff9028','ff9c32','ffaf45'][k])
            if k in (2,3,4):
                slab(j,'桃色耳心',s*(x-.125),y0,y1,z-.17,z+.12,w-1.875,'ffcfbb' if k<4 else 'ffc9aa')
        slab(j,'耳心内沿',s*10.875,58,61.5,-6.875,-5,2.75,'ffd7bd')
        slab(j,'耳贝高光',s*10.875,61.5,63,-6.25,-5.5,2.75,'ffe2c8')
        slab(j,'耳廓折角',s*8.625,61.75,62.75,-6.125,-3,1.625,'ffa142')
        slab(j,'耳缘',s*12.5,56.5,61.75,-6.94,-5.9,.625,'ffc061')
        slab(9,'颊毛上',s*12,44.375,46.625,-5.25,-3.25,2.625,'ffe196')
        slab(9,'颊毛尖',s*13.25,44.25,45.25,-5,-3.25,1,'ffea9e')
        slab(9,'颊毛下',s*11.75,41.875,43.625,-5,-3.0,2.75,'ffda84')
        # Solid, shallow eye sockets. Changing expression never has to move a detached decal.
        c=slab(9,'眉目',s*5.9,44.75,59,-10.125,-9.5,7.55,BASE)
        a.overlay(c,[eyes(m,s)for m in MOODS])
        slab(18,'口鼻',s*1.5,43.5,45.5,-11.25,-9,3,'ff9028')
        slab(18,'嘴角',s*3,43.75,45,-11,-9.5,1,'ff9028')
    c=slab(18,'口形',0,39.9,43.75,-10.625,-8,7.75,'f77e21')
    a.overlay(c,[lips(m)for m in MOODS])
    slab(18,'鼻尖',0,45.125,46.5,-11.75,-10.0,2.75,'271720')
    slab(18,'鼻下',0,44.75,45.125,-11.6875,-10.25,1.5,'321b22')
    slab(18,'鼻线',0,43.5,44.875,-11.375,-10.875,.25,'90371c')
    slab(18,'鼻光',.625,46,46.25,-11.8125,-11.625,.75,'6d4a47')
    # A crooked lightning stripe on the forehead. The brow clips do not move this marking.
    for x,b,t,w,z in [(-.4,55,56,.65,-10.16),(-.25,56,57.75,1.125,-10.16),(.375,57.75,59,2.5,-10.16),
                       (.05,59,60.5,1.75,-9.19),(.775,60.5,61.25,1.875,-9.19),(.875,61.25,62,1.5,-8.125)]:
        slab(9,'额心折纹',x,b,t,z,z+.45,w,'b54d16')
    slab(9,'折纹一角',-.995,57.375,58.875,-10.22,-10.0,.875,'b54d16')
    for x,y,z,w,d,k,col in [(-1.75,62.5,.5,3,3,2,'ed761d'),(-2.75,63.25,1,2,3,1.5,'f17d20'),
                       (2,62.75,0,3,3,1.5,'ea701e'),(3.25,63.5,1,1.5,2.5,1,'ee7622'),
                       (.25,63,-1,2.5,3,2.5,'ff8d24'),(-.5,64.75,-1,2,2.5,1.5,'ff982a'),
                       (-1.5,65.5,-.75,1,2,1,'ffa334')]:
        box(9,'翘发',(x,y,z),(w,k,d),col)
    # A fitted stand collar, two toggle knots, ecru tunic, brown sash with a single hanging end.
    joint(1,(0,22,0))
    slab(1,'颈部',0,36.75,41,-3.5,3.25,6,'f57720')
    slab(1,'里衣',0,25,36,-5,5,12.75,WHITE)
    slab(1,'肩线',0,35.75,37.75,-4.5,4.5,13.5,CLOTH)
    slab(1,'领后',0,37.5,39.75,-1.25,4,8,'eee7ed')
    for s in (-1,1):
        slab(1,'白立领',2.25*s,37.25,39.5,-4.75,-.5,3.5,'e7e0e6')
        slab(1,'领尖',1.75*s,37.25,39.25,-4.92,-4,1.5,'fffdfa')
    slab(1,'衣襟镶条',-.5,25.5,37.75,-5.25,-4.25,1.5,'b37d5b')
    for y in [30.25,34.25]:
        box(1,'盘扣带',(-.5,y,-5.5),(4.5,.875,1),'a56847')
        box(1,'盘扣结',(-.5,y,-5.875),(1.25,1.25,.75),'8d5539')
        box(1,'盘扣光',(-.25,y+.25,-6.29),(.625,.25,.125),'d59d68')
    slab(1,'带边',0,23.5,26.5,-5.75,5.75,13.75,'683520')
    slab(1,'皮带',0,23.75,26.25,-5.875,5.875,14,'915835')
    slab(1,'带袢',-5.25,23.375,26.625,-6.125,-4,1.5,'784530')
    joint(80,(-5.25,23.75,-5.625),(0,0,-9))
    slab(80,'垂带边',-5.25,12.75,23.75,-7.5,-5.25,4.25,'6a3728')
    slab(80,'垂带',-5,13.25,23.75,-7.625,-7,3.25,'b78161')
    slab(80,'带尾',-5.25,12.625,13.125,-7.625,-5.25,4.5,'6f3929')
    # Sleeves and fists share their pivots with equipped items. No weapon is baked in.
    for side,arm,coat,leg in ((1,62,76,82),(-1,69,78,89)):
        s=side
        joint(arm,(s*7,36.5,0),(0,0,s*26));joint(arm+2,(s*7.1,29.75,0),(0,0,0))
        joint(arm+5,(s*7.1,23.3,-.5))
        slab(arm,'肩',s*7.25,34.5,37.25,-3.375,3.375,5.375,WHITE)
        slab(arm,'短袖',s*7.5,29.375,35,-4,4,7.25,CLOTH)
        slab(arm,'袖口边',s*7.5,28.75,30.25,-4.125,4.125,7.5,'ddd6dd')
        slab(arm,'收边线',s*7.5,29.875,30.25,-4.1875,4.1875,7.625,'eee6ed')
        slab(arm+2,'前臂',s*7.125,25.5,30,-2.625,2.625,4.75,'d79a78')
        slab(arm+2,'护腕',s*7.125,24.625,27,-3,2.75,5.75,'b67b58')
        slab(arm+2,'护腕缝线',s*7.125,24.875,25.25,-3.0625,2.8125,5.875,'975f43')
        slab(arm+5,'白手套',s*7.125,20.125,25,-3.625,2.875,6,WHITE)
        slab(arm+5,'指节',s*7.25,19.5,20.25,-3.25,2.5,5,'f1e9e6')
        slab(arm+5,'拇指',s*5.625,20.75,23.5,-4,-2,2.25,'f8f2ee')
        for a1 in (7.75,9.0):
            slab(arm+5,'指缝',s*a1,20.125,21.625,-3.6875,-3.5,.25,'dfd5d6')
        joint(coat,(s*3.5,23.5,0))
        slab(coat,'衣摆',s*3.5,20.125,24,-5.75,5.75,7,WHITE)
        slab(coat,'袍角',s*4,17.5,20.125,-6.125,6.125,8,WHITE)
        slab(coat,'下摆折边',s*4,17.5,18,-6.1875,6.1875,8.125,'e7dfe4')
        if s<0:
            slab(coat,'下襟',-.625,17.5,23.75,-6.3125,-5.25,1.375,'be8763')
        # Loosely gathered trousers and an indigo shoe with the old white cloth tab.
        joint(leg,(s*4.25,21,0));joint(leg+2,(s*4.625,11.75,0))
        slab(leg,'裤身',s*4.25,10.75,20,-4.625,4.75,8.125,'f8f1ee')
        slab(leg,'灯笼裤',s*4.625,10.5,15,-5,5.125,8.75,'fbf5f4')
        slab(leg+2,'裤脚',s*4.625,9.25,11.25,-4.625,4.875,7.5,'f6efee')
        slab(leg+2,'束脚',s*4.625,7.25,9.625,-3.625,4,5.75,'ded5d8')
        slab(leg+2,'靴筒',s*5.125,4.25,7.875,-4.25,4.375,8.0,'39284f')
        slab(leg+2,'靴口',s*5.125,7.25,7.875,-4.375,4.5,8.25,'473064')
        slab(leg+2,'靛青布鞋',s*5.5,1.625,5.5,-5.75,5,9.625,BOOT)
        slab(leg+2,'鞋头',s*6.5,1.625,4.875,-8.75,-4.75,10.625,BOOT)
        slab(leg+2,'鞋尖边',s*6.875,1.75,3.75,-9.125,-8.5,8.875,'48355e')
        slab(leg+2,'白襻',s*7,3.375,4.375,-9.25,-8.5,5.125,'fff9f4')
        slab(leg+2,'鞋面',s*7,4.125,5,-9,-6.75,4.375,'fcf6f5')
        slab(leg+2,'中底',s*5.625,0,1.875,-6.0,5.375,10.125,SOLE)
        slab(leg+2,'鞋底',s*6.5,0,1.875,-9.5,-5.75,11.75,'f1ebe5')
        slab(leg+2,'底边',s*6.5,1.5,1.875,-9.625,-5.875,11.875,'fff9f4')

    # The four linked sections curve to the wearer's right, with a light yellow tip.
    for bone,p in [(96,(0,23.75,4.5)),(98,(1.25,18.625,7.5)),(100,(4.375,14.25,10.75)),(102,(8.625,11.25,12.25))]:
        joint(bone,p)
    for j,x,y,z,w,h,d,col in [
      (96,0,21.5,6,3,5,4,BASE2),(96,.5,19.5,7.375,3.25,3.5,3.25,BASE2),
      (98,1.75,17.75,8.625,3.5,3.5,3.5,BASE2),(98,3,16,9.875,3.5,3.5,3.5,BASE),
      (100,4.375,14.125,10.875,3.5,3.75,3.5,BASE),(100,6,12.625,11.875,3.5,3.75,3.5,BASE),
      (100,7.875,11.375,12.625,3.5,3.5,3.5,BASE),(102,9.75,11,13,2.75,3.5,3.5,'ffda62'),
      (102,11.875,11.375,13.375,2.5,3.25,3.25,'ffe679'),(102,13.5,11.75,13.5,1,2,2.25,'fff19a')]:
        box(j,'尾尖' if j==102 else '尾巴',(x,y,z),(w,h,d),col)
    # Older clips contain absolute rotations. Give neutral and walking poses the angled
    # sleeves of the reference but leave combat timings and weapon paths untouched.
    for key,mod in [('idle',26),('walk',19),('run',14),('standard_idle',24),('isometric_stand',24)]:
        seq=a.doc['animations'].get(key,{}).get('bones',{})
        for side,n in [(1,'arm_r'),(-1,'arm_l')]:
            for row in seq.get(n,{}).get('rotation',[]):row[3]=round(row[3]+side*mod,4)
    # The cloth strip has changed sides with the new belt knot.
    for clip in a.doc['animations'].values():
        for row in clip['bones'].get('tabard',{}).get('rotation',[]):row[3]=round(row[3]-9,4)

# Local coordinates of the real Changhong sword. The shell is shown only while stowed.
SLEEVE=[
    ('红木鞘身',0,17.95,0,2.96,26.64,1.6,'812129'),
    ('鞘脊',0,17.75,.822,1.73,26.1,.06,'912e28'),
    ('鞘口',0,4.95,0,3.26,1.15,1.91,'671a20'),
    ('鎏金口沿',0,4.49,0,3.38,.42,2.02,'f0ac32'),
    ('黄铜鞘尾',0,31.92,0,3.15,2.23,1.88,'ecac2d'),
    ('尾金亮边',0,32.82,0,3.24,.54,1.98,'ffde67'),
    ('尾金衬环',0,30.96,0,3.25,.4,1.94,'af6b25')]
HANDLE=[
    ('金色剑格',0,3.65,0,5.76,1.4,1.94,'f9be35'),
    ('两翼',0,4.2,0,6.15,.56,2.06,'ffda62'),
    ('剑柄',0,0,0,1.75,6.88,1.72,'63141b'),
    *[('缠绳',0,n,0,1.93,.485,1.83,'98302b')for n in [-2,-.5,1,2.5]],
    ('剑首',0,-4,0,2.6,2.2,2.31,'f5b731'),
    ('金顶',0,-5.0,0,2.35,.52,2.19,'ffe07a')]
def build_sheath(a):
    from ensemble import ASSETS
    slot=a.cubes(0)
    # Also paint these swatches on the editable version's atlas. The game actor
    # never contains these solids.
    for n,x,y,z,w,h,d,col in SLEEVE+HANDLE:a.box(0,n,(x,y,z),(w,h,d),col)
    a.sword=list(slot);slot.clear()
    img=Image.new('RGBA',(64,64))
    from copy import deepcopy
    work=deepcopy(a.sword[:len(SLEEVE)])
    for i,c in enumerate(work):
        base=SLEEVE[i][-1]
        for fi,f in enumerate(c['faces']):
            x=2+8*fi;y=2+i*8
            img.paste(tile(6,6,base,[0,1,0,1,2,3][fi],.2),(x,y))
            c['faces'][f]=[x,y,x+6,y+6]
    geo=dict(format='guoman_rig',texture=[64,64],foot=0.,height=33.1,
             bones=[dict(name='sleeve',parent=None,pivot=[0,0,0],rotation=[0,0,0],cubes=work)],animations={})
    path=ASSETS/'props';path.mkdir(exist_ok=True)
    (path/'hong_sheath.json').write_text(json.dumps(geo,ensure_ascii=False,separators=(',',':')),'utf8')
    img.save(ASSETS/'textures/item/hong_sheath.png')
