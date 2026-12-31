"""Compose an ID-addressed, validated client-only visual score. No server statistics are generated."""
from pathlib import Path
import json,csv,re,sys
root=Path(__file__).resolve().parents[2]/'src'
res=root/'main/resources'
lib=res/'guoman'
book=json.loads((res/'data/guoman/qixia/arts.json').read_text(encoding='utf-8-sig'))['skills']
names={x['id']:x['name'] for x in book}
tech=(root/'main/java/com/guoman/dimension/volumes/qixia/QixiaTechnique.java').read_text(encoding='utf-8')
faction=dict(HONGMAO='changhong',LANTU='bingpo',SHALI='ziyun',DABEN='benlei',TIAOTIAO='qingguang',DOUDOU='yuhua',DADA='xuanfeng')
for who,k,name in re.findall(r'\(QixiaIdentity\.(\w+), "([^"]+)", "([^"]+)", Tier\.',tech):
    names[faction[who]+'.'+k]=name
# school identifier, approach, follow-through, impact drawing. '+' is a full chapter. '-' is a passive or custom sequence.
score="""
changhong.yizhaosanshi changhong.orbit fire_break.blade_arc TRIPLE
changhong.caihongmantian changhong.edge changhong.arc FAN
changhong.rizhaojiuzhou changhong.aura changhong.sunrays PALM
changhong.foguangpuzhao rain.palms changhong.halo HALO
changhong.wanfochaozong changhong.sunrays fire_strike.gold_fist PALM
changhong.feilongzaitian changhong.ascend fire_ten.sky_blade FALL
changhong.chichuloulong fire_dance.ember_coil changhong.dash DASH
changhong.qiguanchanghong changhong.edge fire_ten.light_lance LINE
changhong.changhonghuanying changhong.orbit fire_return.twin_ghost FADE
changhong.changhongdafa fire_dance.ember_coil changhong.aura HALO
huowu.shier fire_dance.ember_coil +fire_ten FAN
huowu.shisan fire_ten.flame_hook +fire_strike SPIN
huowu.tianditongshou fire_return.fire_shell +fire_after BURST
huowu.xinfa - - PASSIVE
combo.changhongguanri ice.ripple +changhong DUAL
bingpo.bingtianxuedi ice.ripple +ice ICE
bingpo.baifenghuichao ice.aura ice_stream.icewind SPIN
bingpo.tiannvsanhua ice_stream.icemist ice.icefan RAIN
bingpo.liuyunfeixiu ice.edge ice.dash DASH
bingpo.xiunvshenzhen ice_stream.edge ice.frost NEEDLE
bingpo.shenzhensuomo ice.ripple lightning.chains LOCK
bingpo.hanqizhen ice.frost ice.ripple SEAL
bingpo.jijihuozhuan ice_stream.helix thunder.firewheel DUAL
bingpo.bingfengqianli ice_stream.icewind +ice_stream ICE
bingpo.taijifengyin ice.aura fire_guard.mist_dome SEAL
ziyun.ziqidonglai purple.orbit +purple FAN
ziyun.zishuhuakai purple.edge purple.lotus LEFT
ziyun.zixuefeiyang purple.arc purple.starfall RAIN
ziyun.fengjuancanyun purple.orbit purple_dive.vortex SPIN
ziyun.yangliufufeng purple.edge fire_break.blade_arc.2 TRIPLE
ziyun.zixiamantian purple.lotus purple.violet CLOUD
ziyun.ziyuntianzhao purple.violet +purple_dive BEAM
yuhua.dayufenfei rain.palms +rain RAIN
yuhua.bafangfengyu rain.ripple rain.helix HALO
yuhua.luohuamantian rain.pearl purple.lotus RAIN
yuhua.baofengzhouyu rain.swords rain.windrays TRIPLE
yuhua.yuguotianqing rain.palms rain.halo HEAL
yuhua.baibaoxiang rain.pearl.2 rain.ripple HEAL
yuhua.duyao - - PASSIVE
benlei.benleigungun thunder.edge thunder.wildfire HALO
benlei.leitingwanjun thunder.wildfire +thunder THUNDER
benlei.paishandaohai thunder.edge fire_after.front_wave FAN
benlei.hengsaoqianjun thunder.wildfire thunder.firewheel FAN
benlei.geshandaniou lightning.coil thunder.dash LINE
benlei.qianlongchuhai thunder.edge fire_dance.ember_coil LIFT
benlei.shuangfengguaner thunder.edge fire_kick.kick_impact TWIN
benlei.taijibaguagun thunder.firewheel fire_kick.foot_sweep STAFF
xuanfeng.tianxuandizhuan wind.aura +wind SPIN
xuanfeng.fengpinglangjing wind.helix wind.aura HEAL
xuanfeng.fengyujiaojia rain.ripple wind.windrays FAN
xuanfeng.xuanfengsiqi wind.vortex fire_funnel.wind_spout SPIN
xuanfeng.caoyanfengxing wind.aura fire_pull.leaf_sheet GROUND
xuanfeng.xingfengzuolang wind.helix fire_after.front_wave FAN
xuanfeng.fengjuancanyun wind.windrays wind.vortex SPIN
xuanfeng.fengqiyunyong wind.helix +fire_funnel CLOUD
xuanfeng.xuanfengwudi wind.arrows +wind GUARD
xuanfeng.tianqinshengong piper.flute rain.pearl MUSIC
xuanfeng.feihuadawu wind.aura fire_pull.leaf_sheet NEEDLE
xuanfeng.xifushengong fire_warning.drag_rings wind.helix PULL
combo.xuanfengkuangwu wind.windrays +wind DUAL
qingguang.qinglongjiangmo lightning.coil +lightning THUNDER
qingguang.dianshanleiming lightning.orb lightning.chains CHAIN
qingguang.fengchidianche lightning.edge lightning.lightning DASH
qingguang.yingjichangkong lightning.coil lightning.crossbolt FALL
qingguang.qingguangzaitian lightning.orb lightning.crossbolt BEAM
qingguang.jinshiweikai lightning.edge lightning.coil LINE
qingguang.shuangshoujian - - PASSIVE
qingguang.tiyunzong lightning.edge fire_kick.ground_pulse LIFT
qingguang.fuguanglveying lightning.coil fire_guard.twin_ghost FADE
qingguang.zichuangbianfa lightning.edge lightning.chains SNAKE
qingguang.qingleiyin lightning.orb lightning.lightning THUNDER
combo.qijianhebi - - UNION
combo.guangmingjianfa changhong.sunrays +changhong BEAM
mojiao.heixinshazhang - - PASSIVE
mojiao.wanqiguizong fire_echo.violet_core fire_strike.gold_fist PALM
mojiao.tianmoluanwu fire_guard.violet_core fire_return.twin_ghost SPIN
mojiao.xixingdafa fire_funnel.drag_rings fire_echo.violet_core PULL
mojiao.kuafuzhuiri fire_echo.flame_hook fire_break.knockback DASH
mojiao.heihutaoxin fire_open.blade_glint fire_strike.gold_fist PALM
mojiao.heixineisha fire_guard.violet_core fire_after.ash_billows BURST
mojiao.heibaiwuchang fire_echo.violet_core fire_guard.twin_ghost TWIN
mojiao.heiyingzhuangzhuang fire_echo.slit fire_return.twin_ghost FADE
mojiao.anwutianri fire_guard.mist_dome fire_after.ash_billows CLOUD
mojiao.hamagong fire_kick.ground_pulse fire_echo.echo_ring PALM
mojiao.sanbanfu fire_open.parry_sparks fire_break.blade_arc.2 AXE
mojiao.xuanfengzhan fire_dance.wind_skirt thunder.firewheel AXE
mojiao.qianlongchuhai fire_dance.ground_pulse thunder.wildfire LIFT
mojiao.feifuzaitian fire_open.blade_glint fire_dance.flying_steel THROW
mojiao.shexingjian piper.flute purple.arc SNAKE
mojiao.qianshouguanyin rain.palms wind.arrows NEEDLE
mojiao.fenjinchuogushou fire_echo.slit fire_open.parry_sparks LOCK
changhong.hongmao_core fire_dance.ember_coil +fire_strike SPIN
changhong.hongmao_adv changhong.edge +changhong LINE
changhong.hongmao_ult fire_ten.sky_blade +fire_return CLOUD
bingpo.lantu_core ice.ripple +ice ICE
bingpo.lantu_adv ice.edge +ice_stream LINE
bingpo.lantu_ult ice_stream.icewind +ice ICE
ziyun.shali_core purple.orbit +purple FAN
ziyun.shali_adv purple.lotus purple.starfall CLOUD
ziyun.shali_ult purple.edge +purple_dive SPIN
benlei.daben_core thunder.wildfire +thunder THUNDER
benlei.daben_adv thunder.edge thunder.dash LINE
benlei.daben_ult thunder.wildfire purple_dive.debris GROUND
qingguang.tiaotiao_core lightning.edge +lightning DASH
qingguang.tiaotiao_adv lightning.coil fire_guard.twin_ghost FADE
qingguang.tiaotiao_ult lightning.orb lightning.chains DASH
yuhua.doudou_core rain.palms +rain HALO
yuhua.doudou_adv rain.pearl rain.swords RAIN
yuhua.doudou_ult rain.halo rain.pearl.2 HEAL
xuanfeng.dada_core wind.aura +wind SPIN
xuanfeng.dada_adv wind.helix wind.windrays FAN
xuanfeng.dada_ult wind.vortex +fire_funnel SPIN
"""
hues=dict(changhong='ff5129',huowu='ffa127',bingpo='52deff',ziyun='d16bff',benlei='ffba29',qingguang='3bffb5',yuhua='5587ff',xuanfeng='57ead9',combo='ffdd83',mojiao='b84ded')
variants={'heihutaoxin':'f53862','heixineisha':'d02b78','heibaiwuchang':'becbfe','heiyingzhuangzhuang':'8751d1','anwutianri':'9046ed','hamagong':'93e154','sanbanfu':'ffac39','xuanfengzhan':'f37639','qianlongchuhai':'ffb041','feifuzaitian':'f19d3c','shexingjian':'f246a7','qianshouguanyin':'ed639a','fenjinchuogushou':'ea577e'}
shapes=set()
for t in ['seven_arts','white_arts']:
    src=json.loads((lib/(t+'.json')).read_text(encoding='utf-8-sig'))
    for x in src['tracks'] if isinstance(src,dict) else src:
        key=x['key']
        shapes.add('+'+key)
        cnt={}
        for layer in x['layers']:
            sh=layer['shape']
            cnt[sh]=cnt.get(sh,0)+1
            shapes.add(key+'.'+sh+('.'+str(cnt[sh]) if cnt[sh]>1 else ''))
