"""Bake the 30 Hz poses and cue sheet. No image, film or audio data is embedded."""
import csv, json, sys
from pathlib import Path
from dataclasses import replace
import bake_combat as ef

# right-hand coordinates as a percentage of arm length, then sword yaw / pitch / roll
arms={
'GUARD':[-25,-20,76,-17,45,5],'DRAW':[-38,-28,55,12,61,10],
'COVER':[-45,22,69,18,43,22],'SEAL':[-43,-8,68,3,35,6],
'HIGH':[10,77,51,12,77,-8],'TALL':[1,98,19,3,89,0],
'RISE':[-20,46,79,-15,63,13],'OPEN':[76,40,41,55,24,12],
'UPWING':[67,63,17,59,47,-6],'WING':[97,4,12,83,4,-31],
'WIDE':[89,-6,26,62,16,-24],'SPREAD':[82,-34,19,70,-20,19],
'BACK':[34,2,-87,158,19,-51],'TRAIL':[41,-49,-69,159,-14,-43],
'REAR':[72,17,-59,129,24,-37],'LOW':[42,-72,52,41,-22,20],
'HOLD':[-59,-23,42,-15,55,20],'PALM':[28,12,87,32,15,17],
'PUSH':[-19,1,92,-8,5,4],'FORWARD':[14,6,96,17,7,64],
'THRUST':[-20,-8,99,-4,0,4],'SWEEP':[78,-30,40,67,-22,79],
'SCOOP':[11,-57,72,-4,-22,50],'CROSS':[-83,6,54,-56,34,33],
'DOWN':[7,-96,17,32,-43,8],'MASK':[-68,35,56,-88,8,56],
'DIVE':[-16,-48,87,-7,-27,11],'FOLD':[-56,-27,44,-29,23,-14],
'JOIN':[-47,7,74,-4,82,0],'CAP':[-45,73,47,-2,89,0],
'PIKE':[-17,-74,56,-3,-71,4],'SHOULDER':[-20,23,69,153,57,57],
'FLUTE':[-39,42,75,-12,2,2],'FLUTEL':[-60,-23,72,3,1,7]}
# For each track the second clock maps live animation ticks to source frames.
# Each attack keeps its original EF contact shape. Exposure after contact includes recovery.
tracks={}
def score(id,who,art,clip,base,ticks,peak,when,materials,code):
    pairs=[list(map(int,x.split('/'))) for x in when.split()]
    assert all(t<u and f<g for (t,f),(u,g) in zip(pairs,pairs[1:]))
    assert not clip or (pairs[-1][0]==sum(ticks) and ticks[0] in [a for a,b in pairs])
    bands=[]
    for e in code.split(';'):
        kind,a,b,c,d,slot,gain=e.strip().split()
        a,b,c,d,slot=map(int,(a,b,c,d,slot))
        assert a<b<=c<d and float(gain)>0
        bands.append(dict(shape=kind,on=a,rise=b,fall=c,off=d,color=int(materials.split()[slot],16),power=float(gain)))
    tracks[id]=dict(key=id,owner=who,title=art,clip=clip,base=base,load=ticks[0],active=ticks[1],
                    tail=ticks[2],peak=peak,clock=pairs,palette=[int(i,16) for i in materials.split()],
                    layers=bands,poses=[])
