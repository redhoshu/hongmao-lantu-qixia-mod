"""Paint wraparound scenery for the forest duel. No footage or model downloads.
Run: python src/tools/forest_paint.py  (Python 3, Pillow, numpy and opencv-python)
Output: 3 sky/forest layers, square ground and packed procedural noise.
"""
from pathlib import Path
import random, math
from math import sin, cos, pi
import numpy as np
import cv2 as cv
from PIL import Image, ImageDraw, ImageFilter
OUT=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/textures/huowu'
OUT.mkdir(parents=True,exist_ok=True)
rng=np.random.default_rng(1878)
rd=random.Random(1798)
U=rd.uniform
pick=rd.choice
W,H=2048,1024
def field(w,h,x,y):
    a=rng.random((y,x),dtype='f')
    return np.clip(cv.remap(a,*np.meshgrid(np.arange(w,dtype='f')*x/w,np.arange(h,dtype='f')*y/h),cv.INTER_CUBIC,borderMode=cv.BORDER_WRAP),0,1)
def fb(w,h,freq=5,octaves=7,fall=.57,skew=1):
    a=np.zeros((h,w),'f');s=1
    for i in range(octaves):
        a+=field(w,h,max(1,round(freq*w/h*2**i*skew)),int(freq*2**i))*s
        s*=fall
    return np.clip(.49+(a-a.mean())/(4.4*a.std()),0,1)
def pix(v):
    return np.uint8(np.clip(v,0,255))
def out(im,name):
    im.save(OUT/(name+'.png'),optimize=True)
def mix(a,b,s):return tuple(max(0,min(255,round(u+(v-u)*s))) for u,v in zip(a,b))
def lit(a,s):return tuple(max(0,min(255,round(u*s))) for u in a)
def path(draw,ps,r,col):
    for k in range(1,len(ps)):
        u,v=ps[k-1],ps[k];c=lit(col,.7+.37*k/len(ps))
        x,y=u;xx,yy=v;len0=max(.03,math.hypot(x-xx,y-yy));sx,sy=(yy-y)/len0,(x-xx)/len0
        a=r*(1-(k-1)/len(ps)*.92);b=r*(1-k/len(ps)*.92)
        draw.polygon([(x+sx*a,y+sy*a),(x-sx*a,y-sy*a),(xx-sx*b,yy-sy*b),(xx+sx*b,yy+sy*b)],c)
        if a>1:
            draw.ellipse((x-a,y-a,x+a,y+a),c)
            draw.line([(x+sx*a*.65,y+sy*a*.65),(xx+sx*b*.8,yy+sy*b*.8)],lit(c,1.4),max(1,round(a*.33)))
def leaves(draw,x,y,r,tone,count=15):
    if r<.7:return
    draw.ellipse((x-r*.93,y-.26*r,x+r*.93,y+.31*r),lit(tone,.79))
    for k in range(count):
        angle=U(-pi,pi);s=U(.12,1)
        a=x+cos(angle)*s*r;b=y+sin(angle)*s*r*.4
        t=U(.09,.35)*r
        col=lit(tone,U(.65,1.22)+.44*(y-b)/r)
        draw.ellipse((a-t,b-t*.58,a+t,b+t*.58),col)
        if r>16:
            for j in range(4):
                q=U(-1,1);z=U(.1,.6)*t
                draw.line([(a+q*t,b),(a+q*t+t*U(-.36,.36),b-z)],lit(col,U(.97,1.59)),max(1,round(.064*r)))
def pine(draw,x,y,h,tone,needles,lean=0):
    bend=U(-.08,.08)
    def trunk(f):
        return x+lean*h*f+sin(f*4)*bend*h, y-h*f
    path(draw,[trunk(k/7) for k in range(8)],max(.65,.036*h),tone)
    for j in range(10):
        t=.36+j*.069+U(-.025,.025);a,b=trunk(t)
        dx=h*(1.31-t)*U(.23,.53)*(-1 if j%2==1 else 1);dy=-h*U(.02,.11)
        path(draw,[(a,b),(a+dx*.5,b+dy*.21),(a+dx*.77,b+dy*.69),(a+dx,b+dy)],.017*h,tone)
        leaves(draw,a+dx,b+dy-h*.018,h*(1.41-t)*U(.085,.216),lit(needles,U(.74,1.32)),11)
    leaves(draw,*trunk(1),h*.12,lit(needles,1.37))
def ridge(draw,x,y,h,w,tone,flat=False):
    a=U(-.28,.28)*w
    def side(t,sign):
        sw=.87+sign*U(-.13,.13)
        r=(.74+t*t*.85 if flat else (.37+t**.56*.82))+.067*sin(31*t+x)
        if 0<t<1:r+=.056*sin(t*84+x)
        return x+a*t+sign*w*sw*r, y+h*t
    left=[side(i/26,-1) for i in range(27)];right=[side(i/26,1) for i in range(27)]
    draw.polygon([*left,*right[::-1]],tone)
    for j in range(14):
        s=U(-1,1);width=U(.1,.42);u=rd.randrange(0,10);v=rd.randrange(17,27)
        def line(k,side):
            t=k/26;return x+a*t+(s+side)*(w*(.44+t*.61))+.05*w*sin(30*t+j), y+h*t
        draw.polygon([line(k,0) for k in range(u,v)]+[line(k,(v-k)/(v-u)*width) for k in reversed(range(u,v))],lit(tone,U(.6,1.4)+s*.24))
    for j in range(15):
        k=rd.randrange(0,11)
        a0,b0=pick([left,right])[k]
        leaves(draw,a0,b0,w*U(.06,.26),mix(tone,(22,47,51),.38),6)
    leaves(draw,x,y,w*(.86 if flat else .49),lit(tone,.94),9)
