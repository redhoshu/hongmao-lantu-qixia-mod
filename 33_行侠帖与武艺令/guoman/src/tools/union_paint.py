"""Ink and mineral washes for the Seven Swords theatre. All sets painted from geometric strokes."""
from pathlib import Path
import math,random
import cv2 as cv,numpy as np
from PIL import Image,ImageDraw,ImageFilter
out=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/textures/union'
out.mkdir(parents=True,exist_ok=True)
rng=random.Random(297)
rand=rng.uniform;pick=rng.choice
ran=np.random.default_rng(9107)
W,H=1440,1080
Y,X=np.mgrid[0:H,0:W].astype(np.float32)
Y/=H;X/=W

def noise(w,h,n=6,shape=(W,H)):
    s=np.zeros((shape[1],shape[0]),np.float32)
    for i in range(n):
        arr=ran.standard_normal(size=(h,w)).astype(np.float32)
        arr=np.pad(arr,2,mode='wrap')
        big=cv.resize(arr,(shape[0]+round(4*shape[0]/w),shape[1]+round(4*shape[1]/h)),interpolation=cv.INTER_CUBIC)
        top=(len(big)-shape[1])//2;left=(big.shape[1]-shape[0])//2
        s+=big[top:top+shape[1],left:left+shape[0]]*(.61**i)
        w*=2;h*=2
    return s
def raster(a):return Image.fromarray(np.clip(a,0,255).astype(np.uint8))
def gradient(y,colors):
    return np.stack([np.interp(y,[x[0]for x in colors],[x[1][c]for x in colors]) for c in range(3)],axis=-1)
def tone(c,v):return tuple(int(max(0,min(255,x*v)))for x in c)
def poly(d,p,c):d.polygon([(int(x),int(y))for x,y in p],fill=c)
def pine(d,x,y,h,col,dir=1,dead=False):
    w=h*rand(.028,.05);k=x+rand(-h*.06,h*.06)
    u=y-.37*h;j=x+dir*.26*h;l=y-.67*h;e=j+dir*.056*h
    t=y-h;other=tone(col,.67);hilite=tone(col,1.6)
    poly(d,[(x-w,y),(x+w*1.3,y),(k+w,u),(j+w*.45,l),(e,t),(j-w*.5,l),(k-w,u)],other)
    d.line([(x-w*.75,y),(k-w*.8,u),(j-w*.46,l),(e,t)],fill=hilite,width=max(1,int(w*.23)))
    for f in range(4):
        s=(-1)**f;bx,by=[(k,u),(j,l),(j,l),(e,t)][f];a=bx+s*h*rand(.13,.38);b=by-h*rand(.09,.21)
        poly(d,[(bx-s*w*.49,by),(a,b),(a+s*w*1.42,b-w),(a,b+w*.83),(bx,by+w)],other)
        if dead:
            d.line([(a,b),(a+w*s,b-w),(a+.7*w*s,b-w*4)],fill=other,width=max(1,int(w*.5)))
            continue
        for _ in range(4):
            r=rand(.055,.21)*h
            ax=rand(-r*.58,r*.58)+a
            ay=b+rand(-r*.31,r*.28)
            pts=[(ax+u*r,ay-fac*r*rand(.25,.6))for u,fac in [(-1.4,-.11),(-.68,.18),(-1,.27),(-.45,.27),(-.67,.46),(-.33,.48),(.2,.52),(.42,.27),(.75,.27),(.66,.18),(1.28,.09),(.46,0),(.57,-.145),(.08,.05),(-.5,-.19)]]
            poly(d,pts,tone(col,rand(.64,1.21)))
            d.line(pts[2:7],fill=hilite,width=max(1,int(.025*h)))
def needle(d,x,y,w,h,c,fog):
    top=y-h;a=x+rand(-w*.31,w*.41)
    right=a+w*.32;left=a-w*.36
    path=[(x-w,y),(x-w*.64,y-h*.52),(left,top+rand(3,h*.15)),(a,top),(right,top+rand(0,h*.07)),(x+w*.56,y-h*.31),(x+w,y)]
    poly(d,path,tone(c,.78))
    poly(d,[path[0],path[1],path[2],path[3],(a+.08*w,top+.34*h),(x-.25*w,y)],tone(c,1.21))
    for i in range(12):
        q=rand(-.44,.38);v=rand(.023,.34)
        s=a+q*w;b=top+v*h
        p=x+q*w+rand(-.11,.07)*w;bottom=y-h*rand(.03,.48)
        poly(d,[(s,b),(p,bottom),(p+w*rand(.01,.08),bottom-h*rand(.02,.17)),(s+.054*w,b+.16*h)],tone(c,rand(.65,1.4)))
    d.line(path[1:5],fill=tone(c,1.6),width=1)
    if rng.random()<.7:pine(d,a,top+.028*h,rand(.49,1.44)*w,tone(c,.65),pick([-1,1]))
    for i in range(int(w*.52)):
        u=rand(-.6,.58);v=rand(.27,.94)
        if rng.random()<.14:pine(d,a+u*w,top+v*h,rand(.38,.97)*w,tone(c,.69),-1 if u<0 else 1)
