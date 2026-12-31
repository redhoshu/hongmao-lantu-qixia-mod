"""Tianji seal, controls and optional contact sheet of in-engine renders; no source video dependency."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageColor,ImageOps,ImageFilter
import math,random,re,sys
root=Path(__file__).resolve().parents[2]
tex=root/'src/main/resources/assets/guoman/textures'
desk=tex/'gui/desk'
desk.mkdir(parents=True,exist_ok=True)
outer='#231b2c';gold='#edaf53';lt='#fff2b2';wood='#824426';ink='#082832'
gems=['#ff542c','#58e2ff','#da73fc','#608fff','#ffba32','#36ef9e','#9bd4cb']
def rgb(s):return ImageColor.getrgb(s)
def mix(a,b,k):return tuple(round(i+(j-i)*k) for i,j in zip(rgb(a),rgb(b)))
def polar(x,y,r,a):return round(x+r*math.cos(a)),round(y+r*math.sin(a))
def carve(im,x,y,r,fill,stroke=None,phase=0,n=8):
    d=ImageDraw.Draw(im)
    pts=[polar(x,y,r,math.tau*(phase+i)/n) for i in range(n)]
    d.polygon(pts,fill,stroke)
    return pts
def gem(im,x,y,color):
    d=ImageDraw.Draw(im)
    for size,z in [(5,outer),(4,gold),(3,mix(color,outer,.45)),(2,color)]:
        carve(im,x,y,size,z,n=4)
    d.point((x-1,y-1),'#fffde4');d.point((x,y-1),lt)
def seal():
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    for dx in [-3,1,3]:
        d.line([(30+dx,49),(35+dx,57),(38+dx,61)],outer,4)
        d.line([(30+dx,49),(35+dx,57),(38+dx,61)],'#b12234',3)
        d.line([(29+dx,49),(34+dx,57),(37+dx,60)],'#ff6743',1)
    for r,c in [(7,outer),(5,gold),(3,wood),(2,outer)]:carve(im,32,51,r,c,n=4)
    for dx in [-1,1]:
        d.polygon([(32+dx*15,13),(32+dx*30,7),(32+dx*27,20),(32+dx*30,22),(32+dx*21,34)],outer)
        d.polygon([(32+dx*16,14),(32+dx*28,10),(32+dx*23,23)],gold)
        d.line([(32+dx*26,12),(32+dx*18,17)],lt,2)
        d.polygon([(32+dx*13,35),(32+dx*28,40),(32+dx*27,47),(32+dx*12,45)],outer)
        d.line([(32+dx*26,45),(32+dx*16,40)],gold,3)
    for r,c in [(26,outer),(24,wood),(23,lt),(22,gold),(20,'#834926'),(19,'#184854'),(17,'#768c74'),(16,ink)]:
        carve(im,32,27,r,c,n=16,phase=.5)
    for r in range(15,1,-1):carve(im,32,27,r,mix('#11414c','#18b9af',1-r/15),n=12)
    for j in range(7):
        a=-math.pi/2+j*math.tau/7
        x,y=polar(32,27,20,a)
        gem(im,x,y,gems[j])
        x1,y1=polar(32,27,14,a+.449)
        x2,y2=polar(32,27,18,a+.449)
        d.line((x1,y1,x2,y2),lt,2)
    d.polygon([(32,9),(37,19),(35,32),(39,33),(42,30),(44,35),(35,39),(35,44),(32,47),(28,44),(28,39),(20,35),(22,30),(25,33),(29,32),(27,19)],outer)
    d.polygon([(32,12),(35,20),(34,34),(30,34),(29,20)],'#9ae3e1')
    d.polygon([(32,12),(32,33),(30,33),(29,20)],'#fffed4')
    d.line((32,22,32,32),'#218987',1)
    d.rectangle((30,37,33,43),'#dc5135');d.line((31,38,31,42),lt)
    d.line([(22,32),(23,35),(32,37),(41,35),(42,32)],gold,3)
    d.line([(22,32),(24,34),(32,36),(40,34),(42,32)],lt,1)
    gem(im,32,36,'#40ffdd')
    d.line((20,19,20,25),'#fffeca',1);d.line((17,22,23,22),'#fffeca',1)
    d.rectangle((19,21,21,23),'#fcffff')
    im.save(tex/'item/qixia_console.png')
def backdrop():
    rng=random.Random(728)
    im=Image.new('RGB',(480,300))
    for y in range(im.height):
        c=mix('#f4e7cb','#d9c5a7',y/im.height)
        for x in range(im.width):
            v=rng.choice([-3,-1,0,0,0,0,0,0,1,1,2,3])
            im.putpixel((x,y),tuple(min(255,a+v) for a in c))
    d=ImageDraw.Draw(im)
    for m in range(3):
        pts=[]
        for i in range(481):
            p=294+12*m+1.1*math.sin(.19*i)-16*math.cos(i*.043+m)-29*math.sin(i*.012+1.2*m)**2
            pts.append((i,int(p)))
        d.polygon(pts+[(480,300),(0,300)],['#d8c6ac','#cabd9f','#c5b195'][m])
    im.save(desk/'silk.png',optimize=True)
    im=Image.new('RGB',(512,128))
    d=ImageDraw.Draw(im)
    for y in range(128):d.line((0,y,511,y),mix('#143b40','#3c6562',y/128))
    for i in range(6):
        a=2.9+i*.26
        for x in range(0,512,2):
            y=50+13*i+math.cos(.012*x+a)*23+5*math.sin(.041*x-a)
            d.point((x,int(y)), '#385958')
    for r,z in [(28,'#4e7066'),(25,'#d7bc7c'),(23,'#dfc286')]:d.ellipse((413-r,41-r,413+r,41+r),z)
    for i in range(4):
        pts=[]
        for x in range(-4,520,3):
            y=77+i*19+math.cos(x*.046+1.3*i)*10-41*math.sin(.027*x+i*1.33)**10-15*math.sin(.063*x+i)**14
            pts.append((x,y+rng.randrange(-2,3)))
        d.polygon(pts+[(512,128),(0,128)],['#416262','#2e5051','#173c43','#142e35'][i])
    for i in range(5):
        x,y=395-i*13,20+i%3*5
        d.line([(x-4,y-2),(x,y),(x+3,y-2)],ink,1)
    im.save(desk/'hills.png')
def plates():
    # Hand-drawn ornaments, 2x first, then crisp pixel projection.
    im=Image.new('RGBA',(24*7,48))
    for n in range(7):
        for state,c in enumerate(['#e2c486','#133539']):
            d=ImageDraw.Draw(im)
            def shape(points):return [(n*24+x,state*24+y) for x,y in points]
            def line(*p,w=2):d.line(shape(p),c,w)
            def box(a,b,oval=False): (d.ellipse if oval else d.rectangle)(shape([a,b]),outline=c,width=2)
            if n==0:
                box((5,5),(18,18));line((3,3),(3,20));line((20,3),(20,20));line((9,9),(14,12),(9,15),(9,9))
            if n==1:
                pts=[polar(12,12,9,i*math.tau/7-1.571) for i in range(7)]
                line(*(pts+[pts[0]]));line(*(pts[(i*3)%7] for i in range(8)),w=1)
            if n==2:
                box((4,2),(19,17),True);box((9,6),(14,11),True);line((7,15),(10,12),(14,12),(17,15));line((12,17),(12,21));line((7,21),(17,21))
            if n==3:
                line((4,20),(10,14),(17,9),(20,4),(15,6),(9,13));line((5,11),(12,18));line((3,18),(6,21))
            if n==4:
                for j in range(3):
                    line(*(polar(12,12,2+i,j*math.tau/3+2.74*i/8) for i in range(9)))
                box((10,10),(14,14),True)
            if n==5:
                line((3,7),(12,3),(21,7),(16,10),(8,10),(3,7));box((5,10),(19,20));line((9,11),(9,18));line((15,11),(15,18))
            if n==6:
                box((5,3),(18,20));line((3,3),(8,3));line((16,20),(21,20));line((8,8),(15,8));line((8,12),(14,12));line((8,16),(12,16))
    im.save(desk/'sigils.png')
def scenes(source,take='cleanfinal'):
    atlas=Image.new('RGB',(7*192,7*72))
    text=(root/'src/main/java/com/guoman/dimension/client/rig/UnionScore.java').read_text('utf-8-sig')
    marks=list(map(int,re.search('CUES=\\{([^}]+)',text).group(1).replace('END','1410').split(',')))
    best={1:18,2:95,4:118,5:125,6:160,14:366,18:471,19:523,22:608,23:651,24:691,25:713,26:757,28:810,30:869,34:945,35:1038,39:1162,41:1216}
    assert len(marks)==50
    for i,(a,b) in enumerate(zip(marks,marks[1:])):
        f=best.get(i,(a+b-1)//2)
        if not a<=f<b:f=(a+b-1)//2
        shot=Image.open(source/f'union29_{take}_{f:04d}.png').convert('RGB')
        shot=shot.crop((160,0,1120,720))
        card=ImageOps.fit(shot,(192,72),Image.Resampling.LANCZOS,centering=(.5,.43))
        atlas.paste(card,(i%7*192,i//7*72))
    atlas.save(desk/'scenes.png',optimize=True)
if __name__=='__main__':
    seal();backdrop();plates()
    if len(sys.argv)>1:scenes(Path(sys.argv[1]),sys.argv[2] if len(sys.argv)>2 else 'cleanfinal')
