"""Convert the three supplied prism-field-1 documents into bounded NeoForge mesh tracks.
No Fabric mod, external shader, script eval, commands, URLs or compiled VM are loaded.
Run with Python 3.10+ and NumPy. The archives contain the precomputed tracks.
"""
from pathlib import Path
import argparse, ast, csv, hashlib, json, math, re, struct
import numpy as np

SOURCES={'bai':'AutoMods-bai_mao_特效-V2.vfx.json',
         'fire':'AutoMods-火舞剑法_火舞旋风-V1.vfx (1).json',
         'sword':'AutoMods-Hongmao_Changhong_特效-V1.vfx.json'}
HERE=Path(__file__).resolve().parent
OUT=HERE.parent/'main/resources/guoman/prism'
def sat(x):return np.clip(x,0,1)
def smooth(a,b,x):
    k=sat((x-a)/(b-a))
    return k*k*(3-2*k)
FUN={'mix':lambda a,b,x:a+(b-a)*x,'power':np.power,'abs':np.abs,'cos':np.cos,'sin':np.sin,
     'min':np.minimum,'max':np.maximum,'lt':lambda a,b:np.less(a,b).astype(float),
     'ifpos':lambda x,a,b:np.where(x>0,a,b),'exp':np.exp,'sqrt':np.sqrt,'sat':sat,'smooth':smooth,
     'floor':np.floor,'frac':lambda x:x-np.floor(x)}
BIN={ast.Add:np.add,ast.Sub:np.subtract,ast.Div:np.divide,ast.Mult:np.multiply}
def layer_data(layer,times,seed,layer_number):
    n=layer['count']
    assert type(n)==int and 0<n<=1500
    rng=np.random.default_rng(seed+layer_number*7919)
    values=dict(t=np.array(times,dtype=float)[:,None],i=np.arange(n,dtype=float)[None,:],
                pi=math.pi,tau=math.tau)
    values['q']=values['i']/max(1,n-1)
    for k in 'rshk':values[k]=rng.random((1,n))
    pending=set()
    def calc(e):
        if isinstance(e,ast.Constant) and type(e.value) in (int,float):return float(e.value)
        if isinstance(e,ast.Name):
            key=e.id
            if key in values:return values[key]
            if key in pending:raise ValueError('Circular variable '+key)
            pending.add(key)
            values[key]=expr(layer['let'][key])
            pending.remove(key)
            return values[key]
        if isinstance(e,ast.UnaryOp) and isinstance(e.op,(ast.USub,ast.UAdd)):
            return (-1 if isinstance(e.op,ast.USub) else 1)*calc(e.operand)
        if isinstance(e,ast.BinOp) and type(e.op) in BIN:
            return BIN[type(e.op)](calc(e.left),calc(e.right))
        if isinstance(e,ast.Call) and isinstance(e.func,ast.Name) and not e.keywords and e.func.id in FUN:
            return FUN[e.func.id](*(calc(x) for x in e.args))
        raise ValueError('Unsupported node: '+type(e).__name__)
    def expr(raw):
        if type(raw) in (int,float):return float(raw)
        if len(raw)>1400:raise ValueError('long formula')
        return calc(ast.parse(raw,mode='eval').body)
    def full(v):return np.broadcast_to(v,(len(times),n))
    with np.errstate(invalid='ignore',divide='ignore'):
        v=layer['value'];alpha=full(sat(expr(v['alpha'])));mix=full(sat(expr(v['mix'])))
        center=[expr(v[k]) for k in 'xyz'];kind=layer['kind']
        if kind=='quad':
            assert len(layer['points'])==4
            coords=[full(center[d]+expr(pt[d])) for pt in layer['points'] for d in range(3)]
        else:
            coords=[full(x) for x in center]+[full(expr(v['size']))]
            if kind=='field':
                coords.extend(full(expr(v[k])) for k in ('phase','turn','stretch'))
                assert layer['shape']=='spire' and v['tilt']==0 and v['roll']==0
    coords=np.stack(coords,axis=-1)
    good=alpha>1/255
    if not np.isfinite(alpha).all() or not np.isfinite(coords[good]).all() or not np.isfinite(mix[good]).all():
        raise ValueError('Nonfinite active point: '+layer['id'])
    if good.any() and np.abs(coords[good]).max()>=127.999:raise ValueError('outside geometry bounds '+layer['id'])
    return coords,alpha,mix,good

