"""Layered ink landscape for the field manual. No video or external art is sampled."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import numpy as np, random, math
S=4; W,H=432,260
root=Path(__file__).resolve().parents[2]/'src/main/resources/assets/guoman/textures/gui/wuyi'
def run():
    rand=random.Random(4311);rng=np.random.default_rng(471)
    im=Image.new('RGB',(W*S,H*S),'#112f36')
    def stroke(d,points,k,w=1):
        d.line([(round(x*S),round(y*S))for x,y in points],fill=k,width=max(1,round(S*w)),joint='curve')
    def fill(d,points,k):d.polygon([(round(x*S),round(y*S))for x,y in points],fill=k)
    def disc(d,x,y,r,k):d.ellipse([(x-r)*S,(y-r)*S,(x+r)*S,(y+r)*S],fill=k)
    def layer(x,y,w,h,light):
        sky=Image.new('RGB',(w*S,h*S))
        d=ImageDraw.Draw(sky)
        a,b=((248,232,191),(204,204,168)) if light else ((11,42,48),(33,82,80))
        for i in range(h*S):
            t=i/(h*S)
            d.line((0,i,w*S,i),fill=tuple(round(A*(1-t)+B*t)for A,B in zip(a,b)))
        if not light:
            for r in range(18,2,-1):
                t=max(0,(18-r)/16)
                disc(d,w*.36,h*.27,r,(21+int(48*t),57+int(35*t),59+int(12*t)))
            disc(d,w*.36,h*.27,min(11,h*.25),(220,161,82))
        for j in range(4):
            tint=[(174,180,146),(138,158,135),(112,144,126),(97,136,118)] if light else [(43,97,99),(36,78,82),(22,65,67),(14,50,54)]
            path=[]
            for i in range(w*4):
                tx=i/4
                noise=.34*math.sin(tx*.22+j)+math.sin(tx*.045+j+1)+1.8*math.sin(tx*.062-j)+.22*math.sin(tx*1.45)+.08*rand.uniform(-1,1)
                val=h*(.53+.126*j+.085*noise)
                if light:val+=h*.10
                path.append((tx,val))
            fill(d,[(0,h),*path,(w,h)],tint[j])
            for k in range(w//3):
                u,v=rand.choice(path);a=rand.uniform(2,7)
                for vv in [0,.25,.50]:fill(d,[(u-a*.22,v-a*vv),(u,v-a*(.65+vv)),(u+a*.24,v-a*vv)],tint[j])
            if j<3:sky=sky.filter(ImageFilter.GaussianBlur(S*(.75 if j<2 else .35)));d=ImageDraw.Draw(sky)
        if not light:
            for j in range(4):
                bx=w*.34-12-j*7;by=h*(.29+(j%2)*.11)
                stroke(d,[(bx-3,by-1),(bx,by),(bx+2,by-2)],'#0c3938',.6)
            # Distant watchtower and roof ridges
            bx=w*.53;by=h*.60
            for j in range(3):
                r=9-j*1.85
                fill(d,[(bx-r*.62,by),(bx-r*.6,by-5),(bx+r*.6,by-5),(bx+r*.62,by)],'#0a2a32')
                fill(d,[(bx-r,by-6),(bx-r*.47,by-6),(bx,by-9),(bx+r*.47,by-6),(bx+r,by-6),(bx+r*.53,by-3),(bx-r*.53,by-3)],'#0a2a32')
                stroke(d,[(bx-r,by-6.6),(bx-r*.44,by-6),(bx,by-9.3),(bx+r*.5,by-6),(bx+r,by-6.6)],'#bf8c4c',.35)
                by-=6.4
            stroke(d,[(bx,by-4),(bx,by-9)],'#112e32',.8)
        return sky
    im.paste(layer(0,0,W,H,False))
    im.paste(layer(0,0,230,163,True),(9*S,36*S))
    wash=Image.new('RGBA',im.size)
    d=ImageDraw.Draw(wash)
    d.rectangle((0,0,W*S,36*S),fill=(5,26,32,168))
    d.rectangle((0,199*S,W*S,H*S),fill=(4,24,30,183))
    d.rectangle((9*S,36*S,239*S,199*S),fill=(252,234,191,151))
    d.rectangle((246*S,36*S,423*S,199*S),fill=(7,32,39,164))
    for j in range(26):
        x=rand.uniform(254,414);y=rand.uniform(75,183)
        stroke(d,[(x,y),(x+rand.uniform(2,15),y-.5)],(255,230,134,48),.27)
    for k in range(20):
        a=rand.uniform(1.15,2.8)
        x=rand.uniform(190,258);y=rand.uniform(-12,6)
        q=rand.uniform(10,32)
        fill(d,[(x,y),(x+q*.4*math.cos(a)+2,y+q*.37*math.sin(a)),(x+q*math.cos(a),y+q*math.sin(a)),(x+q*.4*math.cos(a)-2,y+q*.5*math.sin(a))],(98,161,143,70))
    im=Image.alpha_composite(im.convert('RGBA'),wash).convert('RGB')
    d=ImageDraw.Draw(im)
    for pad,col,w in [(0,'#0a2123',2),(2,'#c59a59',1.1),(4,'#856b3c',.45)]:
        stroke(d,[(pad,pad),(W-pad,pad),(W-pad,H-pad),(pad,H-pad),(pad,pad)],col,w)
    for j in (33,202):stroke(d,[(6,j),(W-6,j)],'#b88647',.6)
    for x,y,sx,sy in [(3,3,1,1),(429,3,-1,1),(3,257,1,-1),(429,257,-1,-1)]:
        stroke(d,[(x+sx*a,y+sy*b)for a,b in ((0,18),(0,9),(5,9),(5,5),(9,5),(9,0),(18,0))],'#ecca80',1.4)
    arr=np.asarray(im).astype('f')
    small=Image.fromarray(rng.uniform(0,255,(H,W)).astype('uint8')).resize(im.size,Image.Resampling.BILINEAR)
    arr+=((np.asarray(small).astype('f')-128)*.042+rng.normal(0,2.4,small.size[::-1]))[:,:,None]
    arr=np.clip(arr,0,255).astype('uint8')
    root.mkdir(parents=True,exist_ok=True)
    Image.fromarray(arr).resize((864,520),Image.Resampling.LANCZOS).save(root/'river_paper.png')
if __name__=='__main__':run()
