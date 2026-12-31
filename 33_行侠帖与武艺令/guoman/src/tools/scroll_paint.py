"""Scenery for the 30:17 gate. Seeded cut-paper silhouettes with soft transparent washes.
Run beside union_paint.py on Windows with the installed Kai family. No video input.
"""
from union_paint import rng,rand,pick,ran,noise,gradient,raster,tone,poly,pine,needle,out
from PIL import Image,ImageDraw,ImageFilter,ImageFont
from pathlib import Path
from math import sin,cos,pi
import os
import cv2 as cv
import numpy as np

W,H=960,544
Y,X=np.mgrid[0:H,0:W].astype(np.float32)
X/=W;Y/=H
def n(w,h,o=5):return noise(w,h,o,(W,H))
def sky(colors,width=7,height=19,amp=.026):
    haze=n(width,height,6)
    return raster(gradient(Y+haze*amp,[(i/(len(colors)-1),c)for i,c in enumerate(colors)])+haze[...,None]*7)
def mix(im,add,amount):
    a=np.clip(amount,0,1)[...,None]
    return raster(np.asarray(im)*(1-a)+np.asarray(add)*a)
def halo(im,x,y,w,h,col):
    return raster(np.asarray(im)+np.exp(-((X*W-x)/w)**2-((Y*H-y)/h)**2)[...,None]*np.array(col))
def bloom(im,s=8,k=.25,threshold=151):
    a=np.asarray(im,dtype=np.float32)
    white=np.clip((a.max(2)-threshold)*.019,0,1)[...,None]*a
    return raster(a+cv.GaussianBlur(white,(0,0),s)*k)
def blur(im,s=1):return im.filter(ImageFilter.GaussianBlur(s))
def line(d,pts,c,w=1):
    d.line([(round(x),round(y))for x,y in pts],fill=c,width=max(1,round(w)),joint='curve')
def box(d,x,y,w,h,c):d.rectangle([x,y,x+w,y+h],fill=c)
def dot(d,x,y,w,h,c):d.ellipse((x-w,y-h,x+w,y+h),fill=c)
def font(size):
    base=Path(os.environ.get('WINDIR','C:/Windows'))/'Fonts'
    return ImageFont.truetype(str(next(p for p in [base/'STXINGKA.TTF',base/'simkai.ttf',base/'STKAITI.TTF'] if p.exists())),size)
def brush(d,x,y,key,size,color=(252,204,68),step=.92):
    f=font(size)
    for i,g in enumerate(key):
        sx=x+(i-(len(key)-1)*.5)*size*step
        d.text((sx+size*.016,y+size*.033),g,font=f,anchor='mm',fill=(65,9,31),stroke_width=max(1,int(.019*size)))
        d.text((sx,y),g,font=f,anchor='mm',fill=color,stroke_width=max(1,int(.009*size)),stroke_fill=tone(color,.73))
def finish(im):
    return raster(np.array(blur(im,.55),float)+n(57,42,3)[...,None]*1.16)
def tree(d,x,y,h,stem,leaf,side=1):
    pts=[(x+side*h*dx,y-h*dy)for dx,dy in [(0,0),(.05,.28),(.157,.47),(.15,.62),(.33,.84),(.374,.94)]]
    for j in range(5):
        line(d,pts[j:j+2],tone(stem,.55),h*.089*(1-j*.17))
        line(d,pts[j:j+2],stem,h*.059*(1-j*.17))
    for i in range(11):
        a,b=pts[2+i%4];rx=rand(-.23,.26)*h;ry=rand(.06,.29)*h
        line(d,[(a,b),(a+rx*.38,b-ry*.67),(a+rx,b-ry)],stem,h*rand(.006,.026))
        for j in range(41):
            s=h*rand(.012,.066);u=rand(-.182,.173)
            v=rand(-.078,.072)+.75*u*u
            dot(d,a+rx+u*h,b-ry+v*h,s,s*rand(.25,.78),tone(leaf,rand(.52,1.14)-v*3))