def bake(doc,key,sample,rows):
    spec=doc['source']['document'];assert spec['format']=='prism-field-1'
    fps=60 if key=='sword' else 30
    times=np.array([.12,.32,.49,.68,.89])*spec['duration'] if sample else np.arange(1+round(spec['duration']*fps))/fps
    layers=spec['layers']; total=0
    chunks=[bytearray() for _ in times]
    head=bytearray(struct.pack('>4sBHH',b'QPX2',fps,len(times),len(layers)))
    for idx,layer in enumerate(layers):
        kind=layer['kind']
        name=layer['id'].encode('ascii')
        assert re.fullmatch(b'[A-Za-z0-9_]{1,63}',name)
        colors=[int(x[1:],16) for x in layer['colors']]
        head+=bytes([len(name)])+name+struct.pack('>BBII',('quad','halo','point','field').index(kind),layer['step'],*colors)
        xy,alpha,mix,good=layer_data(layer,times,spec['seed'],idx)
        active=np.nonzero(good.any(axis=1))[0]
        valid=xy[good]
        m=(np.abs(valid).max() if len(valid) else 0)
        if kind=='quad': pts=valid.reshape(-1,3)
        else:pts=valid[:,:3]
        maxR=np.hypot(pts[:,0],pts[:,2]).max() if len(pts) else 0
        minY,maxY=(pts[:,1].min(),pts[:,1].max()) if len(pts) else (0,0)
        rows.append([key,idx,layer['id'],layer['name'],kind,layer['step'],layer['count'],*layer['colors'],
                     *([round(times[active[0]],3),round(times[active[-1]],3)] if len(active) else ['','']),
                     round(maxR,2),round(minY,2),round(maxY,2)])
        dim=xy.shape[-1]
        for tid,chunk in enumerate(chunks):
            mask=good[tid]
            count=int(mask.sum());total+=count
            chunk.extend(struct.pack('>H',count))
            if count:
                points=np.empty((count,dim+1),dtype='>i2')
                points[:,0]=((np.round(alpha[tid,mask]*255).astype(np.uint16)<<8)|
                             np.round(mix[tid,mask]*255).astype(np.uint16)).view(np.int16)
                points[:,1:]=np.rint(xy[tid,mask]*256)
                chunk+=points.tobytes()
    raw=bytes(head)+b''.join(chunks)
    print(key,len(layers),'layers',len(times),'frames',total,'visible elements',len(raw),'bytes',flush=True)
    if not sample:
        OUT.mkdir(parents=True,exist_ok=True)
        (OUT/(key+'.qpx')).write_bytes(raw)

def run():
    parser=argparse.ArgumentParser()
    parser.add_argument('--dir',type=Path,default=HERE/'vfx_source')
    parser.add_argument('--sample',action='store_true')
    args=parser.parse_args()
    rows=[['轨道','序号','图层ID','名称','类型','原编组','元素上限','起色','止色','开始秒','结束秒','最大半径','最低点','最高点']]
    for key,filename in SOURCES.items():
        raw=(args.dir/filename).read_bytes()
        print(filename,hashlib.sha256(raw).hexdigest())
        bake(json.loads(raw.decode('utf-8-sig')),key,args.sample,rows)
    if not args.sample:
        with (HERE/'VFX轨道.csv').open('w',encoding='utf-8-sig',newline='') as f:csv.writer(f).writerows(rows)
if __name__=='__main__':run()
