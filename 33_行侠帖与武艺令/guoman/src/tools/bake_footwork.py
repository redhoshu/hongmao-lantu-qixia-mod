"""Per-art blocking, distances in blocks. Original named upper-body clips are left intact.
Put the pressure and landing where their sword would make contact. No random choice at runtime."""
from pathlib import Path
import json, re
root=Path(__file__).resolve().parents[1]/'main'
assets=root/'resources/guoman'
# Key / approach / somersault or torso action / peak / signed flank / reach at contact / series count times beat
plans="""
hongmao_core DIVE FRONT 4.2 .86 1.75
hongmao_adv RUSH LUNGE .53 -.44 2.45
hongmao_ult SURGE CORK 4.8 -2.26 1.85
lantu_core TURN SIDE 3.75 -2.4 2
lantu_adv FAN BANK .85 1.55 3.25
lantu_ult SOAR BACK 4.7 1.9 2.9
shali_core TURN SIDE 3.35 -2.55 1.7
shali_adv CROSS CART 2.05 -1.8 1.65
shali_ult DIVE CORK 4.1 1.45 1.45
daben_core CRASH FRONT 3.6 .65 1.72
daben_adv CHARGE LOWER .39 -.35 1.85
daben_ult CRASH PIKE 4.9 -.53 1.62
tiaotiao_core PASS CORK 3.85 1.8 1.62
tiaotiao_adv PASS BANK 1.03 -1.24 1.34
tiaotiao_ult RELAY CART 3.15 -1.66 1.38 3 8
doudou_core SOAR BACK 3.3 -1.72 2.65
doudou_adv FAN BACK 1.83 -.96 3.35
doudou_ult STILL REST 0 0 0
dada_core TURN CORK 3.85 2.87 1.88
dada_adv TURN BANK 1.27 -1.85 1.75
dada_ult SOAR SIDE 4.35 -2.4 2.1
yizhaosanshi RELAY LUNGE .68 .73 1.58 3 6
caihongmantian TURN SIDE 2.88 1.94 2.65
rizhaojiuzhou RUSH LUNGE .45 -.88 1.84
foguangpuzhao SOAR OPEN 1.72 .76 2.02
wanfochaozong CRASH PIKE 3.96 1.35 1.93
feilongzaitian DIVE FRONT 4.35 .95 1.5
chichuloulong PASS BANK 1.24 -.99 1.61
qiguanchanghong CHARGE LUNGE .59 .48 2.07
changhonghuanying EVADE BANK .62 1.8 2.6
changhongdafa STILL REST 0 0 0
shier TURN CORK 3.83 -2.7 2.18
shisan DIVE FRONT 5.15 1.65 1.62
tianditongshou SCORCH PIKE 3.9 -.95 2.2
bingtianxuedi SOAR BACK 2.87 1.51 2.22
baifenghuichao TURN CART 2.7 -1.91 1.7
tiannvsanhua FAN BACK 3.22 1.9 3.33
liuyunfeixiu EVADE BANK .52 -2.63 2.5
xiunvshenzhen FAN BANK .41 .84 3.04
shenzhensuomo RUSH LUNGE .55 -1.28 2.13
hanqizhen TURN OPEN 1.72 1.87 1.67
jijihuozhuan STILL REST 0 0 0
bingfengqianli SOAR CORK 4.76 2.35 2.91
taijifengyin STILL REST 0 0 0
ziqidonglai TURN CART 2.22 -1.93 1.94
zishuhuakai CROSS SIDE 2.64 -1.79 1.34
zixuefeiyang FAN BANK .94 -1.44 2.44
yangliufufeng RELAY BANK .87 -1.31 1.42 3 6
zixiamantian SOAR SIDE 2.92 -1.91 2.12
ziyuntianzhao DIVE FRONT 3.34 -.87 2.3
ziyun.fengjuancanyun TURN CART 2.26 1.85 1.44
dayufenfei FAN BACK 3.02 -1.66 3.5
bafangfengyu TURN OPEN 1.63 1.97 1.58
luohuamantian FAN BANK 1.74 1.36 2.94
baofengzhouyu RELAY FRONT 2.53 .92 1.6 3 5
yuguotianqing STILL REST 0 0 0
baibaoxiang STILL REST 0 0 0
benleigungun RUSH LOWER .26 .55 1.98
leitingwanjun CRASH PIKE 4.65 .28 1.74
paishandaohai CHARGE LOWER .53 .32 1.8
hengsaoqianjun TURN BANK .48 1.62 1.64
geshandaniou RUSH LUNGE .31 -.42 1.95
benlei.qianlongchuhai RISE FRONT 2.65 -.61 1.42
shuangfengguaner RUSH LOWER .32 .68 1.55
taijibaguagun RELAY BANK 1.12 1.84 2.18 5 5
tianxuandizhuan TURN CORK 4.01 2.92 1.68
fengpinglangjing STILL REST 0 0 0
fengyujiaojia RUSH BANK 1.21 -1.46 2.1
xuanfengsiqi SURGE SIDE 2.78 1.86 1.91
caoyanfengxing CHARGE LOWER .23 1.25 1.5
xingfengzuolang TURN BANK 1.37 -2 2.22
xuanfeng.fengjuancanyun TURN CART 2.64 -2.45 1.88
fengqiyunyong SOAR BACK 4.46 1.94 2.62
xuanfengwudi TURN SIDE 2.21 1.69 1.7
tianqinshengong STILL REST 0 0 0
feihuadawu FAN BANK .54 -.93 3.25
xifushengong FAN OPEN .76 1.07 3.1
qinglongjiangmo DIVE CORK 4.87 -1.86 1.62
dianshanleiming RUSH BANK 1.04 1.53 1.98
fengchidianche PASS LUNGE .66 .87 1.5
yingjichangkong DIVE PIKE 4.16 1.33 1.63
qingguangzaitian SOAR FRONT 3.3 -1.3 2.39
jinshiweikai CHARGE LOWER .39 -.7 1.47
tiyunzong SKY OPEN 1.25 .93 1.3
fuguanglveying EVADE BANK .83 -2.38 2.2
zichuangbianfa RELAY BANK 1.23 1.84 2.51 4 5
qingleiyin DIVE CART 2.7 -1.37 2.14
wanqiguizong SOAR BACK 4.73 -.99 2.35
tianmoluanwu TURN CORK 4.93 3.2 1.6
xixingdafa FAN LOWER .42 .92 2.76
kuafuzhuiri PASS LUNGE .95 -1.13 1.59
heihutaoxin RUSH LUNGE .26 -.56 1.39
heixineisha CHARGE BANK 1.16 .88 1.8
heibaiwuchang FAN BACK 2.06 -1.05 3.37
heiyingzhuangzhuang EVADE BANK 1.2 2.44 2.5
anwutianri TURN SIDE 2.64 -2.44 1.75
hamagong CRASH FRONT 3.14 .78 1.6
sanbanfu RELAY PIKE 2.09 -.67 1.64 3 7
xuanfengzhan TURN BANK 1.1 -1.74 1.53
mojiao.qianlongchuhai RISE OPEN 1.64 .68 1.37
feifuzaitian FAN SIDE 1.87 1.23 3.17
shexingjian RELAY BANK 1.08 -1.74 1.47 3 6
qianshouguanyin FAN BANK 1.18 -1.2 3.08
fenjinchuogushou CROSS LOWER .42 1.27 1.32
huoyunmantian SOAR CORK 4.61 -2.5 2.36
hongxia FAN BANK .95 -.57 3.46
jilang SURGE BANK 1.11 1.14 1.95 3 4
yunv RELAY BANK 1.17 1.36 1.58 3 6
xueshang FAN BACK 1.97 -1.51 3.1
polian TURN SIDE 2.95 2.11 1.6
zihua TURN CART 2.48 -2.23 1.94
ziyan EVADE BANK .66 -1.85 2.75
haixiao SURGE FRONT 3.38 -.98 1.87
jiaojia TURN OPEN 1.46 1.91 1.87
wanli PASS FRONT 2.48 .76 1.72
shazhang CRASH PIKE 3.21 -1.24 1.56
zhaohun FAN BANK .75 -1.37 2.62
anran FAN BACK 2.28 -.64 2.51
jinshe RELAY CART 1.95 -1.32 1.47 3 6
"""
def block():
    skip={x['id'] for x in json.loads((assets.parent/'data/guoman/qixia/arts.json').read_text('utf-8-sig'))['skills']
        if x['id'].startswith('combo.') or 'PASSIVE' in x['category']}
    actual={line.split('\t')[0] for line in (assets/'player_arts.tsv').read_text('utf-8-sig').splitlines()}-skip
    lines={}
    for line in plans.splitlines():
        if not line.strip():continue
        key,*arr=line.split()
        matches=[x for x in actual if x==key or x.endswith('.'+key)]
        assert len(matches)==1,(line,matches)
        if len(arr)==5:arr+=['1','0']
        assert len(arr)==7 and matches[0] not in lines
        lines[matches[0]]=arr
    assert len(lines)==len(actual)==119,(actual-set(lines),len(lines))
    return lines
if __name__=='__main__':
    rows=block()
    (assets/'steps.tsv').write_text(''.join(k+'\t'+'\t'.join(row)+'\n' for k,row in rows.items()),encoding='ascii')
    import collections
    print(len(rows),collections.Counter(v[0] for v in rows.values()),collections.Counter(v[1] for v in rows.values()))