def lake():
    im=sky([(10,6,61),(26,60,146),(7,126,151),(15,46,104),(5,11,49)])
    for dep,col in enumerate([(14,54,105),(11,40,96),(3,42,59)]):
        d=ImageDraw.Draw(im)
        for i in range(11):
            needle(d,rand(-50,W+50),285+dep*19,rand(40,110),rand(58,316-dep*81),col,0)
        im=blur(im,2.7)
    im=mix(im,(10,186,178),np.exp(-((Y-.51+n(3,12)*.015)/.134)**2)*.51)
    d=ImageDraw.Draw(im)
    for j in range(510):
        x=rand(-15,W);y=rand(309,H)
        line(d,[(x,y),(x+rand(4,72),y+rand(-2,2))],tone(pick([(9,89,133),(24,139,160),(42,183,209),(186,99,156)]),rand(.23,.86)),rand(.8,3.3))
    for j in range(39):
        x=rand(-30,W+40);y=rand(321,H)
        s=(y-208)/213
        dot(d,x,y,s*rand(26,72),s*6,tone((0,99,89),rand(.4,1.24)))
        if j%3:continue
        line(d,[(x,y),(x,y-s*17)],(5,55,63),2)
        for k in range(7):
            u=cos(2*pi*k/7)
            poly(d,[(x,y-s*14),(x+s*(u*26-5),y-s*(27+18*(1-u*u))),(x+s*(u*25+7),y-s*(24+10*(1-u*u))),(x+8*s,y-s*17)],tone((230,80,176),1+.38*sin(k)))
        dot(d,x,y-19*s,6*s,3*s,(255,205,112))
    return blur(im,1.8)
def column(d,x,y,s):
    # Lacquer with a cool bounce and a black carved foot.
    for t,r,col in [(0,104,(48,8,34)),(.065,100,(103,12,24)),(.13,86,(176,20,19)),(.22,49,(218,57,25)),(.39,28,(226,68,32)),(.87,8,(95,45,104))]:
        box(d,x+(-52+103*t)*s,-15,r*s,y+15,col)
    for b,w,h,c in [(-36,129,12,(246,93,36)),(-26,137,22,(33,11,30)),(-10,152,15,(9,6,19))]:
        box(d,x-w*.5*s,y+b*s,s*w,s*h,c)
def lantern(d,x,y,s):
    line(d,[(x,-3),(x,y)],(41,12,23),s*3)
    for j in range(-9,10):
        xx=x+s*j*2.6
        line(d,[(xx,y+34*s),(xx+s*rand(-.5,.9),y+rand(66,131)*s)],tone((221,46,18),rand(.36,1.17)),s*2)
    for j,c in enumerate([(152,13,17),(236,35,13),(255,63,9),(255,91,17),(255,126,31)]):
        dot(d,x-j*1.5*s,y,(58-j*10)*s,43*s,c)
    for j in (-1,1):
        box(d,x-30*s,y+j*36*s,60*s,6*s,(244,137,39))
        box(d,x-27*s,y+j*36*s-2*s,54*s,3*s,(254,203,72))
    for j in (-1,1):
        for k in (.3,.74,.94):
            line(d,[(x+j*s*k*(33+25*sin(r*pi/16)),y+s*(4.5*r-36))for r in range(17)],(178,31,13),2*s)
    dot(d,x-14*s,y-23*s,6*s,4*s,(255,229,99))
def arcade():
    im=lake();d=ImageDraw.Draw(im)
    for j in range(6):
        x=64+j*180
        box(d,x,412,13,68,(89,10,24));box(d,x-2,414,4,68,(223,67,21))
    for y,c in [(408,(243,51,16)),(416,(143,17,26)),(423,(26,8,24)),(456,(203,26,14))]:box(d,0,y,W,8,c)
    for j in range(12):
        box(d,0,461+j*8,W,9,tone((141,31,20),1-.061*j))
    for j in range(19):line(d,[(55*j,461),(82*j-215,546)],(92,16,28),2)
    for x in (-15,780,1009):column(d,x,472,1.1)
    lantern(d,233,-22,1.83);lantern(d,946,4,.96)
    im=halo(im,174,19,211,160,(81,14,1));im=halo(im,738,288,132,272,(51,13,3))
    return finish(blur(bloom(im,21,.35,180),1.4))
def walk():
    im=lake();d=ImageDraw.Draw(im)
    poly(d,[(0,271),(960,463),(960,544),(0,544)],(100,13,19))
    poly(d,[(0,0),(680,0),(960,148),(960,322),(0,238)],(42,5,25))
    for i in range(21):
        line(d,[(0,-31+i*13),(961,268+i*2.1)],tone((223,63,16),rand(.23,.97)),rand(4,11))
    for j in range(6):
        line(d,[(165*j,0),(520+j*126,246)],(74,10,22),17)
    for j in range(13):line(d,[(0,403+20*j),(960,496+7*j)],(145,34,17),8)
    for i in range(12,-1,-1):
        s=1/(.86+i*.456)
        x=1126-973*s
        y=373+155*s
        column(d,x,y,s)
        for t in (0,1):
            box(d,x-s*79,225-172*s+13*t*s,143*s,12*s,[(224,85,23),(124,18,7)][t])
        lantern(d,x+112*s,279-147*s,s)
    im=halo(im,236,96,224,176,(108,26,2));im=halo(im,827,259,142,81,(73,14,0))
    return finish(blur(bloom(im,22,.27),1.31))
