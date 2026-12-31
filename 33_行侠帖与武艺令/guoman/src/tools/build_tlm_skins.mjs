/** Run with Node 20+ and JDK 21 from the project root: node src/tools/build_tlm_skins.mjs */
import {readFileSync, mkdirSync, writeFileSync, copyFileSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
import {join} from 'node:path';
import assert from 'node:assert/strict';

const source='src/main/resources/assets/guoman';
const staging='build/generated/qixia_maid_pack';
const base=staging+'/assets/guoman_qixia/';
for (const path of ['models/entity','textures/entity']) mkdirSync(base+path,{recursive:true});
const pack = {pack_name:'七侠同行',author:['guoman'],version:'1.1.0',model_list:[]};
const declaration = readFileSync('src/main/java/com/guoman/dimension/volumes/qixia/maid/QixiaMaidModels.java','utf8');
const models = declaration.matchAll(/\("([a-z_]+)", "([^"]+)", [0-9.]+F, ([0-9.]+)F\)/g);
const dec=x=>Number(x.toFixed(5));

function cube(c) {
    const uv={};
    for(const [face,rect] of Object.entries(c.faces)) {
        const [u,v,u2,v2]=face==='north' && c.moods?.idle ? c.moods.idle : rect;
        uv[face]={uv:[u,v],uv_size:[dec(u2-u),dec(v2-v)]};
    }
    const result={origin:c.min,size:c.max.map((n,i)=>dec(n-c.min[i])),uv};
    if(c.rot?.some(n=>n)) Object.assign(result,{pivot:c.pivot,rotation:c.rot});
    return result;
}

for (const [,id,name,height] of models) {
    const rig=JSON.parse(readFileSync(source+'/rig/'+id+'.json'));
    const [texture_width,texture_height]=rig.texture;
    const texture=source+'/textures/entity/qixia/'+id+'.png';
    const png=readFileSync(texture);
    assert.equal(png.readUInt32BE(16),texture_width);
    assert.equal(png.readUInt32BE(20),texture_height);
    const bounds=rig.height??Math.max(...rig.bones.flatMap(b=>b.cubes.map(c=>c.max[1])));
    pack.model_list.push({model_id:'guoman_qixia:'+id,name,render_entity_scale:dec(16*Number(height)/bounds)});
    const description={identifier:'geometry.'+id,texture_width,texture_height,
        visible_bounds_width:4,visible_bounds_height:5,visible_bounds_offset:[0,1,0]};
    const rename=new Map([['Head','head'],['chest','body'],['UpBody','body']]);
    const bones=[],excluded=new Set();
    // The source rigs disagree on the suffix for the left arm. Use the shoulder coordinate.
    for (const b of rig.bones) {
        if(/^(arm_[lr]|LeftArm|RightArm|leg_[lr]|LeftLeg|RightLeg)$/.test(b.name))
            rename.set(b.name,(/arm/i.test(b.name)?'arm':'leg')+(b.pivot[0]>0?'Left':'Right'));
    }
    const key=n=>rename.get(n)??n;
    for(const b of rig.bones) {
        if(excluded.has(b.parent)||/^(face_(?!normal)|expr_(?!smile)|sorrow$)/.test(b.name)){
            excluded.add(b.name);
            continue;
        }
        const bone={name:key(b.name),pivot:b.pivot};
        // TLM's transform callbacks look up each of these six bones in model space.
        if (b.parent && !/^(body|head|armLeft|armRight|legLeft|legRight)$/.test(bone.name))
            bone.parent=key(b.parent);
        if (b.cubes.length) bone.cubes=b.cubes.map(cube);
        bones.push(bone);
    }
    for(const side of ['Left','Right']){
        const palm=rig.bones.find(b=>b.name===side+'Hand'||b.name===(side==='Left'?'hand_l':'hand_r')
            ||(id==='da_ben_ganniang'&&b.name===(side==='Left'?'paw':'arm_l_box4')));
        bones.push({name:'arm'+side+'PositioningBone',parent:'arm'+side,pivot:palm.pivot});
    }
    const names=new Set(bones.map(b=>b.name));
    assert.equal(names.size,bones.length);
    for(const b of bones) if (b.parent) assert(names.has(b.parent));
    for(const n of ['body','head','armLeft','armRight','legLeft','legRight']) assert(names.has(n));
    const geo={format_version:'1.12.0','minecraft:geometry':[{description,bones}]};
    writeFileSync(base+'models/entity/'+id+'.json',JSON.stringify(geo));
    copyFileSync(texture,base+'textures/entity/'+id+'.png');
    console.log(name,id,bones.length,'bones');
}
assert.equal(pack.model_list.length,4);
writeFileSync(base+'maid_model.json',JSON.stringify(pack));
const jar=process.env.JAVA_HOME?join(process.env.JAVA_HOME,'bin',process.platform==='win32'?'jar.exe':'jar'):'jar';
execFileSync(jar,['--create','--no-manifest','--date=2026-01-01T00:00:00Z','--file',source+'/guoman_qixia_native.zip','-C',staging,'assets']);
