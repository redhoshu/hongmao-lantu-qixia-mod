"""Original scenery for the dimensional tear and the unpolished mirror. Run from guoman."""
from PIL import Image,ImageDraw
from pathlib import Path
import math,random,numpy as np
base=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/textures'
dst=base/'prologue'
dst.mkdir(exist_ok=True)
rng=random.Random(729)
im=Image.open(base/'item/qixia_mirror.png').convert('RGBA')
d=ImageDraw.Draw(im)
for y in range(im.height):
 for x in range(im.width):
    r,g,b,a=im.getpixel((x,y))
    if not a:continue
    s=math.hypot((x-15.5)*.96,y-12.5)
    if s<7.55:
        col='#172338' if s>=6.25 else ['#384260','#3f5271','#516488','#3f5271','#333b52'][((x+y)//4)%5]
    elif r<g or b>r:col='#775244' if g<126 else '#d6a769'
    else:col=(int(.86*r),int(.79*g),int(b*.88)+4)
    d.point((x,y),col)
d.line([(16,6),(14,11),(17,12),(13,19)],fill='#1b2131',width=1)
d.line([(15,9),(14,11),(11,10)],fill='#1b2131')
d.line([(17,12),(15,15)],fill='#c48c57')
d.line([(19,8),(21,10)],fill='#a6bcce')
im.save(base/'item/qixia_mirror_blank.png')
W,H=768,512
Y,X=np.mgrid[:H,:W]
def rgb(h):return np.asarray(bytes.fromhex(h).hex()and list(bytes.fromhex(h)),float)
def glow(a,k,c):
    return np.clip(a+(rgb(c)[None,None,:]*k[:,:,None]),0,255)
arr=np.empty((H,W,3))
stops=[(0,'101127'),(.21,'321536'),(.46,'922d50'),(.68,'ffd484'),(.85,'af5258'),(1,'4f2343')]
for i in range(3):arr[:,:,i]=np.interp(Y/H,[x for x,_ in stops],[rgb(y)[i] for _,y in stops])
u=np.hypot((X-330)*.95,Y-238)
arr=glow(arr,np.exp(-u*u/19600)*.81,'ff8933')
arr=glow(arr,np.clip((80-u)/2,0,1),'ffd983')
def image(a):return Image.fromarray(a.astype('uint8'),'RGB')
sky=image(arr)
d=ImageDraw.Draw(sky,'RGBA')
for i in range(1400):
 x=rng.randrange(W);y=rng.randrange(16,400)
 if y<153:d.point((x,y),(255,202,147,rng.randrange(25,195)))
 if i>290:continue
 w=rng.randrange(9,115);r=rng.randrange(1,10);j=rng.randrange(-10,11)
 shade=rng.choice([(255,174,105,39),(247,117,98,45),(67,19,58,36)])
 d.polygon([(x-w,y+j),(x-r,y-r),(x+9,y-r*.5),(x+w,y+2),(x+r,y+r*.44),(x,y+r)],shade)
def pine(d,x,y,h,col):
 d.polygon([(x-h*.035,y),(x-h*.05,y-h*.49),(x,y-h),(x+h*.04,y)],col)
 for i in range(5):
    f=.27+.125*i
    dx=(.34-f*.32)*h*rng.uniform(.67,1)
    yy=y-h*f
    d.polygon([(x-dx,yy),(x+dx*.11,yy-h*(.35-f/5)),(x+dx*.9,yy),(x,yy-h*.02)],col)
def peak(d,x,y,w,h,shade,edge):
 p=[(x-w,y),(x-w*.77,y-h*.21),(x-w*.38,y-h*.46),(x-w*.31,y-h*.85),(x-w*.17,y-h*.97),(x-.015*w,y-h),(x+.14*w,y-h*.9),(x+.29*w,y-h*.48),(x+.37*w,y-h*.4),(x+.69*w,y-h*.28),(x+w,y)]
 d.polygon(p,shade)
 d.polygon([p[5],p[6],p[7],p[8],p[9],p[10],(x+w*.2,y),(x-w*.08,y-h*.5)],edge)
 for i in [2,3,6,7]:
    if rng.random()<.84:pine(d,p[i][0],p[i][1]+3,max(7,int(h*.17)),shade)
for j,(y,low,high,shadow,light)in enumerate([(387,58,196,'963b52','b14e53'),(428,120,298,'502343','72304a'),(460,105,320,'271835','3b1637')]):
 for x in range(-66,W+50,56+j*18):
    h=rng.randrange(low,high)
    if abs(x-344)<180:h*=.38
    peak(d,x,y,rng.uniform(57,146),h,'#'+shadow,'#'+light)
 d.rectangle([0,y,W,H],'#'+shadow)
 for q in range(70):
    x=rng.randrange(W);w=rng.randrange(28,152);y1=y-rng.randrange(-22,86)
    d.ellipse([x-w,y1-2,x+w,y1+2],(255,169,113,22))
# A pavilion cut against the light. Curved eaves, lit timber bays, hanging bells.
def pavilion(x,y,s):
 ink='#26162a'
 d.rectangle((x-17*s,y-43*s,x+17*s,y),ink)
 for i in range(3):
    h=y-17*s*(i+1);w=(30-5*i)*s
    for k in range(-2,3):
        d.rectangle((x+k*6*s-s,h+4*s,x+k*6*s+2*s,h+10*s),'#fa9062')
    d.polygon([(x-w,h-5*s),(x-w*.8,h-1*s),(x-w*.41,h-6*s),(x,h-17*s),(x+w*.41,h-6*s),(x+w*.8,h-1*s),(x+w,h-5*s),(x+w*.83,h+3*s),(x-w*.83,h+3*s)],ink)
    d.line((x-w,h-5*s,x-w*.8,h-1*s,x-w*.41,h-6*s,x,h-17*s,x+w*.41,h-6*s,x+w*.8,h-1*s,x+w,h-5*s),'#ffaf6c')
    for z in [-1,1]:d.line((x+w*.83*z,h,x+w*.83*z,h+7*s),ink)
 d.polygon([(x-s*3,y-62*s),(x,y-80*s),(x+s*3,y-62*s)],ink)
peak(d,535,520,274,219,'#19142a','#23142a')
pavilion(527,319,1.12)
for i in range(21):
 x=rng.randrange(65,720)
 if abs(x-523)>66:pine(d,x,459,rng.randrange(33,121),'#160f24')
for i in range(210):
 x=rng.randrange(W);y=rng.randrange(80,480);r=rng.choice([1,1,2,3])
 d.line((x,y,x+r,y-1),(255,186,99,rng.randrange(60,242)))
sky.save(dst/'beyond.png')
print('Created 768x512 ink valley and 32x32 unpolished mirror.')
