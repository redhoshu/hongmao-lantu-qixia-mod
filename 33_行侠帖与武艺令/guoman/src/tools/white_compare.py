"""Frame-paired stills from a supplied source MP4 and the matching game capture.
Run from guoman. These are private review documents outside of the JAR.
"""
import argparse,json
from pathlib import Path
import cv2 as cv
from PIL import Image,ImageDraw,ImageFont

KEYS=(87,215,310,618,704,966,1190,1283,1500,1688,1879,2127,2286,2363)
CUTS=json.loads(Path('src/main/resources/guoman/white_arts.json').read_text('utf-8'))

def grab(source,folder,name):
    cap=cv.VideoCapture(str(source))
    if not cap.isOpened() or abs(cap.get(cv.CAP_PROP_FPS)-30)>.001:raise ValueError(source)
    pairs={}
    try:
        for i in range(max(KEYS)+1):
            if not cap.grab():raise ValueError(i)
            if i in KEYS:
                ok,pic=cap.retrieve()
                if not ok or pic.shape[:2]!=(720,896):raise ValueError(i)
                with Image.open(folder/f'white28_{name}_{i:04d}.png') as game:
                    assert game.size==(1280,720)
                    pairs[i]=[Image.fromarray(cv.cvtColor(pic,cv.COLOR_BGR2RGB)),game.convert('RGB').crop((192,0,1088,720))]
    finally:
        cap.release()
    return pairs

def page(pairs,order,fonts,target):
    compact=len(order)<14
    cell=333 if compact else 464
    inner=5
    width=2*cell+inner
    high=round(cell*720/896)
    margin=24 if compact else 34
    gap=22 if compact else 32
    head=102 if compact else 148
    band=54 if compact else 77
    ww=margin*2+width*2+gap
    hh=head+(high+band)*((len(order)+1)//2)+margin
    img=Image.new('RGB',(ww,hh),'#0b1518')
    d=ImageDraw.Draw(img)
    gold='#f0c184';green='#92cbbd'
    def say(x,y,txt,size,fill,face='regular',anchor='lm'):
        fn={'brush':'STXINGKA.TTF','regular':'msyh.ttc','heavy':'msyhbd.ttc','digit':'consola.ttf'}[face]
        d.text((x,y),txt,font=ImageFont.truetype(str(fonts/fn),size),anchor=anchor,fill=fill)
    say(margin,head*.43,'白猫演武  ·  '+('翻锋与贯地' if compact else '十四段同帧对照'),52 if compact else 73,gold,'brush')
    say(ww-margin,head*.30,'F 0000 — 2583   /   30 FPS     ·     STAGE 28.3',18 if compact else 25,green,'digit','rm')
    say(ww-margin,head*.58,'每组左侧为原片，右侧为游戏实机画面',19 if compact else 27,'#dad6ca','regular','rm')
    for j,idx in enumerate(order):
        num=KEYS[idx]
        cut=CUTS[idx]
        assert cut['first']<=num<=cut['last']
        row,col=divmod(j,2);x=margin+col*(width+gap);y=head+row*(band+high)
        for k,image in enumerate(pairs[num]):
            xx=x+k*(cell+inner)
            d.rectangle((xx,y-4,xx+cell-1,y-2),fill=green if not k else gold)
            img.paste(image.resize((cell,high),Image.Resampling.LANCZOS),(xx,y))
        cy=y+high+band*.405
        say(x+2,cy,f'{idx+1:02d}',21 if compact else 29,gold,'digit')
        say(x+(43 if compact else 60),cy,cut['title'],21 if compact else 29,'#eee3cd','heavy')
        say(x+width,cy,f'/huowu frame {num}',19 if compact else 26,green,'digit','rm')
    img.save(target,quality=95,subsampling=0)

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source',type=Path)
    parser.add_argument('dest',type=Path)
    parser.add_argument('--fonts',type=Path,default=Path('C:/Windows/Fonts'))
    parser.add_argument('--shots',type=Path,default=Path('run/screenshots'))
    parser.add_argument('--take',default='steel28')
    args=parser.parse_args()
    args.dest.mkdir(exist_ok=True,parents=True)
    pairs=grab(args.source,args.shots,args.take)
    page(pairs,range(14),args.fonts,args.dest/'十四段同帧对照.jpg')
    page(pairs,(5,7,10,12),args.fonts,args.dest/'白猫演武_招式对照.jpg')