def over():
    im=sky([(0,82,81),(26,56,85),(10,64,89)],17,24,.07)
    d=ImageDraw.Draw(im)
    for i in range(209):
        x,y=rand(-25,W+26),rand(-24,H+39);s=rand(14,66)
        dot(d,x,y,s,s*1.02,tone((13,101,59),rand(.44,1.11)))
        line(d,[(x,y),(x+s,y+10)],(6,61,78),2)
        if i%6==0:
            for j in range(7):dot(d,x+cos(j)*11,y+sin(j)*11,10,9,tone((235,98,148),rand(.71,1.32)))
    box(d,286,0,344,H,(42,9,14))
    for i in range(25):box(d,300,22*i,316,20,tone((211,44,17),rand(.69,1.04)))
    for u in (282,614):
        box(d,u,0,28,H,(141,15,12));box(d,u,0,5,H,(255,102,53))
        for j in range(-1,9):dot(d,u+11,j*100+20,26,23,(234,54,14))
    for i in range(-1,9):
        y=i*79+16
        line(d,[(303,y),(480,y-35),(620,y-19)],(14,29,24),19)
        line(d,[(303,y-6),(480,y-41),(620,y-25)],(75,112,50),5)
    return finish(blur(im.rotate(-11,resample=Image.Resampling.BICUBIC,fillcolor=(10,44,64)),2.2))
def midnight():
    im=sky([(4,3,91),(12,24,140),(17,69,198),(28,127,174),(6,22,78)],6,16,.011)
    d=ImageDraw.Draw(im)
    for i in range(78):
        x,y=rand(0,W),rand(0,H*.7)
        dot(d,x,y,rand(.41,1.3),1,tone((160,192,255),rand(.55,1)))
    for i in range(24):
        x=rand(-60,W+60)
        needle(d,x,H+62,rand(23,96),rand(71,160)+(45 if x<123 else 0),(7,24,73),0)
    for i in range(13):
        x=rand(0,W)
        pine(d,x,H+17,rand(32,90),(4,7,32),pick([1,-1]))
    return finish(blur(im,1.4))

def roof(d,x,y,w,h,palette):
    tile,border,wood=palette
    # Convex ridge ends curl up. Tile channels converge on the top ridge.
    def point(t,z):
        return x+t*w*(.317+z*.24),y+h*(z-abs(t)**3*(.12+z*.24))
    pts=[point(j*.025-1,1)for j in range(81)]
    for dy,c in [(h*.26,tone(wood,.47)),(h*.19,wood),(h*.05,border)]:
        poly(d,[(x-w*.43,y),(x+w*.43,y),*[(u,v+dy)for u,v in pts[::-1]]],c)
    for j in range(-32,32):
        t=j/32;r=(j+1)/32
        poly(d,[(point(t,k/8))for k in range(9)]+[point(r,k/8)for k in range(8,-1,-1)],tone(tile,rand(.68,1.12)))
        line(d,[point(t,k/8)for k in range(9)],tone(tile,1.5),w*.0037)
        u,v=point(t,1);dot(d,u,v,w*.0056,w*.005,tone(border,1.1))
    for j in (0,.36,.71,.943,1):
        line(d,[point(k/20,j)for k in range(-20,21)],border if j in (0,1)else tone(tile,.68),h*(.075 if j in (0,1)else .019))
    for k in (-1,1):
        for t in (0,1):
            a,b=point(k,t)
            line(d,[(a-k*.042*w,b+.06*h),(a,b),(a+k*.027*w,b-.14*h),(a+k*.018*w,b-.19*h)],border,h*.084)
            dot(d,a+.018*k*w,b-.2*h,.053*h,.053*h,tone(border,1.25))
