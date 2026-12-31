"""Seven Arts. Rebuild the painted colour plates from seeds (numpy, OpenCV).
Only the creative tracking lens uses these distant/near planes. No sampled pictures.
"""
from pathlib import Path
import cv2 as cv, numpy as np, math, sys
W,H=1152,576
X,Y=np.meshgrid(np.linspace(0,1,W,dtype=np.float32),np.linspace(0,1,H,dtype=np.float32))
def color(h):
    return np.array([(int(h,16)>>i)&255 for i in (16,8,0)],np.float32)
def ramp(v):
    t=np.clip(v,0,1);return t*t*(3-2*t)
def mix(a,b,u):
    if isinstance(a,str):a=color(a)
    if isinstance(b,str):b=color(b)
    return a+(b-a)*np.clip(u,0,1)[...,None]
def blur(a,w):
    return cv.GaussianBlur(a,(0,0),w)
def field(x,y):
    return cv.resize(rng.normal(0,1,(y,x)).astype(np.float32),(W,H),interpolation=cv.INTER_CUBIC)
def grain(x,y):
    return sum(field(x*2**i,y*2**i)*d for i,d in enumerate([.68,.33,.16,.09,.04]))
def gradient(t,m,b,no):
    return mix(mix(t,m,ramp(Y*1.7+no)),b,ramp((Y-.45)*2+no))
def rgba(a,alpha):
    return np.dstack((a,np.full_like(X,alpha)*255))
def points(seq):
    return np.rint(np.array(seq)*[W,H]).astype('int32')
def polygon(a,seq,c,alpha=1):
    if isinstance(c,str):c=color(c)
    if a.shape[2]==4:c=(*c,alpha*255)
    cv.fillPoly(a,[points(seq)],tuple(map(float,c)),lineType=cv.LINE_AA)
def trees(a,cx,cy,size,base,light=.8):
    x,y=cx,cy
    h=size
    polygon(a,[(x-h*.03,y+.16*h),(x+h*.024,y+.13*h),(x+.016*h,y-.57*h),(x-.023*h,y-.56*h)],color(base)*.67)
    for i in range(18):
        r=rng.uniform(.11,.31)*h
        px=x+rng.uniform(-.27,.27)*h;py=y-rng.uniform(.23,.61)*h
        v=color(base)*rng.uniform(.82,1.12)
        arc=[(px+r*math.cos(2*math.pi*k/11)*.62*rng.uniform(.74,1.08),py+r*math.sin(2*math.pi*k/11)*.41*rng.uniform(.75,1.16))for k in range(11)]
        polygon(a,arc,v)
        polygon(a,arc[6:]+[(px+.56*r,py),(px,py-.13*r)],v+color('6e6d22')*rng.uniform(.07,.35)*light)
def karst(a,x,y,w,depth,shadow,lit,tree=False):
    sl=rng.uniform(-.42,.42)
    def p(t,u):
        return (x+w*(t+sl*u),y+depth*u)
    rim=[(-.59,1),(-.5,.53),(-.47,.16),(-.29,.047),(-.2,.02),(.12,0),(.34,.038),(.46,.22),(.52,.79),(.64,1)]
    poly=[p(*t)for t in rim]
    polygon(a,poly,shadow)
    for l in range(3):
        t=rng.uniform(-.33,.26);theta=rng.uniform(.06,.19)
        polygon(a,[p(t,.064),p(t+theta,.052),p(t+theta+.04,.3),p(t+theta*.53,.59),p(t+.052,.86),p(t-.066,.5)],mix(shadow,lit,rng.uniform(.14,.77)))
    polygon(a,[p(-.46,.16),p(-.29,.047),p(-.2,.02),p(-.39,.39),p(-.41,.74)],lit)
    polygon(a,poly[2:7]+[p(.17,.088),p(-.15,.112)],mix(shadow,lit,.79))
    for i in range(5):
        t=rng.uniform(-.33,.31);start=rng.uniform(.09,.63)
        polygon(a,[p(t,start),p(t+.024,start-.038),p(t+.051,start+.07),p(t-.01,start+.18)],mix(shadow,lit,rng.uniform(.21,.61)))
    if tree:
        for _ in range(3):
            trees(a,x+w*rng.uniform(-.3,.29),y+.05*depth,w*rng.uniform(.47,.98),'263d3c')
def peakLine(a,n,y0,y1,col1,col2,r,grove=False):
    for i in range(n):
        x=(i+rng.random())/n
        karst(a,x,rng.uniform(y0,y1),rng.uniform(.51,1.43)/n,rng.uniform(.7,1.1),col1,col2,grove)
    return blur(a,r)
def pillars(a,pal):
    for i in range(9):
        x=rng.choice([rng.uniform(-.09,.265),rng.uniform(.75,1.09)])
        w=rng.uniform(.034,.093);tip=rng.uniform(-.1,.21)
        sl=rng.uniform(-.035,.035)
        polygon(a,[(x-w,-.1),(x+w,-.1),(x+w+sl,.45),(x+w*.91+sl,1.07),(x-w+sl,1.07),(x-w*.91,.65)],pal[0])
        for j in range(4):
            dx=x+rng.uniform(-.97,.97)*w
            line=rng.uniform(.01,.11)*w
            polygon(a,[(dx,-.1),(dx+line,.08),(dx+sl+line,1.01),(dx+sl,1.01),(dx-.005,.49)],mix(pal[0],pal[1],rng.random()*.79))
        u=x+w*(1 if x<.5 else -1)
        polygon(a,[(u-w*.076,-.05),(u+w*.045,.016),(u+sl,.92),(u+sl-.006,.84)],pal[1],.51)
    return blur(a,2.25)
