"""Four real Epic Fight attacks derived from the White Cat reel.
Run python src/tools/white_blows.py. No video, network or running game needed.
Only the four native motion resources below are overwritten. Preserve combo timing,
the server's collider and the trajectories from Qinggong. The film keeps its own clock.
"""
import re, csv, json, math, bisect
import numpy as np
from bake_combat import (book, BASE, OUT, bind, parents, mat, v, rx,ry,rz, pos,rot, at,hinge,orient,
                         mix,skeleton,unit)
JAVA=BASE/'src/main/java/com/guoman/dimension/client/rig/FirePose.java'
CUTS={
    # t in game ticks -> source frame. Holds and changes of speed are intentional.
    'old_sun':[(0,94),(3,95),(5,98),(7.5,100),(9.5,103),(11,105),(13,107),(14,108),
               (16,110),(19,118),(22,124),(24,131),(28,131)],
    'falling_sun':[(0,132),(2,141),(3.5,147),(4,152),(5,160),(6.5,172),(7,174),
               (8.25,178),(9,180),(10,183),(10.75,184),(11.5,247),(13,252),
               (14,255),(16,260),(18,265),(22,283),(29,283)],
    'gate':[(0,59),(3,68),(5.5,75),(7,79),(8,85),(9,91),(10,94),(11,95),
            (13,98),(15,100),(17,103),(19,105),(21,108),(26,108)],
    'burning_sky':[(0,1262),(2,1264),(3,1265),(5,1269),(6,1271),(7.5,1274),(9,1277),
             (10,1279),(13,1283),(15,1293),(16.5,1294),(18,1296),(20,1298),
             (22,1300),(24,1302),(26,1306),(28,1312),(30,1316),(31.5,1318),(33,1320),
             (35,1324),(37,1329),(40,1334)]}
# Adapt the sword to a forward target at the native contact. The short kick flurry
# clears the blade before the cut. Do not enlarge hitboxes or add kick damage.
# (t, hand in shoulder lengths XYZ forward, heading, inclination, roll)
DRIVE={
 'old_sun':[(11,.22,.91,.37,63,43,-16),(12,.55,.59,.6,54,29,-13),
            (14,.02,.08,.99,2,6,-8),(16,-.87,-.04,.47,-64,1,28),(17,-.87,-.1,.37,-86,-8,25)],
 'falling_sun':[(9.75,.6,.51,-.34,102,72,1),(11,.54,.72,.39,55,79,-22),
                (12,.38,.69,.60,21,53,19),(14,-.08,.03,.99,-2,1,9),
                (16,-.36,-.51,.72,-24,-25,-12),(18,-.87,-.17,.34,-69,9,12)],
 'gate':[(9,-.52,.24,.78,-23,70,-3),(10,-.41,.18,.89,-54,42,-2),
         (11.5,-.4,.07,.9,-7,6,2),(13,.5,-.16,.79,55,7,-11),(14,.72,-.24,.54,97,1,-13)],
 'burning_sky':[(16.5,.85,-.28,.4,53,67,-8),(18,.6,.08,.78,68,8,-11),
                (20,.17,-.14,.93,18,-8,7),(21,-.19,.1,.95,-2,9,3),
                (22,-.38,.23,.8,-19,18,-23),(24,-.73,.33,.41,-63,67,-17),(25,-.31,.7,.6,-41,79,-8)]
}
def readkeys():
    raw=JAVA.read_text('utf-8')
    table=raw.split('private static final Key[] WHITE={',1)
    def vec(block):return [float(k) for k in block.split(',')]
    alias={name:vec(s)for name,s in re.findall(r'\b(\w+)=a\(([-\d,]+)\)',table[0])}
    def arm(s):return vec(s[2:-1]) if s.startswith('a(') else alias[s]
    keys={}
    for no,a,b,tail in re.findall(r'new Key\((\d+),(a\([-\d,]+\)|\w+),(a\([-\d,]+\)|\w+),([-\d,]+)\)',table[1].split('};')[0]):
        if int(no)>1341:break
        keys[int(no)]=v(*arm(a),*arm(b),*vec(tail))
    for curve in CUTS.values():
        for _,f in curve:assert f in keys or f in (132,107,1277,1283),(f,'FirePose key is missing')
    return np.array([[f,*k]for f,k in sorted(keys.items())])
