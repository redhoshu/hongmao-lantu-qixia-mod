"""Build two contact sheets strictly from client captures, no composited reference frames."""
from pathlib import Path
import cv2 as cv
from PIL import Image,ImageDraw,ImageFont
import sys
import numpy as np
shots=Path('run/screenshots')
dest=Path(sys.argv[2])
ivory='#f5edcf';jade='#83cfbd';gold='#edc37d';dim='#a3bab8'
def font(f,k):
    family={'ink':'STXINGKA.TTF','body':'msyh.ttc','bold':'msyhbd.ttc','clock':'consolab.ttf'}
    return ImageFont.truetype('C:/Windows/Fonts/'+family[f],k)
def board(w,h):
    global paper,pen
    y,x=np.ogrid[:h,:w]
    grain=np.random.default_rng(31).normal(0,1,(h,w))+.2*np.sin(y*.7)
    sweep=np.clip(.61-x*.00015-y*.0005,0,1)+.25*np.exp(-((x-w)**2+(y-h)**2)/280000.)
    base=np.stack([8+15*sweep,26+35*sweep,32+31*sweep],-1)+grain[:,:,None]
    paper=Image.fromarray(np.uint8(np.clip(base,0,255)))
    pen=ImageDraw.Draw(paper)
    pen.rectangle((17,17,w-18,h-18),outline='#395155',width=1)
    for i in (0,1):
        x=w-18 if i else 17
        for j in (0,1):
            y=h-18 if j else 17
            pen.line([(x,y+18*(1-2*j)),(x,y),(x+18*(1-2*i),y)],gold,2)
def txt(x,y,s,c=ivory,k=24,f='body',anchor='lm'):
    pen.text((x,y),s,c,font=font(f,k),anchor=anchor)
def mast(w,name,line,time):
    pen.rounded_rectangle((49,43,115,109),radius=5,fill='#a94632',outline='#d27653',width=2)
    pen.rectangle((54,48,110,104),outline='#e1ae79',width=1)
    txt(82,76,'剑',ivory,47,'ink','mm')
    txt(133,76,name,ivory,61,'ink')
    txt(w-50,57,line,gold,22,'bold','rm')
    txt(w-50,94,time,dim,20,'clock','rm')
    pen.line([(49,135),(w-49,135)],'#395359',2)
def paste(im,x,y,w,h,label=''):
    im=im.resize((w,h),Image.Resampling.LANCZOS)
    paper.paste(im,(x,y))
    pen.rectangle((x-1,y-1,x+w,y+h),outline='#587270')
    if label:
        pen.rounded_rectangle((x+10,y+h-43,x+106,y+h-10),5,'#09222a')
        txt(x+58,y+h-25,label,gold,20,'clock','mm')
def still(i,mode):
    return Image.open(shots/f'union29_{mode}_{i:04d}.png').convert('RGB')
def anthology():
    ids=[105,962,1599,2348,3389,3881,4824,5163,5897,6080,6525,6661]
    cap=cv.VideoCapture(sys.argv[1]); assert cap.isOpened()
    photos={}
    for i in ids:
        cap.set(cv.CAP_PROP_POS_FRAMES,i)
        ok,pic=cap.read()
        assert ok and pic.shape==(720,1280,3) and round(cap.get(cv.CAP_PROP_POS_FRAMES))==i+1
        photos[i]=Image.fromarray(pic[:,:,::-1])
    cap.release()
    w,h=1824,1652
    board(w,h);mast(w,'合璧全卷   ·   六阵十二景','客户端实机选帧    /    七侠传   31.0','1.21.1    NEOFORGE    /    7,250 FRAMES    /    30 FPS')
    titles=['双剑','三剑','四剑','五剑','六剑','七剑']
    notes=['长廊绕腕　·　凌空交锋','三剑汇聚　·　山林对峙','运功御敌　·　四剑压阵','天悬白练　·　合力御盾','分批腾空　·　十里画廊','七剑归一　·　黑虎迎战']
    colors=['#ff9562','#75cbea','#c6a2ef','#efa853','#81cfa7','#efd993']
    for k in range(6):
        x=50+(k%3)*582;y=150+(k//3)*701
        col=colors[k]
        pen.rectangle((x,y+9,x+5,y+49),fill=col)
        txt(x+15,y+30,titles[k],col,36,'ink')
        txt(x+106,y+31,notes[k],ivory,22,'bold')
        txt(x+559,y+31,'%02d'%(k+1),dim,22,'clock','rm')
        for j in range(2):
            i=ids[2*k+j]
            paste(photos[i],x,y+63+321*j,560,315,'F %04d'%i)
    pen.line([(49,1570),(w-49,1570)],'#395359',2)
    txt(50,1600,'七剑天机令　/　合璧　/　六卷',jade,22,'bold')
    txt(w-49,1602,'/qijian scroll frame 3881',gold,24,'clock','rm')
    paper.save(dest/'合璧全卷_实机十二帧.jpg',quality=94,subsampling=0,optimize=True)
def desk():
    w,h=1824,1520
    board(w,h);mast(w,'自选镜头   ·   六阵试放','创造模式    /    七剑天机令','IN-GAME  CAPTURE    /    1280 x 720')
    for k,(n,name) in enumerate([(0,'合璧　/　六卷'),(4,'分镜　/　逐帧定位')]):
        x=50+871*k
        txt(x,183,name,jade,24,'bold')
        paste(still(n,'deskscroll02'),x,216,848,477)
    for k,(n,name) in enumerate(zip([86,221,356,491,626,752],['双剑','三剑','四剑','五剑','六剑','七剑'])):
        x=50+k%3*582;y=746+(k//3)*370
        txt(x,y,name,gold,31,'ink')
        txt(x+559,y,'绕阵视角',dim,17,'body','rm')
        paste(still(n,'worldscrollorbit01'),x,y+29,560,315)
    txt(w/2,1485,'现场短阵　·　可切换自由视角与绕阵镜头　·　退格键收起',jade,20,'body','mm')
    paper.save(dest/'验收/剑阵与操作.jpg',quality=94,subsampling=0,optimize=True)
if __name__=='__main__':
    anthology();desk()