def cloud(a,lit,dim,weight):
    g=grain(7,16)
    haze=grain(3,8)
    a=mix(a,dim,ramp((g+haze*.5-.02)*1.16)*weight*.52)
    return mix(a,lit,ramp((haze+.43*g-.27)*1.28)*weight*.58)
def generate(kind):
    global rng
    rng=np.random.default_rng(727+kind*11)
    near=np.zeros((H,W,4),np.float32)
    delta=grain(5,13)
    feather=grain(27,57)
    if kind==0:
        far=gradient('071226','456487','232d44',.16*delta)
        far=cloud(far,'96b6d4','041225',.79)
        far=peakLine(far,19,.66,.92,'293b59','566a80',2.05)
        for x,y,w in [(.105,.33,.26),(.19,.41,.14),(.817,.2,.16),(.922,.38,.21),(.98,.05,.15)]:
            karst(near,x,y,w,1,'0e1824','3f5b7b')
        far=mix(far,'94c8ee',.34*np.exp(-((Y-.7)*7)**2))
    if kind==1:
        far=gradient('544638','dba36b','5a5632',.09*delta)
        far+=grain(38,2)[...,None]*color('47220b')
        far=mix(far,'ffdf9d',np.exp(-((X-.45)*4)**2)*.65)
        for i in range(17):
            x=rng.uniform(-.02,1.02);k=rng.uniform(.008,.03)
            polygon(far,[(x,-.05),(x+k,-.05),(x+k-.012,1.07),(x-.01,1.07)],mix('4e2e17','b09862',rng.random()))
        far=blur(mix(far,'ecbc73',.47*Y+.14*delta),5)
        near=pillars(near,['281e16','9f702e'])
    if kind in (2,5,7):
        far=gradient('a65058','f8b86b','f6c0a0',.11*delta) if kind==2 else gradient('393d80','ce91a5','ffe3a0',.1*delta)
        if kind==7:far=gradient('542d2d','b76338','d38854',.13*delta)
        far=cloud(far,'ffeaca','965354',.72)
        far=peakLine(far,17,.47,.79,'806055','ecac76',1.97)
        if kind==5:
            far=peakLine(far,12,.51,.83,'2d3557','9c7194',1.6,True)
        else:
            far=peakLine(far,11,.54,.85,'5b3e32','e29d52',1.43,True)
        far=mix(far,'ffda96',ramp((Y-.34+.076*delta)*1.41)*.81)
        for x,y,w in [(.036,.16,.27),(.19,.64,.185),(.856,.39,.217),(.98,.15,.153)]:
            karst(near,x,y,w,1,'33222a' if kind!=5 else '282c42','ba7746' if kind!=5 else '7c7185',True)
        if kind==7:
            for x in [.08,.18,.77,.93]:
                trees(near,x,.93,.52,'374732')
    if kind==3:
        far=gradient('171345','594586','9797da',.11*delta)
        far=cloud(far,'cc95c9','0a1345',.65)
        far=mix(far,'746fc8',np.exp(-((X-.51)*4)**2)*.51)
        far=peakLine(far,14,.77,.98,'303572','8e81ba',3)
        for x,y,w in [(.01,.16,.28),(.16,.44,.18),(.92,.1,.29),(.88,.65,.19)]:
            karst(near,x,y,w,1,'161634','73527a')
    if kind==4:
        far=gradient('101639','254596','152655',.17*delta)
        far=peakLine(far,14,.29,.85,'122043','425285',3.61)
        far=cloud(far,'4686ce','040813',.88)
        for i in range(16):
            x=rng.uniform(-.04,1.08);w=rng.uniform(.03,.08);h=rng.uniform(.04,.29)
            if .33<x<.67:h*=.46
            polygon(near,[(x-w,-.08),(x+w,-.08),(x+w*.47,h*.71),(x,h),(x-w*.3,h*.54)],'101631')
            polygon(near,[(x+w*.7,-.05),(x+w,-.06),(x+w*.47,h*.71),(x,h)],'1c3566')
        for x,y,w in [(.06,.05,.25),(.22,.42,.163),(.8,.53,.17),(.96,.01,.244)]:
            karst(near,x,y,w,1.12,'0a0e25','324d8b')
    if kind==6:
        far=gradient('923d36','df8954','efbb87',delta*.09)
        far=mix(far,'fdd595',.73*np.exp(-((X-.5)*3.65)**2))
        far=cloud(far,'ffe7c2','c96748',.61)
        far+=grain(3,46)[...,None]*color('100808')
    far=far+delta[...,None]*5+feather[...,None]*3
    near[:,:,:3]+=delta[...,None]*6+feather[...,None]*4
    near[:,:,3]*=np.clip(.84+.08*delta+.082*feather,.1,1)
    return np.vstack([rgba(far,1.),blur(near,1.22)]).clip(0,255).astype('uint8')
if __name__=='__main__':
    pilot='--five'in sys.argv
    dest=Path(__file__).resolve().parents[2]/('build/seven-environment' if pilot else 'src/main/resources/assets/guoman/textures/seven')
    dest.mkdir(exist_ok=True,parents=True)
    for kind,name in enumerate(('storm','forest','cliffs','violet','cavern','valley','sunset','ravine')[:5 if pilot else None]):
        im=generate(kind)
        cv.imencode('.png',im[:,:,[2,1,0,3]],[cv.IMWRITE_PNG_COMPRESSION,8])[1].tofile(str(dest/(name+'.png')))
    print(dest)