rows={}
for line in score.strip().splitlines():
    k,wind,release,glyph=line.split()
    assert k in names and k not in rows,k
    assert wind in shapes|{'-'} and release in shapes|{'-'},line
    family,move=k.split('.',1)
    hue=variants.get(move,hues[family]) if family=='mojiao' else hues[family]
    rows[k]=[k,names[k],wind,release,glyph,hue]
assert not names.keys()-rows.keys(),names.keys()-rows.keys()
with (lib/'player_arts.tsv').open('w',encoding='utf-8',newline='') as f:
    csv.writer(f,delimiter='\t',lineterminator='\n').writerows(rows.values())
if len(sys.argv)>1:
    with Path(sys.argv[1]).open('w',encoding='utf-8-sig',newline='') as f:
        wr=csv.writer(f);wr.writerow(['招式ID','名称','起势','出招','表现','主色','接入方式'])
        for k,row in rows.items():
            wr.writerow([*row[:3],row[3].replace('+','整段 · '),row[4],'#'+row[5],
               {'PASSIVE':'被动功法，无主动施放','UNION':'独立七剑合璧时间轴'}.get(row[4],'技能施放')])
print(len(rows),'entries,',sum(row[4]!='PASSIVE' for row in rows.values()),'active,',len(shapes),'library entries')
