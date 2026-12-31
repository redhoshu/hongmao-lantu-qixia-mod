"""Two locally drawn pieces of stationery. The game draws the live, readable ink and signatures."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
from math import pi,cos,sin
from random import Random
import numpy as np
out=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/textures/gui'
S=4
def page(reply):
    rng=Random(13519+reply)
    size=(300*S,164*S)
    im=Image.new('RGB',size, '#f5e6c2' if not reply else '#f7e0b9')
    d=ImageDraw.Draw(im,'RGBA')
    def p(x,y):return (round(S*x),round(S*y))
    def poly(points,c):d.polygon([p(x,y) for x,y in points],fill=c)
    def line(points,c,w):d.line([p(x,y) for x,y in points],fill=c,width=max(1,round(w*S)),joint="curve")
    def circle(x,y,r,c):d.ellipse((p(x-r,y-r),p(x+r,y+r)),fill=c)
    def rect(x,y,u,v,c):d.rectangle((p(x,y),p(u,v)),c)
    def rim(pad,col,w):d.rectangle((p(pad,pad),p(299.9-pad,163.9-pad)),outline=col,width=round(w*S))
    warm='#813d29' if reply else '#235550'
    sea=(85,70,54) if reply else (21,71,68)
    ink=(*sea,180)
    # Feathered sun or moon, mist layers, and a path of peaks in a continuous landscape.
    for r in range(27,14,-1):circle(42,49,r, (223,102,36,4) if reply else (122,157,146,4))
    circle(42,49,15,(215,82,40,150) if reply else (255,253,223,255))
    for layer in range(4):
        base=101+layer*11
        for j in range(16):
            x=rng.uniform(-3,95)
            w=rng.uniform(13,41)
            amp=rng.uniform(10,39)+max(0,28-.42*x)
            pts=[]
            for t in range(72):
                u=t/71
                y=base-amp*sin(u*pi)**rng.uniform(1,1.17)*(1-.45*sin(5*u+layer)*.33)
                pts.append((x+w*(u-.5)+3*sin(u*3),y))
            poly(pts+[(x+w*.8,base+8),(x-w*.8,base+8)],(*sea,14+layer*6))
        for i in range(20):rect(0,base-14+i,150,base-12+i,(241,226,192,12+i*3))
    paper=(247,224,185) if reply else (245,230,194)
    for i in range(93):rect(45+i,16,46+i,154,(*paper,min(255,round(255*(i/92)**.72))))
    for y in range(108,147):rect(0,y,138,y+.78,(*paper,min(255,round((y-108)*8))))
    for i in range(90):
        x=rng.uniform(5,78);y=rng.uniform(48,130);w=rng.uniform(3,27)
        line([(x,y),(x+w,y-.3)],(255,252,228,71),rng.uniform(.12,.81))
    # Asymmetric hand-inked branches. Seven blades of bamboo or spurs of autumn maple.
    def leaf(x,y,angle,l,clr):
        dx=cos(angle)*l;dy=sin(angle)*l
        poly([(x,y),(x+.38*dx+.067*dy,y+.38*dy-.067*dx),(x+dx,y+dy),
              (x+.44*dx-.085*dy,y+.44*dy+.085*dx)],clr)
    if not reply:
        for n in range(3):
            x,n0=[(22,.114),(30,-.264),(10,.27)][n]
            y=146;th=3.3-n*.89
            for j in range(6):
                xx=x+n0*23+rng.uniform(-1.8,.5);yy=y-rng.uniform(18,28)
                line([(x,y),(xx,yy)],(*sea,160),th)
                line([(x-.75*th,y-.75),(x+.65*th,y-1)],ink,.9)
                x,y=xx,yy;th*=.92
                if j<2:continue
                for sign in [1,-1]:
                    w=rng.uniform(14,32)*sign;high=rng.uniform(2,15)
                    line([(x,y),(x+w*.47,y-high*.8),(x+w,y-high)],ink,.48)
                    for m in range(7):
                        t=rng.uniform(.25,1)
                        a=rng.uniform(-1.5,1.48)
                        leaf(x+w*t,y-high*(t**.5),a if sign==1 else pi-a,rng.uniform(8,21),(*sea,rng.randint(120,224)))
        for x,y,s in [(51,79,1),(59,73,.72),(65,77,.58)]:
            line([(x-3*s,y-s),(x,y),(x+2*s,y-2*s)],ink,.59)
    else:
        def maple(x,y,a,r,c):
            pts=[]
            for i in range(14):
                b=i*pi/7+a
                u=r*(.39 if i%2 else 1)
                pts.append((x+u*cos(b),y+u*sin(b)))
            poly(pts,c);line([(x,y),(x-1.4*r*cos(a),y-1.4*r*sin(a))],c,.34)
        for x,y,dx,dy,w in [(0,7,73,16,3.8),(0,40,42,-12,2.1),(18,20,-3,55,1.9),(0,96,47,13,2.2)]:
            pts=[(x,y)]
            for j in range(1,8):
                pt=(x+dx*j/7+rng.uniform(-2,2),y+dy*j/7+rng.uniform(-2,2))
                line([pts[-1],pt],(61,48,38,200),w*(1-j*.116))
                pts.append(pt)
                ex=pt[0]+rng.uniform(2,16);ey=pt[1]+rng.uniform(-12,11)
                line([pt,(ex,ey)],(64,42,38,150),.7)
                for k in range(4):
                    maple(ex+rng.uniform(-4,4),ey+rng.uniform(-4,4),rng.random()*4,rng.uniform(1.2,5),rng.choice([(146,44,32,217),(204,73,36,224),(208,119,34,208)]))
        for x,y,s in [(49,82,3.8),(57,90,2.3),(83,39,2.7),(67,133,3),(33,66,2.9)]:
            maple(x,y,1.94,s,(159,54,34,188))
    # Fibres, gold ruling, folds, and deckle.
    for n in range(2100):
        x=rng.random()*300;y=rng.random()*164
        line([(x,y),(x+rng.random()*3,y+rng.random()*.5)],(125,72,34,rng.randint(4,17)),.2)
    for x in [83,163,243]:
        for j in range(-4,5):rect(x+j,3,x+j+.9,160,(90,64,39,round((4-abs(j))*2.3)) if j<0 else (255,252,220,round((4-abs(j))*9)))
    for i in range(8):line([(98+i*19,22),(98+i*19,141)],(125,66,37,53),.24)
    for x in [244,245.4,282,283.4]:line([(x,16),(x,148)],(138,62,31,110),.29)
    for y in (18,146):
        line([(78,y),(283,y)],(140,86,37,100),.48)
    rim(1,warm,3);rim(3,'#ba8e54',.7);rim(5,'#b69764',.45)
    for x,dx in ((6,1),(294,-1)):
        for y,dy in ((6,1),(158,-1)):
            line([(x+12*dx,y),(x+12*dx,y+3*dy),(x+8*dx,y+3*dy),(x+8*dx,y+8*dy),
                (x+3*dx,y+8*dy),(x+3*dx,y+12*dy),(x,y+12*dy)],(167,103,45,190),.93)
    a=np.array(im).astype(np.float32);a+=np.random.default_rng(810+reply).normal(0,2.1,(*a.shape[:2],1))
    Image.fromarray(np.clip(a,0,255).astype(np.uint8)).save(out/('homeward_maple.png' if reply else 'homeward_bamboo.png'),optimize=True)
for r in (0,1):page(r)
