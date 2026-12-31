"""Resample the same exposed drawings as the two film atlases for free-view 3D ribbons."""
from huowu_brush import STROKES
from white_brush import TRACES
import numpy as np
from scipy.interpolate import PchipInterpolator
import json
from pathlib import Path

def resample(lines,width):
    paths=[]
    for stroke in lines:
        if not stroke.strip(): continue
        p=np.fromstring(stroke,sep=' ').reshape(-1,3)
        q=PchipInterpolator(np.arange(len(p)),p)(np.linspace(0,len(p)-1,23))
        q[:,0]-=width/2
        q[:,1]=width*.401-q[:,1]
        paths.append((q*(3.98/width)).round(4).tolist())
    return paths

def bake():
    cells=[]
    for t,(a,b) in STROKES.items():
        cells.append(dict(f=t,paths=resample((a+'|'+b).split('|'),284)))
    for t,stroke in TRACES.items():
        cells.append(dict(f=t,paths=resample(stroke.split(';'),200)))
    file=Path(__file__).resolve().parents[1]/'main/resources/guoman/white_ribbons.json'
    file.write_text(json.dumps(cells,separators=(',',':')),encoding='ascii')
    print(len(cells),'cels',sum(len(x['paths']) for x in cells),'paths')
if __name__=='__main__':bake()