def ridge():
    cloud=noise(4,14,7)
    sea=noise(6,13,7)
    a=gradient(Y+.035*cloud,[(0,(5,12,34)),(.26,(25,45,80)),(.53,(71,119,162)),(.72,(139,194,222)),(.85,(46,109,165)),(1,(16,41,77))])
    a+=cloud[:,:,None]*(3+9*Y[:,:,None])+np.exp(-((X-.21)**2/.058+(Y-.46)**2/.095))[:,:,None]*41
    im=raster(a)
    for j,c in enumerate([(49,91,137),(27,60,99),(8,29,57)]):
        d=ImageDraw.Draw(im)
        for i in range([30,22,14][j]):
            x=rand(0,W);w=rand(13,48)+18*j
            h=rand(128,435)+(160 if x<W*.19 or x>W*.86 else 13)*j
            if j==2 and W*.29<x<W*.67:continue
            needle(d,x,rand(.79,.95)*H,w,h,c,36)
        a=np.asarray(im).astype(float);fog=np.clip((Y-.48-.104*j+.04*sea)*3.1,0,.79)[:,:,None]
        im=raster(a*(1-fog)+np.array([100,159,216])*fog).filter(ImageFilter.GaussianBlur(1.49-j*.25))
    im=raster(np.asarray(im).astype(float)+sea[:,:,None]*4+noise(160,118,3)[:,:,None]*1.52)
    im.save(out/'ridge.png')
    more=Image.new('RGBA',(W,H));d=ImageDraw.Draw(more)
    for i in range(12):
        x=rand(0,395) if i%2 else rand(W-455,W);w=rand(55,159);h=rand(340,875)
        needle(d,x,H+10,w,h,(8,24,46),.1)
    pine(d,W*.19,H*.758,279,(10,28,51));pine(d,W*.871,H*.658,465,(6,25,48),-1)
    more.filter(ImageFilter.GaussianBlur(.87)).save(out/'grove.png')
def floor():
    a=noise(8,12,6);b=noise(13,76,5)
    g=gradient(Y,[(0,(50,82,115)),(.36,(19,40,64)),(.68,(16,31,46)),(1,(9,11,20))])
    im=raster(g+(a*5+b*3)[:,:,None])
    for i in range(2800):
        x=rand(0,W);y=rand(0,H);w=rand(1,19)*(.74+y/H*2.2);h=w*rand(.08,.55)
        c=im.getpixel((int(x),int(y)))
        d=ImageDraw.Draw(im)
        p=[(x-w,y),(x-.31*w,y-h*.8),(x+.38*w,y-h),(x+w,y-h*.37),(x+.84*w,y+h*.24),(x-w*.52,y+.31*h)]
        poly(d,p,tone(c,rand(.66,.94)))
        d.line(p[:4],fill=tone(c,rand(1.1,1.82)),width=max(1,int(.047*w)))
    im=im.filter(ImageFilter.GaussianBlur(.63))
    im.save(out/'floor.png')
def summit():
    # Faceted night peak with long quartz seams and a misty saddle.
    base=noise(3,13,7)
    sky=gradient(Y+.032*base,[(0,(128,165,234)),(.3,(93,129,207)),(.63,(67,110,180)),(1,(23,56,90))])
    im=raster(sky);d=ImageDraw.Draw(im)
    for i in range(18):
        needle(d,rand(0,W),H,rand(24,122),rand(.225,.62)*H,(24,49,92),.5)
    fog=np.clip((Y-.38+.054*base)*1.9,0,.69)[:,:,None]
    im=raster(np.asarray(im)*(1-fog)+np.array([86,137,192])*fog).filter(ImageFilter.GaussianBlur(3.3))
    rock=noise(74,13,6)
    for j,(x,y,w,dep) in enumerate([(.193,.532,.163,1),(.742,.174,.236,1),(.557,.026,.384,0)]):
        c=x+.006*base+.022*np.sin(Y*14)
        slope=np.abs((X-x-.009*base-.013*np.sin(Y*16))/(w+.01))
        border=y+.831*slope**.943+.033*np.sin(19*slope)+.006*rock
        mask=(Y>border)
        ridges=np.sin((X-x+.016*base+.064*y)/(.45+Y)*129)+rock*.66+base*.71
        face=(X<c)*.67+.762+.089*ridges
        face*=.57+(1-Y)**1.3
        a=np.asarray(im).astype(float)
        surf=face[:,:,None]*np.array([27,39,73])+(6,5,13)
        surf+=np.exp(-((Y-border)/.022)**2)[:,:,None]*np.array([18,26,36])
        refl=np.exp(-((X-x+.178*(Y-y)+.013*rock)/(.016+.068*Y))**2)
        surf+=refl[:,:,None]*np.array([29,31,57])
        for n in range(13):
            p=rand(-.75,.75)
            stripe=(np.abs(X-x-p*(Y-y+.017)*w-.006*base-.006*rock)<rand(.00083,.0026))&(Y<rand(.39,1))
            surf[stripe]*=rand(.37,1.99)
        a[mask]=surf[mask];im=raster(a).filter(ImageFilter.GaussianBlur(1.84))
    im=raster(np.asarray(im).astype(float)+(1.67*base+1.44*rock)[:,:,None])
    im.save(out/'summit.png')
def ash():
    im=Image.new('RGBA',(W,H));d=ImageDraw.Draw(im)
    for x,y,h,side in [(94,961,467,1),(1160,1059,129,-1),(1549,313,342,1),(1490,276,257,-1),(-55,857,543,1),(347,1054,101,1)]:
        pine(d,x,y,h,(13,14,20),side,True)
    for n in range(3):
        y=H*rand(.881,.953);pts=[(i,y+rand(-13,13)-64*(abs(i/W-.5)*2)**2)for i in range(-30,W+60,38)]
        poly(d,[(0,H),*pts,(W,H)],(15+4*n,13+4*n,16+5*n))
    im.filter(ImageFilter.GaussianBlur(2.4)).save(out/'dust.png')
def wash():
    shape=(512,512)
    a=noise(5,5,7,shape);b=noise(12,12,6,shape);v=noise(12,124,5,shape)
    raster(np.stack([.5+.17*a,.5+.16*b,.5+.18*v],axis=-1)*255).save(out/'wash.png')
if __name__=='__main__':
    ridge();floor();summit();ash();wash()