score('changhong','hongmao','长虹贯日','sun_pierce','fire_wheel',(43,5,15),2.86,
'0/0 5/25 10/59 14/85 18/125 21/152 25/187 28/202 29/205 33/229 37/252 40/280 43/299 47/315 53/326 63/334',
'ff842d fff0ad 668cff f64821',
'arc 3 6 58 65 1 1.06;orbit 60 67 114 128 0 .84;aura 57 71 307 333 0 .52;edge 2 6 300 315 3 1;'
'ascend 201 204 226 239 0 1;sunrays 202 207 227 240 1 1;dash 245 262 296 302 1 .62;'
'halo 299 302 312 324 2 .86;impact 311 318 324 334 1 1')
score('ice','lantu','冰天雪地','cold_fall','cold_fall',(27,5,13),2.41,
'0/335 4/347 8/366 13/391 16/402 18/407 21/416 24/424 27/430 31/435 45/440',
'1fdfee b3fbff 629bff',
'ripple 334 338 343 355 1 .71;dash 344 351 364 380 0 .36;edge 369 379 432 440 1 .93;'
'icefan 405 409 434 441 0 1;frost 405 413 434 441 0 .83;aura 406 418 431 441 0 .42')
score('rain','doudou','大雨纷飞','rain_canopy','rain_canopy',(44,5,15),2.12,
'0/441 5/472 9/510 13/534 16/545 21/589 24/607 27/623 29/642 33/666 36/683 39/696 40/707 41/785 44/796 49/801 64/805',
'73efd4 9deffa eddcff bcff54',
'palms 448 451 459 466 3 .98;arc 466 471 480 490 3 .89;ripple 492 498 508 525 2 .5;'
'helix 517 522 532 544 3 .97;swords 539 545 799 804 1 1;halo 541 549 624 647 2 .61;'
'pearl 624 629 639 646 1 .95;palms 643 649 685 696 2 1.1;pearl 688 694 698 710 1 1;'
'windrays 689 696 748 786 1 .7;vortex 780 787 798 805 2 .88;impact 795 798 801 806 1 .69')
score('ice_stream','lantu','冰魄回锋','ice_stream','moon_cross',(23,4,12),1.87,
'0/711 6/735 12/748 17/760 20/767 23/771 27/777 39/785',
'59e6ff dbffff 90afff',
'helix 710 718 748 764 0 .8;icemist 718 737 757 773 0 .75;edge 723 730 781 786 1 .87;'
'icewind 764 771 782 786 1 1;logs 709 715 758 767 0 .9')
score('purple','shali','紫气东来','purple_spiral','purple_spiral',(31,4,19),2.24,
'0/806 4/819 7/828 10/843 13/857 17/873 21/884 24/896 27/907 31/914 33/919 36/939 40/945 45/966 54/982',
'd363ff ffc1f6 9056ee',
'arc 819 823 830 837 0 1;orbit 854 861 875 883 0 .98;lotus 865 876 910 925 0 1;'
'edge 814 822 974 983 1 .84;starfall 911 915 939 947 1 .96;violet 942 949 974 983 0 .99')
score('purple_dive','shali','紫云破阵','purple_dive','cloud_hook',(30,5,15),2.34,
'0/983 3/995 6/1014 10/1021 14/1036 17/1042 20/1051 25/1062 30/1074 33/1080 37/1090 42/1105 50/1125',
'e66eff ffcbf9 b266f2',
'vortex 1013 1019 1036 1042 1 .87;edge 1015 1020 1118 1126 1 .91;dash 1036 1042 1066 1077 0 1;'
'ripple 1048 1055 1076 1092 2 .75;impact 1069 1075 1084 1106 1 .88;debris 1052 1074 1109 1125 0 .91')
score('thunder','daben','九天雷动','storm_break','storm_break',(35,6,15),2.13,
'0/1125 5/1138 9/1147 12/1154 16/1162 20/1171 23/1178 26/1186 28/1189 30/1192 32/1195 35/1197 56/1198',
'ff8724 ffd263 e2490a',
'edge 1124 1131 1195 1199 0 1;wildfire 1126 1132 1159 1167 0 .97;firewheel 1155 1163 1178 1189 0 1;'
'dash 1184 1188 1195 1199 1 .81')
score('lightning','tiaotiao','青龙降魔','blue_lightning','blue_lightning',(40,4,14),2.51,
'0/1199 4/1214 8/1226 12/1241 14/1246 18/1260 22/1277 26/1296 30/1316 35/1332 40/1351 44/1365 58/1376',
'3e9bff b8f9ff 615cfe',
'edge 1198 1202 1370 1377 1 .86;coil 1198 1202 1369 1377 0 1;lightning 1208 1213 1362 1377 1 .94;'
'orb 1248 1263 1309 1325 0 1;crossbolt 1318 1326 1364 1377 0 1;chains 1198 1202 1363 1376 2 .68')
score('wind','dada','旋风无敌','wind_eye','wind_eye',(31,6,14),2.09,
'0/1377 6/1399 10/1409 14/1419 18/1431 23/1444 25/1457 27/1470 31/1474 36/1476 51/1477',
'ff80b6 ffdbdf d42e55',
'arrows 1378 1382 1474 1479 2 1;vortex 1404 1415 1474 1479 0 .88;aura 1402 1418 1474 1479 1 .41;'
'helix 1413 1424 1474 1479 0 .89;windrays 1411 1424 1474 1479 1 .57')
score('piper','ma_sanniang','转场 · 马三娘','','',(0,0,0),0,'0/1125 6/1132','58bb69 d4c47d','flute 1124 1125 1132 1133 0 1')
score('guard','lou_luo','林中追兵','','',(0,0,0),0,'0/441 36/488','ffd89d','dust 442 449 480 488 0 .5')