KEYS=readkeys()
def interp(mx,t):
    i=min(len(mx)-2,max(0,bisect.bisect_right(mx[:,0],t)-1))
    a,b=mx[i:i+2];r=np.clip((t-a[0])/(b[0]-a[0]),0,1)
    return mix(a[1:],b[1:],r)
def ramp(t,a,b):
    k=np.clip((t-a)/(b-a),0,1)
    return k*k*(3-2*k)
def window(t,a,b,c,d):return ramp(t,a,b)*(1-ramp(t,c,d))
def sample(m,t):
    name=m.label
    curve=np.array(CUTS[name],float)
    frame=interp(curve,t)[0]
    # A cut between the last kick and the finishing boot skips the second volley.
    if name=='falling_sun' and 10.75<t<11.5:
        u=(t-10.75)/.75
        k=mix(interp(KEYS,184),interp(KEYS,247),u)
    else:k=interp(KEYS,frame)
    k=k.copy();k[:3]*=.01;k[6:9]*=.01
    t0,dur,t2=m.ticks
    drive=np.array(DRIVE[name])
    weight=window(t,drive[0,0]-.9,drive[0,0],drive[-1,0],drive[-1,0]+1.75)
    swing=interp(drive,t)
    # The prop's parent is a real wrist in both rigs; use shortest angle interpolation.
    swing[3:]+=360*np.round((k[3:6]-swing[3:])/360)
    k[:6]=mix(k[:6],swing,weight)
    return frame,k,weight
def emit(m,t,home):
    name=m.label
    load,dur,tail=m.ticks
    end=sum(m.ticks)
    weight=window(t,0,2.8,end-tail*.52,end)
    frame,k,drive=sample(m,t)
    turn,lean,bank,look,thighR,kneeR,thighL,kneeL=k[12:]
    yaw=turn*(1-.32*drive)
    rampage=ramp(t,load-3,load+dur)
    # Keep the model origin at the feet. Leap height is already simulated on the server.
    kick=name=='falling_sun'
    blaze=name=='burning_sky'
    stride=m.step*rampage
    tuck=window(t,2,5,10.75,14.25) if kick else 0
    crouch=(.11 if kick else .06)*window(t,0,2.5,4,7)
    base=v(.055*math.sin(math.radians(yaw)),.764-.055-crouch+.058*tuck,-stride)
    facing=ry(.36*yaw)@rz(.2*bank)
    root=mat(facing,base)
    joints={'Root':root}
    chest=ry(yaw)@rz(bank)@rx(-lean)
    joints['Torso']=mat(ry(.66*yaw)@rz(.54*bank)@rx(-.6*lean),at(root,pos(bind['Torso'])))
    joints['Chest']=mat(chest,at(joints['Torso'],pos(bind['Chest'])))
    joints['Head']=mat(ry(.22*yaw)@rz(bank*.28)@rx(look*.42),at(joints['Chest'],pos(bind['Head'])))
    for suffix,sign,hand,angle,flex in (('_R',1,k[:6],thighR,kneeR),('_L',-1,k[6:12],thighL,kneeL)):
        x,y,z,az,el,roll=hand
        shoulder,arm,fore,tool=['Shoulder'+suffix,'Arm'+suffix,'Hand'+suffix,'Tool'+suffix]
        joints[shoulder]=joints['Chest']@bind[shoulder]
        sh=at(joints[shoulder],pos(bind[arm]))
        vector=chest@v(x*sign,y,-z)
        if sign>0:
            vector=mix(vector,v(x,y,-z),drive)
            # Recover to the existing guard before handing control back to idle.
            if name=='gate' and t>14:vector=mix(vector,v(.72,.22,.5),.7)
        length=np.linalg.norm(vector)
        target=sh+.585*vector/max(1,length)
        elbow,wrist=hinge(sh,target,v(sign*.66,-.92,.74),np.linalg.norm(pos(bind[fore])),np.linalg.norm(pos(bind[tool])))
        joints[arm]=mat(orient(arm,pos(bind[fore]),elbow-sh),sh)
        joints[fore]=mat(orient(fore,pos(bind[tool]),wrist-elbow),elbow)
        # Protect the tip while retaining the intentional ground touch before the jump.
        pitch=el-lean*.44*(1-drive)
        if sign>0:
            low=-math.degrees(math.asin(np.clip((wrist[1]-.10)/1.22,0,.96)))
            pitch=max(low,min(103,pitch))
        tip=ry(-sign*az+.38*yaw*(1-drive))@rx(pitch)@rz(sign*roll)
        joints[tool]=mat(tip,wrist)
        thigh,shin='Thigh'+suffix,'Leg'+suffix
        hip=at(root,pos(bind[thigh]))
        toe=v(sign*(.16+.04*drive),.011,-stride-sign*(.08+.085*drive))
        toe[2]+=(stride*.74 if sign<0 else 0)*(1-ramp(t,load+dur,load+dur+tail*.45))
        if kick or blaze:
            # In the air both thighs and each shin follow the independent source keys.
            stretch=(tuck if kick else window(t,2,6,load-3,load+1))
            raised=hip+rx(angle)@v(sign*.04,-.379,0)+rx(angle+flex)@v(sign*.035,-.375,0)
            toe=mix(toe,raised,stretch)
        knee,foot=hinge(hip,toe,v(sign*.25,0,-1),np.linalg.norm(pos(bind[shin])),.375)
        joints[thigh]=mat(orient(thigh,pos(bind[shin]),knee-hip),hip)
        joints[shin]=mat(orient(shin,v(0,.375,0),foot-knee),knee)
    # Interpolate the rest transition in joint space. Never lerp matrices directly.
    local={}
    for n in home:
        parent=parents[n]
        raw=(np.linalg.inv(joints[parent]) if parent else mat(rx(90)))@joints[n]
        a=np.array(home[n]).reshape(4,4)
        if weight<.999999:
            # Polar decomposition gives the shortest rotation at the blend.
            u,_,vh=np.linalg.svd(mix(rot(a),rot(raw),weight))
            if np.linalg.det(u@vh)<0:u[:,-1]*=-1
            raw=mat(u@vh,mix(pos(a),pos(raw),weight))
        assert np.isfinite(raw).all() and abs(np.linalg.det(rot(raw))-1)<.0001,(name,t,n)
        local[n]=np.round(raw.flatten(),6).tolist()
    return local,frame,joints
