"""Editable cube-only copy of the in-game Hongmao, in Blockbench's nested-group format.
Run after ensemble.py from project root. python src/tools/hong_blockbench.py <output-directory>
No third party links or scripts are bundled in the document.
"""
from pathlib import Path
from copy import deepcopy
import base64, io, json, sys, uuid
from PIL import Image
from ensemble import Atelier, ART, MOODS

LABELS=['平静','说话','亲近','惊讶','警觉','交战','受伤','防守','疲惫','倒下','运功','闭目']
NAMES={
    'root':'虹猫','torso':'白绸短衫','head':'头部','muzzle':'口鼻','ear_r':'右耳','ear_l':'左耳',
    'arm_r':'右上臂','arm_l':'左上臂','forearm_r':'右前臂','forearm_l':'左前臂',
    'forearm_r_box3':'右手','forearm_l_box3':'左手',
    'coat_r':'右衣摆','coat_l':'左衣摆','tabard':'垂带','leg_r':'右腿','leg_l':'左腿',
    'shin_r':'右靴','shin_l':'左靴','tail':'尾根','tail_mid':'尾节','tail_curve':'尾弯','tail_tip':'尾尖',
    'back_sword':'长虹剑与剑鞘 · 可隐藏'}
CLIPS={
    'idle':'待机','walk':'行走','run':'奔跑','welcome_wave':'招手','seated_rest':'坐下',
    'combat_ready':'戒备','attack':'出招','hurt':'受击','cross_guard':'架招','cast_spell':'运功'}
def uid(k):return str(uuid.uuid5(uuid.NAMESPACE_URL,"guoman/29/hongmao/"+str(k)))
def compact(tex,cubes):
    # Pack the painted pixels with a one-pixel bleed all round, including the corners.
    # Keep a single layout so the user can replace the texture to select a facial expression.
    which={}
    for c in cubes:
        for f,u in c['faces'].items():
            which.setdefault(tuple(u),None)
            if f=='north' and 'moods' in c:which[tuple(u)]=c['moods']
    def rank(u):x,y,a,b=u;return b-y,a-x,-y,-x
    layout={};x=y=1;row=0
    for u in sorted(which,key=rank,reverse=True):
        w=u[2]-u[0];h=u[3]-u[1]
        if x+w>255:x=1;y=row+2
        assert y+h<=255
        layout[u]=[x,y,x+w,y+h];row=max(row,y+h);x+=w+2
    textures={}
    for key in MOODS:
        dst=Image.new('RGBA',(256,256))
        for u,alt in which.items():
            x,y,a,b=layout[u]
            source=tex.crop(alt[key] if alt else u)
            assert source.size==(a-x,b-y)
            dst.paste(source,(x,y))
            for l,r in [(x-1,0),(a,a-x-1)]:dst.paste(source.crop((r,0,r+1,b-y)),(l,y))
            for t,f in [(y-1,y),(b,b-1)]:dst.paste(dst.crop((x-1,f,a+1,f+1)),(x-1,t))
        textures[key]=dst
    return layout,textures

