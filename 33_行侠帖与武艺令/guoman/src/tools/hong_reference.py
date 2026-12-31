"""Read the user's mesh without running embedded content. Orthographic, textured analysis.
python src/tools/hong_reference.py <input.bbmodel> <folder>
"""
import base64,io,math,sys,json
from pathlib import Path
import numpy as np
from PIL import Image

def analyse(src):
    h=json.loads(src.read_text('utf8'))
    t=h['textures'][0]
    # The Blockbench texture uses emissive alpha, its colour is opaque.
    assert t['source'].startswith('data:image/png') and t['render_mode']=='emissive'
    pixels=np.asarray(Image.open(io.BytesIO(base64.b64decode(t['source'].split(',',1)[1]))).convert('RGB'))
    assert not any(any(g["rotation"]) for g in h["groups"])
    tris=[]; parts=[]
    for i,e in enumerate(h['elements']):
        assert e['type']=='mesh' and not any(e["rotation"])
        vtx={k:np.add(v,e['origin']) for k,v in e['vertices'].items()}
        bounds=np.array(list(vtx.values()))
        colors=[]
        for f in e['faces'].values():
            keys=f['vertices']
            c=np.int32(np.mean([f['uv'][k] for k in keys],axis=0))
            colors.append(pixels[c[1],c[0]])
            for j in range(1,len(keys)-1):
                p=[keys[0],keys[j],keys[j+1]]
                tris.append((i,np.array([vtx[z] for z in p]),np.array([f["uv"][z]for z in p])))
        parts.append(dict(name=e['name'],lo=bounds.min(axis=0).tolist(),hi=bounds.max(axis=0).tolist(),
                          color='%02x%02x%02x'%tuple(np.uint8(np.median(colors,axis=0)))))
    return pixels,parts,tris

def draw(pixels,tris,yaw=0,angle=0,size=24,without_sword=False):
    w,h=round(23*size),round(34*size);rgb=np.zeros((h,w,4),np.uint8)
    depth=np.full((h,w),np.inf)
    parts=np.zeros((h,w),np.uint8)
    a,b=map(math.radians,(yaw,angle))
    c,s=np.cos(a),np.sin(a)
    l,t=np.cos(b),np.sin(b)
    mat=np.array([[-c,0,-s],[s*t,-l,-c*t],[-s*l,-t,c*l]])
    for i,vs,uv in tris:
        if without_sword and 80<=i<=92:continue
        v=((vs-[0,15.55,0])@mat.T)*size+[w/2,h/2,0]
        x0,y0=np.maximum(0,np.int32(np.floor(v.min(0)[:2])))
        x1,y1=np.minimum([w,h],np.int32(np.ceil(v.max(0)[:2])))
        if x1<=x0 or y1<=y0:continue
        x,y,z=v[0];ax,ay,az=v[1]-v[0];bx,by,bz=v[2]-v[0]
        det=ax*by-bx*ay
        if abs(det)<.00001: continue
        X=np.arange(x0,x1)[None,:]+.5-x
        Y=np.arange(y0,y1)[:,None]+.5-y
        A=(X*by-Y*bx)/det;B=(Y*ax-X*ay)/det
        Z=z+az*A+bz*B
        win=np.s_[y0:y1,x0:x1]
        good=(A>=-1e-6)&(B>=-1e-6)&(A+B<=1.000001)&(Z<depth[win])
        depth[win][good]=Z[good]
        uvv=np.int32(uv[0]+A[good,None]*(uv[1]-uv[0])+B[good,None]*(uv[2]-uv[0]))
        sample=pixels[np.clip(uvv[:,1],0,pixels.shape[0]-1),np.clip(uvv[:,0],0,pixels.shape[1]-1)]
        rgb[win][good,:3]=sample;rgb[win][good,3]=255
        parts[win][good]=i+1
    return Image.fromarray(rgb),Image.fromarray(parts)

if __name__=='__main__':
    out=Path(sys.argv[2]);out.mkdir(exist_ok=True,parents=True)
    pixels,parts,tris=analyse(Path(sys.argv[1]))
    (out/'hong_parts.json').write_text(json.dumps(parts,ensure_ascii=False,indent=2),'utf8')
    for i,yaw in enumerate([0,-35,-90,180]):
        im,ids=draw(pixels,tris,yaw)
        im.save(out/f'ref_{i}.png')
        ids.save(out/f'ref_{i}_ids.png')