def build():
    motions=[m for m in book if m.owner=='bai_mao']
    assert {m.label for m in motions}==set(CUTS)
    checks=[]
    for m in motions:
        l,d,r=m.ticks
        home=skeleton(m,m.frames()[0][1],0)[0]
        # Sub-tick samples, plus exact original pose boundaries, for fast ankle and wrist reversals.
        stamps=sorted(set([t*.5 for t in range(2*(l+d+r)+1)]+[t for t,_ in CUTS[m.label]]))
        cache=[emit(m,t,home) for t in stamps]
        best=0
        for tick,(data,f,pose) in zip(stamps,cache):
            direction=-pose['Tool_R'][:3,2]
            wrist=pos(pose['Tool_R'])
            ahead=-(wrist[2]+direction[2]*1.27)
            if l<=tick<=l+d:best=max(best,ahead)
            checks.append([m.label,tick,round(f,3),int(l<=tick<=l+d),*[round(k,4) for k in [*wrist,*direction,ahead]]])
        assert best>1.85,(m.label,best)
        stamps=[round(t/20,5)for t in stamps]
        assert stamps[-1]==sum(m.ticks)/20
        clip={'animation':[dict(name=n,time=stamps,transform=[j[0][n]for j in cache])for n in home]}
        path=OUT/(m.id+'.json');path.parent.mkdir(exist_ok=True,parents=True)
        path.write_text(json.dumps(clip,separators=(',',':')),'utf8')
        print('native',m.id,len(stamps),'poses',stamps[-1],'s',round(best,3),'m')
    dest=BASE/'build'/'white_melee.csv';dest.parent.mkdir(exist_ok=True)
    with dest.open('w',newline='',encoding='utf-8-sig')as f:
        w=csv.writer(f);w.writerow(['动作','战斗刻','参考帧','命中窗口含端点','腕X','腕Y','腕Z','刃向X','刃向Y','刃向Z','近似前探米']);w.writerows(checks)
if __name__=='__main__':build()