def export(folder):
    a=Atelier('hongmao');ART['hongmao'](a)
    folder.mkdir(exist_ok=True,parents=True)
    real=json.loads((Path(__file__).parents[1]/'main/resources/assets/guoman/rig/hongmao.json').read_text('utf8'))
    assert real['bones']==a.arr, "Rebuild hongmao via ensemble.py first"
    rest=1/2
    def scaled(v):return [round(n*rest,6)for n in v]
    # The scabbard is a separate, easily hidden group, never a hidden second sword inside the NPC.
    sword=deepcopy(a.sword)
    pivot=[10.45,38.95,11.375]
    for c in sword:
        for k in ('min','max','pivot'):c[k]=[round(x*1.125+y,6)for x,y in zip(c[k],pivot)]
    bones=deepcopy(a.arr)
    bones.append(dict(name='back_sword',pivot=pivot,rotation=[0,0,140],parent='torso',cubes=sword))
    allc=[c for b in bones for c in b['cubes']]
    layout,images=compact(a.tex,allc)
    data=io.BytesIO()
    images['idle'].save(data,'PNG')
    atlas=data.getvalue()
    texture=dict(name="hongmao_voxel.png",folder="",namespace="",id="0",group="",width=256,height=256,
        uv_width=256,uv_height=256,particle=False,use_as_default=False,layers_enabled=False,sync_to_project="",
        render_mode="default",render_sides="auto",frame_time=1,frame_order_type="loop",frame_order="",
        frame_interpolate=False,visible=True,internal=True,saved=True,uuid=uid('skin'),
        source="data:image/png;base64,"+base64.b64encode(atlas).decode())
    outliner=[];groups={};elements=[];by_name={}
    for b in bones:
        n=b['name']
        if n not in NAMES:
            assert not b['cubes'] and not b.get('tris')
            continue
        group=dict(name=NAMES[n],origin=scaled(b['pivot']),rotation=b['rotation'],color=len(groups)%8,
                   uuid=uid(n),export=True,mirror_uv=False,isOpen=n=='root',locked=False,visibility=True,
                   autouv=0,children=[])
        groups[n]=group;by_name[n]=b
        (outliner if b['parent'] is None else groups[b['parent']]['children']).append(group)
        for j,c in enumerate(b['cubes']):
            key=uid(n+'/'+str(j))
            group['children'].append(key)
            item=dict(type='cube',name=c['name'],box_uv=False,rescale=False,locked=False,light_emission=0,
                    render_order='default',allow_mirror_modeling=True,autouv=0,color=group['color'],inflate=0.,
                    origin=scaled(c['pivot']),rotation=c['rot'],uv_offset=[0,0],uuid=key,visibility=True,export=True)
            item['from']=scaled(c['min']);item['to']=scaled(c['max'])
            item['faces']={f:dict(texture=0,uv=layout[tuple(x)])for f,x in c['faces'].items()}
            elements.append(item)
    anims=[]
    for key,label in CLIPS.items():
        clip=a.doc['animations'][key]
        animators={}
        for n,channels in clip['bones'].items():
            if n not in groups:continue
            frames=[]
            for field,rows in channels.items():
                for idx,row in enumerate(rows):
                    vals=row[1:4]
                    if field=='position':vals=scaled(vals)
                    if field=='rotation':
                        # Game pose tracks are absolute. Blockbench free-model keys are offsets.
                        vals=[round(x-v,5) for x,v in zip(vals,by_name[n]['rotation'])]
                    frames.append(dict(channel=field,data_points=[{xyz:str(x) for xyz,x in zip('xyz',vals)}],
                         uuid=uid(f'{key}/{n}/{field}/{idx}'),time=row[0],color=-1,
                         interpolation='linear',bezier_linked=True,bezier_left_time=[-.1]*3,
                         bezier_left_value=[0]*3,bezier_right_time=[.1]*3,bezier_right_value=[0]*3))
            if frames:animators[uid(n)]=dict(name=NAMES[n],type='bone',keyframes=frames)
        if not animators:continue
        anims.append(dict(uuid=uid('anim/'+key),name=label,loop='loop' if clip['loop'] else 'once',
                          override=False,length=clip['length'],snapping=30,selected=False,saved=True,path='',
                          anim_time_update='',blend_weight='',start_delay='',loop_delay='',animators=animators))
    doc=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='虹猫 · 体素版',
             model_identifier='hongmao_voxel',visible_box=[3,3,1],variable_placeholders='',
             variable_placeholders_button=[],timeline_setups=[],unhandled_root_fields={},
             resolution=dict(width=256,height=256),elements=elements,outliner=outliner,animations=anims,textures=[texture])
    dest=folder/'虹猫_体素版.bbmodel'
    dest.write_text(json.dumps(doc,ensure_ascii=False,separators=(',',':')),'utf8')
    (folder/'hongmao_voxel.png').write_bytes(atlas)
    variants=folder/'表情贴图';variants.mkdir(exist_ok=True)
    for i,(name,label)in enumerate(zip(MOODS,LABELS)):images[name].save(variants/f'{i+1:02d}_{label}.png')
    print(dest,len(groups),'groups',len(elements),'boxes',len(anims),'clips',len(images),'moods')
    return dest
if __name__=='__main__':export(Path(sys.argv[1]))
