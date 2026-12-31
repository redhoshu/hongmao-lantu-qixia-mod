"""Real follow-up strikes at each server beat. The lead from the source file stays byte-for-byte intact."""
from pathlib import Path
from bake_wuyi import OUT,MANIFEST,skills
from bake_combat import skeleton, keys, mat, ry, rx, rz, Stroke, np
from bake_footwork import block
import json,sys
# One chamber and one contact for each additional cut. Staff and axe keep both hands on the shaft.
tapes={
    'hongmao':(),
    'yizhaosanshi':('slashR cutR','tuck jab'),
    'yangliufufeng':('sleeve sweepR','cross cutL'),
    'taijibaguagun':('staffL staffR','staffUp staffHit','staffLow staffL','staffDraw staffEnd'),
    'zichuangbianfa':('reel sling','behind snap','chain sweepL'),
    'sanbanfu':('lowIn rise','behind sweepL'),
    'shexingjian':('feint jab','wrap jabL'),
    'jilang':('back slashR','lift sweepL'),
    'yunv':('sleeve slashL','crane jab'),
    'jinshe':('tip cutL','sleeve jabL'),
    'baofengzhouyu':('rainGuard jabL','highL drop'),
    'tiaotiao_ult':('tuck cutL','reedGuard drive')
}
modes={'taijibaguagun':('pole','shaft','staffLow'),'zichuangbianfa':('chain','lash','chain'),
       'sanbanfu':('axe','axe','axe'),'yunv':('blade','sleeve','ice'),
       'tiaotiao_ult':('blade','counter','reedGuard'),'baofengzhouyu':('blade','seal','rainGuard')}
special={'tiaotiao_ult':'blue_lightning','baofengzhouyu':'rain_drop'}
def bake(full=False):
    folder=OUT/'flow' if full else Path(__file__).resolve().parents[2]/'build'/'wuyi-follow'
    folder.mkdir(exist_ok=True,parents=True)
    files={}
    for row in (MANIFEST.parent/'ground_forms.tsv').read_text('ascii').splitlines():
        art,key,lead,rest=row.split()
        files[key]=(OUT/'form'/(key+'.json'),int(lead))
    for row in (MANIFEST.parent/'ascents.tsv').read_text('ascii').splitlines():
        src,lead=row.split()
        for k,name in special.items():
            if name==src:files[k]=OUT/'ascent'/(src+'.json'),int(lead)
    lines=[]
    for art,params in block().items():
        key=art.split('.')[1]
        count,beat=map(int,params[-2:])
        if count<=1:continue
        if not full and key not in ('taijibaguagun','sanbanfu','tiaotiao_ult','yizhaosanshi','yunv'):continue
        assert count-1==len(tapes[key])
        fname,lead=files[key]; at=round((lead-2)/20,5)
        data=json.loads(fname.read_text())
        mode,support,guard=modes.get(key,('blade','counter','sunGuard'))
        actor=Stroke('player_'+art.split('.')[0],key,'',(),mode,support,0,.405,0,0)
        for track in data['animation']:
            n=min(range(len(track['time'])),key=lambda j:abs(track['time'][j]-at))
            assert abs(track['time'][n]-at)<.0001,(key,n,at)
            track['time']=track['time'][:n+1];track['transform']=track['transform'][:n+1]
        def frame(dt,pose,index,step):
            keyframe=keys[pose].copy()
            if mode=='blade':keyframe[4]=max(keyframe[4],-22 if index==4 else -16)
            keyframe[7]+=4 if index==2 else 0
            keyframe[9]+=step*7
            local,_=skeleton(actor,keyframe,index)
            if step:
                for suffix,d in (('_L',step),('_R',-step)):
                    for name,y in [('Thigh',d*27),('Leg',-10-max(0,d*29))]:
                        k=name+suffix
                        transform=np.array(local[k]).reshape(4,4)@mat(rx(y))
                        local[k]=np.round(transform,6).flatten().tolist()
            for track in data['animation']:
                part=track['name']
                assert part in local,part
                track['time'].append(round(at+dt/20,5))
                track['transform'].append(local[part])
        for j,row in enumerate(tapes[key]):
            prep,cut=row.split();side=-1 if j%2 else 1
            frame((j+.49)*beat,prep,2,side)
            frame((j+1)*beat,cut,4,side*.33)
        back=beat*(count-1)
        frame(back+3,'staffEnd' if mode=='pole' else 'sweepR' if mode=='axe' else 'reel' if mode=='chain' else 'parry',7,0)
        frame(back+7,guard,8,0)
        target=folder/(key+'.json')
        target.write_text(json.dumps(data,separators=(',',':'),allow_nan=False),encoding='ascii')
        lines.append(f'{art}\t{key}\t{lead}\t{back+9}')
    assert len(lines)==(11 if full else 5)
    if full:(MANIFEST.parent/'follow.tsv').write_text('\n'.join(lines)+'\n',encoding='ascii')
    print('Timed weapon chains:',len(lines))
if __name__=='__main__':bake('--write' in sys.argv)