def storey(d,x,y,w,h,pal,lit,sign=''):
    tile,border,wood=pal
    box(d,x-w*.46,y,w*.92,h*1.38,tone(wood,.61))
    for i in range(-4,5):
        u=x+w*.099*i
        warm=(255,162,50)if lit else (162,52,20)
        box(d,u-w*.042,y+h*.13,w*.084,h*.82,tone(warm,rand(.68,1.28)))
        for k in (-1,1):
            line(d,[(u+k*w*.021,y),(u+k*w*.021,y+h)],wood,w*.0031)
            line(d,[(u-w*.042,y+h*(.51+.206*k)),(u+w*.042,y+h*(.51+.206*k))],wood,w*.004)
        if i%2==0:
            for offset in (-1,1):
                box(d,u+offset*w*.045,y,w*.013,h*1.17,wood)
    for j in range(-28,29):
        box(d,x+w*.016*j,y+h*.83,w*.005,h*.39,wood)
    for j in (1.15,.91):
        box(d,x-w*.488,y+h*j,w*.976,h*.068,border)
        box(d,x-w*.498,y+h*(j+.063),w*.996,h*.067,wood)
    if sign:
        box(d,x-w*.21,y+h*.09,w*.42,.622*h,border)
        box(d,x-w*.204,y+h*.117,w*.408,.56*h,wood)
        brush(d,x,y+h*.43,sign,int(min(w*.37/len(sign),.531*h)),(255,225,79))
    roof(d,x,y-h*.66,w,h*.764,pal)
def inn():
    im=sky([(40,48,143),(158,117,196),(255,161,139),(92,92,166)],3,9)
    d=ImageDraw.Draw(im)
    for i in range(27):needle(d,rand(-25,W),435,rand(49,104),rand(190,349),(85,82,143),1)
    im=blur(im,4);d=ImageDraw.Draw(im)
    pal=((64,42,63),(255,145,50),(174,23,17))
    for x in [-31,849]:
        for j in range(2):storey(d,x,221+j*96,510,79,pal,True)
    for j in range(3):
        storey(d,478,73+j*127,326+j*126,109,pal,True,'金鞭溪客栈' if j==2 else '')
    for x in [171,254,701,791]:
        box(d,x,296,7,47,(123,30,15))
        dot(d,x,357,21,27,(243,49,26));dot(d,x,351,16,23,(255,106,36))
    im=halo(im,471,311,229,115,(102,46,9))
    im=mix(im,(255,183,127),np.clip((Y-.714)*5,0,1)*.77)
    return finish(blur(bloom(im,15,.6),1.26))
def temple():
    im=sky([(125,75,120),(219,123,82),(253,201,122),(233,212,148)],5,12)
    d=ImageDraw.Draw(im)
    for i in range(14):needle(d,rand(0,W),549,rand(54,113),rand(137,383),(75,104,63),1)
    im=blur(im,2);d=ImageDraw.Draw(im)
    pal=((15,104,133),(254,169,42),(171,40,24))
    for i in range(3):storey(d,552,135+i*119,291+i*106,115,pal,False,'六奇阁'if i==2 else '')
    for x in [59,243,837]:
        storey(d,x,439,326,113,pal,False)
    im=halo(im,230,231,337,327,(81,44,7))
    return finish(blur(bloom(im,18,.19),1.11))
def fort():
    im=sky([(255,186,46),(227,119,65),(86,63,157),(57,47,115)],4,13)
    d=ImageDraw.Draw(im)
    pal=((195,78,24),(255,170,16),(124,32,30))
    for x in (-58,796):
        box(d,x-172,244,520,323,(49,60,125))
        roof(d,x,121,610,123,pal)
        for i in range(22):box(d,x-189+i*23,259,12,26,(22,29,75))
        roof(d,x+265,232,381,116,pal)
    box(d,214,82,472,462,(26,28,77))
    for x in [225,288,574,643]:
        box(d,x,107,44,440,(45,69,119));box(d,x+2,118,18,422,(224,174,103))
        box(d,x-9,99,62,57,(24,30,74))
    box(d,336,282,234,261,(98,32,36))
    for i in range(13):
        box(d,337+18*i,282,3,261,(46,22,43))
        for j in range(7):dot(d,344+18*i,304+31*j,3,3,(226,147,74))
    for j in range(2):
        box(d,327,319+j*113,256,19,(37,35,52))
    box(d,311,170,295,95,(182,113,25));box(d,316,175,285,85,(11,31,122))
    brush(d,456,218,'奔雷山庄',62)
    roof(d,449,0,518,127,pal)
    for x in [178,733]:
        box(d,x-22,438,69,108,(62,69,89))
        dot(d,x,401,38,55,(122,143,146));dot(d,x,366,39,33,(166,175,151))
        for k in [-1,1]:
            dot(d,x+17*k,352,15,11,(201,188,132));dot(d,x+15*k,361,7,5,(23,32,68))
    return finish(blur(bloom(im,17,.27),1.11))
