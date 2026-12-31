"""Rebuild the ordinary jian from the supplied White Cat film, frames 1404–1410.
Run from the project root with Python 3.10+ and Pillow. No original frames embedded.
"""
from pathlib import Path
from math import pi, sin, cos
import base64
import json
import uuid
from PIL import Image, ImageDraw

assets = Path('src/main/resources/assets/guoman')
palette = """
fefcff e9edfa c1c8df 9ea5bf 747991 57556e f7fbff dbe1ec
ffbd66 f59a48 d97335 b95028 82321b 64231c ffd096 eb8c52
fff699 ffd944 e3a025 bd691f ff92aa d94475 9f2445 711f37
""".split()
texture = assets / 'textures/item/bai_mao_sword.png'
image = Image.new('RGB', (128, 128), '#c2c7d5')
draw = ImageDraw.Draw(image)
for n, color in enumerate(palette):
    x, y = 16*(n%8), 40*(n//8)
    draw.rectangle((x, y, x+15, y+39), '#'+color)
image.save(texture)

def key(name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'guoman:bai_mao_sword/'+name))

parts = []
def mesh(name, rings, paint):
    vertices, faces = {}, {}
    count = len(rings[0])
    for ring, coords in enumerate(rings):
        for i, point in enumerate(coords):
            vertices[f'v{count*ring+i}'] = [round(v, 5) for v in point]
    for k in range(len(rings)-1):
        for i in range(count):
            j = (i+1)%count
            indices = [f'v{a*count+b}' for a,b in ((k,i),(k+1,i),(k+1,j),(k,j))]
            c = paint(k,i)
            uv = [[16*(c%8)+u,40*(c//8)+v] for u,v in ((3,33),(3,5),(12,5),(12,33))]
            faces['f'+str(len(faces))] = dict(vertices=indices,texture=0,uv=dict(zip(indices,uv)))
    parts.append(dict(name=name,origin=[0,0,0],rotation=[0,0,0],visibility=True,export=True,
                      type='mesh',uuid=key(name),vertices=vertices,faces=faces))

def lathe(name, rows, colors, n=10):
    rings = [[(rx*cos(i*2*pi/n),y,rz*sin(i*2*pi/n)) for i in range(n)] for y,rx,rz in rows]
    mesh(name, rings, lambda k,i: colors[i%len(colors)])

# Dark and bright faces on either side of an unpainted central ridge.
edges = []
for y,w,d in [(3.62,1.14,.276),(6.5,1.106,.272),(24,.882,.23),(28.96,.715,.196),
              (30.55,.48,.14),(31.88,0,0)]:
    edges.append([(w,y,0),(.897*w,y,.33*d),(0,y,d),(-.897*w,y,.33*d),
                  (-w,y,0),(-.897*w,y,-.33*d),(0,y,-d),(.897*w,y,-.33*d)])
mesh('double_edge', edges, lambda k,i: [0,1,3,2,6,1,3,7][i])
brass = [10,9,14,9,11,12,11,8,15,10]
gold = [17,16,17,18,19,18,17,16,17,18]
lathe('rose_collar',[(3.13,1.31,.42),(3.67,1.315,.414),(4.16,1.186,.347),(4.19,0,0)],
      [22,21,20,21,22,23,21,20,21,22])
lathe('round_guard',[(2.03,0,0),(2.16,2.18,.76),(2.36,2.58,.836),(2.94,2.6,.838),
                     (3.28,2.31,.74),(3.48,1.4,.59),(3.49,0,0)],brass,20)
lathe('waist', [(-2.52,.75,.72),(-1.98,.68,.63),(-1.1,.546,.523),(.36,.536,.514),
                 (1.8,.702,.68),(2.36,.88,.83)], [11,10,15,10,11,12,13,11,10,11])
lathe('pommel',[(-4.58,0,0),(-4.46,.66,.67),(-4.1,1.105,1.01),(-3.48,1.267,1.14),
                 (-2.96,1.19,1.07),(-2.41,.814,.778),(-2.27,.606,.592)],brass)
for idx,(y,w) in enumerate([(-2.38,.825),(1.734,.778),(1.958,.811)]):
    lathe(f'braid_{idx}',[(y-.092,w*.86,w*.86),(y-.047,w,w),(y+.074,w,w),(y+.102,w*.89,w*.89)],gold)
# Folded silk exits sideways so the flat-cut end never extends below the pommel.
folds = []
for x,y,z,w in [(-.68,-2.36,0,.105),(-1.62,-2.8,.43,.122),(-2.38,-3.56,.373,.19),
                (-3.21,-3.92,.13,.271),(-4.033,-3.68,-.246,.286),(-5.15,-2.86,-.44,.31),
                (-6.25,-2.55,-.32,.35),(-7.67,-2.83,.11,.356)]:
    folds.append([(x,y+w,z),(x,y,z+.11),(x,y-w,z),(x,y,z-.11)])
mesh('silk', folds, lambda k,i: ([16,17,18,17] if k in (2,3,6) else [17,18,19,17])[i])
doc = dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),
           name='白猫佩剑',model_identifier='bai_mao_sword',resolution=dict(width=128,height=128),
           elements=parts,outliner=[dict(name='hilt',uuid=key('hilt'),origin=[0,0,0],
           children=[part['uuid'] for part in parts])],animations=[],
           textures=[dict(name=texture.name,uuid=key('texture'),id='0',width=128,height=128,
           uv_width=128,uv_height=128,source='data:image/png;base64,'+base64.b64encode(texture.read_bytes()).decode())])
(assets/'triggered/bai_mao_sword.bbmodel').write_text(json.dumps(doc,ensure_ascii=False,separators=(',',':')),encoding='utf-8')
