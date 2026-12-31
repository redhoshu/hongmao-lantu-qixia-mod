"""Split the user's existing white elder rig. All pivots remain in bind coordinates.
The only added geometry is a tapered, hinged white tail behind the coat.
Run with python src/tools/white_garb.py, before packaging.
"""
import json
from pathlib import Path
RIG=Path(__file__).resolve().parents[1]/'main/resources/assets/guoman/rig/bai_mao.json'

def hinge(data):
    bones=data['bones']
    byname={b['name']:b for b in bones}
    if 'elder_chin' in byname:
        assert len([b for b in bones if b['name'].startswith('elder_tail_')])==7
        return False
    def add(name,parent,pivot,cubes):
        assert parent in byname and name not in byname
        b=dict(name=name,parent=parent,pivot=list(pivot),rotation=[0,0,0],cubes=cubes,tris=[])
        byname[name]=b
        bones.append(b)
    def split(which,what,name,pivot,side=0):
        c=byname[which]['cubes']
        take=[x for x in c if x.get('name') in what and (not side or x['pivot'][0]*side>0)]
        assert take,(name,what)
        byname[which]['cubes']=[x for x in c if x not in take]
        add(name,which,pivot,take)
    split('head',('beard',),'elder_chin',(0,30.65,-7.8))
    split('head',('mane_tip',),'elder_mane',(0,33.35,5.68))
    split('hips',('trail',),'elder_train',(0,14.6,3.27))
    split('head',('crest',),'elder_crest',(0,40.5,-3.5))
    for s,side in [(-1,'r'),(1,'l')]:
        split('head',('whiskers',),'elder_whisker_'+side,(s*2,32.9,-8),s)
        split('hips',('split_robe','hem'),'elder_coat_'+side,(s*2.75,16.5,0),s)
    tip=byname['elder_mane']['cubes'][-1]
    for i in range(7):
        name='elder_tail_'+str(i)
        fat=round(.786-.047*i,3)
        y=12.54-1.78*i
        # One overlapping link per pivot, leaving an unbroken silhouette in a deep bend.
        v=dict(name='tail_link',pivot=[0,y-.89,7.43],rot=[0,0,0],
               min=[-fat,round(y-2.01,3),round(7.43-fat,3)],max=[fat,round(y+.203,3),round(7.43+fat,3)],
               faces=tip['faces'])
        add(name,'hips' if not i else 'elder_tail_'+str(i-1),(0,round(y,3),7.43),[v])
    return True

if __name__=='__main__':
    data=json.loads(RIG.read_text(encoding='utf-8-sig'))
    if hinge(data):
        RIG.write_text(json.dumps(data,ensure_ascii=False,separators=(',',':'))+'\n',encoding='utf-8')
    print('White elder',len(data['bones']),'bones')