def signs():
    im=Image.new('RGB',(W,H),(14,5,20));d=ImageDraw.Draw(im)
    for i,key in enumerate(('金鞭溪客栈','六奇阁','奔雷山庄')):
        y=132*i
        box(d,0,y,W,131,(207,124,42))
        box(d,0,y+6,W,119,[(194,30,12),(168,17,5),(8,26,130)][i])
        for j in range(115):
            c=[(231,28,9),(199,18,7),(11,41,164)][i]
            line(d,[(0,y+6+j),(W,y+6+j)],tone(c,.65+.37*sin(j*pi/115)))
        for u in (78,865):
            for k in (0,1):
                x=u+k*7
                line(d,[(x,y+62),(x+23,y+43),(x+44,y+62),(x+23,y+85),(x,y+62)],(242,143,22),3)
        brush(d,480,y+66,key,111,(255,230,73),1.21)
    for i,key in enumerate('双三四五六七'):
        x=(i%3+.5)*320
        brush(d,x,432+i//3*74,key+'剑合璧',58,(250,216,141),1.08)
    return bloom(im,5,.39,195)

def gorge(i):
    colors=[
        [(34,36,83),(36,52,96),(72,99,145),(11,27,73)],
        [(7,137,226),(90,226,229),(249,254,206),(120,197,127)],
        [(246,154,47),(253,207,62),(254,250,146),(248,191,48)],
        [(66,25,80),(148,42,59),(242,116,71),(176,65,92)]][i]
    im=sky(colors,4,13,.047)
    im=halo(im,566,167,307,231,[(14,20,30),(70,43,36),(23,59,54),(84,43,27)][i])
    for j in range(3):
        d=ImageDraw.Draw(im)
        for k in range(14):
            u=rand(-61,W+55)
            if j and (336-37*j<u<621+46*j):continue
            col=[(19,37,76),(62,155,151),(175,132,42),(93,42,67)][i]
            v=rand(100,463) if abs(u-W/2)>211 else rand(112,256)
            needle(d,u,517,rand(62,124),v,tone(col,rand(.87,1.21)*(1.19-.224*j)),0)
        im=blur(im,2.1-.42*j)
        im=mix(im,colors[2],np.clip((Y-.53+n(5,19)*.027)*1.17+.1,.025,.46))
    d=ImageDraw.Draw(im)
    earth=[(24,32,51),(104,135,78),(168,112,42),(118,41,50)][i]
    path=[(x,409+rand(-6,6)-((x-480)/120)**2*2.19) for x in range(-50,W+99,53)]
    poly(d,[(0,550),*path,(960,550)],earth)
    for _ in range(772):
        x=rand(-67,973);y=rand(414,568)
        a=(1-abs(x-510)/656)*.73
        line(d,[(x,y),(x+rand(7,110),y-1)],tone(earth,a+rand(.53,1.04)),rand(1,5))
    for j in range(32):
        x=rand(-50,W+65)
        if 360<x<615:continue
        leaf=[(10,33,48),(25,155,64),(110,138,16),(86,30,61)][i]
        pine(d,x,rand(363,439),rand(31,176),leaf,1 if x<420 else -1)
    for s in (-1,1):
        x=398+400*s
        tree(d,x,457,rand(218,418),[(16,17,31),(54,35,22),(91,45,14),(55,16,27)][i],[(9,28,53),(9,111,64),(57,109,22),(92,18,55)][i],-s)
    im=halo(im,568,296,298,319,[(13,12,25),(19,62,17),(91,76,4),(64,28,9)][i])
    return finish(blur(bloom(im,11,.26),1.32))
def falls():
    im=sky([(126,151,219),(239,242,254),(183,234,242),(42,115,154)],13,19,.025)
    a=np.array(im,dtype=float)
    f=n(67,2,5)
    cols=gradient(X+.009*f,[(0,(19,36,98)),(.14,(130,140,211)),(.26,(225,230,243)),(.72,(217,238,241)),(.89,(127,144,190)),(1,(15,32,91))])
    cols+=f[...,None]*13
    im=raster(np.where((Y+.067*n(6,9)<.611)[...,None],cols,a))
    im=mix(im,(250,254,255),np.clip(.78+n(14,21)*.23-abs(Y-.611)*4.8,0,1))
    im=raster(np.asarray(im,dtype=float)+n(4,116,4)[...,None]*Y[...,None]**2*21)
    d=ImageDraw.Draw(im)
    for i in range(17):
        x=rand(0,135)if i%2 else rand(847,W)
        needle(d,x,610,rand(22,75),rand(177,626),(27,61,111),0)
    pine(d,85,479,194,(35,102,79))
    return finish(blur(im,1.78))
def revelation(grove):
    if not grove:
        im=sky([(0,176,164),(2,152,215),(8,52,148),(0,31,82)],8,15,.031)
        im=halo(im,740,31,389,493,(11,91,87))
        d=ImageDraw.Draw(im)
        for k in range(18):
            x=rand(89,1114);y=rand(413,617)
            poly(d,[(x-23,y),(x+5,y),(x+41,544),(x-78,544)],(15,54,114))
            for j in range(5):dot(d,x,y+6*j,rand(64,123)-j*2,18,[(85,244,196),(21,185,139),(28,127,113),(14,85,102),(2,62,91)][j])
        for i in range(11):
            x=rand(-131,61);y=i*61-12
            for j in range(4):
                c=[(0,154,94),(6,93,78),(5,58,68),(3,26,64)][j]
                dot(d,x-43*j,y-23*j,345,rand(89,179),c)
        im=blur(im,4)
    else:
        im=sky([(22,68,137),(0,101,183),(9,134,198),(14,74,128)])
        for layer in range(4):
            d=ImageDraw.Draw(im)
            for j in range(41):
                x=rand(-76,1007)
                if layer>=2 and 185<x<697:continue
                color=[(2,82,124),(9,156,144),(0,83,88),(5,28,38)][layer]
                s=rand(5,12)*(1+.69*layer);k=(560-x)*.041
                for y in range(690,-252,-117):
                    line(d,[(x,y),(x+k,y-116)],color,s)
                    line(d,[(x+2,y),(x+k+2,y-116)],tone(color,1.34),s*.17)
                    line(d,[(x-s*.53,y),(x+s*.53,y)],tone(color,1.6),2)
                    if rand(0,1)<.47:
                        side=pick([-1,1])
                        line(d,[(x,y),(x+86*side,y-72)],color,s*.164)
                        for a in range(15):
                            u=x+rand(39,98)*side;v=y-rand(53,96);q=rand(-1,1)*57;r=rand(-38,74)
                            c=tone(color,rand(.74,1.45))
                            poly(d,[(u,v),(u+q*.51+5,v+r*.34-5),(u+q,v+r),(u+q*.44-5,v+r*.43)],c)
                    x+=k
            im=blur(im,2.31-layer*.51)
        im=mix(im,(3,16,51),np.clip(1-X*2.4,0,1)*.93)
        im=halo(im,536,381,271,265,(20,107,123))
        im=halo(im,897,85,146,318,(0,102,32))
        d=ImageDraw.Draw(im)
        for i in range(19):
            a=rand(.01,1.5);r=rand(71,291);x=rand(840,972);y=rand(-72,56)
            poly(d,[(x+26,y-26),(x-r*.46*cos(a)-8,y+r*.46*sin(a)-12),(x-r*cos(a),y+r*sin(a)),(x-r*.45*cos(a)+8,y+r*.46*sin(a)+4)],(4,16,26))
    d=ImageDraw.Draw(im)
    for j,key in enumerate('十里画廊'if grove else '天悬白练'):
        brush(d,136-17*j,68+133*j,key,123,(233,35,49)if grove else (218,47,15))
    return finish(blur(bloom(im,9,.26),1.17))
def storm():
    x=n(7,8,6)
    return raster(gradient(Y+.071*x,[(0,(246,192,195)),(.229,(160,161,188)),(.462,(56,75,126)),(.75,(20,35,93)),(1,(22,46,89))])+x[...,None]*14)
def atlas(name,images):
    a=Image.new('RGB',(2*W,2*H))
    for j,im in enumerate(images):
        a.paste(im,((j%2)*W,(j//2)*H))
    a.save(out/(name+'.png'))
if __name__=='__main__':
    atlas('night',[arcade(),walk(),over(),midnight()])
    atlas('shrines',[inn(),temple(),fort(),signs()])
    atlas('cliffs',[gorge(i)for i in range(4)])
    atlas('weather',[falls(),revelation(False),revelation(True),storm()])
    raster(np.clip(243+ran.normal(0,6,(16,16,1)),209,255)*np.ones((1,1,3))).save(out/'grain.png')
