"""Three 32px story item sprites. Pure local palette art."""
from pathlib import Path
from PIL import Image,ImageDraw
out=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/textures/item'
def letter(to_son):
    a=Image.new('RGBA',(32,32));d=ImageDraw.Draw(a);b=d.rectangle;l=d.line
    ink='#3c2531'
    trim,shade,edge=('#7aada0','#27646a','#d5f3c6') if to_son else ('#e36636','#902535','#ffd16f')
    b((2,9,29,25),ink);b((3,8,28,26),ink);b((4,7,27,7),ink)
    b((3,10,28,24),shade);b((4,8,27,24),trim);b((5,10,26,24),'#be8250')
    b((4,10,27,23),'#f1c88b');b((4,10,27,20),'#f9e4b2')
    for s in [1,-1]:
        def x(i):return i if s==1 else 31-i
        l((x(4),22,x(15),15),'#bc804b');l((x(4),23,x(15),16),'#fff5cc')
        for i in range(12):
            y=10+8*i//11
            l((x(i+4),9,x(i+4),y),'#fff3cd')
            l((x(i+4),y+2,x(i+4),y+3),'#dfa46c')
            d.point((x(i+4),y+1),shade)
    b((4,8,27,9),trim);l((5,9,26,9),edge)
    b((3,24,28,24),shade);l((5,24,26,24),edge)
    l((7,8,7,24),shade);l((8,8,8,24),trim)
    for x,y in [(6,21),(8,16),(7,12),(23,12),(20,13),(24,20),(25,21)]:l((x,y,x+1,y),trim)
    for k,c in enumerate([ink,'#9b3b27','#e06734','#ffae51']):
        x=5-k;y=4-k
        d.polygon([(16,17-x),(16+y,17-y),(16+x,17),(16+y,17+y),(16,17+x),(16-y,17+y),(16-x,17),(16-y,17-y)],c)
    l((16,14,16,19),'#fff2ac');l((14,16,18,16),'#fff2ac');d.point((15,18),'#812638')
    a=a.rotate(16 if to_son else -16,Image.Resampling.NEAREST)
    a.save(out/('qixia_elder_letter.png' if to_son else 'qixia_hongmao_reply.png'))
def plaque():
    a=Image.new('RGBA',(32,32));d=ImageDraw.Draw(a);b=d.rectangle;l=d.line
    ink='#302133';gold='#fec75d'
    b((6,6,25,25),ink)
    for i in range(5):
        x=5+i*4
        b((x,4,x+4,26),ink); b((x+1,3,x+3,27),ink)
        b((x+1,4,x+3,26),'#326047');b((x+1,4,x+2,25),'#8bac53');l((x+1,5,x+1,24),'#d4dc74')
        for y in (5,23):
            l((x+1,y,x+3,y),'#eaeaa1');l((x+1,y+1,x+3,y+1),'#547845')
    for y in (7,21):
        b((5,y,25,y+1),'#943230');l((6,y,24,y),'#f58743')
    b((10,8,20,22),ink);b((11,9,19,21),gold);b((12,10,18,20),'#174c50')
    l((15,11,15,19),'#caf1c4');l((14,15,16,15),gold)
    d.polygon([(15,14),(13,13),(12,11)],'#a8de9d')
    d.polygon([(15,16),(17,14),(18,13)],'#76b877')
    l((18,21,22,25),'#c83626',2);b((21,24,24,27),ink);b((22,24,23,26),'#ff9d3c')
    a.rotate(-17,Image.Resampling.NEAREST).save(out/'qixia_bamboo_invitation.png')
if __name__=='__main__':letter(1);letter(0);plaque()