def sky():
    v=fb(W,H,4,8,.6,.45)
    sky=np.zeros((H,W,3),'f')
    grad=[(0,(19,21,42)),(.36,(78,59,96)),(.67,(163,99,116)),(1,(252,152,99))]
    for i in range(3):
        sky[:,:,i]=np.interp(np.linspace(0,1,H),[x for x,c in grad],[c[i] for x,c in grad])[:,None]
    sky+=((v-.45)*62)[:,:,None]
    sky+=np.clip((v-.6)*2,0,1)[:,:,None]*np.array([19,1,4],'f')
    im=Image.fromarray(pix(sky))
    for n,(c,r,d) in enumerate([((73,58,89),57,2.2),((44,42,73),84,1.8),((26,28,47),113,1.3)]):
        dr=ImageDraw.Draw(im)
        for x in range(-48,W+260,int(.94*r)):
            x+=U(-.41,.41)*r
            if abs(x-W/2)<140+110*n:continue
            y=U(380,746)+69*n
            if x<W*.37 or x>W*.63:y-=U(150,347)
            ridge(dr,x,y,H-y+96,U(.77,1.23)*r,lit(c,U(.74,1.25)))
        if n==1:
            ridge(dr,1024,307,762,64,(43,31,58),True)
            for j in range(11):
                x=1024+U(-92,92);y=307+U(-39,20)
                ridge(dr,x,y,75,U(24,43),pick([(76,50,63),(83,57,71),(63,50,77)]),True)
            dr.polygon([(930,309),(1011,293),(1077,286),(1127,304),(1072,297),(979,315)],(48,31,54))
            for i in range(5):pine(dr,1024+U(-75,70),265,U(21,56),(30,31,46),(30,34,44),U(-.43,.43))
        im=im.filter(ImageFilter.GaussianBlur(d))
    vals=fb(W,H,8,7,.48)
    tone=(np.asarray(im,dtype='f')*(.84+.28*vals[:,:,None]))+np.clip((np.arange(H,dtype='f')[:,None]/H-.63)*2.31,0,1)[:,:,None]*np.array([35,25,18])
    out(Image.fromarray(pix(tone)), 'crags')
def trees():
    # Transparent layers are wrapped across the skyline independently in the shader.
    pad=280
    im=Image.new('RGBA',(W+pad*2,H))
    for n,(size,amount) in enumerate([(320,48),(393,24),(480,14)]):
        dr=ImageDraw.Draw(im)
        for j in range(amount):
            x=pad+(j+U(-.42,.42))*W/amount; y=U(936,1104)
            s=size*U(.84,1.55)
            c=lit((17,24,30),1.4-.29*n+U(-.23,.31))
            leaf=mix(lit((33,58,54),U(.36,.99)),(37,46,70),.55-n*.24)
            pine(dr,x,y,s,c,leaf,U(-.24,.24))
            for k in range(4):leaves(dr,x+U(-180,180),y-U(40,260),U(37,109),lit(leaf,U(.43,.9)))
        im=im.filter(ImageFilter.GaussianBlur(1.64-.42*n))
    final=im.crop((pad,0,pad+W,H))
    final.alpha_composite(im.crop((0,0,pad,H)),(W-pad,0))
    final.alpha_composite(im.crop((pad+W,0,W+pad*2,H)),(0,0))
    out(final,'copse')
def screen():
    im=Image.new('RGBA',(W,H));d=ImageDraw.Draw(im)
    for flip in [-1,1]:
        def at(x):return W*.5+flip*x
        for j in range(4):
            x=U(568,1004); b=U(-380,110)
            ps=[(at(x+68*sin(t+j)),b+t*282) for t in range(7)]
            path(d,ps,U(52,89),(19,16,23))
            for k in range(10):
                t=rd.randrange(1,6)
                u,v=ps[t]; dx=flip*U(-382,-120);dy=U(-238,-19)
                path(d,[(u,v),(u+dx*.21,v+dy*.32),(u+dx*.63,v+dy*.66),(u+dx,v+dy)],U(6,19),(21,17,20))
                leaves(d,u+dx,v+dy,U(80,164),lit((14,23,23),U(.4,1.27)),34)
        if flip<0:
            path(d,[(at(860),612),(at(671),363),(at(486),191),(at(332),152),(at(88),157),(at(-170),62)],42,(26,19,17))
            for j in range(12):
                x=U(65,387); a,b=at(x),U(17,180)
                leaves(d,a,b,U(75,162),lit((13,23,21),U(.41,1.82)),23)
    out(im.filter(ImageFilter.GaussianBlur(1.36)),'pine')
def ground():
    d=1024;g=fb(d,d,6,7,.72);v=fb(d,d,58,4,.59)
    e=.6*g+.4*v
    rgb=np.stack([32+e*73,26+e*59,40+e*47],axis=-1)
    im=Image.fromarray(pix(rgb));dr=ImageDraw.Draw(im)
    for i in range(2400):
        x=U(0,d);y=U(0,d);s=U(.45,3.3)
        dr.ellipse((x-s,y-s*.65,x+s,y+s*.74),lit((60,54,59),U(.39,1.71)))
    out(im.filter(ImageFilter.GaussianBlur(.46)),'earth')
def noise():
    size=512
    out(Image.fromarray(pix(np.stack([fb(size,size,4,7,.58),fb(size,size,13,6,.65),fb(size,size,10,6,.56,.19),field(size,size,size,size)],-1)*255)),'wind')
if __name__=='__main__':
    sky();trees();screen();ground();noise()
