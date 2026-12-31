"""Author non-damaging Epic Fight lead-ins. Durations include two link ticks.
Run with --five before baking all. Reuse the same authored wrist and elbow rig."""
from bake_combat import book, OUT, MANIFEST, skeleton, keys, mat, rot, pos, ry, rx, rz, mix, v, np
from dataclasses import replace
import json,sys
B={m.label:m for m in book if not m.owner.startswith('player_')}
# pose at gather, lift, crest, sight and contact. Pivot goes through the torso.
# Each row has the actual apex window of its matching server-side ascent.
rows=[
 ('fire_wheel',56, 'fold back ready lift high drive drop', 360, 1),
 ('cold_fall',52, 'tuck wing highL crest high driveLow drop',-360,-1),
 ('purple_spiral',50,'wrap wingLow crane arc highL jabL slashR',-360,-1),
 ('storm_break',58,'low ready behind crest highR cut sweepL',0,1),
 ('blue_lightning',46,'tuck wingLow highR crest pin drive drop',0,1),
 ('rain_canopy',50,'fold orb spread lift highL jab sweepR',0,-1),
 ('wind_eye',60,'cross wheel wing highR slashR cut slashL',360,-1),
 ('pillar',58,'staffLow staffDraw staffUp crest high drive staffLow',0,-1),
 ('black_sun',54,'fold spread lift orb high strike palmL',0,1),
 ('demon_palm',54,'tiger fold spread orb highR strike palm',-360,1),
 ('falling_sun',26,'tuck back ready crest high tip lowIn',0,1),
 ('moon_cross',24,'wrap wing highL crane high jabL sweepL',-360,-1),
 ('cloud_hook',22,'wingLow cross wing highL rise cut highR',0,-1),
 ('cloud_hammer',27,'lowIn ready behind crest high driveLow drop',0,1),
 ('swallow_dive',22,'tuck crane wingLow highR pin driveLow sweepL',0,1),
 ('rain_drop',23,'fold wrap highL lift highR driveLow sweepR',0,-1),
 ('bamboo_bend',24,'tuck crane wing ready arc tip wingLow',360,-1)]
def bake(row):
    name,lead,sequence,roll,knee=row
    src=B[name]
    mode='blade' if src.mode=='left' else src.mode
    support={'wound':'counter'}.get(src.support,src.support)
    src=replace(src,mode=mode,support=support,lift=0,roll=0,step=0)
    g,a,b,c,d,e=src.track.split()
    v0,v1,v2,v3,v4,v5,v6=sequence.split()
    stamps=[0,.12,.30,.46,.60,.71,.79,.9,1]
    t=lead-2
    times=[round(u*t/20,4) for u in stamps]+[round((t+k)/20,4) for k in [2,5,10,15]]
    kinds=[g,v0,v1,v2,v3,v3,v3,v4,v5,v6,e,g,g]
    length=len(times)
    curve=[0,0,.09,.28,.48,.56,.74,.93,1,1.045,1.03,1,1]
    hold=[0,0,.27,.92,1,.94,.79,.33,0,0,0,0,0]
    body=[0,1,1,2,2,2,2,3,4,5,6,7,8]
    local=[]
    for i,tag in enumerate(kinds):
        key=keys[tag].copy()
        if i==1:key[7]+=7
        if i==3:key[9]+=knee*8
        if i==4:key[1]+=4
        if i==5:
            key[6]-=knee*8
            key[4]+=7
            key[9]+=knee*4
        if i==6:
            key=mix(key,keys[v4],.32)
            key[7]+=4
        if i==9:key[7]+=6
        if i==11:key=mix(keys[g],keys[e],.44)
        if mode in ('short','blade','heavy'):key[4]=max(key[4],19 if i in [0,12] else -22 if key[1]<-27 else -29)
        if name=='pillar' and i in [0,12]:key[4]=54
        if hold[i]:key[7]*=1-.48*hold[i]
        prev,mats=skeleton(src,key,body[i])
        # Chest and trochanter pivot together. Legs flex on opposite sides and extend
        # before contact. All vertical travel belongs to the server, not the mesh.
        spin=roll*curve[i]
        for part in ('Thigh_R','Thigh_L','Leg_R','Leg_L','Root'):
            M=np.array(prev[part]).reshape(4,4)
            side=1 if part.endswith('_R') else -1
            drive=side==knee
            lift=hold[i]
            if part=='Root':
                pivot=mat(rx(90)@ry(spin)@rx(-90))
                # MC's actor transform already performs the real rise.
                M=pivot@M
            elif part.startswith('Thigh'):
                M=M@mat(rx((59 if drive else -14)*lift)@rz(side*(13 if drive else 9)*lift))
            else:
                M=M@mat(rx(-(76 if drive else 35)*lift))
            prev[part]=np.round(M,6).flatten().tolist()
        local.append(prev)
    assert len(local)==length and all(a<b for a,b in zip(times,times[1:]))
    data={'animation':[dict(name=k,time=times,transform=[a[k] for a in local]) for k in local[0]]}
    path=OUT/'ascent'/(name+'.json')
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,separators=(',',':')),encoding='utf8')
    return f'{name}\t{lead}'
if __name__=='__main__':
    moves=[bake(x) for x in (rows[:5] if '--five' in sys.argv else rows)]
    if '--five' not in sys.argv:
        (MANIFEST.parent/'ascents.tsv').write_text('\n'.join(moves)+'\n',encoding='ascii')
    print(len(moves),'non-damaging EF ascent clips')