def poseRows():
    for raw in (Path(__file__).with_name('seven_keyframes.txt')).read_text(encoding='utf-8-sig').splitlines():
        if not raw or raw.startswith('#'):continue
        if raw[0]=='@':
            key=raw[1:].strip()
            continue
        f,a,b,yaw,pitch,roll,lean,lead,trail,lift,mood,note=raw.split(maxsplit=11)
        assert a in arms and b in arms and mood in 'BCFTAG'
        p=dict(f=int(f),a=a,b=b,root=list(map(int,[yaw,pitch,roll,lean,lead,trail,lift])),mood=mood)
        yield key,p,note

def exposure():
    # Keep every labelled action exact, including overlapping actors. Between keys,
    # use the measured motion to weight intermediate positions. Genuine held cels
    # do not drift during a pause. Live server physics samples the same monotone curve.
    with Path(__file__).with_name('seven_exposure.csv').open(encoding='ascii') as f:
        rows=list(csv.DictReader(f))
    assert len(rows)==1478 and all(int(row['frame'])==i for i,row in enumerate(rows))
    anchors=sorted({p['f'] for track in tracks.values() for p in track['poses']})
    weights=[0. if int(r['held']) else .81+min(1.06,float(r['flow_px'])*.089)+min(.44,float(r['change'])*.031)
            for r in rows]
    times=[0.]*len(rows)
    for a,b in zip(anchors,anchors[1:]):
        steps=weights[a+1:b+1]
        if sum(steps)==0:steps=[1.]*(b-a)
        distance=0.
        for i,step in enumerate(steps,a+1):
            distance+=step
            times[i]=round(a+(b-a)*distance/sum(steps),4)
    assert all(x<=y for x,y in zip(times,times[1:]))
    assert all(times[i]==i for i in anchors)
    energy=[float(x['energy'])for x in rows]
    light=[]
    for i,m in enumerate(energy):
        if i and times[i]==times[i-1]:
            light.append(light[-1]);continue
        area=energy[max(i-9,0):min(len(rows),i+10)]
        power=1+.44*(m-sum(area)/len(area))/(.049+sum(area)/len(area))
        light.append(round(min(1.16,max(.82,power)),4))
    print('held exposures',sum(x==y for x,y in zip(times,times[1:])), 'gain range',min(light),max(light))
    return times,light

def build(pilot=False):
    for t in tracks.values():t['poses']=[]
    for key,p,note in poseRows():
        tracks[key]['poses'].append(p)
    covered=set()
    for move in tracks.values():
        c=move['clock'];p=move['poses']
        assert c[0][1]==p[0]['f'] and c[-1][1]==p[-1]['f']
        assert all(x['f']<y['f'] for x,y in zip(p,p[1:]))
        covered.update(range(c[0][1],c[-1][1]+1))
    assert covered==set(range(1478))
    stock={m.id:m for m in ef.book}
    rows=list(csv.reader(ef.MANIFEST.open('r',encoding='ascii'),delimiter='\t'))
    lookup={tuple(row[:2]):i for i,row in enumerate(rows)}
    items=list(tracks.values())[:5 if pilot else None]
    if pilot:
        ef.OUT=ef.BASE/'build/seven-pilot'
    for move in items:
        if not move['clip']:continue
        actor,id=move['owner'],move['clip']
        m=stock[actor+'/'+move['base']]
        # Preserve the attack collider and rear-hand behaviour. The right/left wrist curves
        # in the client score are blended back to this physical clip at contact.
        m=replace(m,label=id,ticks=(move['load'],move['active'],move['tail']))
        row=ef.bake(m)
        if (actor,id) in lookup:rows[lookup[actor,id]]=row
        else:rows.append(row)
    assert len(rows)==len(set(tuple(row[:2]) for row in rows))
    if not pilot:
        with ef.MANIFEST.open('w',encoding='ascii',newline='') as out:
            csv.writer(out,delimiter='\t',lineterminator='\n').writerows(rows)
    cels,gain=exposure()
    data=dict(fps=30,count=1478,cels=cels,gain=gain,arms=arms,tracks=items)
    dst=(ef.OUT if pilot else ef.MANIFEST.parent)/'seven_arts.json'
    dst.write_text(json.dumps(data,ensure_ascii=False,separators=(',',':')),encoding='utf8')
    print('frames',len(covered),'tracks',len(items),'keys',sum(len(i['poses'])for i in items),
          'layers',sum(len(i['layers']) for i in items),'shapes',len({j['shape']for i in items for j in i['layers']}))
if __name__=='__main__':build('--five' in sys.argv)
